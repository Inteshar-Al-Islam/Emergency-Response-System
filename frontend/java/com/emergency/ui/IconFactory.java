package com.emergency.ui;

import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Crisp 24x24 minimalist vector icon factory matching the 999 Command redesign.
 */
public final class IconFactory {

    public enum IconKind {
        DASHBOARD("M3 3h7v7H3V3zm11 0h7v7h-7V3zM3 14h7v7H3v-7zm11 0h7v7h-7v-7z"),
        QUEUE("M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"),
        MAP("M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3V6zm6-3v15m6-12v15"),
        AMBULANCE("M2 5h13v12H2V5zm13 4h3l4 4v4h-2m-5 0h-5m-8 0h2m4-9v6m-3-3h6M7 18a2 2 0 1 0 0 0.01M18 18a2 2 0 1 0 0 0.01"),
        HOSPITAL("M4 3h16v18H4V3zm5 18v-5h6v5M12 6v6M9 9h6"),
        PHONE("M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7l.5 3a2 2 0 0 1-.6 2.1L7.7 10a16 16 0 0 0 6.3 6.3l1.2-1.3a2 2 0 0 1 2.1-.6l3 .5a2 2 0 0 1 1.7 2z"),
        USERS("M16 21v-2a5 5 0 0 0-5-5H8a5 5 0 0 0-5 5v2m14-7a5 5 0 0 1 4 5v2M9.5 10.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zm6.5-6.7a3.5 3.5 0 0 1 0 6.4"),
        USER("M12 11.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM4 21v-2a7 7 0 0 1 7-7h2a7 7 0 0 1 7 7v2"),
        SHIELD("M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11zm-3-10l2 2 4-4"),
        AUDIT("M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8l-6-6zm0 0v6h6M8 13h8M8 17h8"),
        CHART("M3 3v18h18M7 16v-5m5 5V6m5 10v-8"),
        BELL("M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9m-4 13h4"),
        PALETTE("M12 2a10 10 0 0 0 0 20 2 2 0 0 0 2-2v-1a2 2 0 0 1 2-2h2a4 4 0 0 0 4-4A10 10 0 0 0 12 2zm-4.5 9a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm4-3a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm5 3a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z"),
        SETTINGS("M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zm0-13v3m0 14v3M2 12h3m14 0h3M5 5l2 2m10 10l2 2M19 5l-2 2M7 17l-2 2"),
        MENU("M4 6h16M4 12h16M4 18h16"),
        LOGOUT("M10 17l5-5-5-5m5 5H3m11-8h5a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-5"),
        PLUS("M12 5v14M5 12h14"),
        REFRESH("M20 11a8 8 0 1 0-2 6m2-13v7h-7"),
        SEARCH("M10.5 17a6.5 6.5 0 1 0 0-13 6.5 6.5 0 0 0 0 13zm5.5-1l5 5"),
        ALERT("M10.3 3.6L2 18a1.9 1.9 0 0 0 1.7 3h16.6a1.9 1.9 0 0 0 1.7-3L13.7 3.6a2 2 0 0 0-3.4 0zM12 9v4m0 4h.01"),
        CHECK("M5 12l4 4L19 6"),
        CLOCK("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zm0-14v5l3 2"),
        ACTIVITY("M2 12h5l3-8 4 16 3-8h5"),
        HISTORY("M3 12a9 9 0 1 1 3 7M3 4v8h8m1-5v5l4 2"),
        WRENCH("M14 7a6 6 0 1 0-7 7l-5 5 3 3 5-5a6 6 0 0 0 7-7l-4 3-3-3 4-3z"),
        INBOX("M3 12l3-8h12l3 8v8H3v-8zm0 0h6l2 3h2l2-3h6"),
        PIN("M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 0 1 16 0zm-8 0a2.5 2.5 0 1 0 0 0.01"),
        MOON("M20.8 14.1A9 9 0 0 1 9.9 3.2 9 9 0 1 0 20.8 14.1z"),
        SUN("M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm0-14v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19m0-14l-1.5 1.5M6.5 17.5L5 19"),
        EYE("M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zm10 3a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"),
        ARROW("M4 12h15m-6-6l6 6-6 6"),
        INFO("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zm0-10v6m0-10h.01");

        private final String svg;

        IconKind(String svg) {
            this.svg = svg;
        }

        public String svg() {
            return svg;
        }
    }

    private IconFactory() {
    }

    public static StackPane create(IconKind kind, double sizePx, String styleClass) {
        SVGPath path = new SVGPath();
        path.setContent(kind.svg());
        path.setFill(Color.TRANSPARENT);
        path.setStrokeWidth(1.75);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        path.getStyleClass().add("svg-line-icon");
        if (styleClass != null && !styleClass.isBlank()) {
            path.getStyleClass().add(styleClass);
        }
        double scale = sizePx / 24.0;
        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane box = new StackPane(path);
        box.setMinSize(sizePx, sizePx);
        box.setPrefSize(sizePx, sizePx);
        box.setMaxSize(sizePx, sizePx);
        return box;
    }

    public static StackPane navIcon(IconKind kind) {
        return create(kind, 16, "nav-icon");
    }

    public static StackPane headerIcon(IconKind kind) {
        return create(kind, 15, "header-icon");
    }

    public static StackPane badgeIcon(IconKind kind, String colorClass) {
        return create(kind, 12, colorClass);
    }

    public static StackPane statIcon(IconKind kind, String colorClass) {
        StackPane badge = new StackPane(create(kind, 15, colorClass));
        badge.getStyleClass().add("stat-icon");
        badge.setMinSize(30, 30);
        badge.setPrefSize(30, 30);
        badge.setMaxSize(30, 30);
        return badge;
    }
}
