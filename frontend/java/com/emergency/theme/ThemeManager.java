package com.emergency.theme;

import com.emergency.config.AppContext;
import com.emergency.dao.auth.UserPreferenceDao.UserPreference;
import com.emergency.util.AsyncTaskRunner;
import java.lang.ref.WeakReference;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.prefs.Preferences;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;

/**
 * Centralized desktop theme coordinator supporting instant hot-swapping across
 * scenes, charts, dialogs, and custom Canvas controls, plus per-user DB persistence.
 */
public final class ThemeManager {

    private static final String PREF_LOCAL_THEME = "ers.ui.lastTheme";
    private static final String PREF_LOCAL_SIDEBAR_COLLAPSED = "ers.ui.sidebarCollapsed";
    private static final String APP_CSS_PATH = "/css/app.css";

    private static final ThemeManager INSTANCE = new ThemeManager();

    private final Preferences prefs = Preferences.userNodeForPackage(ThemeManager.class);
    private final ObjectProperty<AppTheme> currentTheme = new SimpleObjectProperty<>(
            AppTheme.fromKey(prefs.get(PREF_LOCAL_THEME, AppTheme.DEEP_OCEAN.getDbKey())));
    private final BooleanProperty sidebarCollapsed = new SimpleBooleanProperty(false);
    private final List<WeakReference<Parent>> trackedRoots = new ArrayList<>();
    private boolean pendingAuthThemeOverride;
    private long themeRevision;

    private ThemeManager() {
    }

    public static ThemeManager getInstance() {
        return INSTANCE;
    }

    public ObjectProperty<AppTheme> currentThemeProperty() {
        return currentTheme;
    }

    public AppTheme getCurrentTheme() {
        return currentTheme.get();
    }

    public BooleanProperty sidebarCollapsedProperty() {
        return sidebarCollapsed;
    }

    public boolean isSidebarCollapsed() {
        return sidebarCollapsed.get();
    }

    public synchronized void applyToScene(Scene scene) {
        if (scene == null) {
            return;
        }
        String cssUrl = resolveStylesheetUrl();
        if (cssUrl != null && !scene.getStylesheets().contains(cssUrl)) {
            scene.getStylesheets().add(cssUrl);
        }
        applyToRoot(scene.getRoot());
    }

    public synchronized void applyToRoot(Parent root) {
        if (root == null) {
            return;
        }
        String cssUrl = resolveStylesheetUrl();
        if (root.getScene() != null && cssUrl != null && !root.getScene().getStylesheets().contains(cssUrl)) {
            root.getScene().getStylesheets().add(cssUrl);
        }
        trackRoot(root);
        applyThemeClass(root, getCurrentTheme());
    }

    public synchronized void styleDialog(Dialog<?> dialog) {
        if (dialog == null) {
            return;
        }
        DialogPane pane = dialog.getDialogPane();
        if (pane == null) {
            return;
        }
        String cssUrl = resolveStylesheetUrl();
        if (cssUrl != null && !pane.getStylesheets().contains(cssUrl)) {
            pane.getStylesheets().add(cssUrl);
        }
        if (!pane.getStyleClass().contains("ers-dialog")) {
            pane.getStyleClass().add("ers-dialog");
        }
        applyThemeClass(pane, getCurrentTheme());
    }

    public void setTheme(AppTheme theme, AppContext context) {
        AppTheme next = theme != null ? theme : AppTheme.SOFT_TEAL;
        boolean authenticated = isAuthenticated(context);
        this.themeRevision++;
        this.pendingAuthThemeOverride = !authenticated;
        currentTheme.set(next);
        prefs.put(PREF_LOCAL_THEME, next.getDbKey());
        refreshAllTrackedRoots(next);
        if (authenticated) {
            persistIfAuthenticated(context, next, isSidebarCollapsed());
        }
    }

    public void registerMenuButton(MenuButton button) {
        if (button == null) {
            return;
        }
        button.showingProperty().addListener((obs, wasShowing, nowShowing) -> {
            if (nowShowing) {
                applyToMenuButtonPopup(button);
                Platform.runLater(() -> applyToMenuButtonPopup(button));
            }
        });
    }

    private void applyToMenuButtonPopup(MenuButton button) {
        for (MenuItem item : button.getItems()) {
            ContextMenu popup = item.getParentPopup();
            if (popup != null) {
                Scene popupScene = popup.getScene();
                if (popupScene != null) {
                    applyToScene(popupScene);
                }
                break;
            }
        }
    }

