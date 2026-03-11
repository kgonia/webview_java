package com.example.webview_java;

import java.awt.Toolkit;

import co.casterlabs.commons.async.AsyncTask;
import dev.webview.webview_java.Webview;
import dev.webview.webview_java.bridge.JavascriptFunction;
import dev.webview.webview_java.bridge.JavascriptObject;
import dev.webview.webview_java.bridge.JavascriptValue;
import dev.webview.webview_java.bridge.WebviewBridge;

public class BridgeExample {

    public static void main(String[] args) {
        Webview wv = new Webview(true); // Can optionally be created with an AWT component to be painted on.
        WebviewBridge bridge = new WebviewBridge(wv);

        bridge.defineObject("Test", new TestObject());

        wv.bind("test", (_unused) -> {
            return "junk";
        });

        wv.bind("setDarkAppearance", (arguments) -> {
            boolean shouldBeDark = isTrueArgument(arguments);
            wv.setDarkAppearance(shouldBeDark); // Native window/title bar only on Windows.
            wv.eval(
                "document.documentElement.dataset.theme = " + (shouldBeDark ? "'dark'" : "'light'") + ";"
            );
            return null;
        });

        wv.setTitle("My Webview App");
        wv.setSize(800, 600);
        wv.setHTML(
            "<!DOCTYPE html>"
                + "<html data-theme='light'>"
                + "<head>"
                + "<style>"
                + ":root { color-scheme: light dark; font-family: sans-serif; }"
                + "html, body { margin: 0; padding: 0; }"
                + "body { padding: 24px; background: #ffffff; color: #111111; transition: background .2s ease, color .2s ease; }"
                + "button { margin-right: 8px; padding: 8px 12px; }"
                + "html[data-theme='dark'] body { background: #111111; color: #f5f5f5; }"
                + "html[data-theme='dark'] button { background: #2a2a2a; color: #f5f5f5; border: 1px solid #555; }"
                + "</style>"
                + "</head>"
                + "<body>"
                + "<p>Nano Time: <span id='nano-time'></span></p>"
                + "<p>\"Set Dark\" changes the page theme here and also requests dark native window chrome on Windows.</p>"
                + "<button onclick='Test.ringBell();'>Ring Bell</button>"
                + "<button onclick='setDarkAppearance(true);'>Set Dark</button>"
                + "<button onclick='setDarkAppearance(false);'>Set Light</button>"
                + "<script>"
                + "Test.__stores.svelte('nanoTime')"
                + ".subscribe((time) => {"
                + "document.querySelector('#nano-time').innerText = time;"
                + "});"
                + "</script>"
                + "</body>"
                + "</html>"
        );

        wv.run(); // Run the webview event loop, the webview is fully disposed when this returns.
        wv.close(); // Free any resources allocated.
    }

    private static boolean isTrueArgument(String arguments) {
        if (arguments == null) {
            return false;
        }

        String normalized = arguments.trim();
        return "[true]".equals(normalized) || "true".equalsIgnoreCase(normalized);
    }

    public static class TestObject extends JavascriptObject {

        public final NestedTestObject nested = new NestedTestObject();

        @JavascriptValue(allowSet = false, watchForMutate = true)
        public long nanoTime = -1;
        {
            AsyncTask.create(() -> {
                try {
                    while (true) {
                        this.nanoTime = System.nanoTime();
                        Thread.sleep(100);
                    }
                } catch (InterruptedException ignored) {}
            });
        }

        @JavascriptFunction
        public void ringBell() {
            Toolkit.getDefaultToolkit().beep();
        }

    }

    public static class NestedTestObject extends JavascriptObject {

        @JavascriptFunction
        public void test() {
            System.out.println("Test");
        }

    }

}
