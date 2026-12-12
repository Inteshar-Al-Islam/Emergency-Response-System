package com.emergency.controller.auth;

import com.emergency.config.AppContext;
import com.emergency.controller.common.SceneNavigator;
import com.emergency.controller.common.UiHelpers;
import com.emergency.model.enums.OperationalZone;
import com.emergency.theme.AppTheme;
import com.emergency.theme.ThemeManager;
import com.emergency.ui.AmbulanceIllustration;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.util.AsyncTaskRunner;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

public class RegisterController implements SceneNavigator.NavigatorAware {

    @FXML private StackPane illustrationHost;
    @FXML private TextField fullNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<OperationalZone> zoneCombo;
    @FXML private TextField addressField;
    @FXML private TextField landmarkField;
    @FXML private TextField iceNameField;
    @FXML private TextField icePhoneField;
    @FXML private Button registerButton;
    @FXML private Button backButton;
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
            illustrationHost.getChildren().setAll(AmbulanceIllustration.create(190));
        }
        zoneCombo.getItems().setAll(OperationalZone.values());
        zoneCombo.setValue(OperationalZone.DHAKA_METRO);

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
    }

    @FXML
    private void handleRegister() {
        UiHelpers.clearBanner(statusBanner);
        String password = passwordField.getText();
        String confirm = confirmPasswordField.getText();
        if (password == null || !password.equals(confirm)) {
            UiHelpers.showWarning(statusBanner, "Passwords do not match.");
            confirmPasswordField.requestFocus();
            return;
        }

        setLoading(true);
        AsyncTaskRunner.run(
                () -> context.getAuthenticationService().registerPublicUser(
                        fullNameField.getText(),
                        phoneField.getText(),
                        emailField.getText(),
                        password,
                        zoneCombo.getValue(),
                        addressField.getText(),
                        landmarkField.getText(),
                        iceNameField.getText(),
                        icePhoneField.getText()),
                user -> {
                    passwordField.clear();
                    confirmPasswordField.clear();
                    String loginIdentifier = (user.getEmail() != null && !user.getEmail().isBlank())
                            ? user.getEmail()
                            : user.getPhone();
                    navigator.showLoginWithSuccess(
                            loginIdentifier,
                            "Account created for " + user.getFullName() + ". Please sign in.");
                },
                err -> UiHelpers.showError(statusBanner, err),
                () -> setLoading(false)
        );
    }

    @FXML
    private void handleBackToLogin() {
        navigator.showLogin();
    }

    private void setLoading(boolean loading) {
        registerButton.setDisable(loading);
        backButton.setDisable(loading);
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }
}
