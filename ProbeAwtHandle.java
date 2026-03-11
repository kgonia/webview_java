import java.awt.Canvas;
import java.awt.Frame;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ProbeAwtHandle {

    public static void main(String[] args) {
        Frame frame = new Frame("AWT Handle Probe");
        Canvas canvas = new Canvas();

        frame.add(canvas);
        frame.setSize(640, 360);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                frame.dispose();
                System.exit(0);
            }
        });

        frame.setVisible(true);

        try {
            Object peer = readPeer(canvas);
            long handle = resolveHandle(peer);
            System.out.println("Peer class: " + peer.getClass().getName());
            System.out.println("Native handle: 0x" + Long.toHexString(handle));
            if (handle == 0L) {
                throw new IllegalStateException("Handle resolved to 0");
            }
            System.out.println("OK");
        } catch (Throwable t) {
            t.printStackTrace();
            System.err.println("Failed. If needed, add: --add-opens java.desktop/java.awt=ALL-UNNAMED");
        }
    }

    private static Object readPeer(Canvas canvas) throws ReflectiveOperationException {
        Field peerField = Canvas.class.getSuperclass().getDeclaredField("peer");
        peerField.setAccessible(true);
        return peerField.get(canvas);
    }

    private static long resolveHandle(Object peer) throws ReflectiveOperationException {
        for (String methodName : new String[] { "getHWnd", "getWindow", "getWindowPtr", "getNativeWindow" }) {
            try {
                Method method = peer.getClass().getDeclaredMethod(methodName);
                method.setAccessible(true);
                Object value = method.invoke(peer);
                if (value instanceof Number) {
                    return ((Number) value).longValue();
                }
            } catch (NoSuchMethodException ignored) {
                // Try the next candidate.
            }
        }
        throw new NoSuchMethodException("No known native-handle method found on " + peer.getClass().getName());
    }
}

