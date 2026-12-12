package com.emergency.theme;

import javafx.scene.paint.Color;

/**
 * Centralized theme definitions and color tokens matching the 999 Command redesign:
 * Midnight Command (dark primary), Clinical Light, and Sage Mist.
 */
public enum AppTheme {
    DEEP_OCEAN(
            "DEEP_OCEAN",
            "Midnight Command",
            "High-contrast dark operations console",
            "theme-deep-ocean",
            true,
            "#101722",
            "#202D3C",
            "#151E2B",
            "#1B333E",
            "#1A2433",
            "#202D3C",
            "#EDF4FC",
            "#A2B2C7",
            "#52D5CA",
            "#9CECE5",
            "#304055",
            "#69D9A5",
            "#FF8390",
            "#FFBF73",
            "#91BAFF",
            "#101722",
            "#304055",
            "#1A2433"
    ),
    SOFT_TEAL(
            "SOFT_TEAL",
            "Clinical Light",
            "Clean clinical daylight command",
            "theme-soft-teal",
            false,
            "#F1F5F9",
            "#F5F8FB",
            "#FFFFFF",
            "#E6F2F4",
            "#FFFFFF",
            "#F5F8FB",
            "#172639",
            "#52647B",
            "#087F77",
            "#08756D",
            "#DCE5EE",
            "#137D50",
            "#C6324C",
            "#995B04",
            "#315FA9",
            "#F1F5F9",
            "#DCE5EE",
            "#E7EEF6"
    ),
    SAGE_MIST(
            "SAGE_MIST",
            "Sage Mist",
            "Natural off-white and muted sage",
            "theme-sage-mist",
            false,
            "#F2F4EE",
            "#E8EEE7",
            "#FFFFFF",
            "#E5EFE7",
            "#FFFFFF",
            "#E8EEE7",
            "#24352C",
            "#64766B",
            "#4A745F",
            "#365A48",
            "#D2DDD4",
            "#2E7454",
            "#C6444B",
            "#A66E17",
            "#3F6B9B",
            "#EFF3ED",
            "#C8D4C9",
            "#DCE4DB"
    );

    private final String dbKey;
    private final String displayName;
    private final String subtitle;
    private final String styleClass;
    private final boolean dark;
    private final String bgHex;
    private final String bgSecondaryHex;
    private final String sidebarHex;
    private final String sidebarSelectedHex;
    private final String surfaceHex;
    private final String surfaceSecondaryHex;
    private final String textPrimaryHex;
    private final String textSecondaryHex;
    private final String accentHex;
    private final String accentSecondaryHex;
    private final String borderHex;
    private final String operationalGreenHex;
    private final String urgentOrangeHex;
    private final String warningAmberHex;
    private final String infoBlueHex;
    private final String mapCanvasHex;
    private final String mapRoadHex;
    private final String mapZoneFillHex;

    AppTheme(
            String dbKey,
            String displayName,
            String subtitle,
            String styleClass,
            boolean dark,
            String bgHex,
            String bgSecondaryHex,
            String sidebarHex,
            String sidebarSelectedHex,
            String surfaceHex,
            String surfaceSecondaryHex,
            String textPrimaryHex,
            String textSecondaryHex,
            String accentHex,
            String accentSecondaryHex,
            String borderHex,
            String operationalGreenHex,
            String urgentOrangeHex,
            String warningAmberHex,
            String infoBlueHex,
            String mapCanvasHex,
            String mapRoadHex,
            String mapZoneFillHex) {
        this.dbKey = dbKey;
        this.displayName = displayName;
        this.subtitle = subtitle;
        this.styleClass = styleClass;
        this.dark = dark;
        this.bgHex = bgHex;
        this.bgSecondaryHex = bgSecondaryHex;
        this.sidebarHex = sidebarHex;
        this.sidebarSelectedHex = sidebarSelectedHex;
        this.surfaceHex = surfaceHex;
        this.surfaceSecondaryHex = surfaceSecondaryHex;
        this.textPrimaryHex = textPrimaryHex;
        this.textSecondaryHex = textSecondaryHex;
        this.accentHex = accentHex;
        this.accentSecondaryHex = accentSecondaryHex;
        this.borderHex = borderHex;
        this.operationalGreenHex = operationalGreenHex;
        this.urgentOrangeHex = urgentOrangeHex;
        this.warningAmberHex = warningAmberHex;
        this.infoBlueHex = infoBlueHex;
        this.mapCanvasHex = mapCanvasHex;
        this.mapRoadHex = mapRoadHex;
        this.mapZoneFillHex = mapZoneFillHex;
    }

    public String getDbKey() { return dbKey; }
    public String getDisplayName() { return displayName; }
    public String getSubtitle() { return subtitle; }
    public String getStyleClass() { return styleClass; }
    public boolean isDark() { return dark; }
    public String getBgHex() { return bgHex; }
    public String getBgSecondaryHex() { return bgSecondaryHex; }
    public String getSidebarHex() { return sidebarHex; }
    public String getSidebarSelectedHex() { return sidebarSelectedHex; }
    public String getSurfaceHex() { return surfaceHex; }
    public String getSurfaceSecondaryHex() { return surfaceSecondaryHex; }
    public String getTextPrimaryHex() { return textPrimaryHex; }
    public String getTextSecondaryHex() { return textSecondaryHex; }
    public String getAccentHex() { return accentHex; }
    public String getAccentSecondaryHex() { return accentSecondaryHex; }
    public String getBorderHex() { return borderHex; }
    public String getOperationalGreenHex() { return operationalGreenHex; }
    public String getUrgentOrangeHex() { return urgentOrangeHex; }
    public String getWarningAmberHex() { return warningAmberHex; }
    public String getInfoBlueHex() { return infoBlueHex; }
    public String getMapCanvasHex() { return mapCanvasHex; }
    public String getMapRoadHex() { return mapRoadHex; }
    public String getMapZoneFillHex() { return mapZoneFillHex; }

    public Color mapCanvasColor() { return Color.web(mapCanvasHex); }
    public Color mapRoadColor() { return Color.web(mapRoadHex); }
    public Color mapZoneFillColor() { return Color.web(mapZoneFillHex); }
    public Color accentColor() { return Color.web(accentHex); }
    public Color surfaceColor() { return Color.web(surfaceHex); }
    public Color borderColor() { return Color.web(borderHex); }
    public Color textPrimaryColor() { return Color.web(textPrimaryHex); }
    public Color textSecondaryColor() { return Color.web(textSecondaryHex); }
    public Color greenColor() { return Color.web(operationalGreenHex); }
    public Color orangeColor() { return Color.web(urgentOrangeHex); }
    public Color amberColor() { return Color.web(warningAmberHex); }
    public Color blueColor() { return Color.web(infoBlueHex); }

    public static AppTheme fromKey(String key) {
        if (key != null) {
            for (AppTheme t : values()) {
                if (t.dbKey.equalsIgnoreCase(key.trim()) || t.name().equalsIgnoreCase(key.trim())) {
                    return t;
                }
            }
        }
        return DEEP_OCEAN;
    }
}
