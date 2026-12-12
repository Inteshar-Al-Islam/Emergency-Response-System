package com.emergency.controller.dashboard;

import com.emergency.config.AppContext;
import com.emergency.controller.common.MainShellController;
import com.emergency.controller.common.UiHelpers;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.AmbulancePersonnel;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AssignmentStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.theme.ThemeManager;
import com.emergency.ui.AmbulanceIllustration;
import com.emergency.ui.IconFactory;
import com.emergency.ui.IconFactory.IconKind;
import com.emergency.util.AsyncTaskRunner;
import com.emergency.util.DateTimeUtil;
import java.util.List;
import java.util.Optional;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class PersonnelDashboardController implements RoleViewController {

    private static final String SEC_ACTIVE = "active";
    private static final String SEC_HISTORY = "history";

    @FXML private ScrollPane activeSection;
    @FXML private VBox historySection;

    @FXML private Label opsBanner;
    @FXML private Label crewVehicleBadge;
    @FXML private StackPane heroIllustrationHost;
    @FXML private StackPane crewStatAmbIcon;
    @FXML private StackPane crewStatCodeIcon;
    @FXML private StackPane crewStatStageIcon;
    @FXML private Label crewIdentityLabel;
    @FXML private Label heroHeadlineLabel;
    @FXML private Label vehicleDetailsLabel;
    @FXML private Button updateConditionBtn;
    @FXML private Button reportVehicleIssueBtn;

    @FXML private Label sideUnitRegLabel;
    @FXML private Label sideUnitTypeLabel;
    @FXML private Label sideUnitZoneLabel;
    @FXML private Label sideUnitNotesLabel;
    @FXML private Label histTotalLabel;
    @FXML private Label histCompletedLabel;
    @FXML private Label histUnitsLabel;

    @FXML private Label vehicleLabel;
    @FXML private Label activeCaseCodeLabel;
    @FXML private Label currentStageLabel;

    @FXML private VBox emptyAssignmentCard;
    @FXML private VBox activeCaseCard;
    @FXML private Label caseHeaderLabel;
    @FXML private Label assignmentBadgeLabel;
    @FXML private FlowPane missionStepperPane;
    @FXML private Label casePatientLabel;
    @FXML private Label caseLocationLabel;
    @FXML private Label caseConditionLabel;
    @FXML private Label caseHospitalLabel;
    @FXML private TextField fieldNoteField;

    @FXML private Button ackBtn;
    @FXML private Button enRouteBtn;
    @FXML private Button arrivedBtn;
    @FXML private Button pickedUpBtn;
    @FXML private Button hospitalArrivalBtn;
    @FXML private Button completeBtn;
    @FXML private Button inabilityBtn;

    @FXML private TableView<AmbulanceAssignment> historyTable;
    @FXML private TableColumn<AmbulanceAssignment, String> hCase;
    @FXML private TableColumn<AmbulanceAssignment, String> hUnit;
    @FXML private TableColumn<AmbulanceAssignment, String> hStatus;
    @FXML private TableColumn<AmbulanceAssignment, String> hHospital;
    @FXML private TableColumn<AmbulanceAssignment, String> hAssigned;
    @FXML private TableColumn<AmbulanceAssignment, String> hReleased;
    @FXML private TableColumn<AmbulanceAssignment, String> hReason;

    private AppContext context;
    private MainShellController shell;
    private AmbulanceAssignment activeAssignment;
    private Ambulance rosteredAmbulance;

    @FXML
    public void initialize() {
        heroIllustrationHost.getChildren().setAll(AmbulanceIllustration.create(195));
        crewStatAmbIcon.getChildren().setAll(IconFactory.statIcon(IconKind.AMBULANCE, "icon-teal"));
        crewStatCodeIcon.getChildren().setAll(IconFactory.statIcon(IconKind.AUDIT, "icon-muted"));
        crewStatStageIcon.getChildren().setAll(IconFactory.statIcon(IconKind.ACTIVITY, "icon-green"));

        historyTable.setPlaceholder(UiHelpers.emptyPlaceholder("No past or active ambulance assignments found for your profile."));
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        hCase.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCaseCode()));
        hUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAmbulanceRegistrationNumber()));
        hStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAssignmentStatus().getDisplayName()));
        hHospital.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDestinationHospitalName() != null ? c.getValue().getDestinationHospitalName() : "-"));
        hAssigned.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getAssignedAt())));
        hReleased.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.format(c.getValue().getReleasedAt())));
        hReason.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getReleaseReason() != null ? c.getValue().getReleaseReason() : "-"));
    }

    @Override
    public void initWorkspace(AppContext context, MainShellController shell) {
        this.context = context;
        this.shell = shell;
        updateConditionBtn.setDisable(true);
        reportVehicleIssueBtn.setDisable(true);
    }

    @Override
    public List<NavSection> getNavigationSections() {
        return List.of(
                new NavSection(SEC_ACTIVE, "Assigned Mission Console", IconKind.AMBULANCE),
                new NavSection(SEC_HISTORY, "Mission History", IconKind.AUDIT)
        );
    }

    @Override
    public void showSection(String sectionKey) {
        activeSection.setVisible(SEC_ACTIVE.equals(sectionKey));
        activeSection.setManaged(SEC_ACTIVE.equals(sectionKey));
        historySection.setVisible(SEC_HISTORY.equals(sectionKey));
        historySection.setManaged(SEC_HISTORY.equals(sectionKey));
    }

    @Override
    public void refreshData() {
        shell.setGlobalLoading(true);
        AsyncTaskRunner.run(
                () -> {
                    AmbulancePersonnel profile = context.getAmbulanceOperationService().getMyPersonnelProfile();
                    List<Ambulance> vehicles = context.getAmbulanceOperationService().getMyAssignedVehicles();
                    Optional<AmbulanceAssignment> activeOpt = context.getAmbulanceOperationService().getMyActiveAssignment();
                    EmergencyCase ec = activeOpt.isPresent()
                            ? context.getEmergencyService().getCaseDetails(activeOpt.get().getCaseId())
                            : null;
                    List<AmbulanceAssignment> hist = context.getAmbulanceOperationService().getMyOperationalHistory();
                    return new CrewSnapshot(profile, vehicles, activeOpt.orElse(null), ec, hist);
                },
                this::applySnapshot,
                err -> UiHelpers.showError(opsBanner, err),
                () -> shell.setGlobalLoading(false)
        );
    }

    private void applySnapshot(CrewSnapshot snap) {
        AmbulancePersonnel prof = snap.profile();
        crewIdentityLabel.setText(prof.getFullName() + "  \u00B7  " + prof.getEmployeeCode()
                + " (" + prof.getQualificationLevel().name().replace('_', ' ') + ")");

        this.rosteredAmbulance = snap.vehicles().isEmpty() ? null : snap.vehicles().get(0);
        boolean hasActiveMission = snap.assignment() != null;
        reportVehicleIssueBtn.setDisable(rosteredAmbulance == null);
        updateConditionBtn.setDisable(rosteredAmbulance == null || hasActiveMission);

        if (rosteredAmbulance == null) {
            vehicleLabel.setText("Unassigned");
            vehicleDetailsLabel.setText("No active vehicle rostered. Contact Administrator for fleet assignment.");
            updateConditionBtn.setText("Update Condition");
            crewVehicleBadge.setText("Unassigned");
            crewVehicleBadge.getStyleClass().setAll("badge-neutral");
            heroHeadlineLabel.setText("No ambulance rostered");
            sideUnitRegLabel.setText("Unassigned");
            sideUnitTypeLabel.setText("No rostered unit");
            sideUnitZoneLabel.setText("Zone: -");
            sideUnitNotesLabel.setText("Equipment notes: -");
        } else {
            boolean isOos = rosteredAmbulance.getOperationalStatus() == AmbulanceStatus.OUT_OF_SERVICE;
            updateConditionBtn.getStyleClass().removeAll("btn-success", "btn-warning", "btn-secondary");
            updateConditionBtn.getStyleClass().add(isOos ? "btn-success" : "btn-warning");
            updateConditionBtn.setText(isOos ? "Mark Available" : "Mark Out of Service");
            vehicleLabel.setText(rosteredAmbulance.getRegistrationNumber() + " (" + rosteredAmbulance.getOperationalStatus().getDisplayName() + ")");
            vehicleDetailsLabel.setText("Unit: " + rosteredAmbulance.getRegistrationNumber()
                    + "  \u00B7  " + rosteredAmbulance.getAmbulanceType().getDisplayName()
                    + "  \u00B7  Zone: " + rosteredAmbulance.getOperationalZone().getDisplayName()
                    + (rosteredAmbulance.getNotes() != null ? "  |  Notes: " + rosteredAmbulance.getNotes() : ""));
            crewVehicleBadge.setText(rosteredAmbulance.getOperationalStatus().getDisplayName());
            crewVehicleBadge.getStyleClass().setAll(
                    isOos ? "chip-amber" : (hasActiveMission ? "chip-blue" : "chip-green"));
            heroHeadlineLabel.setText(hasActiveMission
                    ? "Active emergency assignment"
                    : (isOos ? "Vehicle out of service" : "Ready for the next mission"));
            sideUnitRegLabel.setText(rosteredAmbulance.getRegistrationNumber());
            sideUnitTypeLabel.setText(rosteredAmbulance.getAmbulanceType().getDisplayName());
            sideUnitZoneLabel.setText("Zone: " + rosteredAmbulance.getOperationalZone().getDisplayName());
            sideUnitNotesLabel.setText("Notes: " + (rosteredAmbulance.getNotes() != null
                    ? rosteredAmbulance.getNotes() : "Standard readiness"));
        }

        historyTable.getItems().setAll(snap.history());
        histTotalLabel.setText(String.valueOf(snap.history().size()));
        histCompletedLabel.setText(String.valueOf(snap.history().stream()
                .filter(h -> h.getAssignmentStatus() == AssignmentStatus.COMPLETED).count()));
        histUnitsLabel.setText(String.valueOf(snap.history().stream()
                .map(AmbulanceAssignment::getAmbulanceRegistrationNumber).distinct().count()));
        this.activeAssignment = snap.assignment();

        if (snap.assignment() == null || snap.activeCase() == null) {
            activeCaseCodeLabel.setText("None");
            currentStageLabel.setText("Standby");
            emptyAssignmentCard.setVisible(true);
            emptyAssignmentCard.setManaged(true);
            activeCaseCard.setVisible(false);
            activeCaseCard.setManaged(false);
            shell.setNotifications(List.of("Standby: monitoring Dhaka Control Center for assignments."));
            return;
        }

        EmergencyCase ec = snap.activeCase();
        AmbulanceAssignment aa = snap.assignment();
        activeCaseCodeLabel.setText(ec.getCaseCode());
        currentStageLabel.setText(ec.getCaseStatus().getDisplayName());
        assignmentBadgeLabel.setText(aa.getAssignmentStatus().getDisplayName());

        emptyAssignmentCard.setVisible(false);
        emptyAssignmentCard.setManaged(false);
        activeCaseCard.setVisible(true);
        activeCaseCard.setManaged(true);

        caseHeaderLabel.setText(ec.getCaseCode() + " \u00B7 Severity " + ec.getSeverityLevel() + " \u00B7 "
                + ec.getEmergencyCategory().getDisplayName() + " [" + aa.getAmbulanceRegistrationNumber() + "]");
        casePatientLabel.setText("Patient: " + ec.getPatientName()
                + (ec.getPatientAge() != null ? " (Age " + ec.getPatientAge() + ")" : "")
                + "  |  Caller: " + ec.getCallerName() + " (" + ec.getCallerPhone() + ")");
        caseLocationLabel.setText("Zone: " + ec.getOperationalZone().getDisplayName()
                + "  |  Location: " + ec.getLocation() + "  |  Landmark: " + ec.getLandmark());
        caseConditionLabel.setText("Condition: " + ec.getConditionDescription());
        caseHospitalLabel.setText("Destination Hospital: "
                + (aa.getDestinationHospitalName() != null ? aa.getDestinationHospitalName() : "To be coordinated with Dispatcher"));

        updateMissionStepper(aa.getAssignmentStatus(), ec.getCaseStatus());

        CaseStatus cs = ec.getCaseStatus();
        ackBtn.setDisable(aa.getAssignmentStatus() != AssignmentStatus.ASSIGNED);
        enRouteBtn.setDisable(cs != CaseStatus.AMBULANCE_ASSIGNED);
        arrivedBtn.setDisable(cs != CaseStatus.EN_ROUTE);
        pickedUpBtn.setDisable(cs != CaseStatus.ARRIVED);
        hospitalArrivalBtn.setDisable(cs != CaseStatus.PATIENT_PICKED_UP);
        completeBtn.setDisable(cs != CaseStatus.HOSPITAL_ARRIVAL);
        inabilityBtn.setDisable(!aa.getAssignmentStatus().canPersonnelReportInability());

        shell.setNotifications(List.of(
                "Active Mission: " + ec.getCaseCode() + " (" + ec.getLocation() + ") - " + ec.getCaseStatus().getDisplayName()));
    }

    private void updateMissionStepper(AssignmentStatus assignStatus, CaseStatus caseStatus) {
        String[] labels = {
                "1. Acknowledged", "2. En Route", "3. Arrived",
                "4. Picked Up", "5. Hospital Arrival", "6. Completed"
        };
        int activeStep = switch (caseStatus) {
            case AMBULANCE_ASSIGNED -> (assignStatus == AssignmentStatus.ACKNOWLEDGED ? 1 : 0);
            case EN_ROUTE -> 2;
            case ARRIVED -> 3;
            case PATIENT_PICKED_UP -> 4;
            case HOSPITAL_ARRIVAL -> 5;
            case COMPLETED -> 6;
            default -> 0;
        };

        missionStepperPane.getChildren().clear();
        for (int i = 0; i < labels.length; i++) {
            Label step = new Label(labels[i]);
            step.getStyleClass().add("stepper-pill");
            if (i < activeStep) {
                step.getStyleClass().add("stepper-pill-done");
            } else if (i == activeStep) {
                step.getStyleClass().add("stepper-pill-active");
            }
            missionStepperPane.getChildren().add(step);
        }
    }

    @FXML
    private void handleOpenHistory() {
        shell.selectSection(SEC_HISTORY);
    }

    @FXML
    private void handleAcknowledge() {
        if (activeAssignment == null) return;
        runCrewAction(() -> context.getAmbulanceOperationService().acknowledgeAssignment(activeAssignment.getAssignmentId()),
                "Dispatch acknowledged.");
    }

    @FXML private void handleEnRoute() { advanceTo(CaseStatus.EN_ROUTE, "Marked En Route."); }
    @FXML private void handleArrived() { advanceTo(CaseStatus.ARRIVED, "Marked Arrived at Scene."); }
    @FXML private void handlePickedUp() { advanceTo(CaseStatus.PATIENT_PICKED_UP, "Marked Patient Picked Up."); }
    @FXML private void handleHospitalArrival() { advanceTo(CaseStatus.HOSPITAL_ARRIVAL, "Marked Hospital Arrival."); }
    @FXML private void handleComplete() { advanceTo(CaseStatus.COMPLETED, "Transport completed; vehicle now Available."); }

    private void advanceTo(CaseStatus status, String msg) {
        if (activeAssignment == null) return;
        String note = fieldNoteField.getText();
        runCrewAction(() -> context.getAmbulanceOperationService().advanceFieldStatus(activeAssignment.getAssignmentId(), status, note),
                msg, fieldNoteField::clear);
    }

    @FXML
    private void handleInability() {
        if (activeAssignment == null) return;
        Optional<String> reasonOpt = UiHelpers.promptRequiredReason(
                "Report Unable to Respond",
                "Release " + activeAssignment.getCaseCode() + " back to control center?",
                "Reason (e.g. Mechanical fault, blocked highway):");
        if (reasonOpt.isEmpty()) {
            return;
        }
        Alert vehiclePrompt = new Alert(Alert.AlertType.CONFIRMATION,
                "Should this ambulance also be placed Out of Service (mechanical/crew issue)?",
                ButtonType.YES, ButtonType.NO);
        vehiclePrompt.setTitle("Vehicle Availability");
        vehiclePrompt.setHeaderText(null);
        ThemeManager.getInstance().styleDialog(vehiclePrompt);
        boolean markOutOfService = vehiclePrompt.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;

        runCrewAction(() -> context.getAmbulanceOperationService().reportInabilityToRespond(
                activeAssignment.getAssignmentId(), reasonOpt.get(), markOutOfService),
                "Reported inability to respond; case returned to Dispatcher review.");
    }

    @FXML
    private void handleUpdateVehicleCondition() {
        if (rosteredAmbulance == null) {
            return;
        }
        boolean currentlyOos = rosteredAmbulance.getOperationalStatus() == AmbulanceStatus.OUT_OF_SERVICE;
        AmbulanceStatus targetStatus = currentlyOos ? AmbulanceStatus.AVAILABLE : AmbulanceStatus.OUT_OF_SERVICE;
        String actionTitle = currentlyOos ? "Mark Vehicle Available" : "Mark Vehicle Out of Service";
        String header = currentlyOos
                ? "Return " + rosteredAmbulance.getRegistrationNumber() + " to AVAILABLE status?"
                : "Set " + rosteredAmbulance.getRegistrationNumber() + " to OUT OF SERVICE status?";
        String prompt = currentlyOos
                ? "Resolution / inspection note (e.g. Tire replaced, ready for dispatch):"
                : "Reason / condition note (e.g. Engine check required):";

        Optional<String> noteOpt = UiHelpers.promptRequiredReason(actionTitle, header, prompt);
        if (noteOpt.isEmpty()) {
            return;
        }
        String successMsg = rosteredAmbulance.getRegistrationNumber() + " updated to "
                + targetStatus.getDisplayName() + ".";
        runCrewAction(() -> context.getAmbulanceOperationService().updateVehicleCondition(
                rosteredAmbulance.getAmbulanceId(), targetStatus, noteOpt.get()),
                successMsg);
    }

    @FXML
    private void handleReportVehicleIssue() {
        if (rosteredAmbulance == null) {
            return;
        }
        Optional<String> issueOpt = UiHelpers.promptRequiredReason(
                "Report Vehicle Issue",
                "Log equipment or mechanical issue for " + rosteredAmbulance.getRegistrationNumber(),
                "Describe vehicle / equipment issue:");
        if (issueOpt.isEmpty()) {
            return;
        }
        Alert oosPrompt = new Alert(Alert.AlertType.CONFIRMATION,
                "Mark " + rosteredAmbulance.getRegistrationNumber() + " as OUT OF SERVICE immediately?",
                ButtonType.YES, ButtonType.NO);
        oosPrompt.setTitle("Out of Service Status");
        oosPrompt.setHeaderText(null);
        ThemeManager.getInstance().styleDialog(oosPrompt);
        boolean markOos = oosPrompt.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;

        runCrewAction(() -> context.getAmbulanceOperationService().reportVehicleIssue(
                rosteredAmbulance.getAmbulanceId(), issueOpt.get(), markOos),
                "Vehicle issue logged for " + rosteredAmbulance.getRegistrationNumber() + ".");
    }

    private void runCrewAction(Runnable work, String successMessage) {
        runCrewAction(work, successMessage, null);
    }

    private void runCrewAction(Runnable work, String successMessage, Runnable onSuccessClear) {
        UiHelpers.clearBanner(opsBanner);
        shell.setGlobalLoading(true);
        AsyncTaskRunner.runVoid(
                work,
                () -> {
                    if (onSuccessClear != null) {
                        onSuccessClear.run();
                    }
                    UiHelpers.showSuccess(opsBanner, successMessage);
                    refreshData();
                },
                err -> {
                    UiHelpers.showError(opsBanner, err);
                    refreshData();
                },
                () -> shell.setGlobalLoading(false)
        );
    }

    private record CrewSnapshot(
            AmbulancePersonnel profile,
            List<Ambulance> vehicles,
            AmbulanceAssignment assignment,
            EmergencyCase activeCase,
            List<AmbulanceAssignment> history) {}
}
