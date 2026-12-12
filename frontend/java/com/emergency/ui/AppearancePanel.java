package com.emergency.ui;

import com.emergency.config.AppContext;
import com.emergency.theme.AppTheme;
import com.emergency.theme.ThemeManager;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Reusable visual Theme Preview and Appearance Settings pane shared across header popovers,
 * sidebar Settings, and role profile screens.
 */
public class AppearancePanel extends VBox {

    private final AppContext context;
    private final Runnable onThemeChanged;
    private final HBox cardsRow = new HBox(14);
    private final ChangeListener<AppTheme> themeListener = (obs, o, n) -> rebuildCards();

    public AppearancePanel(AppContext context, Runnable onThemeChanged) {
        this.context = context;
        this.onThemeChanged = onThemeChanged;
        setSpacing(14);
        getStyleClass().add("appearance-container");

        Label title = new Label("Appearance & Workspace Theme");
        title.getStyleClass().add("section-title");

        Label subtitle = new Label(
                "Changes apply immediately across navigation, tables, charts, dialogs, and operations maps, "
                + "and are saved per user account.");
        subtitle.getStyleClass().add("muted-text");
        subtitle.setWrapText(true);

        cardsRow.setFillHeight(true);
        rebuildCards();

        ThemeManager.getInstance().currentThemeProperty()
                .addListener(new WeakChangeListener<>(themeListener));
        getChildren().addAll(title, subtitle, cardsRow);
    }

    private void rebuildCards() {
        cardsRow.getChildren().clear();
        AppTheme active = ThemeManager.getInstance().getCurrentTheme();
        for (AppTheme theme : AppTheme.values()) {
            cardsRow.getChildren().add(buildThemeCard(theme, theme == active));
        }
    }

    private VBox buildThemeCard(AppTheme theme, boolean selected) {
        VBox card = new VBox(10);
        card.getStyleClass().addAll("card", "theme-preview-card");
        if (selected) {
            card.getStyleClass().add("theme-preview-card-active");
        }
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);

        // Mini schematic preview (sidebar + top bar + content cards)
        HBox preview = new HBox(0);
        preview.setPrefHeight(106);
        preview.setMinHeight(106);
        preview.setStyle("-fx-background-color: " + theme.getBgHex() + ";"
                + "-fx-border-color: " + theme.getBorderHex() + ";"
                + "-fx-border-radius: 6; -fx-background-radius: 6; -fx-border-width: 1;");

        VBox miniSide = new VBox(5);
        miniSide.setPrefWidth(46);
        miniSide.setPadding(new Insets(8, 6, 8, 6));
        miniSide.setStyle("-fx-background-color: " + theme.getSidebarHex() + ";"
                + "-fx-background-radius: 5 0 0 5;");
        Region nav1 = miniPill(theme.getSidebarSelectedHex(), 12);
        Region nav2 = miniPill(theme.getAccentSecondaryHex(), 8);
        Region nav3 = miniPill(theme.getAccentSecondaryHex(), 8);
        miniSide.getChildren().addAll(nav1, nav2, nav3);

        VBox miniMain = new VBox(6);
        HBox.setHgrow(miniMain, Priority.ALWAYS);
        miniMain.setPadding(new Insets(8));

