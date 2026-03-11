package dev.webview.webview_java.example.fx;

import com.sun.javafx.tk.TKStage;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class FXStageDetect {

    /**
     * Get stage's platform native window handle.<br/>
     * jdk17 (jdk11+ ?)
     */
    public static long getWindowHandle(Stage stage) throws NoSuchMethodException,
            InvocationTargetException, IllegalAccessException {
        Method getPeer = Window.class.getDeclaredMethod("getPeer");
        getPeer.setAccessible(true);
        final TKStage tkStage = (TKStage) getPeer.invoke(stage);

        Method getRawHandle = tkStage.getClass().getDeclaredMethod("getRawHandle");
        getRawHandle.setAccessible(true);
        return (Long) getRawHandle.invoke(tkStage);
    }

}
