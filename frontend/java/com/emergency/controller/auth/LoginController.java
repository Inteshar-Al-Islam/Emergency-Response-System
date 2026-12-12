package com.emergency.controller.auth;

import com.emergency.config.AppContext;
import com.emergency.controller.common.SceneNavigator;
import com.emergency.controller.common.UiHelpers;
import com.emergency.model.entity.User;
import com.emergency.theme.AppTheme;
import com.emergency.theme.ThemeManager;
import com.emergency.ui.AmbulanceIllustration;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.util.AsyncTaskRunner;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

public class LoginController implements SceneNavigator.NavigatorAware {

    @FXML private StackPane illustrationHost;
    @FXML private TextField identifierField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Button registerTabButton;
    @FXML private Button registerLinkButton;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Label statusBanner;
    @FXML private MenuButton themeMenuBtn;

    private SceneNavigator navigator;
    private AppContext context;
    private final ChangeListener<AppTheme> themeChangeListener = (o, ov, nv) -> {
        if (themeMenuBtn != null && nv != null) {
            themeMenuBtn.setText(nv.getDisplayName());
        }
    };

    @FXML
    public void initialize() {
        if (illustrationHost != null) {
            illustrationHost.getChildren().setAll(AmbulanceIllustration.create(210));
        }
        if (themeMenuBtn != null) {
            themeMenuBtn.setGraphic(IconFactory.headerIcon(IconKind.PALETTE));
            for (AppTheme theme : AppTheme.values()) {
                MenuItem item = new MenuItem(theme.getDisplayName());
                item.setOnAction(e -> ThemeManager.getInstance().setTheme(theme, context));
                themeMenuBtn.getItems().add(item);
            }
            themeMenuBtn.setText(ThemeManager.getInstance().getCurrentTheme().getDisplayName());
            ThemeManager.getInstance().currentThemeProperty()
                    .addListener(new WeakChangeListener<>(themeChangeListener));
            ThemeManager.getInstance().registerMenuButton(themeMenuBtn);
        }
    }

    @Override
    public void init(SceneNavigator navigator, AppContext context) {
        this.navigator = navigator;
        this.context = context;
        if (context == null) {
            if (navigator.getStartupConfigError() != null) {
                onContextFailed(navigator.getStartupConfigError());
            } else {
                setLoading(true);
                UiHelpers.showInfo(statusBanner, "Starting local embedded database... Please wait.");
                navigator.initializeAsyncIfNeeded(null);
            }
        }
    }

    public void onContextReady(AppContext readyContext) {
        this.context = readyContext;
        setLoading(false);
        UiHelpers.clearBanner(statusBanner);
        identifierField.requestFocus();
    }

    public void onContextFailed(String message) {
        setLoading(false);
        loginButton.setDisable(true);
        registerLinkButton.setDisable(true);
        UiHelpers.showErrorMessage(statusBanner, message);
    }

    public void prefillIdentifier(String identifier, String successMessage) {
        if (identifier != null) {
            identifierField.setText(identifier);
        }
        if (successMessage != null) {
            UiHelpers.showSuccess(statusBanner, successMessage);
        }
        Platform.runLater(passwordField::requestFocus);
    }

    @FXML
    private void handleLogin() {
        if (context == null) {
            return;
        }
        UiHelpers.clearBanner(statusBanner);
        String identifier = identifierField.getText();
        String password = passwordField.getText();

        if (identifier == null || identifier.isBlank()) {
            UiHelpers.showWarning(statusBanner, "Please enter your registered email or phone number.");
            identifierField.requestFocus();
            return;
        }
        if (password == null || password.isEmpty()) {
            UiHelpers.showWarning(statusBanner, "Please enter your password.");
            passwordField.requestFocus();
            return;
        }

        setLoading(true);
        AsyncTaskRunner.run(
                () -> context.getAuthenticationService().login(identifier, password),
                this::onLoginSuccess,
                this::onLoginError,
                () -> setLoading(false)
        );
    }

    private void onLoginSuccess(User user) {
        passwordField.clear();
        navigator.showRoleWorkspace(user);
    }

    private void onLoginError(Throwable err) {
        passwordField.clear();
        UiHelpers.showError(statusBanner, err);
    }

    @FXML
    private void handleGoToRegister() {
        if (context != null) {
            navigator.showRegister();
        }
    }

    private void setLoading(boolean loading) {
        loginButton.setDisable(loading);
        registerLinkButton.setDisable(loading);
        identifierField.setDisable(loading);
        passwordField.setDisable(loading);
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }
}
