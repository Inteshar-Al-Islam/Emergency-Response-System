package com.emergency.controller.dashboard;

import com.emergency.config.AppContext;
import com.emergency.controller.common.MainShellController;
import com.emergency.controller.common.UiHelpers;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.DispatchRoute;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.ReportSummary;
import com.emergency.model.entity.RoadEdge;
import com.emergency.model.entity.RoadNode;
import com.emergency.model.enums.AssignmentStatus;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.SeverityLevel;
import com.emergency.service.routing.RouteOptimizationService;
import com.emergency.ui.AnalyticsChartsFactory;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.ui.OperationsMapPane;
import com.emergency.util.AsyncTaskRunner;
import com.emergency.util.DateTimeUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class DispatcherDashboardController implements RoleViewController {

    private static final String SEC_QUEUE = "queue";
    private static final String SEC_ASSIGNMENTS = "assignments";
    private static final String SEC_FLEET = "fleet";
    private static final String SEC_ANALYTICS = "analytics";
    private static final String SEC_MONITORING = "monitoring";

    private enum CommandViewMode { SPLIT, QUEUE_FOCUS, MAP_FOCUS }

    @FXML private VBox queueSection;
    @FXML private VBox assignmentsSection;
    @FXML private VBox fleetSection;
    @FXML private ScrollPane analyticsSection;
    @FXML private VBox monitoringSection;

    @FXML private Label opsBanner;
    @FXML private Label cmdWaitingChip;
    @FXML private Label queueCountChip;
    @FXML private StackPane statAwaitingIcon;
    @FXML private StackPane statActiveIcon;
    @FXML private StackPane statFleetIcon;
    @FXML private StackPane statResolvedIcon;
    @FXML private Label criticalPendingLabel;
    @FXML private Label allPendingLabel;
    @FXML private Label availableAmbLabel;
    @FXML private Label fleetBreakdownLabel;
    @FXML private Label activeAssignLabel;
    @FXML private Label resolvedTodayLabel;
    @FXML private Label unavailableLabel;

    @FXML private TextField queueSearchField;
    @FXML private ComboBox<String> zoneFilterCombo;
    @FXML private ComboBox<String> caseFilterCombo;
    @FXML private Button viewSplitBtn;
    @FXML private Button viewQueueBtn;
    @FXML private Button viewMapBtn;
    @FXML private SplitPane outerCommandSplit;
    @FXML private SplitPane queueMapSplit;
    @FXML private VBox queuePanel;
    @FXML private VBox mapPanelContainer;
    @FXML private StackPane mapPanelHost;

    @FXML private TableView<EmergencyCase> queueTable;
    @FXML private TableColumn<EmergencyCase, String> qCode;
    @FXML private TableColumn<EmergencyCase, Integer> qSeverity;
    @FXML private TableColumn<EmergencyCase, String> qCategory;
    @FXML private TableColumn<EmergencyCase, String> qSource;
    @FXML private TableColumn<EmergencyCase, String> qZone;
    @FXML private TableColumn<EmergencyCase, String> qPatient;
    @FXML private TableColumn<EmergencyCase, CaseStatus> qStatus;
    @FXML private TableColumn<EmergencyCase, RiskLevel> qRisk;
    @FXML private TableColumn<EmergencyCase, String> qAmb;

    @FXML private Label selectedCaseHeader;
    @FXML private Label riskWarningBanner;
    @FXML private VBox caseActionPane;
    @FXML private Label caseLocationLabel;
    @FXML private Label caseCallerLabel;
    @FXML private Label caseConditionLabel;
    @FXML private Button beginReviewBtn;
    @FXML private Button markUnavailableBtn;
    @FXML private Button closeCompletedBtn;
    @FXML private Button flagSuspiciousBtn;
    @FXML private ComboBox<SeverityLevel> severityCombo;
    @FXML private TextField severityNoteField;
    @FXML private Button updateSeverityBtn;
    @FXML private ComboBox<Ambulance> availableAmbulanceCombo;
    @FXML private Label selectedUnitCrewLabel;
    @FXML private Label selectedCaseHospitalLabel;
    @FXML private TextField dispatchNoteField;
    @FXML private Button recommendRouteBtn;
    @FXML private Label routeSummaryLabel;
    @FXML private Button assignButton;
    @FXML private TableView<CaseStatusHistory> caseHistoryTable;
    @FXML private TableColumn<CaseStatusHistory, String> chStatus;
    @FXML private TableColumn<CaseStatusHistory, String> chBy;
    @FXML private TableColumn<CaseStatusHistory, String> chNote;
    @FXML private TableColumn<CaseStatusHistory, String> chTime;

    @FXML private Label activityStripBadge;
    @FXML private Label latestActivityLabel;
    @FXML private Button viewAllActivityBtn;

    @FXML private Label assignBanner;
    @FXML private Label missActiveCountLabel;
    @FXML private Label missAwaitingCrewLabel;
    @FXML private Label missReplacementReadyLabel;
    @FXML private TextField assignSearchField;
    @FXML private TableView<AmbulanceAssignment> activeAssignmentsTable;
    @FXML private TableColumn<AmbulanceAssignment, String> aaCaseCode;
    @FXML private TableColumn<AmbulanceAssignment, String> aaUnit;
    @FXML private TableColumn<AmbulanceAssignment, String> aaCrew;
    @FXML private TableColumn<AmbulanceAssignment, String> aaStatus;
    @FXML private TableColumn<AmbulanceAssignment, String> aaHospital;
    @FXML private TableColumn<AmbulanceAssignment, String> aaTime;
    @FXML private Label selectedAssignHeader;
    @FXML private VBox reassignInspectorBox;
    @FXML private Label selectedAssignUnitLabel;
    @FXML private Label selectedAssignCrewLabel;
    @FXML private Label selectedAssignHospitalLabel;
    @FXML private Label selectedAssignTimeLabel;
    @FXML private ComboBox<Ambulance> reassignAmbulanceCombo;
    @FXML private TextField reassignReasonField;
    @FXML private Button reassignButton;

    @FXML private Label fleetBanner;
    @FXML private Label flTotalCountLabel;
    @FXML private Label flAvailCountLabel;
    @FXML private Label flBusyCountLabel;
    @FXML private Label flOosCountLabel;
    @FXML private TextField fleetSearchField;
    @FXML private ComboBox<String> fleetZoneFilterCombo;
    @FXML private ComboBox<String> fleetStatusFilterCombo;
    @FXML private Button fleetCardsBtn;
    @FXML private Button fleetTableBtn;
    @FXML private ScrollPane fleetCardsScroll;
    @FXML private FlowPane fleetCardsFlow;
    @FXML private VBox fleetTableWrap;
    @FXML private TableView<Ambulance> fleetTable;
    @FXML private TableColumn<Ambulance, String> flReg;
    @FXML private TableColumn<Ambulance, String> flType;
    @FXML private TableColumn<Ambulance, String> flZone;
    @FXML private TableColumn<Ambulance, AmbulanceStatus> flStatus;
    @FXML private TableColumn<Ambulance, String> flCrew;
    @FXML private TableColumn<Ambulance, String> flNotes;
    @FXML private Label selectedVehicleHeader;
    @FXML private VBox vehicleInspectorBox;
    @FXML private Label selectedVehicleRegLabel;
    @FXML private Label selectedVehicleTypeLabel;
    @FXML private Label selectedVehicleZoneLabel;
    @FXML private Label selectedVehicleCrewLabel;
    @FXML private Label selectedVehicleNotesLabel;
    @FXML private Button toggleOutOfServiceBtn;

    @FXML private Label anTotalCasesLabel;
    @FXML private Label anSourceBreakLabel;
    @FXML private Label anCompletedLabel;
    @FXML private Label anActiveLabel;
    @FXML private Label anResolvedTodayLabel;
    @FXML private VBox dispCategoryChartHost;
    @FXML private VBox dispZoneChartHost;
    @FXML private VBox dispTrendChartHost;
    @FXML private VBox dispStatusChartHost;

    @FXML private TableView<AccountRisk> riskWarningsTable;
    @FXML private TableColumn<AccountRisk, String> rwName;
    @FXML private TableColumn<AccountRisk, String> rwPhone;
    @FXML private TableColumn<AccountRisk, RiskLevel> rwLevel;
    @FXML private TableColumn<AccountRisk, Integer> rwCount;
    @FXML private TableColumn<AccountRisk, String> rwReason;

    @FXML private TableView<CaseStatusHistory> recentChangesTable;
    @FXML private TableColumn<CaseStatusHistory, Long> rcCaseId;
    @FXML private TableColumn<CaseStatusHistory, String> rcFrom;
    @FXML private TableColumn<CaseStatusHistory, String> rcTo;
    @FXML private TableColumn<CaseStatusHistory, String> rcBy;
    @FXML private TableColumn<CaseStatusHistory, String> rcNote;
    @FXML private TableColumn<CaseStatusHistory, String> rcTime;

    private final OperationsMapPane operationsMapPane = new OperationsMapPane();
    private BarChart<String, Number> categoryChart;
    private BarChart<String, Number> zoneChart;
    private LineChart<String, Number> trendChart;
    private BarChart<String, Number> statusChart;

    private AppContext context;
    private MainShellController shell;
    private CommandViewMode currentViewMode = CommandViewMode.SPLIT;
    private boolean fleetCardsMode = true;
    private Ambulance selectedFleetAmbulance;
    private List<EmergencyCase> cachedPendingCases = List.of();
    private List<EmergencyCase> cachedActiveCases = List.of();
    private List<EmergencyCase> cachedAllCases = List.of();
    private List<AmbulanceAssignment> cachedActiveAssignments = List.of();
    private List<Ambulance> cachedFleet = List.of();

    @FXML
    public void initialize() {
        statAwaitingIcon.getChildren().setAll(IconFactory.statIcon(IconKind.INBOX, "icon-urgent"));
        statActiveIcon.getChildren().setAll(IconFactory.statIcon(IconKind.AMBULANCE, "icon-teal"));
        statFleetIcon.getChildren().setAll(IconFactory.statIcon(IconKind.ACTIVITY, "icon-green"));
        statResolvedIcon.getChildren().setAll(IconFactory.statIcon(IconKind.CHECK, "icon-muted"));
        activityStripBadge.setGraphic(IconFactory.badgeIcon(IconKind.HISTORY, "icon-teal"));
        activityStripBadge.setGraphicTextGap(6);

        mapPanelHost.getChildren().setAll(operationsMapPane);
        operationsMapPane.setOnCaseSelected(ec -> {
            if (ec == null) return;
            queueTable.getItems().stream()
                    .filter(item -> item.getCaseId() == ec.getCaseId())
                    .findFirst()
                    .ifPresentOrElse(
                            item -> queueTable.getSelectionModel().select(item),
                            () -> {
                                caseFilterCombo.setValue("All Active Cases");
                                queueTable.getItems().stream()
                                        .filter(item -> item.getCaseId() == ec.getCaseId())
                                        .findFirst()
                                        .ifPresent(item -> queueTable.getSelectionModel().select(item));
                            }
                    );
        });

        categoryChart = AnalyticsChartsFactory.createCategoryChart();
        zoneChart = AnalyticsChartsFactory.createZoneChart();
        trendChart = AnalyticsChartsFactory.createVolumeTrendChart();
        statusChart = AnalyticsChartsFactory.createStatusChart();
        dispCategoryChartHost.getChildren().add(categoryChart);
        dispZoneChartHost.getChildren().add(zoneChart);
        dispTrendChartHost.getChildren().add(trendChart);
        dispStatusChartHost.getChildren().add(statusChart);

        queueTable.setPlaceholder(UiHelpers.emptyPlaceholder("No pending emergency cases matching current filters."));
        queueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        activeAssignmentsTable.setPlaceholder(UiHelpers.emptyPlaceholder("No active ambulance dispatches right now."));
        activeAssignmentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        fleetTable.setPlaceholder(UiHelpers.emptyPlaceholder("No active ambulances registered."));
        fleetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        riskWarningsTable.setPlaceholder(UiHelpers.emptyPlaceholder("No flagged or high-risk accounts right now."));
        riskWarningsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        recentChangesTable.setPlaceholder(UiHelpers.emptyPlaceholder("No recent status changes recorded."));
        recentChangesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        caseHistoryTable.setPlaceholder(UiHelpers.emptyPlaceholder("No history entries for this case."));
        caseHistoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        caseFilterCombo.getItems().setAll("Pending Queue", "All Active Cases", "Unavailable Only", "All Cases (History)");
        caseFilterCombo.setValue("Pending Queue");
        caseFilterCombo.valueProperty().addListener((o, ov, nv) -> applyQueueFilter());

        zoneFilterCombo.getItems().setAll("All Zones",
                OperationalZone.DHAKA_METRO.getDisplayName(),
                OperationalZone.MIRPUR.getDisplayName(),
                OperationalZone.SAVAR.getDisplayName());
        zoneFilterCombo.setValue("All Zones");
        zoneFilterCombo.valueProperty().addListener((o, ov, nv) -> applyQueueFilter());

        queueSearchField.textProperty().addListener((o, ov, nv) -> applyQueueFilter());

        fleetZoneFilterCombo.getItems().setAll("All Zones",
                OperationalZone.DHAKA_METRO.getDisplayName(),
                OperationalZone.MIRPUR.getDisplayName(),
                OperationalZone.SAVAR.getDisplayName());
        fleetZoneFilterCombo.setValue("All Zones");
        fleetZoneFilterCombo.valueProperty().addListener((o, ov, nv) -> applyFleetFilter());

        fleetStatusFilterCombo.getItems().setAll("All Statuses", "Available", "Assigned", "En Route", "Out of Service");
        fleetStatusFilterCombo.setValue("All Statuses");
        fleetStatusFilterCombo.valueProperty().addListener((o, ov, nv) -> applyFleetFilter());
        fleetSearchField.textProperty().addListener((o, ov, nv) -> applyFleetFilter());
        assignSearchField.textProperty().addListener((o, ov, nv) -> applyAssignFilter());

        qCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode()));
        qSeverity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getSeverityLevel()).asObject());
        qSeverity.setCellFactory(UiHelpers.severityCellFactory());
        qCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmergencyCategory().getDisplayName()));
        qSource.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSourceType().name()));
        qZone.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getOperationalZone().getDisplayName() + " \u00B7 " + c.getValue().getLocation()));
        qPatient.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatientName()));
        qStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCaseStatus()));
        qStatus.setCellFactory(UiHelpers.caseStatusCellFactory());
        qRisk.setCellValueFactory(c -> new SimpleObjectProperty<>(
                c.getValue().getRequesterRiskLevel() != null ? c.getValue().getRequesterRiskLevel() : RiskLevel.GREEN));
        qRisk.setCellFactory(UiHelpers.riskCellFactory());
        qAmb.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAssignedAmbulanceRegNumber() != null ? c.getValue().getAssignedAmbulanceRegNumber() : "-"));

        chStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getToStatus()));
        chBy.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangedByName()));
        chNote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangeNote()));
        chTime.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getChangedAt())));

        aaCaseCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode()));
        aaUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAmbulanceRegistrationNumber()));
        aaCrew.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPersonnelName() != null ? c.getValue().getPersonnelName() : "Unassigned Crew"));
        aaStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAssignmentStatus().getDisplayName()));
        aaHospital.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDestinationHospitalName() != null ? c.getValue().getDestinationHospitalName() : "-"));
        aaTime.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getAssignedAt())));

        flReg.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRegistrationNumber()));
        flType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAmbulanceType().getDisplayName()));
        flZone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOperationalZone().getDisplayName()));
        flStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getOperationalStatus()));
        flStatus.setCellFactory(UiHelpers.ambulanceStatusCellFactory());
        flCrew.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAssignedPersonnelName() != null
                        ? c.getValue().getAssignedPersonnelName() + " (" + c.getValue().getAssignedPersonnelEmployeeCode() + ")"
                        : "Unassigned"));
        flNotes.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNotes() != null ? c.getValue().getNotes() : "-"));

        rwName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserFullName()));
        rwPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserPhone()));
        rwLevel.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getRiskLevel()));
        rwLevel.setCellFactory(UiHelpers.riskCellFactory());
        rwCount.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getConfirmedMisuseCount()).asObject());
        rwReason.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getRestrictionReason() != null ? c.getValue().getRestrictionReason() : "-"));

        rcCaseId.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getCaseId()).asObject());
        rcFrom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFromStatus() != null ? c.getValue().getFromStatus() : "-"));
        rcTo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getToStatus()));
        rcBy.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangedByName()));
        rcNote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangeNote()));
        rcTime.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getChangedAt())));

        severityCombo.getItems().setAll(SeverityLevel.values());
        severityCombo.setConverter(new StringConverter<>() {
            @Override public String toString(SeverityLevel s) { return s == null ? "" : s.getDisplayText(); }
            @Override public SeverityLevel fromString(String s) { return null; }
        });

        queueTable.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> {
            operationsMapPane.setSelectedCaseId(nv != null ? nv.getCaseId() : null);
            bindSelectedCase(nv);
        });
        activeAssignmentsTable.getSelectionModel().selectedItemProperty()
                .addListener((o, ov, nv) -> bindSelectedAssignment(nv));
        fleetTable.getSelectionModel().selectedItemProperty()
                .addListener((o, ov, nv) -> bindSelectedFleetAmbulance(nv));
        availableAmbulanceCombo.valueProperty().addListener((o, ov, nv) -> {
            updateSelectedCrewPreview(nv);
            previewSelectedRoute();
        });
    }

    @Override
    public void initWorkspace(AppContext context, MainShellController shell) {
        this.context = context;
        this.shell = shell;
        applyCommandViewMode(CommandViewMode.SPLIT);
        updateFleetViewMode(true);
    }

    @Override
    public List<NavSection> getNavigationSections() {
        return List.of(
                new NavSection(SEC_QUEUE, "Operations Command", IconKind.DASHBOARD),
                new NavSection(SEC_ASSIGNMENTS, "Active Missions & Reassign", IconKind.AMBULANCE),
                new NavSection(SEC_FLEET, "Fleet & Readiness", IconKind.HOSPITAL),
                new NavSection(SEC_ANALYTICS, "Operations Analytics", IconKind.CHART),
                new NavSection(SEC_MONITORING, "Risk & Activity Log", IconKind.SHIELD)
        );
    }

    @Override
    public void showSection(String sectionKey) {
        queueSection.setVisible(SEC_QUEUE.equals(sectionKey));
        queueSection.setManaged(SEC_QUEUE.equals(sectionKey));
        assignmentsSection.setVisible(SEC_ASSIGNMENTS.equals(sectionKey));
        assignmentsSection.setManaged(SEC_ASSIGNMENTS.equals(sectionKey));
        fleetSection.setVisible(SEC_FLEET.equals(sectionKey));
        fleetSection.setManaged(SEC_FLEET.equals(sectionKey));
        analyticsSection.setVisible(SEC_ANALYTICS.equals(sectionKey));
        analyticsSection.setManaged(SEC_ANALYTICS.equals(sectionKey));
        monitoringSection.setVisible(SEC_MONITORING.equals(sectionKey));
        monitoringSection.setManaged(SEC_MONITORING.equals(sectionKey));
    }

    @FXML private void handleViewSplit() { applyCommandViewMode(CommandViewMode.SPLIT); }
    @FXML private void handleViewQueue() { applyCommandViewMode(CommandViewMode.QUEUE_FOCUS); }
    @FXML private void handleViewMap() { applyCommandViewMode(CommandViewMode.MAP_FOCUS); }

    private void applyCommandViewMode(CommandViewMode mode) {
        this.currentViewMode = mode;
        queueMapSplit.getItems().clear();
        switch (mode) {
            case SPLIT -> {
                queueMapSplit.getItems().addAll(queuePanel, mapPanelContainer);
                queueMapSplit.setDividerPositions(0.49);
            }
            case QUEUE_FOCUS -> queueMapSplit.getItems().add(queuePanel);
            case MAP_FOCUS -> queueMapSplit.getItems().add(mapPanelContainer);
        }
        setViewBtnState(viewSplitBtn, mode == CommandViewMode.SPLIT);
        setViewBtnState(viewQueueBtn, mode == CommandViewMode.QUEUE_FOCUS);
        setViewBtnState(viewMapBtn, mode == CommandViewMode.MAP_FOCUS);
    }

    private void setViewBtnState(Button btn, boolean active) {
        btn.getStyleClass().removeAll("seg-btn-active", "btn-view-active", "btn-secondary", "btn-compact");
        if (!btn.getStyleClass().contains("seg-btn")) {
            btn.getStyleClass().add("seg-btn");
        }
        if (active) {
            btn.getStyleClass().add("seg-btn-active");
        }
    }

    @FXML
    private void handleViewAllActivity() {
        if (shell != null) {
            shell.selectSection(SEC_MONITORING);
        }
    }

    @FXML
    private void handleFleetCardsView() {
        updateFleetViewMode(true);
    }

    @FXML
    private void handleFleetTableView() {
        updateFleetViewMode(false);
    }

    private void updateFleetViewMode(boolean cards) {
        this.fleetCardsMode = cards;
        fleetCardsScroll.setVisible(cards);
        fleetCardsScroll.setManaged(cards);
        fleetTableWrap.setVisible(!cards);
        fleetTableWrap.setManaged(!cards);
        fleetCardsBtn.getStyleClass().remove("seg-btn-active");
        fleetTableBtn.getStyleClass().remove("seg-btn-active");
        if (cards) {
            fleetCardsBtn.getStyleClass().add("seg-btn-active");
        } else {
            fleetTableBtn.getStyleClass().add("seg-btn-active");
        }
    }

    @Override
    public void refreshData() {
        shell.setGlobalLoading(true);
        EmergencyCase previouslySelected = queueTable.getSelectionModel().getSelectedItem();
        long selectedId = previouslySelected != null ? previouslySelected.getCaseId() : -1L;

        AsyncTaskRunner.run(
                () -> new DispatcherSnapshot(
                        context.getEmergencyPriorityService().getPrioritizedPendingQueue(),
                        context.getEmergencyPriorityService().getAllActiveCases(),
                        context.getEmergencyPriorityService().getAllCases(),
                        context.getAmbulanceService().listAvailableAmbulances(),
                        context.getAmbulanceService().listAllAmbulances(true),
                        context.getDispatchService().getActiveAssignments(),
                        context.getHospitalService().listHospitals(true),
                        context.getAccountRiskService().listMonitoredAccounts(),
                        context.getEmergencyService().getRecentStatusChanges(30),
                        context.getRouteOptimizationService().listNodes(),
                        context.getRouteOptimizationService().listEdges(),
                        context.getReportService().getOperationalSummary()
                ),
                snap -> applySnapshot(snap, selectedId),
                err -> UiHelpers.showError(opsBanner, err),
                () -> shell.setGlobalLoading(false)
        );
    }

    private void applySnapshot(DispatcherSnapshot snap, long previouslySelectedCaseId) {
        this.cachedPendingCases = snap.pendingQueue();
        this.cachedActiveCases = snap.activeCases();
        this.cachedAllCases = snap.allCases();
        this.cachedActiveAssignments = snap.activeAssignments();
        this.cachedFleet = snap.fleet();

        long criticalPending = snap.pendingQueue().stream().filter(c -> c.getSeverityLevel() == 5).count();
        long unavailableCount = snap.pendingQueue().stream().filter(c -> c.getCaseStatus() == CaseStatus.UNAVAILABLE).count();
        long oosCount = snap.fleet().stream().filter(a -> a.getOperationalStatus() == AmbulanceStatus.OUT_OF_SERVICE).count();
        long busyCount = snap.fleet().size() - snap.availableAmbulances().size() - oosCount;

        allPendingLabel.setText(String.valueOf(snap.pendingQueue().size()));
        cmdWaitingChip.setText(snap.pendingQueue().size() + " waiting");
        cmdWaitingChip.getStyleClass().setAll(snap.pendingQueue().isEmpty() ? "chip-green" : "chip-amber");
        criticalPendingLabel.setText(criticalPending + " Critical (Sev 5) \u00B7 Priority Queue");
        activeAssignLabel.setText(String.valueOf(snap.activeAssignments().size()));
        availableAmbLabel.setText(String.valueOf(snap.availableAmbulances().size()) + " / " + snap.fleet().size());
        fleetBreakdownLabel.setText(snap.availableAmbulances().size() + " avail \u00B7 "
                + Math.max(0, busyCount) + " busy \u00B7 " + oosCount + " OOS");
        resolvedTodayLabel.setText(String.valueOf(snap.report().getCompletedCases()));
        unavailableLabel.setText(unavailableCount + " marked unavailable \u00B7 "
                + snap.report().getResolvedTodayCases() + " resolved today");

        // Active Missions KPIs
        long awaitingCrew = snap.activeAssignments().stream()
                .filter(a -> a.getAssignmentStatus() == AssignmentStatus.ASSIGNED
                        || a.getAssignmentStatus() == AssignmentStatus.ACKNOWLEDGED
                        || a.getAssignmentStatus() == AssignmentStatus.EN_ROUTE)
                .count();
        missActiveCountLabel.setText(String.valueOf(snap.activeAssignments().size()));
        missAwaitingCrewLabel.setText(String.valueOf(awaitingCrew));
        missReplacementReadyLabel.setText(String.valueOf(snap.availableAmbulances().size()));

        // Fleet KPIs
        flTotalCountLabel.setText(String.valueOf(snap.fleet().size()));
        flAvailCountLabel.setText(String.valueOf(snap.availableAmbulances().size()));
        flBusyCountLabel.setText(String.valueOf(Math.max(0, busyCount)));
        flOosCountLabel.setText(String.valueOf(oosCount));

        // Analytics KPIs
        anTotalCasesLabel.setText(String.valueOf(snap.report().getTotalCases()));
        anSourceBreakLabel.setText(snap.report().getAppCases() + " app \u00B7 "
                + snap.report().getPhoneCases() + " hotline");
        anCompletedLabel.setText(String.valueOf(snap.report().getCompletedCases()));
        anActiveLabel.setText(String.valueOf(snap.report().getActiveCases()));
        anResolvedTodayLabel.setText(String.valueOf(snap.report().getResolvedTodayCases()));

        applyQueueFilter();
        applyAssignFilter();
        applyFleetFilter();

        operationsMapPane.setRoadNetwork(snap.nodes(), snap.edges());
        operationsMapPane.setOperationalData(snap.activeCases(), snap.fleet(),
                previouslySelectedCaseId > 0 ? previouslySelectedCaseId : null);

        availableAmbulanceCombo.getItems().setAll(snap.availableAmbulances());
        reassignAmbulanceCombo.getItems().setAll(snap.availableAmbulances());

        riskWarningsTable.getItems().setAll(snap.monitoredRisks());
        recentChangesTable.getItems().setAll(snap.recentChanges());
        if (!snap.recentChanges().isEmpty()) {
            CaseStatusHistory latest = snap.recentChanges().get(0);
            latestActivityLabel.setText(DateTimeUtil.format(latest.getChangedAt())
                    + "  \u00B7  Case #" + latest.getCaseId()
                    + "  \u00B7  " + (latest.getFromStatus() != null ? latest.getFromStatus() : "NEW")
                    + " \u2192 " + latest.getToStatus()
                    + "  \u00B7  " + latest.getChangedByName());
        } else {
            latestActivityLabel.setText("No recent case transitions logged yet.");
        }

        AnalyticsChartsFactory.populateCategoryChart(categoryChart, snap.report());
        AnalyticsChartsFactory.populateZoneChart(zoneChart, snap.report());
        AnalyticsChartsFactory.populateVolumeTrend(trendChart, snap.report());
        AnalyticsChartsFactory.populateStatusChart(statusChart, snap.report());

        List<String> notifs = new ArrayList<>();
        if (criticalPending > 0) {
            notifs.add("URGENT: " + criticalPending + " Severity-5 critical emergency awaiting dispatch.");
        }
        if (!snap.monitoredRisks().isEmpty()) {
            notifs.add("Risk Monitor: " + snap.monitoredRisks().size() + " account(s) carry Yellow/Red review flags.");
        }
        notifs.add("Fleet Status: " + snap.availableAmbulances().size() + " ambulances ready for immediate dispatch.");
        shell.setNotifications(notifs);

        if (previouslySelectedCaseId > 0) {
            queueTable.getItems().stream()
                    .filter(c -> c.getCaseId() == previouslySelectedCaseId)
                    .findFirst()
                    .ifPresent(c -> queueTable.getSelectionModel().select(c));
        } else if (!queueTable.getItems().isEmpty()) {
            queueTable.getSelectionModel().selectFirst();
        }
    }

    private void applyAssignFilter() {
        String q = assignSearchField.getText() == null ? "" : assignSearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<AmbulanceAssignment> filtered = cachedActiveAssignments.stream()
                .filter(a -> q.isEmpty()
                        || a.getCaseCode().toLowerCase(Locale.ROOT).contains(q)
                        || a.getAmbulanceRegistrationNumber().toLowerCase(Locale.ROOT).contains(q)
                        || (a.getPersonnelName() != null && a.getPersonnelName().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        activeAssignmentsTable.getItems().setAll(filtered);
        if (!filtered.isEmpty() && activeAssignmentsTable.getSelectionModel().getSelectedItem() == null) {
            activeAssignmentsTable.getSelectionModel().selectFirst();
        }
    }

    private void bindSelectedAssignment(AmbulanceAssignment a) {
        if (a == null) {
            selectedAssignHeader.setText("Select an active mission from the table.");
            reassignInspectorBox.setVisible(false);
            reassignInspectorBox.setManaged(false);
            return;
        }
        selectedAssignHeader.setText(a.getCaseCode() + " \u00B7 " + a.getAssignmentStatus().getDisplayName());
        selectedAssignUnitLabel.setText(a.getAmbulanceRegistrationNumber());
        selectedAssignCrewLabel.setText("Assigned Crew: " + (a.getPersonnelName() != null ? a.getPersonnelName() : "Unassigned"));
        selectedAssignHospitalLabel.setText("Destination: " + (a.getDestinationHospitalName() != null ? a.getDestinationHospitalName() : "Unspecified"));
        selectedAssignTimeLabel.setText("Assigned at " + DateTimeUtil.format(a.getAssignedAt()));
        reassignInspectorBox.setVisible(true);
        reassignInspectorBox.setManaged(true);
    }

    private void applyFleetFilter() {
        String zone = fleetZoneFilterCombo.getValue();
        String status = fleetStatusFilterCombo.getValue();
        String q = fleetSearchField.getText() == null ? "" : fleetSearchField.getText().trim().toLowerCase(Locale.ROOT);

        List<Ambulance> filtered = cachedFleet.stream()
                .filter(a -> zone == null || "All Zones".equals(zone)
                        || a.getOperationalZone().getDisplayName().equals(zone))
                .filter(a -> status == null || "All Statuses".equals(status)
                        || a.getOperationalStatus().getDisplayName().equalsIgnoreCase(status))
                .filter(a -> q.isEmpty()
                        || a.getRegistrationNumber().toLowerCase(Locale.ROOT).contains(q)
                        || a.getAmbulanceType().getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                        || (a.getAssignedPersonnelName() != null && a.getAssignedPersonnelName().toLowerCase(Locale.ROOT).contains(q))
                        || (a.getNotes() != null && a.getNotes().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        fleetTable.getItems().setAll(filtered);
        rebuildFleetCards(filtered);
        if (selectedFleetAmbulance != null) {
            Optional<Ambulance> match = filtered.stream()
                    .filter(a -> a.getAmbulanceId() == selectedFleetAmbulance.getAmbulanceId())
                    .findFirst();
            match.ifPresentOrElse(this::bindSelectedFleetAmbulance,
                    () -> bindSelectedFleetAmbulance(filtered.isEmpty() ? null : filtered.get(0)));
        } else if (!filtered.isEmpty()) {
            bindSelectedFleetAmbulance(filtered.get(0));
        } else {
            bindSelectedFleetAmbulance(null);
        }
    }

    private void rebuildFleetCards(List<Ambulance> items) {
        fleetCardsFlow.getChildren().clear();
        if (items.isEmpty()) {
            Label empty = UiHelpers.emptyPlaceholder("No ambulances match the current filters.");
            fleetCardsFlow.getChildren().add(empty);
            return;
        }
        long selectedId = selectedFleetAmbulance != null ? selectedFleetAmbulance.getAmbulanceId() : -1L;
        for (Ambulance amb : items) {
            VBox card = new VBox(8);
            card.setPrefWidth(255);
            card.setMinWidth(235);
            card.setMaxWidth(275);
            card.getStyleClass().add("fleet-card");
            if (amb.getAmbulanceId() == selectedId) {
                card.getStyleClass().add("fleet-card-selected");
            }

            HBox head = new HBox(8);
            head.setAlignment(Pos.CENTER_LEFT);
            StackPane unitIcon = IconFactory.statIcon(IconKind.AMBULANCE, "icon-teal");
            javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label statusPill = new Label(amb.getOperationalStatus().getDisplayName());
            String statusCls = switch (amb.getOperationalStatus()) {
                case AVAILABLE -> "chip-green";
                case OUT_OF_SERVICE -> "chip-amber";
                default -> "chip-blue";
            };
            statusPill.getStyleClass().add(statusCls);
            head.getChildren().addAll(unitIcon, spacer, statusPill);

            Label reg = new Label(amb.getRegistrationNumber());
            reg.getStyleClass().add("mono-id");
            Label type = new Label(amb.getAmbulanceType().getDisplayName());
            type.getStyleClass().add("sub-title");

            Label meta = new Label(amb.getOperationalZone().getDisplayName() + "  \u00B7  "
                    + (amb.getAssignedPersonnelName() != null ? amb.getAssignedPersonnelName() : "Unassigned"));
            meta.getStyleClass().add("muted-text");
            meta.setWrapText(true);

            Label note = new Label(amb.getNotes() != null && !amb.getNotes().isBlank() ? amb.getNotes() : "No equipment notes.");
            note.getStyleClass().add("faint-text");
            note.setWrapText(true);

            card.getChildren().addAll(head, reg, type, meta, note);
            card.setOnMouseClicked(e -> {
                fleetTable.getSelectionModel().select(amb);
                bindSelectedFleetAmbulance(amb);
                rebuildFleetCards(items);
            });
            fleetCardsFlow.getChildren().add(card);
        }
    }

    private void bindSelectedFleetAmbulance(Ambulance amb) {
        this.selectedFleetAmbulance = amb;
        if (amb == null) {
            selectedVehicleHeader.setText("Select an ambulance card or table row.");
            vehicleInspectorBox.setVisible(false);
            vehicleInspectorBox.setManaged(false);
            return;
        }
        selectedVehicleHeader.setText(amb.getRegistrationNumber() + " \u00B7 " + amb.getOperationalStatus().getDisplayName());
        selectedVehicleRegLabel.setText(amb.getRegistrationNumber());
        selectedVehicleTypeLabel.setText(amb.getAmbulanceType().getDisplayName());
        selectedVehicleZoneLabel.setText("Zone: " + amb.getOperationalZone().getDisplayName());
        selectedVehicleCrewLabel.setText("Crew: " + (amb.getAssignedPersonnelName() != null
                ? amb.getAssignedPersonnelName() + " (" + amb.getAssignedPersonnelEmployeeCode() + ")"
                : "Unassigned"));
        selectedVehicleNotesLabel.setText(amb.getNotes() != null && !amb.getNotes().isBlank()
                ? amb.getNotes() : "Standard medical readiness configuration.");
        boolean canToggle = amb.getOperationalStatus() == AmbulanceStatus.AVAILABLE
                || amb.getOperationalStatus() == AmbulanceStatus.OUT_OF_SERVICE;
        toggleOutOfServiceBtn.setDisable(!canToggle);
        toggleOutOfServiceBtn.setText(amb.getOperationalStatus() == AmbulanceStatus.OUT_OF_SERVICE
                ? "Return Vehicle to Available"
                : "Mark Out of Service");
        vehicleInspectorBox.setVisible(true);
        vehicleInspectorBox.setManaged(true);
    }

    private void applyQueueFilter() {
        String mode = caseFilterCombo.getValue();
        List<EmergencyCase> base = switch (mode != null ? mode : "") {
            case "All Active Cases" -> cachedActiveCases;
            case "Unavailable Only" -> cachedPendingCases.stream()
                    .filter(c -> c.getCaseStatus() == CaseStatus.UNAVAILABLE).toList();
            case "All Cases (History)" -> cachedAllCases;
            default -> cachedPendingCases;
        };
        String zoneChoice = zoneFilterCombo.getValue();
        String query = queueSearchField.getText() == null ? "" : queueSearchField.getText().trim().toLowerCase(Locale.ROOT);

        List<EmergencyCase> filtered = base.stream()
                .filter(c -> zoneChoice == null || "All Zones".equals(zoneChoice)
                        || c.getOperationalZone().getDisplayName().equals(zoneChoice))
                .filter(c -> query.isEmpty()
                        || c.getCaseCode().toLowerCase(Locale.ROOT).contains(query)
                        || c.getPatientName().toLowerCase(Locale.ROOT).contains(query)
                        || c.getCallerName().toLowerCase(Locale.ROOT).contains(query)
                        || c.getLocation().toLowerCase(Locale.ROOT).contains(query)
                        || c.getEmergencyCategory().getDisplayName().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        queueTable.getItems().setAll(filtered);
        queueCountChip.setText(filtered.size() + (filtered.size() == 1 ? " case" : " cases"));
    }

    private void updateSelectedCrewPreview(Ambulance amb) {
        if (amb == null) {
            selectedUnitCrewLabel.setText("Rostered crew details appear after unit selection.");
            return;
        }
        String crew = amb.getAssignedPersonnelName() != null
                ? amb.getAssignedPersonnelName() + " (" + amb.getAssignedPersonnelEmployeeCode() + ")"
                : "No crew rostered (still dispatchable)";
        selectedUnitCrewLabel.setText("Crew: " + crew + "  \u00B7  Zone: " + amb.getOperationalZone().getDisplayName());
    }

    private void bindSelectedCase(EmergencyCase ec) {
        if (ec == null) {
            selectedCaseHeader.setText("Select an emergency case from the queue or map.");
            caseActionPane.setVisible(false);
            caseActionPane.setManaged(false);
            operationsMapPane.setRouteSteps(List.of());
            UiHelpers.clearBanner(riskWarningBanner);
            return;
        }
        selectedCaseHeader.setText(ec.getCaseCode() + " \u00B7 " + ec.getEmergencyCategory().getDisplayName()
                + " \u00B7 " + ec.getOperationalZone().getDisplayName()
                + " [" + ec.getCaseStatus().getDisplayName() + "]");
        caseLocationLabel.setText("Location: " + ec.getLocation() + "  |  Landmark: " + ec.getLandmark());
        caseCallerLabel.setText("Source: " + ec.getSourceType() + "  |  Caller: " + ec.getCallerName()
                + " (" + ec.getCallerPhone() + ")  |  Patient: " + ec.getPatientName()
                + (ec.getPatientAge() != null ? ", Age " + ec.getPatientAge() : ""));
        caseConditionLabel.setText("Condition: " + ec.getConditionDescription());
        selectedCaseHospitalLabel.setText("Destination Hospital: "
                + (ec.getDestinationHospitalName() != null
                        ? ec.getDestinationHospitalName() + " (selected by user/caller)"
                        : "Not specified by user/caller"));

        RiskLevel risk = ec.getRequesterRiskLevel();
        if (risk == RiskLevel.RED || risk == RiskLevel.SUSPENDED) {
            UiHelpers.showErrorMessage(riskWarningBanner,
                    "RISK WARNING (" + risk.name() + "): Account has prior confirmed misuse history. "
                    + "Evaluate medical urgency independently; do not auto-reject.");
        } else if (risk == RiskLevel.YELLOW || ec.isSuspiciousFlagged()) {
            UiHelpers.showWarning(riskWarningBanner,
                    "ATTENTION: " + (ec.isSuspiciousFlagged()
                            ? "Flagged suspicious (" + ec.getSuspiciousFlagReason() + ")"
                            : "Account under pending misuse review."));
        } else {
            UiHelpers.clearBanner(riskWarningBanner);
        }

        severityCombo.setValue(SeverityLevel.fromLevel(ec.getSeverityLevel()));
        boolean terminal = ec.getCaseStatus().isTerminal();
        boolean dispatchable = ec.getCaseStatus().isEligibleForDispatch();
        beginReviewBtn.setDisable(ec.getCaseStatus() != CaseStatus.SUBMITTED && ec.getCaseStatus() != CaseStatus.UNAVAILABLE);
        markUnavailableBtn.setDisable(ec.getCaseStatus() != CaseStatus.SUBMITTED && ec.getCaseStatus() != CaseStatus.UNDER_REVIEW);
        closeCompletedBtn.setDisable(ec.getCaseStatus() != CaseStatus.HOSPITAL_ARRIVAL);
        flagSuspiciousBtn.setDisable(ec.isSuspiciousFlagged() || terminal);
        updateSeverityBtn.setDisable(terminal);
        recommendRouteBtn.setDisable(!dispatchable || availableAmbulanceCombo.getItems().isEmpty());
        assignButton.setDisable(!dispatchable || availableAmbulanceCombo.getItems().isEmpty());
        routeSummaryLabel.setText("Computing shortest path via Dijkstra...");
        operationsMapPane.setRouteSteps(List.of());

        caseActionPane.setVisible(true);
        caseActionPane.setManaged(true);

        AsyncTaskRunner.run(
                () -> context.getEmergencyService().getCaseHistory(ec.getCaseId()),
                items -> caseHistoryTable.getItems().setAll(items),
                err -> UiHelpers.showError(opsBanner, err),
                null
        );
        loadCaseRouteInfo(ec, dispatchable);
    }

    private void loadCaseRouteInfo(EmergencyCase ec, boolean dispatchable) {
        if (context == null) return;
        if (dispatchable) {
            Long hospId = ec.getDestinationHospitalId();
            AsyncTaskRunner.run(
                    () -> context.getRouteOptimizationService().recommendNearestAmbulances(ec.getCaseId(), hospId),
                    recs -> {
                        EmergencyCase current = queueTable.getSelectionModel().getSelectedItem();
                        if (current == null || current.getCaseId() != ec.getCaseId()) return;
                        if (recs.isEmpty()) {
                            routeSummaryLabel.setText("No available ambulance route found right now.");
                        } else {
                            RouteOptimizationService.AmbulanceRecommendation top = recs.get(0);
                            routeSummaryLabel.setText(formatRecommendationText("Best (Dijkstra)", top));
                            operationsMapPane.setRouteSteps(top.plan().steps());
                        }
                    },
                    err -> routeSummaryLabel.setText("Route preview unavailable: " + err.getMessage()),
                    null
            );
        } else {
            AsyncTaskRunner.run(
                    () -> {
                        List<AmbulanceAssignment> assigns = context.getDispatchService().getAssignmentsForCase(ec.getCaseId());
                        if (assigns.isEmpty()) return Optional.<DispatchRoute>empty();
                        return context.getRouteOptimizationService()
                                .getPersistedRouteForAssignment(assigns.get(0).getAssignmentId());
                    },
                    routeOpt -> {
                        EmergencyCase current = queueTable.getSelectionModel().getSelectedItem();
                        if (current == null || current.getCaseId() != ec.getCaseId()) return;
                        if (routeOpt.isPresent()) {
                            DispatchRoute r = routeOpt.get();
                            routeSummaryLabel.setText(String.format(Locale.ROOT,
                                    "Saved Route: %.2f km, %.1f min | Path: %s",
                                    r.getTotalDistanceKm(), r.getEstimatedMinutes(), r.formatPathSummary()));
                            operationsMapPane.setRouteSteps(r.getSteps());
                        } else {
                            routeSummaryLabel.setText("No route persisted for this case.");
                        }
                    },
                    err -> routeSummaryLabel.setText("Saved route lookup skipped."),
                    null
            );
        }
    }

    private void previewSelectedRoute() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        Ambulance amb = availableAmbulanceCombo.getValue();
        if (context == null || ec == null || amb == null || !ec.getCaseStatus().isEligibleForDispatch()) {
            return;
        }
        Long hospId = ec.getDestinationHospitalId();
        AsyncTaskRunner.run(
                () -> context.getRouteOptimizationService().planRoutePreview(ec.getCaseId(), amb.getAmbulanceId(), hospId),
                plan -> {
                    EmergencyCase current = queueTable.getSelectionModel().getSelectedItem();
                    if (current == null || current.getCaseId() != ec.getCaseId()) return;
                    routeSummaryLabel.setText(String.format(Locale.ROOT,
                            "Selected (%s): To scene %.2f km (%.1f min) | Total %.2f km (%.1f min) | Path: %s",
                            amb.getRegistrationNumber(),
                            plan.toSceneDistanceKm(), plan.toSceneMinutes(),
                            plan.route().getTotalDistanceKm(), plan.route().getEstimatedMinutes(),
                            plan.formatStepPath()));
                    operationsMapPane.setRouteSteps(plan.steps());
                },
                err -> routeSummaryLabel.setText("Selected route error: " + err.getMessage()),
                null
        );
    }

    @FXML
    private void handleRecommendRoute() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        if (ec == null || context == null) return;
        Long hospId = ec.getDestinationHospitalId();
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> context.getRouteOptimizationService().recommendNearestAmbulances(ec.getCaseId(), hospId),
                recs -> {
                    if (recs.isEmpty()) {
                        UiHelpers.showWarning(opsBanner, "No available ambulance with a passable road route found.");
                        return;
                    }
                    RouteOptimizationService.AmbulanceRecommendation best = recs.get(0);
                    availableAmbulanceCombo.getItems().stream()
                            .filter(a -> a.getAmbulanceId() == best.ambulance().getAmbulanceId())
                            .findFirst()
                            .ifPresent(availableAmbulanceCombo::setValue);
                    routeSummaryLabel.setText(formatRecommendationText("Best (Dijkstra)", best));
                    operationsMapPane.setRouteSteps(best.plan().steps());
                    UiHelpers.showSuccess(opsBanner, "Recommended shortest-path unit " + best.ambulance().getRegistrationNumber() + ".");
                },
                err -> UiHelpers.showError(opsBanner, err),
                () -> shell.setGlobalLoading(false)
        );
    }

    private String formatRecommendationText(String prefix, RouteOptimizationService.AmbulanceRecommendation rec) {
        String hospName = rec.recommendedHospital() != null ? rec.recommendedHospital().getHospitalName() : "None";
        return String.format(Locale.ROOT,
                "%s: %s -> %s | To scene %.2f km (%.1f min) | Total %.2f km (%.1f min) | Path: %s",
                prefix,
                rec.ambulance().getRegistrationNumber(),
                hospName,
                rec.plan().toSceneDistanceKm(),
                rec.plan().toSceneMinutes(),
                rec.plan().route().getTotalDistanceKm(),
                rec.plan().route().getEstimatedMinutes(),
                rec.plan().formatStepPath());
    }

    @FXML
    private void handleBeginReview() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        if (ec == null) return;
        runAction(opsBanner, () -> context.getEmergencyService().beginReview(ec.getCaseId()),
                "Case " + ec.getCaseCode() + " moved to Under Review.");
    }

    @FXML
    private void handleMarkUnavailable() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        if (ec == null) return;
        Optional<String> reason = UiHelpers.promptRequiredReason(
                "Mark Ambulance Unavailable",
                "Mark " + ec.getCaseCode() + " as Unavailable?",
                "Reason (e.g. All Mirpur ALS units dispatched):");
        reason.ifPresent(r -> runAction(opsBanner,
                () -> context.getEmergencyService().markUnavailable(ec.getCaseId(), r),
                "Case " + ec.getCaseCode() + " marked Unavailable."));
    }

    @FXML
    private void handleCloseCompleted() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        if (ec == null) return;
        if (!UiHelpers.confirmAction("Close Completed Case", "Confirm final completion of " + ec.getCaseCode() + "?")) {
            return;
        }
        runAction(opsBanner,
                () -> context.getEmergencyService().closeCompletedCase(ec.getCaseId(), "Dispatcher verified handover"),
                "Case " + ec.getCaseCode() + " completed and archived.");
    }

    @FXML
    private void handleFlagSuspicious() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        if (ec == null) return;
        Optional<String> reason = UiHelpers.promptRequiredReason(
                "Flag Suspicious Activity",
                "Flag " + ec.getCaseCode() + " for Admin investigation?",
                "Suspicious indicator / observation:");
        reason.ifPresent(r -> runAction(opsBanner,
                () -> context.getAccountRiskService().flagSuspiciousCase(ec.getCaseId(), r),
                "Case " + ec.getCaseCode() + " flagged for review."));
    }

    @FXML
    private void handleUpdateSeverity() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        if (ec == null || severityCombo.getValue() == null) return;
        int target = severityCombo.getValue().getLevel();
        String note = severityNoteField.getText();
        runAction(opsBanner,
                () -> context.getEmergencyPriorityService().adjustOperationalSeverity(ec.getCaseId(), target, note),
                "Severity updated to " + target + " for " + ec.getCaseCode() + ".",
                severityNoteField::clear);
    }

    @FXML
    private void handleAssignAmbulance() {
        EmergencyCase ec = queueTable.getSelectionModel().getSelectedItem();
        Ambulance amb = availableAmbulanceCombo.getValue();
        if (ec == null || amb == null) {
            UiHelpers.showWarning(opsBanner, "Select both an eligible case and an available ambulance.");
            return;
        }
        Long hospitalId = ec.getDestinationHospitalId();
        String hospText = ec.getDestinationHospitalName() != null
                ? ec.getDestinationHospitalName()
                : "Not specified by user/caller";
        if (!UiHelpers.confirmAction("Confirm Ambulance Dispatch",
                "Dispatch " + amb.getRegistrationNumber() + " to " + ec.getCaseCode()
                + " (" + ec.getPatientName() + " at " + ec.getLocation() + ")?\nDestination Hospital: " + hospText)) {
            return;
        }
        String notes = dispatchNoteField.getText();
        runAction(opsBanner,
                () -> context.getDispatchService().assignAmbulance(ec.getCaseId(), amb.getAmbulanceId(), hospitalId, notes),
                "Dispatched " + amb.getRegistrationNumber() + " to " + ec.getCaseCode() + ".",
                dispatchNoteField::clear);
    }

    @FXML
    private void handleReassignAmbulance() {
        AmbulanceAssignment selected = activeAssignmentsTable.getSelectionModel().getSelectedItem();
        Ambulance replacement = reassignAmbulanceCombo.getValue();
        if (selected == null || replacement == null) {
            UiHelpers.showWarning(assignBanner, "Select an active assignment and a replacement available ambulance.");
            return;
        }
        if (!UiHelpers.confirmAction("Confirm Ambulance Reassignment",
                "Reassign " + selected.getCaseCode() + " from " + selected.getAmbulanceRegistrationNumber()
                + " to " + replacement.getRegistrationNumber() + "?")) {
            return;
        }
        String reason = reassignReasonField.getText();
        runAction(assignBanner,
                () -> context.getDispatchService().reassignAmbulance(selected.getCaseId(), replacement.getAmbulanceId(), null, reason),
                "Reassigned " + selected.getCaseCode() + " to " + replacement.getRegistrationNumber() + ".",
                reassignReasonField::clear);
    }

    @FXML
    private void handleToggleMaintenance() {
        Ambulance amb = selectedFleetAmbulance != null
                ? selectedFleetAmbulance
                : fleetTable.getSelectionModel().getSelectedItem();
        if (amb == null) {
            UiHelpers.showWarning(fleetBanner, "Select an ambulance first.");
            return;
        }
        boolean makeOutOfService = amb.getOperationalStatus() != AmbulanceStatus.OUT_OF_SERVICE;
        Optional<String> reason = UiHelpers.promptRequiredReason(
                "Fleet Maintenance Status",
                (makeOutOfService ? "Take " : "Return ") + amb.getRegistrationNumber()
                        + (makeOutOfService ? " Out of Service?" : " to Available?"),
                "Reason:");
        reason.ifPresent(r -> runAction(fleetBanner,
                () -> context.getAmbulanceService().toggleMaintenanceStatus(amb.getAmbulanceId(), makeOutOfService, r),
                "Updated " + amb.getRegistrationNumber() + " status."));
    }

    private void runAction(Label targetBanner, Runnable work, String successMsg) {
        runAction(targetBanner, work, successMsg, null);
    }

    private void runAction(Label targetBanner, Runnable work, String successMsg, Runnable onSuccessClear) {
        UiHelpers.clearBanner(targetBanner);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.runVoid(
                work,
                () -> {
                    if (onSuccessClear != null) {
                        onSuccessClear.run();
                    }
                    UiHelpers.showSuccess(targetBanner, successMsg);
                    refreshData();
                },
                err -> {
                    UiHelpers.showError(targetBanner, err);
                    refreshData();
                },
                () -> shell.setGlobalLoading(false)
        );
    }

    private record DispatcherSnapshot(
            List<EmergencyCase> pendingQueue,
            List<EmergencyCase> activeCases,
            List<EmergencyCase> allCases,
            List<Ambulance> availableAmbulances,
            List<Ambulance> fleet,
            List<AmbulanceAssignment> activeAssignments,
            List<Hospital> hospitals,
            List<AccountRisk> monitoredRisks,
            List<CaseStatusHistory> recentChanges,
            List<RoadNode> nodes,
            List<RoadEdge> edges,
            ReportSummary report
    ) {}
}
