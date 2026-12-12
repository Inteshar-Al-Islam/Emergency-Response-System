package com.emergency.config;

import com.emergency.dao.auth.RoleDao;
import com.emergency.dao.auth.UserDao;
import com.emergency.dao.auth.UserPreferenceDao;
import com.emergency.dao.auth.UserProfileDao;
import com.emergency.dao.dispatch.AmbulanceAssignmentDao;
import com.emergency.dao.dispatch.AmbulanceDao;
import com.emergency.dao.dispatch.AmbulancePersonnelDao;
import com.emergency.dao.dispatch.AssignmentStatusHistoryDao;
import com.emergency.dao.dispatch.HospitalDao;
import com.emergency.dao.governance.AccountRiskDao;
import com.emergency.dao.governance.AuditLogDao;
import com.emergency.dao.governance.MisuseRecordDao;
import com.emergency.dao.governance.ReportDao;
import com.emergency.dao.intake.CaseStatusHistoryDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.dao.routing.DispatchRouteDao;
import com.emergency.dao.routing.RoadNetworkDao;
import com.emergency.security.SessionContext;
import com.emergency.service.auth.AuthenticationService;
import com.emergency.service.auth.UserService;
import com.emergency.service.dispatch.AmbulanceOperationService;
import com.emergency.service.dispatch.AmbulanceService;
import com.emergency.service.dispatch.DispatchService;
import com.emergency.service.dispatch.HospitalService;
import com.emergency.service.governance.AccountRiskService;
import com.emergency.service.governance.AuditService;
import com.emergency.service.governance.ReportService;
import com.emergency.service.intake.EmergencyPriorityService;
import com.emergency.service.intake.EmergencyService;
import com.emergency.service.intake.TelephoneRegistrationService;
import com.emergency.service.routing.RouteOptimizationService;

/**
 * Lightweight composition root wiring DAOs, TransactionManager, SessionContext, and Services.
 */
public class AppContext implements AutoCloseable {

    private final EmbeddedDatabaseManager databaseManager;
    private final DatabaseConfig databaseConfig;
    private final ConnectionProvider connectionProvider;
    private final TransactionManager transactionManager;
    private final SessionContext sessionContext;

    private final AuditService auditService;
    private final AuthenticationService authenticationService;
    private final UserService userService;
    private final HospitalService hospitalService;
    private final AmbulanceService ambulanceService;
    private final EmergencyService emergencyService;
    private final EmergencyPriorityService emergencyPriorityService;
    private final TelephoneRegistrationService telephoneRegistrationService;
    private final DispatchService dispatchService;
    private final RouteOptimizationService routeOptimizationService;
    private final AmbulanceOperationService ambulanceOperationService;
    private final AccountRiskService accountRiskService;
    private final ReportService reportService;

