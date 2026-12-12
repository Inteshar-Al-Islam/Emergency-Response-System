package com.emergency.controller.common;

import com.emergency.exception.AppException;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.SeverityLevel;
import com.emergency.theme.ThemeManager;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import java.util.Optional;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextInputDialog;
import javafx.scene.text.TextAlignment;
import javafx.util.Callback;

/**
 * Shared UI presentation helpers for banners, theme-aware confirmation dialogs,
 * and icon+text semantic badges (never relying on color alone).
 */
public final class UiHelpers {

    private UiHelpers() {
    }

    public static Label emptyPlaceholder(String message) {
        Label label = new Label(message);
        label.getStyleClass().add("empty-state-label");
        label.setWrapText(true);
        label.setTextAlignment(TextAlignment.CENTER);
        label.setMaxWidth(420);
        return label;
    }

    public static void showError(Label banner, Throwable error) {
        showBanner(banner, resolveUserMessage(error), "banner-error");
    }

    public static void showErrorMessage(Label banner, String message) {
        showBanner(banner, message, "banner-error");
    }

    public static void showWarning(Label banner, String message) {
        showBanner(banner, message, "banner-warning");
    }

    public static void showSuccess(Label banner, String message) {
        showBanner(banner, message, "banner-success");
    }

    public static void showInfo(Label banner, String message) {
        showBanner(banner, message, "banner-info");
    }

    public static void clearBanner(Label banner) {
        if (banner != null) {
            banner.setText("");
            banner.setVisible(false);
            banner.setManaged(false);
        }
    }

    private static void showBanner(Label banner, String message, String styleClass) {
        if (banner == null) {
            return;
        }
        banner.getStyleClass().removeAll("banner-error", "banner-warning", "banner-success", "banner-info");
        banner.getStyleClass().add(styleClass);
        banner.setText(message);
        banner.setWrapText(true);
        banner.setVisible(true);
        banner.setManaged(true);
    }

    public static String resolveUserMessage(Throwable error) {
        if (error == null) {
            return "An unexpected error occurred.";
        }
        Throwable current = error;
        while (current != null) {
            if (current instanceof AppException appEx && appEx.getMessage() != null && !appEx.getMessage().isBlank()) {
                return appEx.getMessage();
            }
            current = current.getCause();
        }
        return "Operation failed: please check database connectivity and try again.";
    }

    public static boolean confirmAction(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        ThemeManager.getInstance().styleDialog(alert);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static Optional<String> promptRequiredReason(String title, String header, String promptLabel) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setContentText(promptLabel);
        ThemeManager.getInstance().styleDialog(dialog);
        return dialog.showAndWait().map(String::trim).filter(s -> !s.isBlank());
    }

    public static <T> Callback<TableColumn<T, Integer>, TableCell<T, Integer>> severityCellFactory() {
        return col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                SeverityLevel level = SeverityLevel.fromLevel(item);
                Label badge = new Label(level.getDisplayText());
                badge.setGraphicTextGap(5);
                if (item >= 5) {
                    badge.getStyleClass().add("badge-urgent");
                    badge.setGraphic(IconFactory.badgeIcon(IconKind.ALERT, "icon-urgent"));
                } else if (item >= 3) {
                    badge.getStyleClass().add("badge-amber");
                    badge.setGraphic(IconFactory.badgeIcon(IconKind.CLOCK, "icon-amber"));
                } else {
                    badge.getStyleClass().add("badge-neutral");
                    badge.setGraphic(IconFactory.badgeIcon(IconKind.CHECK, "icon-muted"));
                }
                setGraphic(badge);
                setText(null);
            }
        };
    }

    public static <T> Callback<TableColumn<T, CaseStatus>, TableCell<T, CaseStatus>> caseStatusCellFactory() {
        return col -> new TableCell<>() {
            @Override
            protected void updateItem(CaseStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(item.getDisplayName());
                badge.setGraphicTextGap(5);
                switch (item) {
                    case COMPLETED -> {
                        badge.getStyleClass().add("badge-green");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.CHECK, "icon-green"));
                    }
                    case CANCELLED, UNAVAILABLE -> {
                        badge.getStyleClass().add("badge-urgent");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.ALERT, "icon-urgent"));
                    }
                    case SUBMITTED, UNDER_REVIEW -> {
                        badge.getStyleClass().add("badge-amber");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.CLOCK, "icon-amber"));
                    }
                    default -> {
                        badge.getStyleClass().add("badge-info");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.AMBULANCE, "icon-info"));
                    }
                }
                setGraphic(badge);
                setText(null);
            }
        };
    }

    public static <T> Callback<TableColumn<T, RiskLevel>, TableCell<T, RiskLevel>> riskCellFactory() {
        return col -> new TableCell<>() {
            @Override
            protected void updateItem(RiskLevel item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(item.name());
                badge.setGraphicTextGap(5);
                switch (item) {
                    case GREEN -> {
                        badge.getStyleClass().add("badge-green");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.CHECK, "icon-green"));
                    }
                    case YELLOW -> {
                        badge.getStyleClass().add("badge-amber");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.SHIELD, "icon-amber"));
                    }
                    case RED, SUSPENDED -> {
                        badge.getStyleClass().add("badge-urgent");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.ALERT, "icon-urgent"));
                    }
                }
                setGraphic(badge);
                setText(null);
            }
        };
    }

    public static <T> Callback<TableColumn<T, AmbulanceStatus>, TableCell<T, AmbulanceStatus>> ambulanceStatusCellFactory() {
        return col -> new TableCell<>() {
            @Override
            protected void updateItem(AmbulanceStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(item.getDisplayName());
                badge.setGraphicTextGap(5);
                switch (item) {
                    case AVAILABLE -> {
                        badge.getStyleClass().add("badge-green");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.CHECK, "icon-green"));
                    }
                    case OUT_OF_SERVICE -> {
                        badge.getStyleClass().add("badge-urgent");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.ALERT, "icon-urgent"));
                    }
                    default -> {
                        badge.getStyleClass().add("badge-info");
                        badge.setGraphic(IconFactory.badgeIcon(IconKind.AMBULANCE, "icon-info"));
                    }
                }
                setGraphic(badge);
                setText(null);
            }
        };
    }
}
