package com.emergency.util;

import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.time.ZoneId;

public final class DateTimeUtil {

    private static final ZoneId DHAKA_ZONE = ZoneId.of("Asia/Dhaka");
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss").withZone(DHAKA_ZONE);

    private DateTimeUtil() {
    }

    public static String format(Instant instant) {
        return instant == null ? "-" : DISPLAY_FMT.format(instant);
    }
}
