package com.emergency.controller.dashboard;

import com.emergency.config.AppContext;
import com.emergency.controller.common.MainShellController;
import com.emergency.controller.common.UiHelpers;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.User;
import com.emergency.model.entity.UserProfile;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.SeverityLevel;
import com.emergency.service.intake.EmergencyService.AppRequestCommand;
import com.emergency.ui.AmbulanceIllustration;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.util.AsyncTaskRunner;
import com.emergency.util.DateTimeUtil;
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
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class PublicDashboardController implements RoleViewController {

    private static final String SEC_OVERVIEW = "overview";
    private static final String SEC_NEW_REQUEST = "new_request";
    private static final String SEC_HISTORY = "history";
    private static final String SEC_PROFILE = "profile";

    @FXML private VBox overviewSection;
    @FXML private ScrollPane newRequestSection;
    @FXML private VBox historySection;
    @FXML private ScrollPane profileSection;

    @FXML private Label overviewBanner;
    @FXML private Label privilegeChipLabel;
    @FXML private StackPane heroIllustrationHost;
    @FXML private StackPane pubStatActiveIcon;
    @FXML private StackPane pubStatCompletedIcon;
    @FXML private StackPane pubStatTotalIcon;
    @FXML private Label welcomeTitleLabel;
    @FXML private Label totalRequestsLabel;
    @FXML private Label completedRequestsLabel;
    @FXML private Label activeRequestsLabel;
    @FXML private Label privilegeStatusLabel;
    @FXML private Button quickNewRequestBtn;

    @FXML private VBox activeTrackerCard;
    @FXML private Label activeTrackerTitle;
    @FXML private Label activeTrackerUnit;
    @FXML private FlowPane trackingStepperPane;

    @FXML private TableView<EmergencyCase> myCasesTable;
    @FXML private TableColumn<EmergencyCase, String> colCode;
    @FXML private TableColumn<EmergencyCase, String> colPatient;
    @FXML private TableColumn<EmergencyCase, String> colCategory;
    @FXML private TableColumn<EmergencyCase, Integer> colSeverity;
    @FXML private TableColumn<EmergencyCase, CaseStatus> colStatus;
    @FXML private TableColumn<EmergencyCase, String> colAmbulance;
    @FXML private TableColumn<EmergencyCase, String> colCreated;

    @FXML private Label detailHeaderLabel;
    @FXML private VBox detailBox;
    @FXML private Label detailLocationLabel;
    @FXML private Label detailConditionLabel;
    @FXML private Label detailHospitalLabel;
    @FXML private Button cancelCaseButton;
    @FXML private TableView<CaseStatusHistory> historyTable;
    @FXML private TableColumn<CaseStatusHistory, String> colHistStatus;
    @FXML private TableColumn<CaseStatusHistory, String> colHistBy;
    @FXML private TableColumn<CaseStatusHistory, String> colHistNote;
    @FXML private TableColumn<CaseStatusHistory, String> colHistTime;

    @FXML private Label requestFormBanner;
    @FXML private ToggleButton reqForSelfBtn;
    @FXML private ToggleButton reqForOtherBtn;
    @FXML private CheckBox requestForOtherCheck;
    @FXML private TextField reqCallerNameField;
    @FXML private TextField reqCallerPhoneField;
    @FXML private TextField reqPatientNameField;
    @FXML private TextField reqPatientAgeField;
    @FXML private ComboBox<EmergencyCategory> reqCategoryCombo;
    @FXML private ComboBox<SeverityLevel> reqSeverityCombo;
    @FXML private ToggleButton reqSev1Btn;
    @FXML private ToggleButton reqSev2Btn;
    @FXML private ToggleButton reqSev3Btn;
    @FXML private ToggleButton reqSev4Btn;
    @FXML private ToggleButton reqSev5Btn;
    @FXML private ComboBox<OperationalZone> reqZoneCombo;
    @FXML private TextField reqLocationField;
    @FXML private TextField reqLandmarkField;
    @FXML private ComboBox<Hospital> reqHospitalCombo;
    @FXML private TextArea reqConditionArea;
    @FXML private TextField reqInstructionsField;
    @FXML private Button submitRequestButton;

    @FXML private TextField historySearchField;
    @FXML private TableView<EmergencyCase> fullHistoryTable;
    @FXML private TableColumn<EmergencyCase, String> hCode;
    @FXML private TableColumn<EmergencyCase, String> hPatient;
    @FXML private TableColumn<EmergencyCase, String> hCategory;
    @FXML private TableColumn<EmergencyCase, String> hZone;
    @FXML private TableColumn<EmergencyCase, String> hLocation;
    @FXML private TableColumn<EmergencyCase, Integer> hSeverity;
    @FXML private TableColumn<EmergencyCase, CaseStatus> hStatus;
    @FXML private TableColumn<EmergencyCase, String> hCreated;

    @FXML private Label profileBanner;
    @FXML private TextField profNameField;
    @FXML private TextField profPhoneField;
    @FXML private TextField profEmailField;
    @FXML private ComboBox<OperationalZone> profZoneCombo;
    @FXML private TextField profAddressField;
    @FXML private TextField profLandmarkField;
    @FXML private TextField profIceNameField;
    @FXML private TextField profIcePhoneField;
    @FXML private Button saveProfileButton;

    private AppContext context;
    private MainShellController shell;
    private boolean appSuspended;
    private List<EmergencyCase> cachedCases = List.of();

    @FXML
    public void initialize() {
        heroIllustrationHost.getChildren().setAll(AmbulanceIllustration.create(195));
        pubStatActiveIcon.getChildren().setAll(IconFactory.statIcon(IconKind.ACTIVITY, "icon-teal"));
        pubStatCompletedIcon.getChildren().setAll(IconFactory.statIcon(IconKind.CHECK, "icon-green"));
        pubStatTotalIcon.getChildren().setAll(IconFactory.statIcon(IconKind.AUDIT, "icon-muted"));

        myCasesTable.setPlaceholder(UiHelpers.emptyPlaceholder(
                "No ambulance requests submitted yet. Click '+ Request Ambulance' if you need emergency transport."));
        myCasesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        historyTable.setPlaceholder(UiHelpers.emptyPlaceholder("Select a case above to inspect status updates."));
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        fullHistoryTable.setPlaceholder(UiHelpers.emptyPlaceholder("No emergency request history matching this filter."));
        fullHistoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        colCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode()));
        colPatient.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatientName()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmergencyCategory().getDisplayName()));
        colSeverity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getSeverityLevel()).asObject());
        colSeverity.setCellFactory(UiHelpers.severityCellFactory());
        colStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCaseStatus()));
        colStatus.setCellFactory(UiHelpers.caseStatusCellFactory());
        colAmbulance.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAssignedAmbulanceRegNumber() != null
                        ? c.getValue().getAssignedAmbulanceRegNumber() : "-"));
        colCreated.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getCreatedAt())));

        hCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode()));
        hPatient.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatientName()));
        hCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmergencyCategory().getDisplayName()));
        hZone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOperationalZone().getDisplayName()));
        hLocation.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLocation()));
        hSeverity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getSeverityLevel()).asObject());
        hSeverity.setCellFactory(UiHelpers.severityCellFactory());
        hStatus.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCaseStatus()));
        hStatus.setCellFactory(UiHelpers.caseStatusCellFactory());
        hCreated.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getCreatedAt())));

        colHistStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getToStatus()));
        colHistBy.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangedByName()));
        colHistNote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getChangeNote()));
        colHistTime.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getChangedAt())));

        myCasesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            showCaseDetails(newSel);
        });
        historySearchField.textProperty().addListener((o, ov, nv) -> applyHistoryFilter());

        reqCategoryCombo.getItems().setAll(EmergencyCategory.values());
        reqCategoryCombo.setValue(EmergencyCategory.GENERAL_MEDICAL);

        reqSeverityCombo.getItems().setAll(SeverityLevel.values());
        reqSeverityCombo.setValue(SeverityLevel.MODERATE);
        updateReqSeverityTiles(SeverityLevel.MODERATE);
        reqSeverityCombo.setConverter(new StringConverter<>() {
            @Override public String toString(SeverityLevel s) { return s == null ? "" : s.getDisplayText(); }
            @Override public SeverityLevel fromString(String str) { return null; }
        });

        reqZoneCombo.getItems().setAll(OperationalZone.values());
        reqZoneCombo.setValue(OperationalZone.DHAKA_METRO);
        profZoneCombo.getItems().setAll(OperationalZone.values());

        requestForOtherCheck.selectedProperty().addListener((obs, oldV, forOther) -> {
            if (!forOther && context != null) {
                context.getAuthenticationService().getCurrentUser().ifPresent(u ->
                        reqPatientNameField.setText(u.getFullName()));
            } else if (forOther) {
                reqPatientNameField.clear();
            }
        });
    }

    @Override
    public void initWorkspace(AppContext context, MainShellController shell) {
        this.context = context;
        this.shell = shell;
        cancelCaseButton.setDisable(true);
    }

    @Override
    public List<NavSection> getNavigationSections() {
        return List.of(
                new NavSection(SEC_OVERVIEW, "Dashboard & Live Tracking", IconKind.DASHBOARD),
                new NavSection(SEC_NEW_REQUEST, "Request Ambulance", IconKind.PLUS),
                new NavSection(SEC_HISTORY, "Request History", IconKind.AUDIT),
                new NavSection(SEC_PROFILE, "Profile & Contacts", IconKind.USER)
        );
    }

    @Override
    public void showSection(String sectionKey) {
        overviewSection.setVisible(SEC_OVERVIEW.equals(sectionKey));
        overviewSection.setManaged(SEC_OVERVIEW.equals(sectionKey));
        newRequestSection.setVisible(SEC_NEW_REQUEST.equals(sectionKey));
        newRequestSection.setManaged(SEC_NEW_REQUEST.equals(sectionKey));
        historySection.setVisible(SEC_HISTORY.equals(sectionKey));
        historySection.setManaged(SEC_HISTORY.equals(sectionKey));
        profileSection.setVisible(SEC_PROFILE.equals(sectionKey));
        profileSection.setManaged(SEC_PROFILE.equals(sectionKey));
    }

    @Override
    public void refreshData() {
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> new LoadedData(
                        context.getEmergencyService().getMyCases(),
                        context.getAccountRiskService().getMyRiskStatus().orElse(null),
                        context.getUserService().getOwnProfile().orElse(null),
                        context.getAuthenticationService().getCurrentUser().orElseThrow(),
                        context.getHospitalService().listHospitals(true)
                ),
                this::applyLoadedData,
                err -> UiHelpers.showError(overviewBanner, err),
                () -> shell.setGlobalLoading(false)
        );
    }

    private void applyLoadedData(LoadedData data) {
        this.cachedCases = data.cases();
        welcomeTitleLabel.setText("Welcome back, " + data.user().getFullName());

        Hospital previouslySelectedHospital = reqHospitalCombo.getValue();
        reqHospitalCombo.getItems().setAll(data.hospitals());
        if (previouslySelectedHospital != null) {
            data.hospitals().stream()
                    .filter(h -> h.getHospitalId() == previouslySelectedHospital.getHospitalId())
                    .findFirst()
                    .ifPresent(reqHospitalCombo::setValue);
        }

        myCasesTable.getItems().setAll(data.cases());
        applyHistoryFilter();

        Optional<EmergencyCase> activeCaseOpt = data.cases().stream()
                .filter(c -> !c.getCaseStatus().isTerminal())
                .findFirst();
        int activeCount = (int) data.cases().stream().filter(c -> !c.getCaseStatus().isTerminal()).count();
        int completedCount = (int) data.cases().stream()
                .filter(c -> c.getCaseStatus() == CaseStatus.COMPLETED)
                .count();
        totalRequestsLabel.setText(String.valueOf(data.cases().size()));
        completedRequestsLabel.setText(String.valueOf(completedCount));
        activeRequestsLabel.setText(String.valueOf(activeCount));

        updateActiveTrackerCard(activeCaseOpt.orElse(null));

        boolean suspended = data.user().getAccountStatus() == AccountStatus.SUSPENDED
                || (data.risk() != null && data.risk().getRiskLevel() == RiskLevel.SUSPENDED);
        this.appSuspended = suspended;

        if (suspended) {
            String reason = data.risk() != null && data.risk().getRestrictionReason() != null
                    ? data.risk().getRestrictionReason()
                    : "Restricted by administrator review.";
            privilegeStatusLabel.setText("Account status: SUSPENDED");
            privilegeChipLabel.setText("App Access: RESTRICTED");
            privilegeChipLabel.getStyleClass().setAll("chip-amber");
            UiHelpers.showErrorMessage(overviewBanner,
                    "App request privileges are suspended (" + reason
                    + "). For urgent emergencies, call the 999 hotline immediately.");
            UiHelpers.showErrorMessage(requestFormBanner,
                    "App submissions are disabled while account privileges are suspended. Telephone hotline remains active.");
        } else {
            privilegeStatusLabel.setText("Account status: ACTIVE");
            privilegeChipLabel.setText("App Access: ACTIVE");
            privilegeChipLabel.getStyleClass().setAll("chip-green");
            UiHelpers.clearBanner(overviewBanner);
        }
        submitRequestButton.setDisable(suspended);
        quickNewRequestBtn.setDisable(suspended);

        reqCallerNameField.setText(data.user().getFullName());
        reqCallerPhoneField.setText(data.user().getPhone());
        if (!requestForOtherCheck.isSelected() && reqPatientNameField.getText().isBlank()) {
            reqPatientNameField.setText(data.user().getFullName());
        }

        profNameField.setText(data.user().getFullName());
        profPhoneField.setText(data.user().getPhone());
        profEmailField.setText(data.user().getEmail() != null ? data.user().getEmail() : "");
        if (data.profile() != null) {
            if (data.profile().getDefaultZone() != null) {
                profZoneCombo.setValue(data.profile().getDefaultZone());
                reqZoneCombo.setValue(data.profile().getDefaultZone());
            }
            profAddressField.setText(nullToEmpty(data.profile().getAddressLine()));
            profLandmarkField.setText(nullToEmpty(data.profile().getLandmarkNote()));
            profIceNameField.setText(nullToEmpty(data.profile().getEmergencyContactName()));
            profIcePhoneField.setText(nullToEmpty(data.profile().getEmergencyContactPhone()));
            if (reqLocationField.getText().isBlank() && data.profile().getAddressLine() != null) {
                reqLocationField.setText(data.profile().getAddressLine());
            }
            if (reqLandmarkField.getText().isBlank() && data.profile().getLandmarkNote() != null) {
                reqLandmarkField.setText(data.profile().getLandmarkNote());
            }
        }

        shell.setNotifications(activeCaseOpt
                .map(ec -> List.of("Active request " + ec.getCaseCode() + ": " + ec.getCaseStatus().getDisplayName()))
                .orElse(List.of("No active ambulance requests. App ready.")));

        if (!data.cases().isEmpty() && myCasesTable.getSelectionModel().getSelectedItem() == null) {
            myCasesTable.getSelectionModel().selectFirst();
        }
    }

    private void updateActiveTrackerCard(EmergencyCase activeCase) {
        if (activeCase == null) {
            activeTrackerCard.setVisible(false);
            activeTrackerCard.setManaged(false);
            return;
        }
        activeTrackerCard.setVisible(true);
        activeTrackerCard.setManaged(true);
        activeTrackerTitle.setText("Active Dispatch Tracker \u2014 " + activeCase.getCaseCode()
                + " (" + activeCase.getPatientName() + ")");
        activeTrackerUnit.setText(activeCase.getAssignedAmbulanceRegNumber() != null
                ? "Unit " + activeCase.getAssignedAmbulanceRegNumber()
                : "Awaiting Dispatch");

        CaseStatus[] stages = {
                CaseStatus.SUBMITTED, CaseStatus.UNDER_REVIEW, CaseStatus.AMBULANCE_ASSIGNED,
                CaseStatus.EN_ROUTE, CaseStatus.ARRIVED, CaseStatus.PATIENT_PICKED_UP, CaseStatus.HOSPITAL_ARRIVAL
        };
        int currentOrdinal = switch (activeCase.getCaseStatus()) {
            case SUBMITTED -> 0;
            case UNDER_REVIEW, UNAVAILABLE -> 1;
            case AMBULANCE_ASSIGNED -> 2;
            case EN_ROUTE -> 3;
            case ARRIVED -> 4;
            case PATIENT_PICKED_UP -> 5;
            case HOSPITAL_ARRIVAL, COMPLETED -> 6;
            case CANCELLED -> -1;
        };

        trackingStepperPane.getChildren().clear();
        for (int i = 0; i < stages.length; i++) {
            Label pill = new Label((i + 1) + ". " + stages[i].getDisplayName());
            pill.getStyleClass().add("stepper-pill");
            if (i < currentOrdinal) {
                pill.getStyleClass().add("stepper-pill-done");
            } else if (i == currentOrdinal) {
                pill.getStyleClass().add("stepper-pill-active");
            }
            trackingStepperPane.getChildren().add(pill);
        }
    }

    private void applyHistoryFilter() {
        String query = historySearchField.getText() == null ? "" : historySearchField.getText().trim().toLowerCase(Locale.ROOT);
        List<EmergencyCase> filtered = cachedCases.stream()
                .filter(c -> query.isEmpty()
                        || c.getCaseCode().toLowerCase(Locale.ROOT).contains(query)
                        || c.getPatientName().toLowerCase(Locale.ROOT).contains(query)
                        || c.getLocation().toLowerCase(Locale.ROOT).contains(query)
                        || c.getEmergencyCategory().getDisplayName().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        fullHistoryTable.getItems().setAll(filtered);
    }

    private void showCaseDetails(EmergencyCase ec) {
        if (ec == null) {
            detailHeaderLabel.setText("Select a request from the table to view details and timeline.");
            detailBox.setVisible(false);
            detailBox.setManaged(false);
            cancelCaseButton.setDisable(true);
            historyTable.getItems().clear();
            return;
        }
        detailHeaderLabel.setText(ec.getCaseCode() + " \u2014 " + ec.getEmergencyCategory().getDisplayName()
                + " (" + ec.getOperationalZone().getDisplayName() + ")");
        detailLocationLabel.setText("Location: " + ec.getLocation() + "  |  Landmark: " + ec.getLandmark());
        detailConditionLabel.setText("Condition: " + ec.getConditionDescription());
        detailHospitalLabel.setText("Destination Hospital: "
                + (ec.getDestinationHospitalName() != null ? ec.getDestinationHospitalName() : "Not yet assigned")
                + "  |  Ambulance: "
                + (ec.getAssignedAmbulanceRegNumber() != null ? ec.getAssignedAmbulanceRegNumber() : "Pending"));
        detailBox.setVisible(true);
        detailBox.setManaged(true);
        cancelCaseButton.setDisable(!ec.getCaseStatus().isPublicCancelAllowed());

        AsyncTaskRunner.run(
                () -> context.getEmergencyService().getCaseHistory(ec.getCaseId()),
                items -> historyTable.getItems().setAll(items),
                err -> UiHelpers.showError(overviewBanner, err),
                null
        );
    }

    @FXML
    private void handleOpenNewRequest() {
        shell.selectSection(SEC_NEW_REQUEST);
    }

    @FXML
    private void handleOpenHistory() {
        shell.selectSection(SEC_HISTORY);
    }

    @FXML
    private void handleSelectForSelf() {
        reqForSelfBtn.setSelected(true);
        reqForOtherBtn.setSelected(false);
        requestForOtherCheck.setSelected(false);
    }

    @FXML
    private void handleSelectForOther() {
        reqForSelfBtn.setSelected(false);
        reqForOtherBtn.setSelected(true);
        requestForOtherCheck.setSelected(true);
    }

    @FXML
    private void handleSelectReqSeverity(ActionEvent event) {
        Object src = event.getSource();
        SeverityLevel picked = SeverityLevel.MODERATE;
        if (src == reqSev1Btn) picked = SeverityLevel.MINOR;
        else if (src == reqSev2Btn) picked = SeverityLevel.LOW;
        else if (src == reqSev3Btn) picked = SeverityLevel.MODERATE;
        else if (src == reqSev4Btn) picked = SeverityLevel.SERIOUS;
        else if (src == reqSev5Btn) picked = SeverityLevel.CRITICAL;
        reqSeverityCombo.setValue(picked);
        updateReqSeverityTiles(picked);
    }

    private void updateReqSeverityTiles(SeverityLevel level) {
        ToggleButton[] btns = {reqSev1Btn, reqSev2Btn, reqSev3Btn, reqSev4Btn, reqSev5Btn};
        String[] activeCls = {
                "severity-tile-selected-low",
                "severity-tile-selected-low",
                "severity-tile-selected-blue",
                "severity-tile-selected-amber",
                "severity-tile-selected-red"
        };
        int idx = level != null ? level.getLevel() - 1 : 2;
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
    private void handleSubmitRequest() {
        if (appSuspended) {
            return;
        }
        UiHelpers.clearBanner(requestFormBanner);
        Integer parsedAge = null;
        String rawAge = reqPatientAgeField.getText();
        if (rawAge != null && !rawAge.isBlank()) {
            try {
                parsedAge = Integer.parseInt(rawAge.trim());
            } catch (NumberFormatException ex) {
                UiHelpers.showWarning(requestFormBanner, "Patient age must be a valid whole number.");
                return;
            }
        }
        StringBuilder condition = new StringBuilder(
                reqConditionArea.getText() == null ? "" : reqConditionArea.getText().trim());
        String instr = reqInstructionsField.getText() == null ? "" : reqInstructionsField.getText().trim();
        if (!instr.isEmpty() && !condition.isEmpty()) {
            condition.append(" | Instructions: ").append(instr);
        }

        SeverityLevel sev = reqSeverityCombo.getValue();
        Hospital preferredHospital = reqHospitalCombo.getValue();
        Long preferredHospitalId = preferredHospital != null ? preferredHospital.getHospitalId() : null;
        AppRequestCommand cmd = new AppRequestCommand(
                reqCallerNameField.getText(),
                reqCallerPhoneField.getText(),
                reqPatientNameField.getText(),
                parsedAge,
                requestForOtherCheck.isSelected(),
                reqCategoryCombo.getValue(),
                condition.toString(),
                sev == null ? 3 : sev.getLevel(),
                reqZoneCombo.getValue(),
                reqLocationField.getText(),
                reqLandmarkField.getText(),
                preferredHospitalId
        );

        submitRequestButton.setDisable(true);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> context.getEmergencyService().createAppRequest(cmd),
                created -> {
                    handleClearRequestForm();
                    UiHelpers.showSuccess(overviewBanner,
                            "Emergency request " + created.getCaseCode() + " submitted to Dhaka Control Center.");
                    shell.selectSection(SEC_OVERVIEW);
                    refreshData();
                },
                err -> UiHelpers.showError(requestFormBanner, err),
                () -> {
                    submitRequestButton.setDisable(appSuspended);
                    shell.setGlobalLoading(false);
                }
        );
    }

    @FXML
    private void handleClearRequestForm() {
        reqConditionArea.clear();
        reqInstructionsField.clear();
        reqPatientAgeField.clear();
        reqHospitalCombo.setValue(null);
        reqSeverityCombo.setValue(SeverityLevel.MODERATE);
        updateReqSeverityTiles(SeverityLevel.MODERATE);
        if (requestForOtherCheck.isSelected()) {
            reqPatientNameField.clear();
        }
    }

    @FXML
    private void handleCancelSelectedCase() {
        EmergencyCase selected = myCasesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Optional<String> reasonOpt = UiHelpers.promptRequiredReason(
                "Cancel Emergency Request",
                "Cancel " + selected.getCaseCode() + " (" + selected.getPatientName() + ")?",
                "Cancellation reason:");
        if (reasonOpt.isEmpty()) {
            return;
        }
        cancelCaseButton.setDisable(true);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.runVoid(
                () -> context.getEmergencyService().cancelByPublicUser(selected.getCaseId(), reasonOpt.get()),
                () -> {
                    UiHelpers.showSuccess(overviewBanner, "Case " + selected.getCaseCode() + " has been cancelled.");
                    refreshData();
                },
                err -> {
                    UiHelpers.showError(overviewBanner, err);
                    cancelCaseButton.setDisable(false);
                },
                () -> shell.setGlobalLoading(false)
        );
    }

    @FXML
    private void handleSaveProfile() {
        UiHelpers.clearBanner(profileBanner);
        saveProfileButton.setDisable(true);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> context.getUserService().updateOwnProfile(
                        profNameField.getText(),
                        profPhoneField.getText(),
                        profEmailField.getText(),
                        profZoneCombo.getValue(),
                        profAddressField.getText(),
                        profLandmarkField.getText(),
                        profIceNameField.getText(),
                        profIcePhoneField.getText()),
                updated -> UiHelpers.showSuccess(profileBanner, "Profile updated successfully."),
                err -> UiHelpers.showError(profileBanner, err),
                () -> {
                    saveProfileButton.setDisable(false);
                    shell.setGlobalLoading(false);
                }
        );
    }

    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private record LoadedData(List<EmergencyCase> cases, AccountRisk risk, UserProfile profile, User user,
                              List<Hospital> hospitals) {}
}
