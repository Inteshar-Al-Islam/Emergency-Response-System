package com.emergency.ui;

import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;

/**
 * Vector JavaFX ambulance artwork matching the redesign's hero-banner illustration.
 */
public final class AmbulanceIllustration {

    private AmbulanceIllustration() {
    }

    public static StackPane create(double targetWidth) {
        Group g = new Group();

        // Concentric radar rings
        Circle ringOuter = new Circle(159, 82, 69);
        ringOuter.setFill(Color.TRANSPARENT);
        ringOuter.setStroke(Color.web("#304055", 0.55));
        ringOuter.setStrokeWidth(1.0);

        Circle ringInner = new Circle(159, 82, 55);
        ringInner.setFill(Color.TRANSPARENT);
        ringInner.setStroke(Color.web("#304055", 0.55));
        ringInner.getStrokeDashArray().addAll(4.0, 5.0);

        Line ground = new Line(17, 137, 263, 137);
        ground.setStroke(Color.web("#304055", 0.75));
        ground.setStrokeWidth(2.0);

        // Main ambulance cabin body
        Rectangle body = new Rectangle(44, 60, 116, 61);
        body.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#6CCFC6")),
                new Stop(1, Color.web("#3D7F84"))));
        body.setStroke(Color.web("#B1E8E3"));
        body.setStrokeWidth(1.5);

        Polygon cab = new Polygon(
                160, 78,
                194, 78,
                234, 108,
                234, 129,
                160, 129
        );
        cab.setFill(Color.web("#507B94"));
        cab.setStroke(Color.web("#A9C3DD"));
        cab.setStrokeWidth(1.5);

        Polygon windshield = new Polygon(
                173, 84,
                193, 84,
                217, 104,
                173, 104
        );
        windshield.setFill(Color.web("#1A2F40"));
        windshield.setStroke(Color.web("#ADCCE5"));
        windshield.setStrokeWidth(1.2);

        Rectangle stripe = new Rectangle(50, 68, 103, 12);
        stripe.setArcWidth(6);
        stripe.setArcHeight(6);
        stripe.setFill(Color.web("#D8FBFA", 0.24));

        // White medical cross
        Line crossV = new Line(95, 84, 95, 107);
        crossV.setStroke(Color.WHITE);
        crossV.setStrokeWidth(7);
        crossV.setStrokeLineCap(StrokeLineCap.ROUND);
        Line crossH = new Line(83, 95, 107, 95);
        crossH.setStroke(Color.WHITE);
        crossH.setStrokeWidth(7);
        crossH.setStrokeLineCap(StrokeLineCap.ROUND);

        Rectangle bumper = new Rectangle(38, 121, 204, 8);
        bumper.setFill(Color.web("#173748"));

        // Wheels
        Circle w1Outer = new Circle(77, 128, 17, Color.web("#0D1721"));
        w1Outer.setStroke(Color.web("#6F93A6"));
        w1Outer.setStrokeWidth(3);
        Circle w1Inner = new Circle(77, 128, 6, Color.web("#B2C8D5"));

        Circle w2Outer = new Circle(200, 128, 17, Color.web("#0D1721"));
        w2Outer.setStroke(Color.web("#6F93A6"));
        w2Outer.setStrokeWidth(3);
        Circle w2Inner = new Circle(200, 128, 6, Color.web("#B2C8D5"));

        // Siren light + rays
        Rectangle beacon = new Rectangle(108, 46, 30, 11);
        beacon.setArcWidth(8);
        beacon.setArcHeight(8);
        beacon.setFill(Color.web("#EF798A"));
        Line rayMid = new Line(123, 32, 123, 24);
        Line rayLeft = new Line(98, 36, 92, 30);
        Line rayRight = new Line(149, 36, 155, 30);
        for (Line ray : new Line[]{rayMid, rayLeft, rayRight}) {
            ray.setStroke(Color.web("#FF8390"));
            ray.setStrokeWidth(2);
            ray.setStrokeLineCap(StrokeLineCap.ROUND);
        }

        // Motion trails
        Line s1 = new Line(9, 77, 28, 77);
        Line s2 = new Line(3, 94, 30, 94);
        Line s3 = new Line(14, 110, 30, 110);
        for (Line s : new Line[]{s1, s2, s3}) {
            s.setStroke(Color.web("#7E91A9", 0.7));
            s.setStrokeWidth(2);
            s.setStrokeLineCap(StrokeLineCap.ROUND);
        }

        g.getChildren().addAll(
                ringOuter, ringInner, ground, body, cab, windshield, stripe,
                crossV, crossH, bumper, w1Outer, w1Inner, w2Outer, w2Inner,
                beacon, rayMid, rayLeft, rayRight, s1, s2, s3
        );

        double scale = targetWidth / 280.0;
        g.setScaleX(scale);
        g.setScaleY(scale);

        StackPane host = new StackPane(g);
        host.setMinSize(targetWidth, 166 * scale);
        host.setPrefSize(targetWidth, 166 * scale);
        host.setMaxSize(targetWidth, 166 * scale);
        return host;
    }
}
