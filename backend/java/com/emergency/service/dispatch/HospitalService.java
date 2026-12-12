package com.emergency.service.dispatch;

import com.emergency.config.TransactionManager;
import com.emergency.dao.dispatch.HospitalDao;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.User;
import com.emergency.model.enums.HospitalType;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.util.List;

/**
 * Hospital directory management and active receiving facility queries.
 */
public class HospitalService {

    private final TransactionManager txManager;
    private final HospitalDao hospitalDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public HospitalService(
            TransactionManager txManager,
            HospitalDao hospitalDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.hospitalDao = hospitalDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public List<Hospital> listHospitals(boolean activeOnly) {
        if (!activeOnly) {
            AuthorizationGuard.requireRole(sessionContext,
                    RoleType.ADMIN, RoleType.DISPATCHER, RoleType.CALL_OPERATOR, RoleType.AMBULANCE_PERSONNEL);
        } else {
            AuthorizationGuard.requireAuthenticated(sessionContext);
        }
        return txManager.inReadOnly(conn -> hospitalDao.findAll(conn, activeOnly));
    }

    public Hospital createHospital(
            String name,
            OperationalZone zone,
            String address,
            String contactNumber,
            HospitalType type) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        String cleanName = InputValidator.requireNonBlank(name, "Hospital name", 160);
        InputValidator.requireNonNull(zone, "Operational zone");
        String cleanAddress = InputValidator.requireNonBlank(address, "Hospital address", 255);
        String cleanContact = InputValidator.requirePhone(contactNumber, "Hospital contact number");
        InputValidator.requireNonNull(type, "Hospital type");

        return txManager.inTransaction(conn -> {
            Hospital h = new Hospital();
            h.setHospitalName(cleanName);
            h.setOperationalZone(zone);
            h.setAddress(cleanAddress);
            h.setContactNumber(cleanContact);
            h.setHospitalType(type);
            h.setActiveStatus(true);
            long id = hospitalDao.insert(conn, h);

            auditService.record(conn, admin.getUserId(), "CREATE_HOSPITAL", "HOSPITAL", id,
                    null, cleanName, "Added hospital in " + zone.getDisplayName());
            return h;
        });
    }

    public Hospital updateHospital(
            long hospitalId,
            String name,
            OperationalZone zone,
            String address,
            String contactNumber,
            HospitalType type,
            boolean activeStatus) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        String cleanName = InputValidator.requireNonBlank(name, "Hospital name", 160);
        InputValidator.requireNonNull(zone, "Operational zone");
        String cleanAddress = InputValidator.requireNonBlank(address, "Hospital address", 255);
        String cleanContact = InputValidator.requirePhone(contactNumber, "Hospital contact number");
        InputValidator.requireNonNull(type, "Hospital type");

        return txManager.inTransaction(conn -> {
            Hospital existing = hospitalDao.findById(conn, hospitalId)
                    .orElseThrow(() -> new NotFoundException("Hospital not found."));
            String oldDesc = existing.getHospitalName() + " (active=" + existing.isActiveStatus() + ")";

            existing.setHospitalName(cleanName);
            existing.setOperationalZone(zone);
            existing.setAddress(cleanAddress);
            existing.setContactNumber(cleanContact);
            existing.setHospitalType(type);
            existing.setActiveStatus(activeStatus);
            hospitalDao.update(conn, existing);

            auditService.record(conn, admin.getUserId(), "UPDATE_HOSPITAL", "HOSPITAL", hospitalId,
                    oldDesc, cleanName + " (active=" + activeStatus + ")", "Updated hospital record");
            return existing;
        });
    }
}
