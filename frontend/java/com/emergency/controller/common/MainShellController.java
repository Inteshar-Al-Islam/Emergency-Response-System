package com.emergency.controller.common;

import com.emergency.config.AppContext;
import com.emergency.controller.dashboard.RoleViewController;
import com.emergency.model.entity.User;
import com.emergency.model.enums.RoleType;
import com.emergency.theme.AppTheme;
import com.emergency.theme.ThemeManager;
import com.emergency.ui.AppearancePanel;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.util.AsyncTaskRunner;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class MainShellController implements SceneNavigator.NavigatorAware {

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss 'BST'");

    @FXML private VBox sidebarPane;
    @FXML private VBox sidebarBrandBox;
    @FXML private Label sidebarNavHeader;
    @FXML private Label sidebarPrefsHeader;
    @FXML private VBox navContainer;
    @FXML private Button appearanceNavButton;
    @FXML private HBox sidebarUserCard;
    @FXML private StackPane sidebarAvatarBox;
    @FXML private Label sidebarAvatarLabel;
    @FXML private VBox sidebarUserInfoBox;
    @FXML private Label sidebarUserNameLabel;
    @FXML private Label sidebarUserRoleLabel;
    @FXML private Button sidebarLogoutButton;
    @FXML private Button collapsedLogoutButton;

    @FXML private Button sidebarToggleBtn;
    @FXML private Label breadcrumbRoleLabel;
    @FXML private Label pageTitleLabel;
    @FXML private Label dbStatusPill;
    @FXML private Label clockLabel;
    @FXML private MenuButton notificationsMenuBtn;
    @FXML private Button quickThemeToggleBtn;
    @FXML private MenuButton themeSwitcherMenuBtn;
    @FXML private Button refreshHeaderBtn;
    @FXML private MenuButton profileMenuBtn;
    @FXML private ProgressIndicator globalLoading;
    @FXML private Label globalErrorBanner;
    @FXML private StackPane contentHost;
    @FXML private ScrollPane appearanceHost;

    private SceneNavigator navigator;
    private AppContext context;
    private RoleViewController activeWorkspace;
    private User currentUser;
    private final Map<String, Button> navButtons = new HashMap<>();
    private final Map<String, String> sectionTitles = new HashMap<>();
    private Timeline clockTimeline;
    private final ChangeListener<AppTheme> shellThemeListener = (o, ov, nv) -> updateThemeSwitcherLabel(nv);
    private final ChangeListener<Boolean> sidebarListener = (o, ov, nv) -> applySidebarCollapsedState(nv);

    @FXML
    public void initialize() {
        sidebarToggleBtn.setGraphic(IconFactory.headerIcon(IconKind.MENU));
        sidebarToggleBtn.setTooltip(new Tooltip("Toggle Navigation Sidebar"));
        dbStatusPill.setGraphic(IconFactory.badgeIcon(IconKind.CHECK, "icon-green"));
        dbStatusPill.setGraphicTextGap(5);
        refreshHeaderBtn.setGraphic(IconFactory.headerIcon(IconKind.REFRESH));
        refreshHeaderBtn.setGraphicTextGap(6);
        appearanceNavButton.setGraphic(IconFactory.navIcon(IconKind.PALETTE));
        appearanceNavButton.setTooltip(new Tooltip("Appearance & Themes"));
        sidebarLogoutButton.setGraphic(IconFactory.create(IconKind.LOGOUT, 15, "header-icon"));
        sidebarLogoutButton.setTooltip(new Tooltip("Sign Out"));
        collapsedLogoutButton.setGraphic(IconFactory.create(IconKind.LOGOUT, 15, "header-icon"));
        collapsedLogoutButton.setTooltip(new Tooltip("Sign Out"));

        notificationsMenuBtn.setGraphic(IconFactory.headerIcon(IconKind.BELL));
        notificationsMenuBtn.setTooltip(new Tooltip("Operational Notifications"));
        quickThemeToggleBtn.setTooltip(new Tooltip("Quick Toggle Dark / Light Theme"));
        themeSwitcherMenuBtn.setGraphic(IconFactory.headerIcon(IconKind.PALETTE));
        themeSwitcherMenuBtn.setTooltip(new Tooltip("Select Theme Preset"));
        profileMenuBtn.setGraphic(IconFactory.headerIcon(IconKind.USER));

        startClock();

        ThemeManager tm = ThemeManager.getInstance();
        updateThemeSwitcherLabel(tm.getCurrentTheme());
        tm.currentThemeProperty().addListener(shellThemeListener);
        applySidebarCollapsedState(tm.isSidebarCollapsed());
        tm.sidebarCollapsedProperty().addListener(sidebarListener);

        tm.registerMenuButton(notificationsMenuBtn);
        tm.registerMenuButton(themeSwitcherMenuBtn);
        tm.registerMenuButton(profileMenuBtn);
    }

    @Override
    public void init(SceneNavigator navigator, AppContext context) {
        this.navigator = navigator;
        this.context = context;

        this.currentUser = context.getAuthenticationService().getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("No active session."));

        String fullName = currentUser.getFullName() != null ? currentUser.getFullName().trim() : "User";
        sidebarAvatarLabel.setText(extractInitials(fullName));
        sidebarUserNameLabel.setText(fullName);
        sidebarUserRoleLabel.setText(currentUser.getRoleType().getDisplayName());
        breadcrumbRoleLabel.setText(currentUser.getRoleType().getDisplayName());
        profileMenuBtn.setText(fullName);

        setupThemeMenu();
        setupProfileMenu();
        setupAppearanceHost();
        setNotifications(List.of("System operational. Embedded InnoDB engine active."));
        loadRoleDashboard(currentUser.getRoleType());
    }

    private static String extractInitials(String name) {
        if (name == null || name.isBlank()) {
            return "U";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private void startClock() {
        clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT));
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1),
                e -> clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT))));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockTimeline.play();
    }

    public void cleanup() {
        if (clockTimeline != null) {
            clockTimeline.stop();
            clockTimeline = null;
        }
        ThemeManager tm = ThemeManager.getInstance();
        tm.currentThemeProperty().removeListener(shellThemeListener);
        tm.sidebarCollapsedProperty().removeListener(sidebarListener);
    }

    private void setupThemeMenu() {
        themeSwitcherMenuBtn.getItems().clear();
        for (AppTheme theme : AppTheme.values()) {
            MenuItem item = new MenuItem(theme.getDisplayName() + "  (" + theme.getSubtitle() + ")");
            item.setOnAction(e -> ThemeManager.getInstance().setTheme(theme, context));
            themeSwitcherMenuBtn.getItems().add(item);
        }
        themeSwitcherMenuBtn.getItems().add(new SeparatorMenuItem());
        MenuItem previewItem = new MenuItem("Visual Appearance Settings...");
        previewItem.setOnAction(e -> handleShowAppearance());
        themeSwitcherMenuBtn.getItems().add(previewItem);
    }

    private void setupProfileMenu() {
        profileMenuBtn.getItems().clear();
        MenuItem identityItem = new MenuItem(
                currentUser.getFullName() + " - " + currentUser.getRoleType().getDisplayName());
        identityItem.setDisable(true);
        profileMenuBtn.getItems().add(identityItem);

        if (currentUser.getRoleType() == RoleType.PUBLIC_USER) {
            MenuItem profileItem = new MenuItem("Profile & Emergency Contacts");
            profileItem.setOnAction(e -> selectSection("profile"));
            profileMenuBtn.getItems().add(profileItem);
        }

        MenuItem appearanceItem = new MenuItem("Appearance & Themes");
        appearanceItem.setOnAction(e -> handleShowAppearance());

        MenuItem toggleSideItem = new MenuItem("Collapse / Expand Sidebar");
        toggleSideItem.setOnAction(e -> handleToggleSidebar());

        MenuItem signOutItem = new MenuItem("Sign Out");
        signOutItem.setOnAction(e -> handleLogout());

        profileMenuBtn.getItems().addAll(
                appearanceItem,
                toggleSideItem,
                new SeparatorMenuItem(),
                signOutItem);
    }

    private void setupAppearanceHost() {
        VBox wrapper = new VBox(16);
        AppearancePanel panel = new AppearancePanel(context, null);
        wrapper.getChildren().add(panel);

        VBox sessionInfoCard = new VBox(6);
        sessionInfoCard.getStyleClass().add("card");
        Label infoTitle = new Label("Workspace Display Preferences");
        infoTitle.getStyleClass().add("sub-title");
        Label infoText = new Label(
                "Signed in as " + currentUser.getFullName() + " (" + currentUser.getRoleType().getDisplayName() + "). "
                + "Selected theme and sidebar state automatically sync to the embedded MariaDB database.");
        infoText.getStyleClass().add("muted-text");
        infoText.setWrapText(true);
        sessionInfoCard.getChildren().addAll(infoTitle, infoText);
        wrapper.getChildren().add(sessionInfoCard);

        appearanceHost.setContent(wrapper);
    }

    private void updateThemeSwitcherLabel(AppTheme theme) {
        if (theme == null) {
            return;
        }
        if (themeSwitcherMenuBtn != null) {
            themeSwitcherMenuBtn.setText(theme.getDisplayName());
        }
        if (quickThemeToggleBtn != null) {
            quickThemeToggleBtn.setGraphic(IconFactory.headerIcon(
                    theme.isDark() ? IconKind.SUN : IconKind.MOON));
        }
    }

    @FXML
    private void handleQuickThemeToggle() {
        ThemeManager tm = ThemeManager.getInstance();
        AppTheme next = tm.getCurrentTheme().isDark() ? AppTheme.SOFT_TEAL : AppTheme.DEEP_OCEAN;
        tm.setTheme(next, context);
    }

    private void loadRoleDashboard(RoleType role) {
        String fxmlPath = switch (role) {
            case PUBLIC_USER -> "/fxml/dashboard/public-dashboard.fxml";
            case CALL_OPERATOR -> "/fxml/dashboard/operator-dashboard.fxml";
            case DISPATCHER -> "/fxml/dashboard/dispatcher-dashboard.fxml";
            case AMBULANCE_PERSONNEL -> "/fxml/dashboard/personnel-dashboard.fxml";
            case ADMIN -> "/fxml/dashboard/admin-dashboard.fxml";
        };
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            activeWorkspace = loader.getController();
            contentHost.getChildren().setAll(view);
            activeWorkspace.initWorkspace(context, this);
            buildSidebarNavigation();
            activeWorkspace.refreshData();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load workspace FXML: " + fxmlPath, ex);
        }
    }

    private void buildSidebarNavigation() {
        navContainer.getChildren().clear();
        navButtons.clear();
        sectionTitles.clear();
        boolean first = true;
        boolean collapsed = ThemeManager.getInstance().isSidebarCollapsed();
        for (RoleViewController.NavSection section : activeWorkspace.getNavigationSections()) {
            Button btn = new Button(section.label());
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setGraphic(IconFactory.navIcon(section.icon()));
            btn.setTooltip(new Tooltip(section.label()));
            btn.setContentDisplay(collapsed ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
            btn.getStyleClass().add("nav-button");
            btn.setOnAction(e -> selectSection(section.key()));
            navContainer.getChildren().add(btn);
            navButtons.put(section.key(), btn);
            sectionTitles.put(section.key(), section.label());
            if (first) {
                selectSection(section.key());
                first = false;
            }
        }
    }

    public void selectSection(String key) {
        appearanceHost.setVisible(false);
        appearanceHost.setManaged(false);
        contentHost.setVisible(true);
        contentHost.setManaged(true);

        navButtons.forEach((k, btn) -> {
            btn.getStyleClass().remove("nav-button-active");
            if (k.equals(key)) {
                btn.getStyleClass().add("nav-button-active");
            }
        });
        appearanceNavButton.getStyleClass().remove("nav-button-active");

        if (activeWorkspace != null) {
            activeWorkspace.showSection(key);
        }
        String label = sectionTitles.getOrDefault(key, "Operations Console");
        pageTitleLabel.setText(label);
    }

    public void setNotifications(List<String> items) {
        notificationsMenuBtn.getItems().clear();
        if (items == null || items.isEmpty()) {
            notificationsMenuBtn.setText("0");
            MenuItem none = new MenuItem("No active operational notifications.");
            none.setDisable(true);
            notificationsMenuBtn.getItems().add(none);
            return;
        }
        notificationsMenuBtn.setText(String.valueOf(items.size()));
        for (String msg : items) {
            MenuItem mi = new MenuItem(msg);
            notificationsMenuBtn.getItems().add(mi);
        }
    }

    @FXML
    private void handleShowAppearance() {
        contentHost.setVisible(false);
        contentHost.setManaged(false);
        appearanceHost.setVisible(true);
        appearanceHost.setManaged(true);
        navButtons.values().forEach(b -> b.getStyleClass().remove("nav-button-active"));
        if (!appearanceNavButton.getStyleClass().contains("nav-button-active")) {
            appearanceNavButton.getStyleClass().add("nav-button-active");
        }
        pageTitleLabel.setText("Appearance & Theme Settings");
    }

    @FXML
    private void handleToggleSidebar() {
        boolean next = !ThemeManager.getInstance().isSidebarCollapsed();
        ThemeManager.getInstance().setSidebarCollapsed(next, context);
    }

    private void applySidebarCollapsedState(boolean collapsed) {
        if (sidebarPane == null) {
            return;
        }
        sidebarPane.setPrefWidth(collapsed ? 72 : 236);
        sidebarBrandBox.setVisible(!collapsed);
        sidebarBrandBox.setManaged(!collapsed);
        sidebarNavHeader.setVisible(!collapsed);
        sidebarNavHeader.setManaged(!collapsed);
        sidebarPrefsHeader.setVisible(!collapsed);
        sidebarPrefsHeader.setManaged(!collapsed);
        if (sidebarUserInfoBox != null) {
            sidebarUserInfoBox.setVisible(!collapsed);
            sidebarUserInfoBox.setManaged(!collapsed);
        }
        if (sidebarUserCard != null) {
            sidebarUserCard.setAlignment(collapsed ? javafx.geometry.Pos.CENTER : javafx.geometry.Pos.CENTER_LEFT);
        }
        sidebarLogoutButton.setVisible(!collapsed);
        sidebarLogoutButton.setManaged(!collapsed);
        collapsedLogoutButton.setVisible(collapsed);
        collapsedLogoutButton.setManaged(collapsed);

        ContentDisplay cd = collapsed ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT;
        navButtons.values().forEach(b -> {
            b.setContentDisplay(cd);
            b.setAlignment(collapsed ? javafx.geometry.Pos.CENTER : javafx.geometry.Pos.CENTER_LEFT);
        });
        appearanceNavButton.setContentDisplay(cd);
        appearanceNavButton.setAlignment(collapsed ? javafx.geometry.Pos.CENTER : javafx.geometry.Pos.CENTER_LEFT);
    }

    public void setGlobalLoading(boolean loading) {
        globalLoading.setVisible(loading);
        globalLoading.setManaged(loading);
    }

    public void showGlobalError(Throwable error) {
        UiHelpers.showError(globalErrorBanner, error);
    }

    public void clearGlobalError() {
        UiHelpers.clearBanner(globalErrorBanner);
    }

    @FXML
    private void handleRefresh() {
        clearGlobalError();
        if (activeWorkspace != null) {
            activeWorkspace.refreshData();
        }
    }

    @FXML
    private void handleLogout() {
        cleanup();
        ThemeManager.getInstance().onLogout();
        AsyncTaskRunner.runVoid(
                () -> context.getAuthenticationService().logout(),
                navigator::showLogin,
                err -> navigator.showLogin(),
                null
        );
    }
}
