package com.emergency.dao;

import com.emergency.config.JdbcConnectionProvider;
import com.emergency.config.TransactionManager;
import com.emergency.dao.auth.UserDao;
import com.emergency.dao.dispatch.AmbulanceDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.User;
import com.emergency.model.enums.RoleType;
import com.emergency.security.PasswordHasher;
import com.emergency.support.TestDatabaseSupport;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DaoFoundationTest {

    @Test
    void loadsSeededUsersAndOrderedEmergencyQueue() {
        TransactionManager tx = new TransactionManager(new JdbcConnectionProvider(TestDatabaseSupport.testConfig()));
        UserDao userDao = new UserDao();
        EmergencyCaseDao caseDao = new EmergencyCaseDao();
        AmbulanceDao ambulanceDao = new AmbulanceDao();

        tx.inReadOnly(conn -> {
            Optional<User> admin = userDao.findByLoginIdentifier(conn, "shaharia@gmail.com");
            assertTrue(admin.isPresent(), "Seeded admin account should exist");
            assertEquals(RoleType.ADMIN, admin.get().getRoleType());
            assertTrue(PasswordHasher.verify("bubt1234", admin.get().getPasswordHash()));
            assertFalse(PasswordHasher.verify("wrong-pass", admin.get().getPasswordHash()));

            List<EmergencyCase> queue = caseDao.findQueueOrdered(conn);
            assertFalse(queue.isEmpty(), "Seeded queue should contain pending cases");
            for (int i = 1; i < queue.size(); i++) {
                EmergencyCase prev = queue.get(i - 1);
                EmergencyCase curr = queue.get(i);
                assertTrue(prev.getSeverityLevel() >= curr.getSeverityLevel(),
                        "Queue must be ordered descending by severity");
            }

            assertFalse(ambulanceDao.findAvailable(conn).isEmpty(), "Seeded fleet should have available vehicles");
            return null;
        });
    }
}
