package com.emergency.ui;

import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.DispatchRouteStep;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.RoadEdge;
import com.emergency.model.entity.RoadNode;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.RoadNodeType;
import com.emergency.model.enums.TrafficStatus;
import com.emergency.theme.AppTheme;
import com.emergency.theme.ThemeManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Interactive, light-themed Urban Operations Map plotting Dhaka Metro, Mirpur, and Savar road graph
 * nodes/segments alongside active incidents, ambulance fleet positions, and Dijkstra route overlays.
 * Uses seeded road-graph telemetry rather than live GPS.
 */
public class OperationsMapPane extends VBox {

    private static final Map<String, double[]> NORMALIZED_COORDS = Map.ofEntries(
            Map.entry("SV-HUB", new double[]{0.09, 0.25}),
            Map.entry("SV-HEMAYETPUR", new double[]{0.21, 0.37}),
            Map.entry("SV-GABTOLI", new double[]{0.34, 0.43}),
            Map.entry("MP-PALLABI", new double[]{0.53, 0.13}),
            Map.entry("MP-NHF", new double[]{0.39, 0.24}),
            Map.entry("MP-HUB", new double[]{0.58, 0.24}),
            Map.entry("DM-SHYAMOLI", new double[]{0.44, 0.46}),
            Map.entry("DM-SHEREBANGLA", new double[]{0.59, 0.48}),
            Map.entry("DM-MOHAKHALI", new double[]{0.79, 0.35}),
            Map.entry("DM-HUB", new double[]{0.49, 0.72}),
            Map.entry("DM-KALABAGAN", new double[]{0.63, 0.65}),
            Map.entry("DM-PANTHAPATH", new double[]{0.73, 0.56}),
            Map.entry("DM-SHAHBAGH", new double[]{0.76, 0.74}),
            Map.entry("DM-MOTIJHEEL", new double[]{0.91, 0.72})
    );

    private record HitMarker(double screenX, double screenY, double radius, EmergencyCase emergencyCase, String tooltip) {}

    private final Pane canvasHost = new Pane();
    private final Canvas canvas = new Canvas(640, 420);
    private final Label hoverLabel = new Label("Click an incident marker to inspect or hover nodes.");
    private final Label telemetryNotice = new Label("Simulated Map (No Live GPS)");
    private final HBox legend = new HBox(10);
    private final ChangeListener<AppTheme> themeChangeListener = (obs, o, n) -> {
        if (n != null) {
            refreshLegend(n);
            redraw();
        }
    };

    private List<RoadNode> nodes = List.of();
    private List<RoadEdge> edges = List.of();
    private List<EmergencyCase> cases = List.of();
    private List<Ambulance> ambulances = List.of();
    private List<Long> activeRouteNodeIds = List.of();
    private Long selectedCaseId;
    private Consumer<EmergencyCase> onCaseSelected;

    private final List<HitMarker> hitMarkers = new ArrayList<>();
    private double zoom = 1.0;
    private double panX = 0.0;
    private double panY = 0.0;
    private double dragAnchorX;
    private double dragAnchorY;
    private double dragStartPanX;
    private double dragStartPanY;
    private boolean dragging;

    public OperationsMapPane() {
        setSpacing(8);
        getStyleClass().add("card");

        // Header strip with simulated map notice + zoom controls
        HBox topStrip = new HBox(8);
        topStrip.setAlignment(Pos.CENTER_LEFT);

        StackPane mapIcon = IconFactory.headerIcon(IconFactory.IconKind.MAP);
        Label title = new Label("Dhaka Operations Map");
        title.getStyleClass().add("section-title");
        title.setMinWidth(Region.USE_PREF_SIZE);
        telemetryNotice.getStyleClass().add("badge-info");
        telemetryNotice.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button zoomOut = new Button("-");
        zoomOut.getStyleClass().addAll("btn-secondary", "btn-compact");
        zoomOut.setMinWidth(Region.USE_PREF_SIZE);
        zoomOut.setOnAction(e -> adjustZoom(0.85));

        Button zoomReset = new Button("Reset");
        zoomReset.getStyleClass().addAll("btn-secondary", "btn-compact");
        zoomReset.setMinWidth(Region.USE_PREF_SIZE);
        zoomReset.setOnAction(e -> resetView());

        Button zoomIn = new Button("+");
        zoomIn.getStyleClass().addAll("btn-secondary", "btn-compact");
        zoomIn.setMinWidth(Region.USE_PREF_SIZE);
        zoomIn.setOnAction(e -> adjustZoom(1.18));

        topStrip.getChildren().addAll(mapIcon, title, telemetryNotice, spacer, zoomOut, zoomReset, zoomIn);

        // Canvas host auto-resizing cleanly
        canvasHost.getStyleClass().add("map-canvas-host");
        canvasHost.setMinHeight(260);
        canvasHost.setPrefHeight(360);
        VBox.setVgrow(canvasHost, Priority.ALWAYS);
        canvasHost.getChildren().add(canvas);

        canvas.widthProperty().bind(canvasHost.widthProperty());
        canvas.heightProperty().bind(canvasHost.heightProperty());
        canvas.widthProperty().addListener(o -> redraw());
        canvas.heightProperty().addListener(o -> redraw());

        setupMouseInteractions();

        // Bottom status + Legend
        HBox bottomBar = new HBox(12);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(2, 0, 0, 0));