    public void onLogout() {
        this.pendingAuthThemeOverride = false;
    }

    public void setSidebarCollapsed(boolean collapsed, AppContext context) {
        sidebarCollapsed.set(collapsed);
        prefs.putBoolean(PREF_LOCAL_SIDEBAR_COLLAPSED, collapsed);
        persistIfAuthenticated(context, getCurrentTheme(), collapsed);
    }

    public void loadUserPreferences(AppContext context) {
        if (!isAuthenticated(context)) {
            return;
        }
        final boolean preservePreAuthTheme = this.pendingAuthThemeOverride;
        final AppTheme activeBeforeLoad = getCurrentTheme();
        final long startRevision = this.themeRevision;
        this.pendingAuthThemeOverride = false;

        AsyncTaskRunner.run(
                () -> {
                    Optional<UserPreference> dbPref = context.getUserService().findOwnPreferences();
                    boolean collapsed = dbPref.map(UserPreference::sidebarCollapsed).orElse(isSidebarCollapsed());
                    if (preservePreAuthTheme || dbPref.isEmpty()) {
                        context.getUserService().saveOwnPreferences(activeBeforeLoad.getDbKey(), collapsed);
                        return new UserPreference(activeBeforeLoad.getDbKey(), collapsed);
                    }
                    return dbPref.get();
                },
                pref -> applyLoadedPreference(pref, startRevision),
                err -> {
                    // Non-fatal: retain current theme preference.
                },
                null
        );
    }

    private void applyLoadedPreference(UserPreference pref, long startRevision) {
        if (pref == null) {
            return;
        }
        sidebarCollapsed.set(pref.sidebarCollapsed());
        prefs.putBoolean(PREF_LOCAL_SIDEBAR_COLLAPSED, pref.sidebarCollapsed());
        // If the user already switched themes inside the app while DB read was in flight, keep their newer selection.
        if (this.themeRevision != startRevision) {
            return;
        }
        AppTheme loadedTheme = AppTheme.fromKey(pref.themeName());
        currentTheme.set(loadedTheme);
        prefs.put(PREF_LOCAL_THEME, loadedTheme.getDbKey());
        refreshAllTrackedRoots(loadedTheme);
    }

    private boolean isAuthenticated(AppContext context) {
        return context != null && context.getAuthenticationService().getCurrentUser().isPresent();
    }

    private void persistIfAuthenticated(AppContext context, AppTheme theme, boolean collapsed) {
        if (context == null || context.getAuthenticationService().getCurrentUser().isEmpty()) {
            return;
        }
        AsyncTaskRunner.run(
                () -> context.getUserService().saveOwnPreferences(theme.getDbKey(), collapsed),
                saved -> {
                    // Saved to MariaDB user_preferences.
                },
                err -> {
                    // Non-fatal local fallback remains active.
                },
                null
        );
    }

    private synchronized void trackRoot(Parent root) {
        Iterator<WeakReference<Parent>> it = trackedRoots.iterator();
        boolean alreadyPresent = false;
        while (it.hasNext()) {
            Parent existing = it.next().get();
            if (existing == null) {
                it.remove();
            } else if (existing == root) {
                alreadyPresent = true;
            }
        }
        if (!alreadyPresent) {
            trackedRoots.add(new WeakReference<>(root));
        }
    }

    private synchronized void refreshAllTrackedRoots(AppTheme theme) {
        Iterator<WeakReference<Parent>> it = trackedRoots.iterator();
        while (it.hasNext()) {
            Parent root = it.next().get();
            if (root == null) {
                it.remove();
            } else {
                applyThemeClass(root, theme);
            }
        }
    }

    private void applyThemeClass(Parent root, AppTheme theme) {
        root.getStyleClass().removeAll(
                AppTheme.SOFT_TEAL.getStyleClass(),
                AppTheme.DEEP_OCEAN.getStyleClass(),
                AppTheme.SAGE_MIST.getStyleClass());
        if (!root.getStyleClass().contains(theme.getStyleClass())) {
            root.getStyleClass().add(theme.getStyleClass());
        }
    }

    private String resolveStylesheetUrl() {
        URL url = ThemeManager.class.getResource(APP_CSS_PATH);
        return url != null ? url.toExternalForm() : null;
    }
}
