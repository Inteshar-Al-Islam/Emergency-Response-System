package com.emergency.controller.common;

import com.emergency.config.AppContext;
import com.emergency.controller.auth.LoginController;
import com.emergency.model.entity.User;
import com.emergency.model.enums.RoleType;
import com.emergency.theme.ThemeManager;
import com.emergency.util.AsyncTaskRunner;
import java.io.IOException;
import java.util.function.Consumer;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Coordinates top-level JavaFX scene switching, theme propagation,
 * responsive desktop sizing, and non-blocking embedded DB initialization.
 */
public class SceneNavigator {

    private final Stage stage;
    private volatile AppContext appContext;
    private volatile String startupConfigError;
    private volatile boolean initializing;
    private Object currentController;

    public SceneNavigator(Stage stage) {
        this.stage = stage;
    }

    public AppContext getAppContext() {
        return appContext;
    }

    public void setAppContext(AppContext appContext) {
        this.appContext = appContext;
        this.startupConfigError = null;
        this.initializing = false;
    }

    public String getStartupConfigError() {
        return startupConfigError;
    }

    public boolean isInitializing() {
        return initializing;
    }

    public void initializeAsyncIfNeeded(Consumer<Boolean> onReady) {
        if (appContext != null) {
            if (onReady != null) {
                onReady.accept(true);
            }
            return;
        }
        if (initializing) {
            return;
        }
        initializing = true;
        AsyncTaskRunner.run(
                AppContext::createDefault,
                ctx -> {
                    this.appContext = ctx;
                    this.startupConfigError = null;
                    this.initializing = false;
                    if (currentController instanceof LoginController loginCtrl) {
                        loginCtrl.onContextReady(ctx);
                    }
                    if (onReady != null) {
                        onReady.accept(true);
                    }
                },
                err -> {
                    Throwable root = err;
                    while (root.getCause() != null) {
                        root = root.getCause();
                    }
                    this.startupConfigError = root.getMessage() != null ? root.getMessage() : err.toString();
                    this.initializing = false;
                    if (currentController instanceof LoginController loginCtrl) {
                        loginCtrl.onContextFailed(this.startupConfigError);
                    }
                    if (onReady != null) {
                        onReady.accept(false);
                    }
                },
                null
        );
    }

    public void showLogin() {
        cleanupActiveShell();
        loadScene("/fxml/auth/login.fxml", "999 Dhaka Command \u2014 Sign In");
    }

    public void showLoginWithSuccess(String identifier, String successMessage) {
        showLogin();
        if (currentController instanceof LoginController loginCtrl) {
            loginCtrl.prefillIdentifier(identifier, successMessage);
        }
    }

    public void showRegister() {
        cleanupActiveShell();
        loadScene("/fxml/auth/register.fxml", "999 Dhaka Command \u2014 Citizen Registration");
    }

    public void showRoleWorkspace(User user) {
        cleanupActiveShell();
        RoleType role = user.getRoleType();
        String title = "999 Dhaka Command \u2014 " + role.getDisplayName() + " (" + user.getFullName() + ")";
        loadScene("/fxml/shell/main-shell.fxml", title);
        ThemeManager.getInstance().loadUserPreferences(appContext);
    }

    public void shutdown() {
        cleanupActiveShell();
        AppContext ctx = this.appContext;
        if (ctx != null) {
            ctx.close();
            this.appContext = null;
        }
    }

    private void cleanupActiveShell() {
        if (currentController instanceof MainShellController shellCtrl) {
            shellCtrl.cleanup();
        }
    }

    private void loadScene(String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();
            Object controller = loader.getController();
            this.currentController = controller;
            if (controller instanceof NavigatorAware aware) {
                aware.init(this, appContext);
            }
            Scene current = stage.getScene();
            if (current == null) {
                Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
                double initW = Math.min(1440, Math.max(1080, bounds.getWidth() - 48));
                double initH = Math.min(880, Math.max(700, bounds.getHeight() - 56));
                Scene scene = new Scene(root, initW, initH);
                ThemeManager.getInstance().applyToScene(scene);
                stage.setScene(scene);
                stage.setMinWidth(1040);
                stage.setMinHeight(680);
            } else {
                current.setRoot(root);
                ThemeManager.getInstance().applyToScene(current);
            }
            stage.setTitle(title);
            stage.show();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load FXML view: " + fxmlPath, ex);
        }
    }

    public interface NavigatorAware {
        void init(SceneNavigator navigator, AppContext context);
    }
}
