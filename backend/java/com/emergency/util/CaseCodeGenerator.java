package com.emergency.util;

import java.time.Year;
import java.time.ZoneId;

public final class CaseCodeGenerator {

    private static final ZoneId DHAKA_ZONE = ZoneId.of("Asia/Dhaka");

    private CaseCodeGenerator() {
    }

    public static String formatForCaseId(long caseId) {
        int year = Year.now(DHAKA_ZONE).getValue();
        return String.format("ERS-%d-%05d", year, caseId);
    }
}
