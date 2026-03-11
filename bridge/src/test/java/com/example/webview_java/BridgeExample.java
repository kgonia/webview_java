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

        TestObject testObject = new TestObject();
        bridge.defineObject("Test", testObject);

        wv.bind("test", (_unused) -> {
            return "junk";
        });

        wv.bind("setDarkAppearance", (arguments) -> {
            boolean shouldBeDark = isTrueArgument(arguments);
            System.out.println("[BridgeExample] setDarkAppearance called: arguments=" + arguments + ", shouldBeDark=" + shouldBeDark);
            wv.setDarkAppearance(shouldBeDark); // Native window/title bar only on Windows.
            wv.eval(
                "document.documentElement.dataset.theme = " + (shouldBeDark ? "'dark'" : "'light'") + ";"
            );
            return "\"ok\"";
        });

        // WSL/WebKitGTK can be flaky with bridge object reflection/proxy access.
        // Expose direct bound helpers as a robust fallback path.
        wv.bind("ringBell", (_unused) -> {
            testObject.ringBell();
            return "\"ok\"";
        });
        wv.bind("getNanoTime", (_unused) -> {
            return Long.toString(testObject.nanoTime);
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
                + "<button id='ring-btn'>Ring Bell</button>"
                + "<button id='dark-btn'>Set Dark</button>"
                + "<button id='light-btn'>Set Light</button>"
                + "<p id='status' style='margin-top:10px;color:#666;'></p>"
                + "<script>"
                + "(() => {"
                + "let initialized = false;"
                + "const status = document.querySelector('#status');"
                + "const setStatus = (text) => { if (status) status.innerText = text; };"
                + "const initBridgeUi = () => {"
                + "if (initialized) return;"
                + "if (typeof window.setDarkAppearance !== 'function' || (typeof window.getNanoTime !== 'function' && (!window.Test || !window.Test.__stores))) {"
                + "setStatus('Waiting for bridge...');"
                + "setTimeout(initBridgeUi, 50);"
                + "return;"
                + "}"
                + "initialized = true;"
                + "setStatus('Bridge ready.');"
                + "document.querySelector('#ring-btn').addEventListener('click', () => {"
                + "const ring = (typeof window.ringBell === 'function') ? window.ringBell : (() => Test.ringBell());"
                + "Promise.resolve(ring()).then((v) => console.log('ringBell ->', v)).catch((e) => console.error('ringBell failed', e));"
                + "});"
                + "document.querySelector('#dark-btn').addEventListener('click', () => {"
                + "Promise.resolve(setDarkAppearance(true)).then((v) => console.log('setDarkAppearance(true) ->', v)).catch((e) => console.error('setDarkAppearance(true) failed', e));"
                + "});"
                + "document.querySelector('#light-btn').addEventListener('click', () => {"
                + "Promise.resolve(setDarkAppearance(false)).then((v) => console.log('setDarkAppearance(false) ->', v)).catch((e) => console.error('setDarkAppearance(false) failed', e));"
                + "});"
                + "const nanoTimeEl = document.querySelector('#nano-time');"
                + "setInterval(() => {"
                + "const nanoProvider = (typeof window.getNanoTime === 'function') ? window.getNanoTime() : Test.nanoTime;"
                + "Promise.resolve(nanoProvider).then((time) => {"
                + "nanoTimeEl.innerText = time;"
                + "}).catch((e) => console.error('nanoTime poll failed', e));"
                + "}, 100);"
                + "};"
                + "initBridgeUi();"
                + "})();"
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
        public volatile long nanoTime = -1;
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
