/**
 * MIT LICENSE
 *
 * Copyright (c) 2024 Alex Bowles @ Casterlabs
 * 
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package dev.webview.webview_java;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import co.casterlabs.commons.io.streams.StreamUtil;
import co.casterlabs.commons.platform.LinuxLibC;
import co.casterlabs.commons.platform.Platform;
import lombok.NonNull;
import lombok.SneakyThrows;

final class WebviewNative {
    static final WebviewNative N = new WebviewNative();

    static final int WV_HINT_NONE = 0;
    static final int WV_HINT_MIN = 1;
    static final int WV_HINT_MAX = 2;
    static final int WV_HINT_FIXED = 3;

    private static final Linker LINKER = Linker.nativeLinker();

    private static final MemoryLayout VERSION_INFO_LAYOUT = MemoryLayout.structLayout(
        ValueLayout.JAVA_INT.withName("major"),
        ValueLayout.JAVA_INT.withName("minor"),
        ValueLayout.JAVA_INT.withName("patch"),
        MemoryLayout.sequenceLayout(32, ValueLayout.JAVA_BYTE).withName("version_number"),
        MemoryLayout.sequenceLayout(48, ValueLayout.JAVA_BYTE).withName("pre_release"),
        MemoryLayout.sequenceLayout(48, ValueLayout.JAVA_BYTE).withName("build_metadata")
    );

    private static final MethodHandle MH_WEBVIEW_CREATE;
    private static final MethodHandle MH_WEBVIEW_GET_WINDOW;
    private static final MethodHandle MH_WEBVIEW_SET_HTML;
    private static final MethodHandle MH_WEBVIEW_NAVIGATE;
    private static final MethodHandle MH_WEBVIEW_SET_TITLE;
    private static final MethodHandle MH_WEBVIEW_SET_SIZE;
    private static final MethodHandle MH_WEBVIEW_RUN;
    private static final MethodHandle MH_WEBVIEW_DESTROY;
    private static final MethodHandle MH_WEBVIEW_TERMINATE;
    private static final MethodHandle MH_WEBVIEW_EVAL;
    private static final MethodHandle MH_WEBVIEW_INIT;
    private static final MethodHandle MH_WEBVIEW_BIND;
    private static final MethodHandle MH_WEBVIEW_UNBIND;
    private static final MethodHandle MH_WEBVIEW_RETURN;
    private static final MethodHandle MH_WEBVIEW_DISPATCH;
    private static final MethodHandle MH_WEBVIEW_VERSION;

    private static final MethodHandle MH_BIND_TRAMPOLINE;
    private static final MethodHandle MH_DISPATCH_TRAMPOLINE;

    static {
        runSetup();

        SymbolLookup symbols = SymbolLookup.loaderLookup();

        MH_WEBVIEW_CREATE = downcall(symbols, "webview_create", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        MH_WEBVIEW_GET_WINDOW = downcall(symbols, "webview_get_window", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_SET_HTML = downcall(symbols, "webview_set_html", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_NAVIGATE = downcall(symbols, "webview_navigate", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_SET_TITLE = downcall(symbols, "webview_set_title", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_SET_SIZE = downcall(symbols, "webview_set_size", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        MH_WEBVIEW_RUN = downcall(symbols, "webview_run", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        MH_WEBVIEW_DESTROY = downcall(symbols, "webview_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        MH_WEBVIEW_TERMINATE = downcall(symbols, "webview_terminate", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        MH_WEBVIEW_EVAL = downcall(symbols, "webview_eval", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_INIT = downcall(symbols, "webview_init", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_BIND = downcall(symbols, "webview_bind", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_UNBIND = downcall(symbols, "webview_unbind", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_RETURN = downcall(symbols, "webview_return", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        MH_WEBVIEW_DISPATCH = downcall(symbols, "webview_dispatch", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MH_WEBVIEW_VERSION = downcall(symbols, "webview_version", FunctionDescriptor.of(VERSION_INFO_LAYOUT));

        try {
            MH_BIND_TRAMPOLINE = MethodHandles.lookup().findStatic(
                WebviewNative.class,
                "bindTrampoline",
                MethodType.methodType(void.class, BindCallback.class, long.class, MemorySegment.class, MemorySegment.class)
            );
            MH_DISPATCH_TRAMPOLINE = MethodHandles.lookup().findStatic(
                WebviewNative.class,
                "dispatchTrampoline",
                MethodType.methodType(void.class, WebviewNative.class, long.class, MemorySegment.class, MemorySegment.class)
            );
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final Arena callbackArena = Arena.ofAuto();
    private final AtomicLong callbackIds = new AtomicLong(1);
    private final Map<String, MemorySegment> bindStubsByName = new ConcurrentHashMap<>();
    private final Map<Long, DispatchCallback> pendingDispatch = new ConcurrentHashMap<>();

    private WebviewNative() {}

    @FunctionalInterface
    interface BindCallback {
        void callback(long seq, String req, long arg);
    }

    @FunctionalInterface
    interface DispatchCallback {
        void callback(long pointer, long arg);
    }

    @SneakyThrows
    private static void runSetup() {
        String[] libraries;

        switch (Platform.osDistribution) {
            case LINUX:
                if (LinuxLibC.isGNU()) {
                    libraries = new String[] {
                        "/dev/webview/webview_java/natives/" + Platform.archTarget + "/linux/gnu/libwebview.so"
                    };
                } else {
                    libraries = new String[] {
                        "/dev/webview/webview_java/natives/" + Platform.archTarget + "/linux/musl/libwebview.so"
                    };
                }
                break;
            case MACOS:
                libraries = new String[] {
                    "/dev/webview/webview_java/natives/" + Platform.archTarget + "/macos/libwebview.dylib"
                };
                break;
            case WINDOWS_NT:
                libraries = new String[] {
                    "/dev/webview/webview_java/natives/" + Platform.archTarget + "/windows_nt/webview.dll"
                };
                break;
            default:
                throw new IllegalStateException("Unsupported platform: " + Platform.osDistribution + ":" + Platform.archTarget);
        }

        for (String lib : libraries) {
            if (tryLoadConfiguredNative(lib)) {
                continue;
            }

            File target = new File(new File(lib).getName());
            if (target.exists() && !target.delete()) {
                throw new IOException("Unable to delete existing native library file: " + target.getAbsolutePath());
            }
            target.deleteOnExit();

            try (InputStream in = WebviewNative.class.getResourceAsStream(lib.toLowerCase())) {
                if (in == null) {
                    throw new IOException("Native library resource not found on classpath: " + lib.toLowerCase());
                }
                byte[] bytes = StreamUtil.toBytes(in);
                Files.write(target.toPath(), bytes);
            } catch (Exception e) {
                if (e.getMessage() != null && e.getMessage().contains("used by another")) {
                    continue;
                }
                System.err.println("Unable to extract native: " + lib);
                throw e;
            }

            System.load(target.getAbsolutePath());
        }
    }

    private static boolean tryLoadConfiguredNative(String bundledPath) throws IOException {
        String configuredPath = System.getProperty("webview.native.path");
        if (configuredPath != null && !configuredPath.isBlank()) {
            File file = new File(configuredPath);
            if (!file.isFile()) {
                throw new IOException("webview.native.path does not point to an existing file: " + file.getAbsolutePath());
            }
            System.load(file.getAbsolutePath());
            return true;
        }

        String configuredDir = System.getProperty("webview.native.dir");
        if (configuredDir != null && !configuredDir.isBlank()) {
            File file = new File(configuredDir, new File(bundledPath).getName());
            if (!file.isFile()) {
                throw new IOException("webview.native.dir does not contain " + file.getName() + ": " + file.getAbsolutePath());
            }
            System.load(file.getAbsolutePath());
            return true;
        }

        return false;
    }

    long webview_create(boolean debug, long windowPointer) {
        try {
            MemorySegment created = (MemorySegment) MH_WEBVIEW_CREATE.invoke(debug ? 1 : 0, asAddress(windowPointer));
            return created.address();
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call webview_create", t);
        }
    }

    long webview_get_window(long pointer) {
        try {
            MemorySegment window = (MemorySegment) MH_WEBVIEW_GET_WINDOW.invoke(asAddress(pointer));
            return window.address();
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call webview_get_window", t);
        }
    }

    void webview_set_html(long pointer, String html) {
        withCString(html, cString -> {
            MH_WEBVIEW_SET_HTML.invoke(asAddress(pointer), cString);
            return null;
        }, "webview_set_html");
    }

    void webview_navigate(long pointer, String url) {
        withCString(url, cString -> {
            MH_WEBVIEW_NAVIGATE.invoke(asAddress(pointer), cString);
            return null;
        }, "webview_navigate");
    }

    void webview_set_title(long pointer, String title) {
        withCString(title, cString -> {
            MH_WEBVIEW_SET_TITLE.invoke(asAddress(pointer), cString);
            return null;
        }, "webview_set_title");
    }

    void webview_set_size(long pointer, int width, int height, int hint) {
        try {
            MH_WEBVIEW_SET_SIZE.invoke(asAddress(pointer), width, height, hint);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call webview_set_size", t);
        }
    }

    void webview_run(long pointer) {
        try {
            MH_WEBVIEW_RUN.invoke(asAddress(pointer));
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call webview_run", t);
        }
    }

    void webview_destroy(long pointer) {
        try {
            MH_WEBVIEW_DESTROY.invoke(asAddress(pointer));
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call webview_destroy", t);
        }
    }

    void webview_terminate(long pointer) {
        try {
            MH_WEBVIEW_TERMINATE.invoke(asAddress(pointer));
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call webview_terminate", t);
        }
    }

    void webview_eval(long pointer, @NonNull String js) {
        withCString(js, cString -> {
            MH_WEBVIEW_EVAL.invoke(asAddress(pointer), cString);
            return null;
        }, "webview_eval");
    }

    void webview_init(long pointer, @NonNull String js) {
        withCString(js, cString -> {
            MH_WEBVIEW_INIT.invoke(asAddress(pointer), cString);
            return null;
        }, "webview_init");
    }

    void webview_bind(long pointer, @NonNull String name, @NonNull BindCallback callback, long arg) {
        withCString(name, cName -> {
            MethodHandle callbackHandle = MethodHandles.insertArguments(MH_BIND_TRAMPOLINE, 0, callback);
            MemorySegment callbackStub = LINKER.upcallStub(
                callbackHandle,
                FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                callbackArena
            );

            bindStubsByName.put(name, callbackStub);
            MH_WEBVIEW_BIND.invoke(asAddress(pointer), cName, callbackStub, asAddress(arg));
            return null;
        }, "webview_bind");
    }

    void webview_unbind(long pointer, @NonNull String name) {
        withCString(name, cName -> {
            MH_WEBVIEW_UNBIND.invoke(asAddress(pointer), cName);
            bindStubsByName.remove(name);
            return null;
        }, "webview_unbind");
    }

    void webview_return(long pointer, long seq, boolean isError, String result) {
        withCString(result, cResult -> {
            MH_WEBVIEW_RETURN.invoke(asAddress(pointer), seq, isError ? 1 : 0, cResult);
            return null;
        }, "webview_return");
    }

    void webview_dispatch(long pointer, @NonNull DispatchCallback callback, long arg) {
        long callbackId = callbackIds.getAndIncrement();
        pendingDispatch.put(callbackId, callback);

        MethodHandle callbackHandle = MethodHandles.insertArguments(MH_DISPATCH_TRAMPOLINE, 0, this, callbackId);
        MemorySegment callbackStub = LINKER.upcallStub(
            callbackHandle,
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            callbackArena
        );

        try {
            MH_WEBVIEW_DISPATCH.invoke(asAddress(pointer), callbackStub, asAddress(arg));
        } catch (Throwable t) {
            pendingDispatch.remove(callbackId);
            throw new RuntimeException("Failed to call webview_dispatch", t);
        }
    }

    VersionInfoStruct webview_version() {
        try {
            MemorySegment value = (MemorySegment) MH_WEBVIEW_VERSION.invoke();
            return VersionInfoStruct.from(value);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call webview_version", t);
        }
    }

    private static void bindTrampoline(BindCallback callback, long seq, MemorySegment req, MemorySegment arg) {
        callback.callback(seq, readCString(req), arg.address());
    }

    private static void dispatchTrampoline(WebviewNative nativeApi, long callbackId, MemorySegment pointer, MemorySegment arg) {
        DispatchCallback callback = nativeApi.pendingDispatch.remove(callbackId);
        if (callback != null) {
            callback.callback(pointer.address(), arg.address());
        }
    }

    private static MethodHandle downcall(SymbolLookup symbols, String name, FunctionDescriptor fd) {
        return LINKER.downcallHandle(symbols.find(name).orElseThrow(() -> new IllegalStateException("Missing symbol: " + name)), fd);
    }

    private static MemorySegment asAddress(long value) {
        return value == 0 ? MemorySegment.NULL : MemorySegment.ofAddress(value);
    }

    private static String readCString(MemorySegment segment) {
        if (segment == null || segment.address() == 0) {
            return null;
        }
        return segment.reinterpret(Long.MAX_VALUE).getString(0);
    }

    @FunctionalInterface
    private interface ThrowingFunction<T, R> {
        R apply(T value) throws Throwable;
    }

    private static <R> R withCString(String value, ThrowingFunction<MemorySegment, R> fn, String callsite) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment cString = value == null ? MemorySegment.NULL : arena.allocateFrom(value);
            return fn.apply(cString);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to call " + callsite, t);
        }
    }

    static final class VersionInfoStruct {
        final int major;
        final int minor;
        final int patch;
        final byte[] version_number;
        final byte[] pre_release;
        final byte[] build_metadata;

        private VersionInfoStruct(int major, int minor, int patch, byte[] versionNumber, byte[] preRelease, byte[] buildMetadata) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
            this.version_number = versionNumber;
            this.pre_release = preRelease;
            this.build_metadata = buildMetadata;
        }

        private static VersionInfoStruct from(MemorySegment segment) {
            int major = segment.get(ValueLayout.JAVA_INT, 0);
            int minor = segment.get(ValueLayout.JAVA_INT, 4);
            int patch = segment.get(ValueLayout.JAVA_INT, 8);

            byte[] versionNumber = segment.asSlice(12, 32).toArray(ValueLayout.JAVA_BYTE);
            byte[] preRelease = segment.asSlice(44, 48).toArray(ValueLayout.JAVA_BYTE);
            byte[] buildMetadata = segment.asSlice(92, 48).toArray(ValueLayout.JAVA_BYTE);

            return new VersionInfoStruct(major, minor, patch, versionNumber, preRelease, buildMetadata);
        }
    }
}
