package tech.notification.service.recurring;

import java.time.*;
import java.util.EnumSet;
import java.util.Set;

public final class RecurrenceCalculator {

    private RecurrenceCalculator() {}

    public enum ScheduleType { DAILY, WEEKLY }

    public static Instant computeNextRunAt(
            Instant now,
            ZoneId zone,
            ScheduleType type,
            LocalTime timeOfDay,
            Set<DayOfWeek> daysOfWeekOrEmpty
    ) {
        ZonedDateTime zonedNow = now.atZone(zone);

        ZonedDateTime candidate;
        if (type == ScheduleType.DAILY) {
            candidate = zonedNow.toLocalDate().atTime(timeOfDay).atZone(zone);
            if (!candidate.isAfter(zonedNow)) {
                candidate = candidate.plusDays(1);
            }
        } else {
            Set<DayOfWeek> days = (daysOfWeekOrEmpty == null || daysOfWeekOrEmpty.isEmpty())
                    ? EnumSet.allOf(DayOfWeek.class)
                    : EnumSet.copyOf(daysOfWeekOrEmpty);

            candidate = nextWeeklyCandidate(zonedNow, zone, timeOfDay, days);
        }

        // "Skip missed": ensure next_run_at is strictly in the future, even if we were down.
        while (!candidate.isAfter(zonedNow)) {
            candidate = (type == ScheduleType.DAILY)
                    ? candidate.plusDays(1)
                    : candidate.plusWeeks(1);
        }

        return candidate.toInstant();
    }

    private static ZonedDateTime nextWeeklyCandidate(
            ZonedDateTime zonedNow,
            ZoneId zone,
            LocalTime timeOfDay,
            Set<DayOfWeek> allowedDays
    ) {
        // search up to 7 days ahead
        for (int i = 0; i < 7; i++) {
            LocalDate date = zonedNow.toLocalDate().plusDays(i);
            DayOfWeek dow = date.getDayOfWeek();
            if (!allowedDays.contains(dow)) continue;

            ZonedDateTime candidate = date.atTime(timeOfDay).atZone(zone);
            if (candidate.isAfter(zonedNow)) {
                return candidate;
            }
        }

        // If none found in next 7 days (shouldn't happen if allowedDays non-empty),
        // pick the first allowed day in the following week.
        LocalDate start = zonedNow.toLocalDate().plusWeeks(1);
        for (int i = 0; i < 7; i++) {
            LocalDate date = start.plusDays(i);
            if (allowedDays.contains(date.getDayOfWeek())) {
                return date.atTime(timeOfDay).atZone(zone);
            }
        }

        // Fallback: 1 week later same time (defensive)
        return zonedNow.plusWeeks(1).toLocalDate().atTime(timeOfDay).atZone(zone);
    }
}