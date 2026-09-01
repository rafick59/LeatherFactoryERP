package com.leatherfactoryerp.common;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Fuseau métier unique de la tannerie : les bornes de période sont calculées à Tunis. */
public final class BusinessCalendar {
    public static final ZoneId ZONE = ZoneId.of("Africa/Tunis");

    private BusinessCalendar() {}

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }

    /** Borne haute inclusive : minuit du lendemain, moins une nanoseconde. */
    public static Instant endOfDay(LocalDate date) {
        return date.plusDays(1).atStartOfDay(ZONE).toInstant().minusNanos(1);
    }

    public static LocalDate toLocalDate(Instant instant) {
        return instant.atZone(ZONE).toLocalDate();
    }
}