        HBox miniHeader = new HBox(6);
        miniHeader.setAlignment(Pos.CENTER_LEFT);
        Region barTitle = miniPill(theme.getTextPrimaryHex(), 9);
        barTitle.setPrefWidth(64);
        Region dotAccent = new Region();
        dotAccent.setPrefSize(14, 8);
        dotAccent.setStyle("-fx-background-color: " + theme.getAccentHex() + "; -fx-background-radius: 4;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        miniHeader.getChildren().addAll(barTitle, spacer, dotAccent);

        HBox miniCards = new HBox(6);
        VBox.setVgrow(miniCards, Priority.ALWAYS);
        Region card1 = miniCardSurface(theme, theme.getOperationalGreenHex());
        Region card2 = miniCardSurface(theme, theme.getUrgentOrangeHex());
        HBox.setHgrow(card1, Priority.ALWAYS);
        HBox.setHgrow(card2, Priority.ALWAYS);
        miniCards.getChildren().addAll(card1, card2);

        miniMain.getChildren().addAll(miniHeader, miniCards);
        preview.getChildren().addAll(miniSide, miniMain);

        HBox headerRow = new HBox(8);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        Label nameLbl = new Label(theme.getDisplayName() + (theme == AppTheme.DEEP_OCEAN ? " (Default)" : ""));
        nameLbl.getStyleClass().add("sub-title");
        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        headerRow.getChildren().addAll(nameLbl, hSpacer);
        if (selected) {
            StackPane checkIcon = IconFactory.badgeIcon(IconFactory.IconKind.CHECK, "icon-green");
            Label activeTag = new Label("Active");
            activeTag.setGraphic(checkIcon);
            activeTag.getStyleClass().add("badge-green");
            headerRow.getChildren().add(activeTag);
        }

        Label desc = new Label(theme.getSubtitle());
        desc.getStyleClass().add("muted-text");
        desc.setWrapText(true);

        // Color swatches strip
        HBox swatches = new HBox(5);
        swatches.setAlignment(Pos.CENTER_LEFT);
        for (String hex : new String[]{
                theme.getSidebarHex(), theme.getBgHex(), theme.getSurfaceHex(),
                theme.getAccentHex(), theme.getOperationalGreenHex(), theme.getUrgentOrangeHex()}) {
            Region sw = new Region();
            sw.setPrefSize(16, 10);
            sw.setStyle("-fx-background-color: " + hex + "; -fx-border-color: " + theme.getBorderHex()
                    + "; -fx-border-width: 1; -fx-background-radius: 3; -fx-border-radius: 3;");
            swatches.getChildren().add(sw);
        }

        Button applyBtn = new Button(selected ? "Applied" : "Apply " + theme.getDisplayName());
        applyBtn.setMaxWidth(Double.MAX_VALUE);
        applyBtn.getStyleClass().add(selected ? "btn-secondary" : "btn-primary");
        applyBtn.setDisable(selected);
        applyBtn.setOnAction(e -> select(theme));

        card.setOnMouseClicked(e -> {
            if (!selected) {
                select(theme);
            }
        });
        card.getChildren().addAll(preview, headerRow, desc, swatches, applyBtn);
        return card;
    }

    private void select(AppTheme theme) {
        ThemeManager.getInstance().setTheme(theme, context);
        if (onThemeChanged != null) {
            onThemeChanged.run();
        }
    }

    private static Region miniPill(String hex, double height) {
        Region r = new Region();
        r.setPrefHeight(height);
        r.setMaxWidth(Double.MAX_VALUE);
        r.setStyle("-fx-background-color: " + hex + "; -fx-background-radius: 3; -fx-opacity: 0.92;");
        return r;
    }

    private static Region miniCardSurface(AppTheme theme, String indicatorHex) {
        VBox box = new VBox(5);
        box.setPadding(new Insets(6));
        box.setStyle("-fx-background-color: " + theme.getSurfaceHex() + ";"
                + "-fx-border-color: " + theme.getBorderHex() + ";"
                + "-fx-border-width: 1; -fx-border-radius: 4; -fx-background-radius: 4;");
        Region top = new Region();
        top.setPrefHeight(6);
        top.setMaxWidth(42);
        top.setStyle("-fx-background-color: " + indicatorHex + "; -fx-background-radius: 3;");
        Region line = new Region();
        line.setPrefHeight(6);
        line.setMaxWidth(58);
        line.setStyle("-fx-background-color: " + theme.getTextSecondaryHex() + "; -fx-background-radius: 3; -fx-opacity: 0.45;");
        box.getChildren().addAll(top, line);
        return box;
    }
}
