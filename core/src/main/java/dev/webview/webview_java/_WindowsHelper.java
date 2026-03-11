package dev.webview.webview_java;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

class _WindowsHelper {
    private static final Linker LINKER = Linker.nativeLinker();

    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1 = 19;
    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;

    private static final MethodHandle MH_DWM_SET_WINDOW_ATTRIBUTE;
    private static final MethodHandle MH_INVALIDATE_RECT;

    static {
        SymbolLookup dwm = SymbolLookup.libraryLookup("dwmapi", Arena.global());
        SymbolLookup user32 = SymbolLookup.libraryLookup("user32", Arena.global());

        MH_DWM_SET_WINDOW_ATTRIBUTE = LINKER.downcallHandle(
            dwm.find("DwmSetWindowAttribute").orElseThrow(() -> new IllegalStateException("Missing symbol: DwmSetWindowAttribute")),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
        );

        MH_INVALIDATE_RECT = LINKER.downcallHandle(
            user32.find("InvalidateRect").orElseThrow(() -> new IllegalStateException("Missing symbol: InvalidateRect")),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
        );
    }

    @SuppressWarnings("deprecation")
    static void setWindowAppearance(Webview webview, boolean shouldBeDark) {
        long hwnd = webview.getNativeWindowPointer();
        if (hwnd == 0) {
            return;
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment darkModeValue = arena.allocate(ValueLayout.JAVA_INT, shouldBeDark ? 1 : 0);
            MemorySegment hwndAddress = MemorySegment.ofAddress(hwnd);

            MH_DWM_SET_WINDOW_ATTRIBUTE.invoke(hwndAddress, DWMWA_USE_IMMERSIVE_DARK_MODE, darkModeValue, Integer.BYTES);
            MH_DWM_SET_WINDOW_ATTRIBUTE.invoke(hwndAddress, DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1, darkModeValue, Integer.BYTES);
            MH_INVALIDATE_RECT.invoke(hwndAddress, MemorySegment.NULL, 0);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to set dark appearance", t);
        }
    }

}
