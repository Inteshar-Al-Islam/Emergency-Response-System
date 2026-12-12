package com.emergency.controller.dashboard;

import com.emergency.config.AppContext;
import com.emergency.controller.common.MainShellController;
import com.emergency.controller.common.UiHelpers;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.SeverityLevel;
import com.emergency.service.intake.TelephoneRegistrationService.PhoneCaseCommand;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.util.AsyncTaskRunner;
import com.emergency.util.DateTimeUtil;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class OperatorDashboardController implements RoleViewController {

    private static final String SEC_CALLS = "calls";
    private static final String SEC_INTAKE = "intake";
    private static final String SEC_QUEUE = "queue";

    @FXML private VBox overviewSection;
    @FXML private ScrollPane intakeSection;
    @FXML private VBox queueSection;

    @FXML private Label overviewBanner;
    @FXML private StackPane opStatTodayIcon;
    @FXML private StackPane opStatReviewIcon;
    @FXML private StackPane opStatQueueIcon;
    @FXML private StackPane opStatFlagIcon;
    @FXML private Label callsTodayLabel;
    @FXML private Label myCallsCountLabel;
    @FXML private Label awaitingReviewLabel;
    @FXML private Label queuePendingLabel;
    @FXML private Label flaggedCountLabel;

    @FXML private TextField callSearchField;
    @FXML private ComboBox<String> callStatusFilterCombo;
    @FXML private TableView<EmergencyCase> callsTable;
    @FXML private TableColumn<EmergencyCase, String> colCode;
    @FXML private TableColumn<EmergencyCase, String> colCaller;
    @FXML private TableColumn<EmergencyCase, String> colPhone;
    @FXML private TableColumn<EmergencyCase, String> colPatient;
    @FXML private TableColumn<EmergencyCase, Integer> colSeverity;
    @FXML private TableColumn<EmergencyCase, CaseStatus> colStatus;
    @FXML private TableColumn<EmergencyCase, String> colCreated;

    @FXML private Label detailSummaryLabel;
    @FXML private VBox detailBox;
    @FXML private Label detailLocationLabel;
    @FXML private Label detailConditionLabel;
    @FXML private Label detailFlagLabel;
    @FXML private Button flagSuspiciousButton;
    @FXML private TableView<CaseStatusHistory> historyTable;
    @FXML private TableColumn<CaseStatusHistory, String> colHistStatus;
    @FXML private TableColumn<CaseStatusHistory, String> colHistBy;
    @FXML private TableColumn<CaseStatusHistory, String> colHistNote;

    @FXML private Label intakeBanner;
    @FXML private TextField inCallerNameField;
    @FXML private TextField inCallerPhoneField;
    @FXML private TextField inRelationshipField;
    @FXML private TextField inPatientNameField;
    @FXML private TextField inPatientAgeField;
    @FXML private ComboBox<EmergencyCategory> inCategoryCombo;
    @FXML private ComboBox<SeverityLevel> inSeverityCombo;
    @FXML private ToggleButton inSev1Btn;
    @FXML private ToggleButton inSev2Btn;
    @FXML private ToggleButton inSev3Btn;
    @FXML private ToggleButton inSev4Btn;
    @FXML private ToggleButton inSev5Btn;
    @FXML private ComboBox<OperationalZone> inZoneCombo;
    @FXML private TextField inLocationField;
    @FXML private TextField inLandmarkField;
    @FXML private ComboBox<Hospital> inHospitalCombo;
    @FXML private TextArea inConditionArea;
    @FXML private TextField inExtraNotesField;
    @FXML private CheckBox inForOtherCheck;
    @FXML private CheckBox inConfirmDistinctCheck;
    @FXML private CheckBox inFlagSuspiciousCheck;
    @FXML private TextField inSuspiciousReasonField;
    @FXML private Button registerCallButton;

    @FXML private Label sqWaitingLabel;
    @FXML private Label sqCriticalLabel;
    @FXML private Label sqHotlineLabel;
    @FXML private TextField sharedQueueSearchField;
    @FXML private TableView<EmergencyCase> sharedQueueTable;
    @FXML private TableColumn<EmergencyCase, String> qCode;
    @FXML private TableColumn<EmergencyCase, String> qSource;
    @FXML private TableColumn<EmergencyCase, Integer> qSeverity;
    @FXML private TableColumn<EmergencyCase, String> qZone;
    @FXML private TableColumn<EmergencyCase, String> qLocation;
    @FXML private TableColumn<EmergencyCase, CaseStatus> qStatus;
    @FXML private TableColumn<EmergencyCase, String> qTime;

    private AppContext context;
    private MainShellController shell;
    private List<EmergencyCase> cachedMyCalls = List.of();
    private List<EmergencyCase> cachedQueue = List.of();

    @FXML
    public void initialize() {
        opStatTodayIcon.getChildren().setAll(IconFactory.statIcon(IconKind.PHONE, "icon-teal"));
        opStatReviewIcon.getChildren().setAll(IconFactory.statIcon(IconKind.INBOX, "icon-muted"));
        opStatQueueIcon.getChildren().setAll(IconFactory.statIcon(IconKind.QUEUE, "icon-amber"));
        opStatFlagIcon.getChildren().setAll(IconFactory.statIcon(IconKind.SHIELD, "icon-muted"));

        callsTable.setPlaceholder(UiHelpers.emptyPlaceholder("No telephone calls match your current filter."));
        callsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        historyTable.setPlaceholder(UiHelpers.emptyPlaceholder("Select a call record to inspect status history."));
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        sharedQueueTable.setPlaceholder(UiHelpers.emptyPlaceholder("No pending emergencies currently waiting in the shared queue."));
        sharedQueueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        callStatusFilterCombo.getItems().setAll("All My Calls", "Awaiting Review", "Dispatched / Active", "Flagged Only");
        callStatusFilterCombo.setValue("All My Calls");
        callStatusFilterCombo.valueProperty().addListener((o, ov, nv) -> applyCallFilters());
        callSearchField.textProperty().addListener((o, ov, nv) -> applyCallFilters());
        sharedQueueSearchField.textProperty().addListener((o, ov, nv) -> applySharedQueueFilter());

        colCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode()));
        colCaller.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCallerName()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCallerPhone()));
        colPatient.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatientName()));
        colSeverity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getSeverityLevel()).asObject());
        colSeverity.setCellFactory(UiHelpers.severityCellFactory());
        colStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCaseStatus()));
        colStatus.setCellFactory(UiHelpers.caseStatusCellFactory());
        colCreated.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getCreatedAt())));

        colHistStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getToStatus()));
        colHistBy.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangedByName()));
        colHistNote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangeNote()));

        qCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode()));
        qSource.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSourceType().name()));
        qSeverity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getSeverityLevel()).asObject());
        qSeverity.setCellFactory(UiHelpers.severityCellFactory());
        qZone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOperationalZone().getDisplayName()));
        qLocation.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLocation()));
        qStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCaseStatus()));
        qStatus.setCellFactory(UiHelpers.caseStatusCellFactory());
        qTime.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getCreatedAt())));

        callsTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, newV) -> showCallDetail(newV));

        inCategoryCombo.getItems().setAll(EmergencyCategory.values());
        inCategoryCombo.setValue(EmergencyCategory.TRAUMA_ACCIDENT);
        inSeverityCombo.getItems().setAll(SeverityLevel.values());
        inSeverityCombo.setValue(SeverityLevel.SERIOUS);
        updateSeverityTiles(SeverityLevel.SERIOUS);
        inSeverityCombo.setConverter(new StringConverter<>() {
            @Override public String toString(SeverityLevel s) { return s == null ? "" : s.getDisplayText(); }
            @Override public SeverityLevel fromString(String str) { return null; }
        });
        inZoneCombo.getItems().setAll(OperationalZone.values());
        inZoneCombo.setValue(OperationalZone.DHAKA_METRO);

        inFlagSuspiciousCheck.selectedProperty().addListener((obs, o, checked) -> {
            inSuspiciousReasonField.setVisible(checked);
            inSuspiciousReasonField.setManaged(checked);
        });
    }

    @Override
    public void initWorkspace(AppContext context, MainShellController shell) {
        this.context = context;
        this.shell = shell;
        flagSuspiciousButton.setDisable(true);
    }

    @Override
    public List<NavSection> getNavigationSections() {
        return List.of(
                new NavSection(SEC_CALLS, "Registered Call History", IconKind.PHONE),
                new NavSection(SEC_INTAKE, "New Telephone Emergency", IconKind.PLUS),
                new NavSection(SEC_QUEUE, "Shared Queue Snapshot", IconKind.QUEUE)
        );
    }

    @Override
    public void showSection(String sectionKey) {
        overviewSection.setVisible(SEC_CALLS.equals(sectionKey));
        overviewSection.setManaged(SEC_CALLS.equals(sectionKey));
        intakeSection.setVisible(SEC_INTAKE.equals(sectionKey));
        intakeSection.setManaged(SEC_INTAKE.equals(sectionKey));
        queueSection.setVisible(SEC_QUEUE.equals(sectionKey));
        queueSection.setManaged(SEC_QUEUE.equals(sectionKey));
    }

    @Override
    public void refreshData() {
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> new OperatorData(
                        context.getTelephoneRegistrationService().getMyRegisteredCalls(),
                        context.getEmergencyPriorityService().getPrioritizedPendingQueue(),
                        context.getHospitalService().listHospitals(true)
                ),
                data -> {
                    this.cachedMyCalls = data.myCalls();
                    this.cachedQueue = data.queue();
                    Hospital prevHosp = inHospitalCombo.getValue();
                    inHospitalCombo.getItems().setAll(data.hospitals());
                    if (prevHosp != null) {
                        data.hospitals().stream()
                                .filter(h -> h.getHospitalId() == prevHosp.getHospitalId())
                                .findFirst()
                                .ifPresent(inHospitalCombo::setValue);
                    }

                    LocalDate today = LocalDate.now();
                    long callsToday = data.myCalls().stream()
                            .filter(c -> c.getCreatedAt() != null
                                    && c.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDate().equals(today))
                            .count();
                    long awaiting = data.queue().stream()
                            .filter(c -> c.getCaseStatus() == CaseStatus.SUBMITTED
                                    || c.getCaseStatus() == CaseStatus.UNDER_REVIEW)
                            .count();
                    long flagged = data.myCalls().stream().filter(EmergencyCase::isSuspiciousFlagged).count();

                    callsTodayLabel.setText(String.valueOf(callsToday));
                    myCallsCountLabel.setText(data.myCalls().size() + " total registered by me");
                    awaitingReviewLabel.setText(String.valueOf(awaiting));
                    queuePendingLabel.setText(String.valueOf(data.queue().size()));
                    flaggedCountLabel.setText(String.valueOf(flagged));

                    long sqCritical = data.queue().stream().filter(c -> c.getSeverityLevel() == 5).count();
                    long sqHotline = data.queue().stream()
                            .filter(c -> c.getSourceType().name().equals("TELEPHONE")).count();
                    sqWaitingLabel.setText(String.valueOf(data.queue().size()));
                    sqCriticalLabel.setText(String.valueOf(sqCritical));
                    sqHotlineLabel.setText(String.valueOf(sqHotline));

                    applyCallFilters();
                    applySharedQueueFilter();

                    shell.setNotifications(List.of(
                            awaiting + " case(s) awaiting dispatcher review",
                            data.myCalls().size() + " hotline call(s) logged on your operator profile"));

                    if (!callsTable.getItems().isEmpty() && callsTable.getSelectionModel().getSelectedItem() == null) {
                        callsTable.getSelectionModel().selectFirst();
                    }
                },
                err -> UiHelpers.showError(overviewBanner, err),
                () -> shell.setGlobalLoading(false)
        );
    }

    private void applyCallFilters() {
        String filter = callStatusFilterCombo.getValue();
        String query = callSearchField.getText() == null ? "" : callSearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<EmergencyCase> filtered = cachedMyCalls.stream()
                .filter(c -> switch (filter != null ? filter : "") {
                    case "Awaiting Review" -> c.getCaseStatus().isPendingQueueStatus();
                    case "Dispatched / Active" -> !c.getCaseStatus().isTerminal() && !c.getCaseStatus().isPendingQueueStatus();
                    case "Flagged Only" -> c.isSuspiciousFlagged();
                    default -> true;
                })
                .filter(c -> query.isEmpty()
                        || c.getCaseCode().toLowerCase(Locale.ROOT).contains(query)
                        || c.getCallerName().toLowerCase(Locale.ROOT).contains(query)
                        || c.getCallerPhone().toLowerCase(Locale.ROOT).contains(query)
                        || c.getPatientName().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        callsTable.getItems().setAll(filtered);
    }

    private void applySharedQueueFilter() {
        String query = sharedQueueSearchField.getText() == null ? "" : sharedQueueSearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<EmergencyCase> filtered = cachedQueue.stream()
                .filter(c -> query.isEmpty()
                        || c.getCaseCode().toLowerCase(Locale.ROOT).contains(query)
                        || c.getLocation().toLowerCase(Locale.ROOT).contains(query)
                        || c.getOperationalZone().getDisplayName().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        sharedQueueTable.getItems().setAll(filtered);
    }

    private void showCallDetail(EmergencyCase ec) {
        if (ec == null) {
            detailSummaryLabel.setText("Select a call record to inspect details and history.");
            detailBox.setVisible(false);
            detailBox.setManaged(false);
            flagSuspiciousButton.setDisable(true);
            historyTable.getItems().clear();
            return;
        }
        detailSummaryLabel.setText(ec.getCaseCode() + " \u2014 " + ec.getOperationalZone().getDisplayName()
                + " (" + ec.getCaseStatus().getDisplayName() + ")");
        detailLocationLabel.setText("Location: " + ec.getLocation() + "  |  Landmark: " + ec.getLandmark());
        detailConditionLabel.setText("Condition: " + ec.getConditionDescription());
        detailFlagLabel.setText(ec.isSuspiciousFlagged()
                ? "Suspicious Flagged: " + ec.getSuspiciousFlagReason()
                : "Suspicious Flag: None");
        detailBox.setVisible(true);
        detailBox.setManaged(true);
        flagSuspiciousButton.setDisable(ec.isSuspiciousFlagged());

        AsyncTaskRunner.run(
                () -> context.getEmergencyService().getCaseHistory(ec.getCaseId()),
                items -> historyTable.getItems().setAll(items),
                err -> UiHelpers.showError(overviewBanner, err),
                null
        );
    }

    @FXML
    private void handleGoToIntake() {
        shell.selectSection(SEC_INTAKE);
    }

    @FXML
    private void handleCheckDuplicates() {
        UiHelpers.clearBanner(intakeBanner);
        String phone = inCallerPhoneField.getText();
        AsyncTaskRunner.run(
                () -> context.getTelephoneRegistrationService().findPotentialDuplicates(phone),
                dupes -> {
                    if (dupes.isEmpty()) {
                        UiHelpers.showSuccess(intakeBanner, "No active emergency cases match phone " + phone + ".");
                    } else {
                        StringBuilder sb = new StringBuilder("Possible active duplicate(s) found: ");
                        dupes.forEach(d -> sb.append(d.getCaseCode()).append(" [").append(d.getCaseStatus().getDisplayName()).append("] "));
                        UiHelpers.showWarning(intakeBanner, sb.toString());
                    }
                },
                err -> UiHelpers.showError(intakeBanner, err),
                null
        );
    }

    @FXML
    private void handleRegisterCall() {
        UiHelpers.clearBanner(intakeBanner);
        Integer parsedAge = null;
        String rawAge = inPatientAgeField.getText();
        if (rawAge != null && !rawAge.isBlank()) {
            try {
                parsedAge = Integer.parseInt(rawAge.trim());
            } catch (NumberFormatException ex) {
                UiHelpers.showWarning(intakeBanner, "Patient age must be a whole number.");
                return;
            }
        }
        StringBuilder condition = new StringBuilder(
                inConditionArea.getText() == null ? "" : inConditionArea.getText().trim());
        String rel = inRelationshipField.getText() == null ? "" : inRelationshipField.getText().trim();
        String extra = inExtraNotesField.getText() == null ? "" : inExtraNotesField.getText().trim();
        if (!rel.isEmpty() && !condition.isEmpty()) {
            condition.append(" [Caller relationship: ").append(rel).append("]");
        }
        if (!extra.isEmpty() && !condition.isEmpty()) {
            condition.append(" | Notes: ").append(extra);
        }

        SeverityLevel sev = inSeverityCombo.getValue();
        Hospital selectedHospital = inHospitalCombo.getValue();
        Long selectedHospitalId = selectedHospital != null ? selectedHospital.getHospitalId() : null;
        PhoneCaseCommand cmd = new PhoneCaseCommand(
                inCallerNameField.getText(),
                inCallerPhoneField.getText(),
                inPatientNameField.getText(),
                parsedAge,
                inForOtherCheck.isSelected(),
                inCategoryCombo.getValue(),
                condition.toString(),
                sev == null ? 3 : sev.getLevel(),
                inZoneCombo.getValue(),
                inLocationField.getText(),
                inLandmarkField.getText(),
                inFlagSuspiciousCheck.isSelected(),
                inSuspiciousReasonField.getText(),
                inConfirmDistinctCheck.isSelected(),
                selectedHospitalId
        );

        registerCallButton.setDisable(true);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> context.getTelephoneRegistrationService().registerTelephoneCase(cmd),
                created -> {
                    handleClearIntakeForm();
                    UiHelpers.showSuccess(overviewBanner,
                            "Telephone emergency " + created.getCaseCode() + " registered into shared dispatch queue.");
                    shell.selectSection(SEC_CALLS);
                    refreshData();
                },
                err -> UiHelpers.showError(intakeBanner, err),
                () -> {
                    registerCallButton.setDisable(false);
                    shell.setGlobalLoading(false);
                }
        );
    }

    @FXML
    private void handleFlagSelectedSuspicious() {
        EmergencyCase selected = callsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Optional<String> reasonOpt = UiHelpers.promptRequiredReason(
                "Flag Suspicious Pattern",
                "Flag " + selected.getCaseCode() + " for review?",
                "Observed suspicious detail:");
        if (reasonOpt.isEmpty()) {
            return;
        }
        flagSuspiciousButton.setDisable(true);
        AsyncTaskRunner.runVoid(
                () -> context.getAccountRiskService().flagSuspiciousCase(selected.getCaseId(), reasonOpt.get()),
                () -> {
                    UiHelpers.showWarning(overviewBanner, "Case " + selected.getCaseCode() + " flagged for review.");
                    refreshData();
                },
                err -> UiHelpers.showError(overviewBanner, err),
                null
        );
    }

    @FXML
    private void handleSelectSeverityTile(ActionEvent event) {
        Object src = event.getSource();
        SeverityLevel picked = SeverityLevel.SERIOUS;
        if (src == inSev1Btn) picked = SeverityLevel.MINOR;
        else if (src == inSev2Btn) picked = SeverityLevel.LOW;
        else if (src == inSev3Btn) picked = SeverityLevel.MODERATE;
        else if (src == inSev4Btn) picked = SeverityLevel.SERIOUS;
        else if (src == inSev5Btn) picked = SeverityLevel.CRITICAL;
        inSeverityCombo.setValue(picked);
        updateSeverityTiles(picked);
    }

    private void updateSeverityTiles(SeverityLevel level) {
        ToggleButton[] btns = {inSev1Btn, inSev2Btn, inSev3Btn, inSev4Btn, inSev5Btn};
        String[] activeCls = {
                "severity-tile-selected-low",
                "severity-tile-selected-low",
                "severity-tile-selected-blue",
                "severity-tile-selected-amber",
                "severity-tile-selected-red"
        };
        int idx = level != null ? level.getLevel() - 1 : 3;
        for (int i = 0; i < btns.length; i++) {
            ToggleButton b = btns[i];
            if (b == null) continue;
            b.getStyleClass().removeAll("severity-tile-selected-low", "severity-tile-selected-blue",
                    "severity-tile-selected-amber", "severity-tile-selected-red");
            b.setSelected(i == idx);
            if (i == idx) {
                b.getStyleClass().add(activeCls[i]);
            }
        }
    }

    @FXML
    private void handleClearIntakeForm() {
        inCallerNameField.clear();
        inCallerPhoneField.clear();
        inRelationshipField.clear();
        inPatientNameField.clear();
        inPatientAgeField.clear();
        inLocationField.clear();
        inLandmarkField.clear();
        inHospitalCombo.setValue(null);
        inConditionArea.clear();
        inExtraNotesField.clear();
        inConfirmDistinctCheck.setSelected(false);
        inFlagSuspiciousCheck.setSelected(false);
        inSuspiciousReasonField.clear();
        inSeverityCombo.setValue(SeverityLevel.SERIOUS);
        updateSeverityTiles(SeverityLevel.SERIOUS);
    }

    private record OperatorData(List<EmergencyCase> myCalls, List<EmergencyCase> queue, List<Hospital> hospitals) {}
}