    public AppContext(DatabaseConfig initialConfig) {
        this.databaseManager = EmbeddedDatabaseManager.startIfNeeded(initialConfig);
        this.databaseConfig = databaseManager.getResolvedConfig();
        this.connectionProvider = new JdbcConnectionProvider(this.databaseConfig);
        this.transactionManager = new TransactionManager(connectionProvider);
        this.sessionContext = new SessionContext();

        RoleDao roleDao = new RoleDao();
        UserDao userDao = new UserDao();
        UserProfileDao userProfileDao = new UserProfileDao();
        UserPreferenceDao userPreferenceDao = new UserPreferenceDao();
        HospitalDao hospitalDao = new HospitalDao();
        AmbulancePersonnelDao personnelDao = new AmbulancePersonnelDao();
        AmbulanceDao ambulanceDao = new AmbulanceDao();
        EmergencyCaseDao emergencyCaseDao = new EmergencyCaseDao();
        CaseStatusHistoryDao caseStatusHistoryDao = new CaseStatusHistoryDao();
        AmbulanceAssignmentDao assignmentDao = new AmbulanceAssignmentDao();
        AssignmentStatusHistoryDao assignmentHistoryDao = new AssignmentStatusHistoryDao();
        AccountRiskDao accountRiskDao = new AccountRiskDao();
        MisuseRecordDao misuseRecordDao = new MisuseRecordDao();
        AuditLogDao auditLogDao = new AuditLogDao();
        ReportDao reportDao = new ReportDao();
        RoadNetworkDao roadNetworkDao = new RoadNetworkDao();
        DispatchRouteDao dispatchRouteDao = new DispatchRouteDao();

        this.auditService = new AuditService(transactionManager, auditLogDao, sessionContext);
        this.authenticationService = new AuthenticationService(
                transactionManager, userDao, roleDao, userProfileDao, accountRiskDao, auditService, sessionContext);
        this.userService = new UserService(
                transactionManager, userDao, roleDao, userProfileDao, userPreferenceDao, personnelDao,
                assignmentDao, auditService, sessionContext);
        this.hospitalService = new HospitalService(
                transactionManager, hospitalDao, auditService, sessionContext);
        this.ambulanceService = new AmbulanceService(
                transactionManager, ambulanceDao, personnelDao, assignmentDao, auditService, sessionContext);
        this.emergencyService = new EmergencyService(
                transactionManager, emergencyCaseDao, caseStatusHistoryDao, assignmentDao,
                assignmentHistoryDao, ambulanceDao, hospitalDao, userDao, accountRiskDao, misuseRecordDao,
                auditService, sessionContext);
        this.emergencyPriorityService = new EmergencyPriorityService(
                transactionManager, emergencyCaseDao, caseStatusHistoryDao, auditService, sessionContext);
        this.telephoneRegistrationService = new TelephoneRegistrationService(
                transactionManager, emergencyCaseDao, caseStatusHistoryDao, hospitalDao, auditService, sessionContext);
        this.routeOptimizationService = new RouteOptimizationService(
                transactionManager, roadNetworkDao, dispatchRouteDao, ambulanceDao,
                emergencyCaseDao, hospitalDao, auditService, sessionContext);
        this.dispatchService = new DispatchService(
                transactionManager, ambulanceDao, emergencyCaseDao, assignmentDao, hospitalDao,
                caseStatusHistoryDao, assignmentHistoryDao, dispatchRouteDao, routeOptimizationService,
                auditService, sessionContext);
        this.ambulanceOperationService = new AmbulanceOperationService(
                transactionManager, personnelDao, assignmentDao, ambulanceDao, emergencyCaseDao,
                caseStatusHistoryDao, assignmentHistoryDao, auditService, sessionContext);
        this.accountRiskService = new AccountRiskService(
                transactionManager, accountRiskDao, misuseRecordDao, emergencyCaseDao, userDao,
                auditService, sessionContext);
        this.reportService = new ReportService(transactionManager, reportDao, sessionContext);
    }

    public static AppContext createDefault() {
        return new AppContext(DatabaseConfig.load());
    }

    public DatabaseConfig getDatabaseConfig() {
        return databaseConfig;
    }

    public TransactionManager getTransactionManager() {
        return transactionManager;
    }

    public SessionContext getSessionContext() {
        return sessionContext;
    }

    public AuditService getAuditService() {
        return auditService;
    }

    public AuthenticationService getAuthenticationService() {
        return authenticationService;
    }

    public UserService getUserService() {
        return userService;
    }

    public HospitalService getHospitalService() {
        return hospitalService;
    }

    public AmbulanceService getAmbulanceService() {
        return ambulanceService;
    }

    public EmergencyService getEmergencyService() {
        return emergencyService;
    }

    public EmergencyPriorityService getEmergencyPriorityService() {
        return emergencyPriorityService;
    }

    public TelephoneRegistrationService getTelephoneRegistrationService() {
        return telephoneRegistrationService;
    }

    public DispatchService getDispatchService() {
        return dispatchService;
    }

    public RouteOptimizationService getRouteOptimizationService() {
        return routeOptimizationService;
    }

    public AmbulanceOperationService getAmbulanceOperationService() {
        return ambulanceOperationService;
    }

    public AccountRiskService getAccountRiskService() {
        return accountRiskService;
    }

    public ReportService getReportService() {
        return reportService;
    }

    @Override
    public void close() {
        databaseManager.close();
    }
}
