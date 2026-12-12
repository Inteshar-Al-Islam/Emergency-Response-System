package com.emergency;

import com.emergency.controller.common.SceneNavigator;
import java.io.InputStream;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * JavaFX desktop application lifecycle managing embedded DB startup and clean shutdown.
 * To launch from VS Code: press F5, click Run Code, or run {@link Main}.
 */
public class EmergencyApp extends Application {

    private static final String[] APP_ICON_PATHS = {
            "/images/app-icon-16.png",
            "/images/app-icon-32.png",
            "/images/app-icon-48.png",
            "/images/app-icon-64.png",
            "/images/app-icon-128.png",
            "/images/app-icon-256.png"
    };

    private SceneNavigator navigator;

    @Override
    public void start(Stage primaryStage) {
        attachStageIcons(primaryStage);
        this.navigator = new SceneNavigator(primaryStage);
        navigator.showLogin();
    }

    private void attachStageIcons(Stage stage) {
        for (String path : APP_ICON_PATHS) {
            try (InputStream stream = getClass().getResourceAsStream(path)) {
                if (stream != null) {
                    Image icon = new Image(stream);
                    if (!icon.isError()) {
                        stage.getIcons().add(icon);
                    }
                }
            } catch (Exception ignored) {
                // Non-fatal: continue loading remaining icon resolutions.
            }
        }
    }

    @Override
    public void stop() {
        if (navigator != null) {
            navigator.shutdown();
        }
    }
}
