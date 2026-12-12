package com.emergency.validation;

import com.emergency.exception.ValidationException;
import com.emergency.model.enums.AssignmentStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.security.PasswordHasher;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputValidatorAndStateTest {

    @Test
    void validatesPhonesEmailsSeverityAndPasswords() {
        assertEquals("01711223344", InputValidator.requirePhone(" 01711223344 ", "Phone"));
        assertEquals("01812345678", InputValidator.optionalPhone("01812345678", "ICE Phone"));
        assertNull(InputValidator.optionalPhone("   ", "ICE Phone"));

        assertEquals("shaharia@gmail.com", InputValidator.requireEmail(" Shaharia@Gmail.Com ", "Email"));
        assertEquals("user.name@gmail.com", InputValidator.optionalEmail(" User.Name@gmail.com ", "Email"));
        assertNull(InputValidator.optionalEmail("", "Email"));
        assertEquals(5, InputValidator.requireSeverity(5));

        // Phone numbers must be exactly 11 numeric digits
        assertThrows(ValidationException.class, () -> InputValidator.requirePhone("abc", "Phone"));
        assertThrows(ValidationException.class, () -> InputValidator.requirePhone("016137320", "Phone"));
        assertThrows(ValidationException.class, () -> InputValidator.requirePhone("+8801711223344", "Phone"));
        assertThrows(ValidationException.class, () -> InputValidator.requirePhone("01711-223344", "Phone"));
        assertThrows(ValidationException.class, () -> InputValidator.optionalPhone("12345", "ICE Phone"));

        // Emails must strictly use @gmail.com
        assertThrows(ValidationException.class, () -> InputValidator.requireEmail("not-an-email", "Email"));
        assertThrows(ValidationException.class, () -> InputValidator.requireEmail("user@example.com", "Email"));
        assertThrows(ValidationException.class, () -> InputValidator.requireEmail("admin@ers.dhaka", "Email"));
        assertThrows(ValidationException.class, () -> InputValidator.optionalEmail("other@yahoo.com", "Email"));

        assertThrows(ValidationException.class, () -> InputValidator.requireSeverity(0));
        assertThrows(ValidationException.class, () -> InputValidator.requireSeverity(6));
        assertThrows(ValidationException.class, () -> InputValidator.requirePassword("short"));
        assertThrows(ValidationException.class, () -> InputValidator.optionalAge(150));
    }

    @Test
    void enforcesCaseAndAssignmentStateTransitionRules() {
        assertTrue(CaseStatus.SUBMITTED.canTransitionTo(CaseStatus.UNDER_REVIEW));
        assertTrue(CaseStatus.SUBMITTED.canTransitionTo(CaseStatus.CANCELLED));
        assertFalse(CaseStatus.SUBMITTED.canTransitionTo(CaseStatus.COMPLETED));
        assertFalse(CaseStatus.EN_ROUTE.isPublicCancelAllowed());
        assertTrue(CaseStatus.AMBULANCE_ASSIGNED.isPublicCancelAllowed());
        assertTrue(CaseStatus.UNAVAILABLE.canTransitionTo(CaseStatus.UNDER_REVIEW));
        assertFalse(CaseStatus.COMPLETED.canTransitionTo(CaseStatus.UNDER_REVIEW));

        assertTrue(AssignmentStatus.ASSIGNED.canPersonnelReportInability());
        assertTrue(AssignmentStatus.EN_ROUTE.canPersonnelReportInability());
        assertFalse(AssignmentStatus.PATIENT_PICKED_UP.canPersonnelReportInability());
    }

    @Test
    void bcryptHashAndVerificationWorkConsistently() {
        String hash = PasswordHasher.hash("StrongPass#2026");
        assertTrue(hash.startsWith("$2a$"));
        assertTrue(PasswordHasher.verify("StrongPass#2026", hash));
        assertFalse(PasswordHasher.verify("WrongPass", hash));
        assertFalse(PasswordHasher.verify("", hash));
    }
}
