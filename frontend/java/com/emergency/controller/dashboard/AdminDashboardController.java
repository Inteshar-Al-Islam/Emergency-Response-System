package com.emergency.controller.dashboard;

import com.emergency.config.AppContext;
import com.emergency.controller.common.MainShellController;
import com.emergency.controller.common.UiHelpers;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulancePersonnel;
import com.emergency.model.entity.AuditLog;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.MisuseRecord;
import com.emergency.model.entity.ReportSummary;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.HospitalType;
import com.emergency.model.enums.MisuseDecision;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.QualificationLevel;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.RoleType;
import com.emergency.model.enums.SeverityLevel;
import com.emergency.ui.AnalyticsChartsFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.util.AsyncTaskRunner;
import com.emergency.util.DateTimeUtil;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class AdminDashboardController implements RoleViewController {

    private static final String SEC_REPORTS = "reports";
    private static final String SEC_USERS = "users";
    private static final String SEC_FLEET = "fleet";
    private static final String SEC_HOSPITALS = "hospitals";
    private static final String SEC_RISK = "risk";
    private static final String SEC_AUDIT = "audit";

    @FXML private ScrollPane reportsSection;
    @FXML private VBox usersSection;
    @FXML private VBox fleetSection;
    @FXML private VBox hospitalsSection;
    @FXML private VBox riskSection;
    @FXML private VBox auditSection;
    @FXML private Label selectedAccountInfoLabel;
    @FXML private Label auditInspectorActionLabel;
    @FXML private VBox auditInspectorBox;
    @FXML private Label auditInspectorEntityLabel;
    @FXML private Label auditInspectorActorLabel;
    @FXML private Label auditInspectorTimeLabel;
    @FXML private Label auditInspectorOldLabel;
    @FXML private Label auditInspectorNewLabel;
    @FXML private Label auditInspectorDetailsLabel;

    @FXML private Label adminBanner;
    @FXML private Label repTotalUsersLabel;
    @FXML private Label repActiveUsersLabel;
    @FXML private Label repSuspendedUsersLabel;
    @FXML private Label repReviewQueueLabel;
    @FXML private Label repTotalCasesLabel;
    @FXML private Label repActiveCompletedLabel;
    @FXML private Label repFleetLabel;
    @FXML private Label repRiskLabel;
    @FXML private VBox adminCatChartHost;
    @FXML private VBox adminTrendChartHost;
    @FXML private VBox adminZoneChartHost;
    @FXML private VBox adminStatusChartHost;
    @FXML private TableView<Map.Entry<OperationalZone, Integer>> zoneReportTable;
    @FXML private TableColumn<Map.Entry<OperationalZone, Integer>, String> zrZone;
    @FXML private TableColumn<Map.Entry<OperationalZone, Integer>, Integer> zrCount;
    @FXML private TableView<Map.Entry<Integer, Integer>> severityReportTable;
    @FXML private TableColumn<Map.Entry<Integer, Integer>, String> srLevel;
    @FXML private TableColumn<Map.Entry<Integer, Integer>, Integer> srCount;

    @FXML private TextField userSearchField;
    @FXML private ComboBox<String> userRoleFilterCombo;
    @FXML private ComboBox<String> userStatusFilterCombo;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> uName;
    @FXML private TableColumn<User, String> uPhone;
    @FXML private TableColumn<User, String> uEmail;
    @FXML private TableColumn<User, String> uRole;
    @FXML private TableColumn<User, String> uStatus;
    @FXML private Label userFormBanner;
    @FXML private ComboBox<RoleType> staffRoleCombo;
    @FXML private TextField staffNameField;
    @FXML private TextField staffPhoneField;
    @FXML private TextField staffEmailField;
    @FXML private PasswordField staffPasswordField;
    @FXML private VBox crewFieldsBox;
    @FXML private TextField staffEmpCodeField;
    @FXML private ComboBox<QualificationLevel> staffQualCombo;
    @FXML private Button createStaffBtn;

    @FXML private TextField fleetSearchField;
    @FXML private TableView<Ambulance> fleetTable;
    @FXML private TableColumn<Ambulance, String> fReg;
    @FXML private TableColumn<Ambulance, String> fType;
    @FXML private TableColumn<Ambulance, String> fZone;
    @FXML private TableColumn<Ambulance, AmbulanceStatus> fStatus;
    @FXML private TableColumn<Ambulance, String> fCrew;
    @FXML private TableColumn<Ambulance, String> fNotes;
    @FXML private TableColumn<Ambulance, String> fActive;
    @FXML private Label fleetFormBanner;
    @FXML private TextField ambRegField;
    @FXML private ComboBox<AmbulanceType> ambTypeCombo;
    @FXML private ComboBox<OperationalZone> ambZoneCombo;
    @FXML private ComboBox<AmbulancePersonnel> ambCrewCombo;
    @FXML private ComboBox<AmbulanceStatus> ambStatusCombo;
    @FXML private TextField ambNotesField;
    @FXML private CheckBox ambActiveCheck;
    @FXML private Button updateAmbBtn;

    @FXML private TextField hospSearchField;
    @FXML private TableView<Hospital> hospitalsTable;
    @FXML private TableColumn<Hospital, String> hName;
    @FXML private TableColumn<Hospital, String> hZone;
    @FXML private TableColumn<Hospital, String> hType;
    @FXML private TableColumn<Hospital, String> hPhone;
    @FXML private TableColumn<Hospital, String> hActive;
    @FXML private Label hospitalFormBanner;
    @FXML private TextField hospNameField;
    @FXML private ComboBox<OperationalZone> hospZoneCombo;
    @FXML private ComboBox<HospitalType> hospTypeCombo;
    @FXML private TextField hospPhoneField;
    @FXML private TextField hospAddressField;
    @FXML private CheckBox hospActiveCheck;
    @FXML private Button updateHospBtn;

    @FXML private TableView<AccountRisk> riskTable;
    @FXML private TableColumn<AccountRisk, String> rUser;
    @FXML private TableColumn<AccountRisk, String> rPhone;
    @FXML private TableColumn<AccountRisk, RiskLevel> rLevel;
    @FXML private TableColumn<AccountRisk, Integer> rConf;
    @FXML private TableColumn<AccountRisk, String> rRev;
    @FXML private TableColumn<AccountRisk, String> rReason;
    @FXML private Button reactivateAppBtn;

    @FXML private TableView<MisuseRecord> misuseTable;
    @FXML private TableColumn<MisuseRecord, String> mUser;
    @FXML private TableColumn<MisuseRecord, String> mCase;
    @FXML private TableColumn<MisuseRecord, String> mReason;
    @FXML private TableColumn<MisuseRecord, String> mDecision;
    @FXML private TableColumn<MisuseRecord, String> mReviewer;

    @FXML private Label riskFormBanner;
    @FXML private Label riskTargetLabel;
    @FXML private ComboBox<MisuseDecision> misuseDecisionCombo;
    @FXML private TextField misuseReasonField;
    @FXML private TextArea misuseEvidenceArea;
    @FXML private Button submitDecisionBtn;

    @FXML private TextField auditSearchField;
    @FXML private TableView<AuditLog> auditTable;
    @FXML private TableColumn<AuditLog, String> alTime;
    @FXML private TableColumn<AuditLog, String> alActor;
    @FXML private TableColumn<AuditLog, String> alAction;
    @FXML private TableColumn<AuditLog, String> alEntity;
    @FXML private TableColumn<AuditLog, String> alOld;
    @FXML private TableColumn<AuditLog, String> alNew;
    @FXML private TableColumn<AuditLog, String> alDetails;

    private BarChart<String, Number> catChart;
    private LineChart<String, Number> trendChart;
    private BarChart<String, Number> zoneChart;
    private BarChart<String, Number> statusChart;

    private AppContext context;
    private MainShellController shell;
    private Long selectedRiskUserId;
    private Long selectedMisuseId;
    private Long selectedMisuseCaseId;

    private List<User> cachedUsers = List.of();
    private List<Ambulance> cachedAmbulances = List.of();
    private List<Hospital> cachedHospitals = List.of();
    private List<AuditLog> cachedAuditLogs = List.of();

    @FXML
    public void initialize() {
        catChart = AnalyticsChartsFactory.createCategoryChart();
        trendChart = AnalyticsChartsFactory.createVolumeTrendChart();
        zoneChart = AnalyticsChartsFactory.createZoneChart();
        statusChart = AnalyticsChartsFactory.createStatusChart();
        adminCatChartHost.getChildren().add(catChart);
        adminTrendChartHost.getChildren().add(trendChart);
        adminZoneChartHost.getChildren().add(zoneChart);
        adminStatusChartHost.getChildren().add(statusChart);

        zrZone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getKey().getDisplayName()));
        zrCount.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getValue()).asObject());
        srLevel.setCellValueFactory(c -> new SimpleStringProperty(SeverityLevel.fromLevel(c.getValue().getKey()).getDisplayText()));
        srCount.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getValue()).asObject());

        userRoleFilterCombo.getItems().add("All Roles");
        for (RoleType rt : RoleType.values()) {
            userRoleFilterCombo.getItems().add(rt.getDisplayName());
        }
        userRoleFilterCombo.setValue("All Roles");
        userStatusFilterCombo.getItems().setAll("All Statuses", "Active", "Suspended", "Deactivated");
        userStatusFilterCombo.setValue("All Statuses");

        userSearchField.textProperty().addListener((o, ov, nv) -> applyUserFilters());
        userRoleFilterCombo.valueProperty().addListener((o, ov, nv) -> applyUserFilters());
        userStatusFilterCombo.valueProperty().addListener((o, ov, nv) -> applyUserFilters());
        fleetSearchField.textProperty().addListener((o, ov, nv) -> applyFleetFilter());
        hospSearchField.textProperty().addListener((o, ov, nv) -> applyHospitalFilter());
        auditSearchField.textProperty().addListener((o, ov, nv) -> applyAuditFilter());

        uName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        uPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        uEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail() != null ? c.getValue().getEmail() : "-"));
        uRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoleType().getDisplayName()));
        uStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAccountStatus().getDisplayName()));

        staffRoleCombo.getItems().setAll(RoleType.CALL_OPERATOR, RoleType.DISPATCHER, RoleType.AMBULANCE_PERSONNEL, RoleType.ADMIN);
        staffRoleCombo.setValue(RoleType.CALL_OPERATOR);
        staffQualCombo.getItems().setAll(QualificationLevel.values());
        staffQualCombo.setValue(QualificationLevel.PARAMEDIC);
        staffRoleCombo.valueProperty().addListener((o, ov, nv) -> {
            boolean isCrew = nv == RoleType.AMBULANCE_PERSONNEL;
            crewFieldsBox.setVisible(isCrew);
            crewFieldsBox.setManaged(isCrew);
        });

        fReg.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRegistrationNumber()));
        fType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAmbulanceType().getDisplayName()));
        fZone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOperationalZone().getDisplayName()));
        fStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getOperationalStatus()));
        fStatus.setCellFactory(UiHelpers.ambulanceStatusCellFactory());
        fCrew.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAssignedPersonnelName() != null ? c.getValue().getAssignedPersonnelName() : "-"));
        fNotes.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getNotes() != null ? c.getValue().getNotes() : "-"));
        fActive.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActiveStatus() ? "Yes" : "No"));

        ambTypeCombo.getItems().setAll(AmbulanceType.values());
        ambTypeCombo.setValue(AmbulanceType.BASIC_LIFE_SUPPORT);
        ambZoneCombo.getItems().setAll(OperationalZone.values());
        ambZoneCombo.setValue(OperationalZone.DHAKA_METRO);
        ambStatusCombo.getItems().setAll(AmbulanceStatus.values());
        ambStatusCombo.setValue(AmbulanceStatus.AVAILABLE);
        ambCrewCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(AmbulancePersonnel p) {
                return p == null ? "-- Unassigned --" : p.toString();
            }

            @Override
            public AmbulancePersonnel fromString(String string) {
                return null;
            }
        });

        zoneReportTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        severityReportTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        usersTable.setPlaceholder(UiHelpers.emptyPlaceholder("No user accounts match this filter."));
        usersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        fleetTable.setPlaceholder(UiHelpers.emptyPlaceholder("No ambulances registered matching this filter."));
        fleetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        hospitalsTable.setPlaceholder(UiHelpers.emptyPlaceholder("No hospitals registered matching this filter."));
        hospitalsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        riskTable.setPlaceholder(UiHelpers.emptyPlaceholder("No public user risk records."));
        riskTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        misuseTable.setPlaceholder(UiHelpers.emptyPlaceholder("No misuse records logged."));
        misuseTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        auditTable.setPlaceholder(UiHelpers.emptyPlaceholder("No audit log entries match this filter."));
        auditTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        fleetTable.getSelectionModel().selectedItemProperty().addListener((o, ov, amb) -> {
            updateAmbBtn.setDisable(amb == null);
            if (amb != null) {
                ambRegField.setText(amb.getRegistrationNumber());
                ambTypeCombo.setValue(amb.getAmbulanceType());
                ambZoneCombo.setValue(amb.getOperationalZone());
                ambStatusCombo.setValue(amb.getOperationalStatus());
                ambNotesField.setText(amb.getNotes() != null ? amb.getNotes() : "");
                ambActiveCheck.setSelected(amb.isActiveStatus());
                if (amb.getAssignedPersonnelId() == null) {
                    ambCrewCombo.setValue(null);
                } else {
                    ambCrewCombo.getItems().stream()
                            .filter(p -> p != null && p.getPersonnelId() == amb.getAssignedPersonnelId())
                            .findFirst()
                            .ifPresent(ambCrewCombo::setValue);
                }
            }
        });

        hName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getHospitalName()));
        hZone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOperationalZone().getDisplayName()));
        hType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getHospitalType().getDisplayName()));
        hPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getContactNumber()));
        hActive.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActiveStatus() ? "Yes" : "No"));

        hospZoneCombo.getItems().setAll(OperationalZone.values());
        hospZoneCombo.setValue(OperationalZone.DHAKA_METRO);
        hospTypeCombo.getItems().setAll(HospitalType.values());
        hospTypeCombo.setValue(HospitalType.GENERAL);

        hospitalsTable.getSelectionModel().selectedItemProperty().addListener((o, ov, h) -> {
            updateHospBtn.setDisable(h == null);
            if (h != null) {
                hospNameField.setText(h.getHospitalName());
                hospZoneCombo.setValue(h.getOperationalZone());
                hospTypeCombo.setValue(h.getHospitalType());
                hospPhoneField.setText(h.getContactNumber());
                hospAddressField.setText(h.getAddress());
                hospActiveCheck.setSelected(h.isActiveStatus());
            }
        });

        rUser.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserFullName()));
        rPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserPhone()));
        rLevel.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getRiskLevel()));
        rLevel.setCellFactory(UiHelpers.riskCellFactory());
        rConf.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getConfirmedMisuseCount()).asObject());
        rRev.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getReviewStatus().getDisplayName()));
        rReason.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getRestrictionReason() != null ? c.getValue().getRestrictionReason() : "-"));

        mUser.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserFullName()));
        mCase.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode() != null ? c.getValue().getCaseCode() : "-"));
        mReason.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getReason()));
        mDecision.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDecision().getDisplayName()));
        mReviewer.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getReviewedByName() != null ? c.getValue().getReviewedByName() : "Pending"));

        misuseDecisionCombo.getItems().setAll(
                MisuseDecision.CONFIRMED_MISUSE,
                MisuseDecision.UNCONFIRMED,
                MisuseDecision.CLEARED,
                MisuseDecision.SUSPEND_APP);
        misuseDecisionCombo.setValue(MisuseDecision.CONFIRMED_MISUSE);

        riskTable.getSelectionModel().selectedItemProperty().addListener((o, ov, r) -> {
            if (r != null) {
                selectedRiskUserId = r.getUserId();
                selectedMisuseId = null;
                selectedMisuseCaseId = null;
                riskTargetLabel.setText("New Investigation Record for: " + r.getUserFullName()
                        + " [" + r.getRiskLevel().name() + "]");
                reactivateAppBtn.setDisable(r.getRiskLevel() != RiskLevel.SUSPENDED);
                submitDecisionBtn.setDisable(false);
            }
        });

        misuseTable.getSelectionModel().selectedItemProperty().addListener((o, ov, mr) -> {
            if (mr != null) {
                selectedRiskUserId = mr.getUserId();
                selectedMisuseId = mr.getMisuseId();
                selectedMisuseCaseId = mr.getCaseId();
                riskTargetLabel.setText("Reviewing Incident #" + mr.getMisuseId() + " for: " + mr.getUserFullName());
                misuseReasonField.setText(mr.getReason());
                misuseEvidenceArea.setText(mr.getEvidenceNotes());
                submitDecisionBtn.setDisable(false);
            }
        });

        alTime.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getCreatedAt())));
        alActor.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getActorName() != null ? c.getValue().getActorName() : "System"));
        alAction.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getActionType()));
        alEntity.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getEntityType() + (c.getValue().getEntityId() != null ? "#" + c.getValue().getEntityId() : "")));
        alOld.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOldValue() != null ? c.getValue().getOldValue() : "-"));
        alNew.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNewValue() != null ? c.getValue().getNewValue() : "-"));
        alDetails.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDetails() != null ? c.getValue().getDetails() : "-"));

        usersTable.getSelectionModel().selectedItemProperty().addListener((o, ov, u) -> {
            if (u == null) {
                selectedAccountInfoLabel.setText("Highlight an account row above to change login status.");
            } else {
                selectedAccountInfoLabel.setText(u.getFullName() + "  \u00B7  "
                        + u.getRoleType().getDisplayName() + "  [" + u.getAccountStatus().getDisplayName() + "]");
            }
        });

        auditTable.getSelectionModel().selectedItemProperty().addListener((o, ov, log) -> {
            if (log == null) {
                auditInspectorActionLabel.setText("Select an audit event to inspect.");
                auditInspectorBox.setVisible(false);
                auditInspectorBox.setManaged(false);
            } else {
                auditInspectorActionLabel.setText(log.getActionType());
                auditInspectorEntityLabel.setText(log.getEntityType()
                        + (log.getEntityId() != null ? "#" + log.getEntityId() : ""));
                auditInspectorActorLabel.setText("Actor: "
                        + (log.getActorName() != null ? log.getActorName() : "System"));
                auditInspectorTimeLabel.setText("Timestamp: " + DateTimeUtil.format(log.getCreatedAt()));
                auditInspectorOldLabel.setText(log.getOldValue() != null && !log.getOldValue().isBlank()
                        ? log.getOldValue() : "(none)");
                auditInspectorNewLabel.setText(log.getNewValue() != null && !log.getNewValue().isBlank()
                        ? log.getNewValue() : "(none)");
                auditInspectorDetailsLabel.setText(log.getDetails() != null && !log.getDetails().isBlank()
                        ? log.getDetails() : "No additional details recorded.");
                auditInspectorBox.setVisible(true);
                auditInspectorBox.setManaged(true);
            }
        });
    }

    @Override
    public void initWorkspace(AppContext context, MainShellController shell) {
        this.context = context;
        this.shell = shell;
        updateAmbBtn.setDisable(true);
        updateHospBtn.setDisable(true);
        reactivateAppBtn.setDisable(true);
        submitDecisionBtn.setDisable(true);
    }

    @Override
    public List<NavSection> getNavigationSections() {
        return List.of(
                new NavSection(SEC_REPORTS, "Analytics & Reports", IconKind.CHART),
                new NavSection(SEC_USERS, "Users & Staff", IconKind.USERS),
                new NavSection(SEC_FLEET, "Ambulance Fleet", IconKind.AMBULANCE),
                new NavSection(SEC_HOSPITALS, "Hospital Directory", IconKind.HOSPITAL),
                new NavSection(SEC_RISK, "Account Risk & Misuse", IconKind.SHIELD),
                new NavSection(SEC_AUDIT, "Audit Logs", IconKind.AUDIT)
        );
    }

    @Override
    public void showSection(String sectionKey) {
        reportsSection.setVisible(SEC_REPORTS.equals(sectionKey));
        reportsSection.setManaged(SEC_REPORTS.equals(sectionKey));
        usersSection.setVisible(SEC_USERS.equals(sectionKey));
        usersSection.setManaged(SEC_USERS.equals(sectionKey));
        fleetSection.setVisible(SEC_FLEET.equals(sectionKey));
        fleetSection.setManaged(SEC_FLEET.equals(sectionKey));
        hospitalsSection.setVisible(SEC_HOSPITALS.equals(sectionKey));
        hospitalsSection.setManaged(SEC_HOSPITALS.equals(sectionKey));
        riskSection.setVisible(SEC_RISK.equals(sectionKey));
        riskSection.setManaged(SEC_RISK.equals(sectionKey));
        auditSection.setVisible(SEC_AUDIT.equals(sectionKey));
        auditSection.setManaged(SEC_AUDIT.equals(sectionKey));
    }

    @Override
    public void refreshData() {
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> new AdminSnapshot(
                        context.getReportService().getOperationalSummary(),
                        context.getUserService().listAllUsers(),
                        context.getAmbulanceService().listAllAmbulances(false),
                        context.getAmbulanceService().listPersonnel(true),
                        context.getHospitalService().listHospitals(false),
                        context.getAccountRiskService().listAllPublicUserRisks(),
                        context.getAccountRiskService().listMisuseRecords(null),
                        context.getAuditService().getRecentLogs(150)
                ),
                this::applySnapshot,
                err -> UiHelpers.showError(adminBanner, err),
                () -> shell.setGlobalLoading(false)
        );
    }

    private void applySnapshot(AdminSnapshot s) {
        ReportSummary r = s.report();
        repTotalUsersLabel.setText(String.valueOf(r.getTotalUsers()));
        repActiveUsersLabel.setText(String.valueOf(r.getActiveUsers()));
        repSuspendedUsersLabel.setText(String.valueOf(r.getSuspendedUsers()));
        repReviewQueueLabel.setText(String.valueOf(r.getReviewQueueAccounts()));
        repTotalCasesLabel.setText(r.getTotalCases() + " (" + r.getAppCases() + " / " + r.getPhoneCases() + ")");
        repActiveCompletedLabel.setText(r.getActiveCases() + " / " + r.getCompletedCases());
        repFleetLabel.setText(r.getAvailableAmbulances() + " / " + r.getDispatchedAmbulances()
                + " / " + r.getOutOfServiceAmbulances());
        repRiskLabel.setText(r.getFlaggedOrRedAccounts() + " / " + r.getSuspendedAccounts());

        AnalyticsChartsFactory.populateCategoryChart(catChart, r);
        AnalyticsChartsFactory.populateVolumeTrend(trendChart, r);
        AnalyticsChartsFactory.populateZoneChart(zoneChart, r);
        AnalyticsChartsFactory.populateStatusChart(statusChart, r);

        zoneReportTable.getItems().setAll(r.getCasesByZone().entrySet());
        severityReportTable.getItems().setAll(r.getCasesBySeverity().entrySet());

        this.cachedUsers = s.users();
        this.cachedAmbulances = s.ambulances();
        this.cachedHospitals = s.hospitals();
        this.cachedAuditLogs = s.auditLogs();

        applyUserFilters();
        applyFleetFilter();
        applyHospitalFilter();
        applyAuditFilter();

        ambCrewCombo.getItems().clear();
        ambCrewCombo.getItems().add(null);
        ambCrewCombo.getItems().addAll(s.personnel());

        riskTable.getItems().setAll(s.risks());
        misuseTable.getItems().setAll(s.misuseRecords());

        shell.setNotifications(List.of(
                r.getReviewQueueAccounts() + " account(s) in risk review queue",
                r.getOutOfServiceAmbulances() + " fleet unit(s) out of service",
                r.getActiveCases() + " active mission(s) across Dhaka Control Center"));
    }

    private void applyUserFilters() {
        String q = userSearchField.getText() == null ? "" : userSearchField.getText().trim().toLowerCase(Locale.ROOT);
        String roleFilter = userRoleFilterCombo.getValue();
        String statusFilter = userStatusFilterCombo.getValue();

        List<User> filtered = cachedUsers.stream()
                .filter(u -> roleFilter == null || "All Roles".equals(roleFilter)
                        || u.getRoleType().getDisplayName().equals(roleFilter))
                .filter(u -> statusFilter == null || "All Statuses".equals(statusFilter)
                        || u.getAccountStatus().getDisplayName().equals(statusFilter))
                .filter(u -> q.isEmpty()
                        || u.getFullName().toLowerCase(Locale.ROOT).contains(q)
                        || u.getPhone().toLowerCase(Locale.ROOT).contains(q)
                        || (u.getEmail() != null && u.getEmail().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        usersTable.getItems().setAll(filtered);
    }

    private void applyFleetFilter() {
        String q = fleetSearchField.getText() == null ? "" : fleetSearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<Ambulance> filtered = cachedAmbulances.stream()
                .filter(a -> q.isEmpty()
                        || a.getRegistrationNumber().toLowerCase(Locale.ROOT).contains(q)
                        || a.getOperationalZone().getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                        || (a.getAssignedPersonnelName() != null
                                && a.getAssignedPersonnelName().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        fleetTable.getItems().setAll(filtered);
    }

    private void applyHospitalFilter() {
        String q = hospSearchField.getText() == null ? "" : hospSearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<Hospital> filtered = cachedHospitals.stream()
                .filter(h -> q.isEmpty()
                        || h.getHospitalName().toLowerCase(Locale.ROOT).contains(q)
                        || h.getOperationalZone().getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                        || h.getHospitalType().getDisplayName().toLowerCase(Locale.ROOT).contains(q))
                .toList();
        hospitalsTable.getItems().setAll(filtered);
    }

    private void applyAuditFilter() {
        String q = auditSearchField.getText() == null ? "" : auditSearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<AuditLog> filtered = cachedAuditLogs.stream()
                .filter(al -> q.isEmpty()
                        || (al.getActorName() != null && al.getActorName().toLowerCase(Locale.ROOT).contains(q))
                        || al.getActionType().toLowerCase(Locale.ROOT).contains(q)
                        || al.getEntityType().toLowerCase(Locale.ROOT).contains(q)
                        || (al.getDetails() != null && al.getDetails().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        auditTable.getItems().setAll(filtered);
        if (!filtered.isEmpty() && auditTable.getSelectionModel().getSelectedItem() == null) {
            auditTable.getSelectionModel().selectFirst();
        }
    }

    @FXML
    private void handleActivateUser() {
        User u = usersTable.getSelectionModel().getSelectedItem();
        if (u == null) return;
        runAdminAction(userFormBanner,
                () -> context.getUserService().setAccountStatus(u.getUserId(), AccountStatus.ACTIVE, "Reactivated by admin"),
                "Account " + u.getFullName() + " activated.");
    }

    @FXML
    private void handleSuspendUser() {
        User u = usersTable.getSelectionModel().getSelectedItem();
        if (u == null) return;
        Optional<String> reason = UiHelpers.promptRequiredReason(
                "Suspend Account",
                "Suspend " + u.getFullName() + "?",
                "Suspension reason:");
        reason.ifPresent(r -> runAdminAction(userFormBanner,
                () -> context.getUserService().setAccountStatus(u.getUserId(), AccountStatus.SUSPENDED, r),
                "Account " + u.getFullName() + " suspended."));
    }

    @FXML
    private void handleDeactivateUser() {
        User u = usersTable.getSelectionModel().getSelectedItem();
        if (u == null) return;
        Optional<String> reason = UiHelpers.promptRequiredReason(
                "Deactivate Account",
                "Deactivate " + u.getFullName() + "? Historical records are preserved.",
                "Deactivation reason:");
        reason.ifPresent(r -> runAdminAction(userFormBanner,
                () -> context.getUserService().setAccountStatus(u.getUserId(), AccountStatus.DEACTIVATED, r),
                "Account " + u.getFullName() + " deactivated."));
    }

    @FXML
    private void handleCreateStaff() {
        UiHelpers.clearBanner(userFormBanner);
        createStaffBtn.setDisable(true);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> context.getUserService().createStaffUser(
                        staffNameField.getText(),
                        staffPhoneField.getText(),
                        staffEmailField.getText(),
                        staffPasswordField.getText(),
                        staffRoleCombo.getValue(),
                        staffEmpCodeField.getText(),
                        staffQualCombo.getValue()),
                created -> {
                    staffNameField.clear();
                    staffPhoneField.clear();
                    staffEmailField.clear();
                    staffPasswordField.clear();
                    staffEmpCodeField.clear();
                    UiHelpers.showSuccess(userFormBanner, "Staff account created: " + created.getFullName());
                    refreshData();
                },
                err -> UiHelpers.showError(userFormBanner, err),
                () -> {
                    createStaffBtn.setDisable(false);
                    shell.setGlobalLoading(false);
                }
        );
    }

    @FXML
    private void handleCreateAmbulance() {
        AmbulancePersonnel crew = ambCrewCombo.getValue();
        Long crewId = crew != null ? crew.getPersonnelId() : null;
        runAdminAction(fleetFormBanner,
                () -> context.getAmbulanceService().createAmbulance(
                        ambRegField.getText(), ambTypeCombo.getValue(), ambZoneCombo.getValue(),
                        crewId, ambNotesField.getText()),
                "Ambulance registered.");
    }

    @FXML
    private void handleUpdateAmbulance() {
        Ambulance selected = fleetTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        AmbulancePersonnel crew = ambCrewCombo.getValue();
        Long crewId = crew != null ? crew.getPersonnelId() : null;
        runAdminAction(fleetFormBanner,
                () -> context.getAmbulanceService().updateAmbulance(
                        selected.getAmbulanceId(), ambRegField.getText(), ambTypeCombo.getValue(),
                        ambZoneCombo.getValue(), ambStatusCombo.getValue(), crewId,
                        ambNotesField.getText(), ambActiveCheck.isSelected()),
                "Ambulance " + selected.getRegistrationNumber() + " updated.");
    }

    @FXML
    private void handleCreateHospital() {
        runAdminAction(hospitalFormBanner,
                () -> context.getHospitalService().createHospital(
                        hospNameField.getText(), hospZoneCombo.getValue(),
                        hospAddressField.getText(), hospPhoneField.getText(), hospTypeCombo.getValue()),
                "Hospital added to directory.");
    }

    @FXML
    private void handleUpdateHospital() {
        Hospital selected = hospitalsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        runAdminAction(hospitalFormBanner,
                () -> context.getHospitalService().updateHospital(
                        selected.getHospitalId(), hospNameField.getText(), hospZoneCombo.getValue(),
                        hospAddressField.getText(), hospPhoneField.getText(),
                        hospTypeCombo.getValue(), hospActiveCheck.isSelected()),
                "Hospital updated.");
    }

    @FXML
    private void handleSubmitMisuseDecision() {
        if (selectedRiskUserId == null) {
            UiHelpers.showWarning(riskFormBanner, "Select a citizen account or misuse record first.");
            return;
        }
        runAdminAction(riskFormBanner,
                () -> context.getAccountRiskService().recordInvestigationDecision(
                        selectedRiskUserId,
                        selectedMisuseCaseId,
                        selectedMisuseId,
                        misuseDecisionCombo.getValue(),
                        misuseReasonField.getText(),
                        misuseEvidenceArea.getText()),
                "Investigation decision recorded and risk state updated.");
    }

    @FXML
    private void handleReactivateAppPrivileges() {
        AccountRisk selected = riskTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Optional<String> reason = UiHelpers.promptRequiredReason(
                "Reactivate App Privileges",
                "Restore app request access for " + selected.getUserFullName() + "?",
                "Verification / clearance note:");
        reason.ifPresent(r -> runAdminAction(riskFormBanner,
                () -> context.getAccountRiskService().reactivateAppPrivileges(selected.getUserId(), r),
                "App privileges restored for " + selected.getUserFullName() + "."));
    }

    private void runAdminAction(Label banner, Runnable work, String successMsg) {
        UiHelpers.clearBanner(banner);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.runVoid(
                work,
                () -> {
                    UiHelpers.showSuccess(banner, successMsg);
                    refreshData();
                },
                err -> UiHelpers.showError(banner, err),
                () -> shell.setGlobalLoading(false)
        );
    }

    private record AdminSnapshot(
            ReportSummary report,
            List<User> users,
            List<Ambulance> ambulances,
            List<AmbulancePersonnel> personnel,
            List<Hospital> hospitals,
            List<AccountRisk> risks,
            List<MisuseRecord> misuseRecords,
            List<AuditLog> auditLogs
    ) {}
}
