package com.emergency.ui;

import com.emergency.model.entity.ReportSummary;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import java.util.Map;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * Factory for clean, low-clutter Soft Teal / Muted Green analytical charts populated from live DB reports.
 */
public final class AnalyticsChartsFactory {

    private AnalyticsChartsFactory() {
    }

    public static BarChart<String, Number> createCategoryChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        y.setMinorTickVisible(false);
        y.setForceZeroInRange(true);
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(18);
        chart.setPrefHeight(220);
        chart.getStyleClass().add("ers-bar-chart");
        return chart;
    }

    public static LineChart<String, Number> createVolumeTrendChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        y.setMinorTickVisible(false);
        y.setForceZeroInRange(true);
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setPrefHeight(220);
        chart.getStyleClass().add("ers-line-chart");
        return chart;
    }

    public static BarChart<String, Number> createZoneChart() {
        BarChart<String, Number> chart = createCategoryChart();
        chart.getStyleClass().add("ers-bar-chart-secondary");
        return chart;
    }

    public static BarChart<String, Number> createStatusChart() {
        BarChart<String, Number> chart = createCategoryChart();
        chart.getStyleClass().add("ers-bar-chart");
        return chart;
    }

    public static void populateCategoryChart(BarChart<String, Number> chart, ReportSummary summary) {
        if (chart == null || summary == null || summary.getCasesByCategory() == null) {
            return;
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Cases");
        for (Map.Entry<EmergencyCategory, Integer> entry : summary.getCasesByCategory().entrySet()) {
            String shortName = switch (entry.getKey()) {
                case CARDIAC -> "Cardiac";
                case TRAUMA_ACCIDENT -> "Trauma";
                case RESPIRATORY -> "Resp.";
                case STROKE_NEURO -> "Stroke";
                case MATERNITY -> "Maternity";
                case PEDIATRIC -> "Pediatric";
                case BURN -> "Burn";
                case GENERAL_MEDICAL -> "General";
            };
            series.getData().add(new XYChart.Data<>(shortName, entry.getValue()));
        }
        chart.getData().setAll(series);
    }

    public static void populateVolumeTrend(LineChart<String, Number> chart, ReportSummary summary) {
        if (chart == null || summary == null) {
            return;
        }
        XYChart.Series<String, Number> intakeSeries = new XYChart.Series<>();
        intakeSeries.setName("Submitted Cases");
        if (summary.getDailyCaseVolume() != null) {
            summary.getDailyCaseVolume().forEach((day, count) ->
                    intakeSeries.getData().add(new XYChart.Data<>(day, count)));
        }

        XYChart.Series<String, Number> completedSeries = new XYChart.Series<>();
        completedSeries.setName("Completed Missions");
        if (summary.getDailyCompletedVolume() != null) {
            summary.getDailyCompletedVolume().forEach((day, count) ->
                    completedSeries.getData().add(new XYChart.Data<>(day, count)));
        }

        chart.getData().setAll(intakeSeries, completedSeries);
    }

    public static void populateZoneChart(BarChart<String, Number> chart, ReportSummary summary) {
        if (chart == null || summary == null || summary.getCasesByZone() == null) {
            return;
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Zone Cases");
        for (Map.Entry<OperationalZone, Integer> entry : summary.getCasesByZone().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey().getDisplayName(), entry.getValue()));
        }
        chart.getData().setAll(series);
    }

    public static void populateStatusChart(BarChart<String, Number> chart, ReportSummary summary) {
        if (chart == null || summary == null || summary.getCasesByStatus() == null) {
            return;
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Status Count");
        for (Map.Entry<CaseStatus, Integer> entry : summary.getCasesByStatus().entrySet()) {
            if (entry.getValue() > 0 || entry.getKey().isPendingQueueStatus() || entry.getKey() == CaseStatus.COMPLETED) {
                series.getData().add(new XYChart.Data<>(entry.getKey().getDisplayName(), entry.getValue()));
            }
        }
        chart.getData().setAll(series);
    }
}