        hoverLabel.getStyleClass().add("muted-text");
        HBox.setHgrow(hoverLabel, Priority.ALWAYS);

        legend.setAlignment(Pos.CENTER_RIGHT);
        refreshLegend(ThemeManager.getInstance().getCurrentTheme());

        ThemeManager.getInstance().currentThemeProperty()
                .addListener(new WeakChangeListener<>(themeChangeListener));

        bottomBar.getChildren().addAll(hoverLabel, legend);
        getChildren().addAll(topStrip, canvasHost, bottomBar);
    }

    private void refreshLegend(AppTheme theme) {
        legend.getChildren().setAll(
                legendDot("Pending/Active", theme.getUrgentOrangeHex()),
                legendDot("Critical (Sev 5)", theme.getWarningAmberHex()),
                legendDot("Ambulance", theme.getOperationalGreenHex()),
                legendDot("Hospital", theme.getInfoBlueHex()),
                legendDot("Dijkstra Route", theme.getAccentHex())
        );
    }

    private HBox legendDot(String text, String colorHex) {
        HBox item = new HBox(4);
        item.setAlignment(Pos.CENTER_LEFT);
        Region dot = new Region();
        dot.setPrefSize(9, 9);
        dot.setMinSize(9, 9);
        dot.setStyle("-fx-background-color: " + colorHex + "; -fx-background-radius: 5;");
        Label lbl = new Label(text);
        lbl.getStyleClass().add("map-legend-text");
        lbl.setMinWidth(Region.USE_PREF_SIZE);
        item.getChildren().addAll(dot, lbl);
        return item;
    }

    private void setupMouseInteractions() {
        canvas.setOnMousePressed(e -> {
            dragAnchorX = e.getX();
            dragAnchorY = e.getY();
            dragStartPanX = panX;
            dragStartPanY = panY;
            dragging = false;
        });

        canvas.setOnMouseDragged(e -> {
            double dx = e.getX() - dragAnchorX;
            double dy = e.getY() - dragAnchorY;
            if (Math.hypot(dx, dy) > 4) {
                dragging = true;
                panX = dragStartPanX + dx;
                panY = dragStartPanY + dy;
                redraw();
            }
        });

        canvas.setOnMouseReleased(e -> {
            if (!dragging) {
                HitMarker hit = findHit(e.getX(), e.getY());
                if (hit != null && hit.emergencyCase() != null && onCaseSelected != null) {
                    onCaseSelected.accept(hit.emergencyCase());
                }
            }
        });

        canvas.setOnMouseMoved(e -> {
            HitMarker hit = findHit(e.getX(), e.getY());
            if (hit != null) {
                hoverLabel.setText(hit.tooltip());
                canvas.setStyle("-fx-cursor: hand;");
            } else {
                hoverLabel.setText("Drag to pan, +/- to zoom, click any orange incident marker to select case.");
                canvas.setStyle("-fx-cursor: grab;");
            }
        });
    }

    private HitMarker findHit(double mx, double my) {
        for (int i = hitMarkers.size() - 1; i >= 0; i--) {
            HitMarker hm = hitMarkers.get(i);
            if (Math.hypot(mx - hm.screenX(), my - hm.screenY()) <= hm.radius() + 5) {
                return hm;
            }
        }
        return null;
    }

    public void setOnCaseSelected(Consumer<EmergencyCase> listener) {
        this.onCaseSelected = listener;
    }

    public void setRoadNetwork(List<RoadNode> nodes, List<RoadEdge> edges) {
        this.nodes = nodes != null ? nodes : List.of();
        this.edges = edges != null ? edges : List.of();
        redraw();
    }

    public void setOperationalData(List<EmergencyCase> cases, List<Ambulance> ambulances, Long selectedCaseId) {
        this.cases = cases != null ? cases : List.of();
        this.ambulances = ambulances != null ? ambulances : List.of();
        this.selectedCaseId = selectedCaseId;
        redraw();
    }

    public void setRouteSteps(List<DispatchRouteStep> steps) {
        if (steps == null || steps.isEmpty()) {
            this.activeRouteNodeIds = List.of();
        } else {
            this.activeRouteNodeIds = steps.stream().map(DispatchRouteStep::getNodeId).toList();
        }
        redraw();
    }

    public void setSelectedCaseId(Long selectedCaseId) {
        this.selectedCaseId = selectedCaseId;
        redraw();
    }

    private void adjustZoom(double factor) {
        zoom = Math.max(0.75, Math.min(2.6, zoom * factor));
        redraw();
    }

    private void resetView() {
        zoom = 1.0;
        panX = 0.0;
        panY = 0.0;
        redraw();
    }

    private void redraw() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 10 || h <= 10) {
            return;
        }
        GraphicsContext gc = canvas.getGraphicsContext2D();
        AppTheme theme = ThemeManager.getInstance().getCurrentTheme();
        hitMarkers.clear();

        // 1. Background fill
        gc.setFill(theme.mapCanvasColor());
        gc.fillRect(0, 0, w, h);

        // 2. Subtle 27px coordinate grid
        gc.setStroke(theme.borderColor().deriveColor(0, 1, 1, 0.42));
        gc.setLineWidth(0.7);
        double step = 27 * zoom;
        for (double gx = 0; gx < w; gx += step) {
            double x = gx + (panX % step);
            gc.strokeLine(x, 0, x, h);
        }
        for (double gy = 0; gy < h; gy += step) {
            double y = gy + (panY % step);
            gc.strokeLine(0, y, w, y);
        }

        // Compute normalized node positions map
        Map<Long, double[]> screenByNode = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            RoadNode n = nodes.get(i);
            double[] norm = NORMALIZED_COORDS.getOrDefault(
                    n.getNodeCode(),
                    fallbackCoord(n, i));
            screenByNode.put(n.getNodeId(), toScreen(norm[0], norm[1], w, h));
        }

        // 3. Soft dashed Zone Backdrops (Savar, Mirpur, Dhaka Metro)
        drawZoneHalo(gc, "SAVAR", 0.21, 0.33, 0.19, 0.18, w, h,
                Color.web("#2D7790", 0.14), Color.web("#5B8999"), theme);
        drawZoneHalo(gc, "MIRPUR", 0.51, 0.23, 0.16, 0.16, w, h,
                Color.web("#8468BC", 0.12), Color.web("#8B81A0"), theme);
        drawZoneHalo(gc, "DHAKA METRO", 0.69, 0.57, 0.27, 0.23, w, h,
                Color.web("#2A9A8F", 0.12), Color.web("#4B9B9A"), theme);

        // 4. Road corridors + dashed centerlines
        gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        for (RoadEdge edge : edges) {
            if (edge.getFromNodeId() > edge.getToNodeId()) {
                continue;
            }
            double[] p1 = screenByNode.get(edge.getFromNodeId());
            double[] p2 = screenByNode.get(edge.getToNodeId());
            if (p1 == null || p2 == null) {
                continue;
            }
            gc.setLineDashes(null);
            if (edge.getTrafficStatus() == TrafficStatus.CONGESTED) {
                gc.setStroke(theme.amberColor().deriveColor(0, 1, 1, 0.45));
                gc.setLineWidth(7.0);
            } else if (edge.getTrafficStatus() == TrafficStatus.BLOCKED) {
                gc.setStroke(theme.orangeColor().deriveColor(0, 1, 1, 0.55));
                gc.setLineWidth(7.0);
            } else {
                gc.setStroke(theme.borderColor().deriveColor(0, 1, 1, 0.85));
                gc.setLineWidth(7.0);
            }
            gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);

            gc.setStroke(theme.textSecondaryColor().deriveColor(0, 1, 1, 0.55));
            gc.setLineWidth(1.3);
            gc.setLineDashes(5, 5);
            gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);
        }
        gc.setLineDashes(null);

        // 5. Dijkstra shortest-path route overlay
        if (activeRouteNodeIds.size() >= 2) {
            gc.setStroke(theme.accentColor().deriveColor(0, 1, 1, 0.28));
            gc.setLineWidth(9.0);
            strokeNodeSequence(gc, screenByNode, activeRouteNodeIds);

            gc.setStroke(theme.accentColor());
            gc.setLineWidth(3.0);
            strokeNodeSequence(gc, screenByNode, activeRouteNodeIds);
        }

        // 6. Road nodes & Hospitals
        gc.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 10));
        for (RoadNode node : nodes) {
            double[] p = screenByNode.get(node.getNodeId());
            if (p == null) {
                continue;
            }
            if (node.getNodeType() == RoadNodeType.HOSPITAL_GATE) {
                gc.setFill(Color.web("#455B83"));
                gc.fillRoundRect(p[0] - 8, p[1] - 8, 16, 16, 4, 4);
                gc.setStroke(Color.web("#91BAFF"));
                gc.setLineWidth(1.2);
                gc.strokeRoundRect(p[0] - 8, p[1] - 8, 16, 16, 4, 4);

                gc.setStroke(Color.WHITE);
                gc.setLineWidth(1.8);
                gc.strokeLine(p[0] - 4, p[1], p[0] + 4, p[1]);
                gc.strokeLine(p[0], p[1] - 4, p[0], p[1] + 4);
                hitMarkers.add(new HitMarker(p[0], p[1], 10, null, "Hospital Gate: " + node.getNodeName()));
            } else {
                gc.setFill(theme.surfaceColor());
                gc.setStroke(theme.textSecondaryColor());
                gc.setLineWidth(1.3);
                double r = node.getNodeType() == RoadNodeType.ZONE_HUB ? 4.5 : 3.2;
                gc.fillOval(p[0] - r, p[1] - r, r * 2, r * 2);
                gc.strokeOval(p[0] - r, p[1] - r, r * 2, r * 2);
            }
            gc.setFill(theme.textSecondaryColor());
            gc.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 9.5));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText(shortNodeLabel(node.getNodeName()), p[0], p[1] + 18);
        }

        // 7. Ambulance markers positioned at baseNode
        Map<Long, Integer> ambOffsetCount = new HashMap<>();
        for (Ambulance amb : ambulances) {
            if (!amb.isActiveStatus()) {
                continue;
            }
            long nodeId = amb.getBaseNodeId() != null ? amb.getBaseNodeId() : fallbackZoneNodeId(amb.getOperationalZone().name());
            double[] base = screenByNode.get(nodeId);
            if (base == null) {
                continue;
            }
            int idx = ambOffsetCount.getOrDefault(nodeId, 0);
            ambOffsetCount.put(nodeId, idx + 1);
            double ax = base[0] + 24 + (idx * 40);
            double ay = base[1] - 18;

            Color fill = amb.getOperationalStatus() == AmbulanceStatus.AVAILABLE
                    ? Color.web("#217D70")
                    : (amb.getOperationalStatus() == AmbulanceStatus.OUT_OF_SERVICE
                            ? Color.web("#4B5563")
                            : Color.web("#345B87"));
            Color stroke = amb.getOperationalStatus() == AmbulanceStatus.AVAILABLE
                    ? Color.web("#78E0BF")
                    : (amb.getOperationalStatus() == AmbulanceStatus.OUT_OF_SERVICE
                            ? Color.web("#9CA3AF")
                            : Color.web("#91BAFF"));

            gc.setFill(fill);
            gc.fillRoundRect(ax - 22, ay - 9, 44, 18, 5, 5);
            gc.setStroke(stroke);
            gc.setLineWidth(1.2);
            gc.strokeRoundRect(ax - 22, ay - 9, 44, 18, 5, 5);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 9));
            gc.setTextAlign(TextAlignment.CENTER);
            String shortReg = amb.getRegistrationNumber().replace("DM-", "").replace("MP-", "").replace("SV-", "");
            gc.fillText(shortReg, ax, ay + 3);

            hitMarkers.add(new HitMarker(ax, ay, 14, null,
                    "Ambulance " + amb.getRegistrationNumber() + " (" + amb.getOperationalStatus().getDisplayName() + ")"));
        }

        // 8. Emergency incident markers
        Map<Long, Integer> caseOffsetCount = new HashMap<>();
        for (EmergencyCase ec : cases) {
            if (ec.getCaseStatus().isTerminal()) {
                continue;
            }
            long nodeId = ec.getNearestNodeId() != null
                    ? ec.getNearestNodeId()
                    : fallbackZoneNodeId(ec.getOperationalZone().name());
            double[] base = screenByNode.get(nodeId);
            if (base == null) {
                continue;
            }
            int idx = caseOffsetCount.getOrDefault(nodeId, 0);
            caseOffsetCount.put(nodeId, idx + 1);
            double angle = idx * 0.95;
            double cx = base[0] + Math.cos(angle) * (idx == 0 ? 0 : 18);
            double cy = base[1] + Math.sin(angle) * (idx == 0 ? 0 : 16);

            boolean isSelected = selectedCaseId != null && selectedCaseId == ec.getCaseId();
            Color auraColor = ec.getSeverityLevel() >= 5
                    ? Color.web("#EC5369", 0.28)
                    : (ec.getSeverityLevel() >= 4 ? Color.web("#D79136", 0.25) : Color.web("#456FB9", 0.24));
            Color pinColor = ec.getSeverityLevel() >= 5
                    ? Color.web("#DC465E")
                    : (ec.getSeverityLevel() >= 4 ? Color.web("#C77D29") : Color.web("#456FB9"));

            gc.setFill(auraColor);
            gc.fillOval(cx - 15, cy - 15, 30, 30);

            if (isSelected) {
                gc.setStroke(theme.accentColor());
                gc.setLineWidth(2.2);
                gc.strokeOval(cx - 16, cy - 16, 32, 32);
            }
            gc.setFill(pinColor);
            gc.fillOval(cx - 9.5, cy - 9.5, 19, 19);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(1.3);
            gc.strokeOval(cx - 9.5, cy - 9.5, 19, 19);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 9.5));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText(String.valueOf(ec.getSeverityLevel()), cx, cy + 3.5);

            hitMarkers.add(new HitMarker(cx, cy, 12, ec,
                    ec.getCaseCode() + " | Sev " + ec.getSeverityLevel() + " | "
                    + ec.getPatientName() + " (" + ec.getCaseStatus().getDisplayName() + ")"));
        }
    }

    private void strokeNodeSequence(GraphicsContext gc, Map<Long, double[]> screenByNode, List<Long> nodeIds) {
        double[] prev = null;
        for (Long id : nodeIds) {
            double[] cur = screenByNode.get(id);
            if (cur != null && prev != null) {
                gc.strokeLine(prev[0], prev[1], cur[0], cur[1]);
            }
            if (cur != null) {
                prev = cur;
            }
        }
    }

    private void drawZoneHalo(GraphicsContext gc, String label, double cxN, double cyN, double rxN, double ryN,
                              double w, double h, Color fill, Color stroke, AppTheme theme) {
        double[] center = toScreen(cxN, cyN, w, h);
        double rx = rxN * w * zoom;
        double ry = ryN * h * zoom;
        gc.setFill(fill);
        gc.fillOval(center[0] - rx, center[1] - ry, rx * 2, ry * 2);
        gc.setStroke(stroke.deriveColor(0, 1, 1, 0.75));
        gc.setLineWidth(1.1);
        gc.setLineDashes(5, 6);
        gc.strokeOval(center[0] - rx, center[1] - ry, rx * 2, ry * 2);
        gc.setLineDashes(null);

        gc.setFill(theme.textSecondaryColor().deriveColor(0, 1, 1, 0.85));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(label, center[0], center[1] - ry + 15);
    }

    private double[] toScreen(double nx, double ny, double w, double h) {
        double padX = 36;
        double padY = 30;
        double baseX = padX + nx * (w - padX * 2);
        double baseY = padY + ny * (h - padY * 2);
        double cx = w / 2.0;
        double cy = h / 2.0;
        return new double[]{
                (baseX - cx) * zoom + cx + panX,
                (baseY - cy) * zoom + cy + panY
        };
    }

    private static double[] fallbackCoord(RoadNode n, int index) {
        return switch (n.getOperationalZone()) {
            case SAVAR -> new double[]{0.18 + (index % 3) * 0.08, 0.30};
            case MIRPUR -> new double[]{0.48 + (index % 3) * 0.07, 0.22};
            case DHAKA_METRO -> new double[]{0.62 + (index % 4) * 0.07, 0.58};
        };
    }

    private static long fallbackZoneNodeId(String zoneName) {
        return switch (zoneName) {
            case "MIRPUR" -> 8L;
            case "SAVAR" -> 14L;
            default -> 1L;
        };
    }

    private static String shortNodeLabel(String name) {
        if (name == null) return "";
        int slash = name.indexOf('/');
        String trimmed = slash > 0 ? name.substring(0, slash).trim() : name;
        return trimmed.length() > 16 ? trimmed.substring(0, 15) + "..." : trimmed;
    }
}
