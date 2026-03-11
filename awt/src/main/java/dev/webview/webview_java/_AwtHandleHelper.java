package dev.webview.webview_java;

import java.awt.Component;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class _AwtHandleHelper {

    private _AwtHandleHelper() {}

    static long resolve(Component component) {
        try {
            Object peer = readPeer(component);
            if (peer == null) {
                throw new IllegalStateException("Unable to resolve AWT peer for component: " + component.getClass().getName());
            }

            // Windowing toolkits expose different method names for the native handle.
            Long value = tryInvokeLong(peer, "getHWnd", "getWindow", "getWindowPtr", "getNativeWindow");
            if (value == null || value.longValue() == 0L) {
                throw new IllegalStateException("Unable to resolve native AWT handle for peer: " + peer.getClass().getName());
            }
            return value.longValue();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to resolve native AWT handle", e);
        }
    }

    private static Object readPeer(Component component) throws ReflectiveOperationException {
        Field peerField = Component.class.getDeclaredField("peer");
        peerField.setAccessible(true);
        return peerField.get(component);
    }

    private static Long tryInvokeLong(Object target, String... methodNames) throws ReflectiveOperationException {
        Class<?> type = target.getClass();
        for (String methodName : methodNames) {
            try {
                Method m = type.getDeclaredMethod(methodName);
                m.setAccessible(true);
                Object value = m.invoke(target);
                if (value instanceof Number) {
                    return ((Number) value).longValue();
                }
            } catch (NoSuchMethodException ignored) {
                // Try the next platform-specific method name.
            }
        }
        return null;
    }
}

