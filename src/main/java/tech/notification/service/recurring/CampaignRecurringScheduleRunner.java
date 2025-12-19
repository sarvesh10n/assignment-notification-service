package tech.notification.service.recurring;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.enums.RecurringScheduleType;
import tech.notification.enums.TimezoneMode;
import tech.notification.persistence.entity.CampaignRecurringScheduleEntity;
import tech.notification.persistence.repository.CampaignRecurringScheduleRepository;
import tech.notification.persistence.repository.UserEndpointRepository;

import java.time.*;
import java.util.*;

@Service
public class CampaignRecurringScheduleRunner {

    private final CampaignRecurringScheduleRepository scheduleRepository;
    private final SegmentResolver segmentResolver;
    private final UserEndpointRepository userEndpointRepository;
    private final CampaignScheduleMaterializer materializer;

    // conservative defaults; can be moved to application.yml later
    private static final int PICK_LIMIT = 20;
    private static final int RECIPIENT_CAP = 10_000;

    // For USER_TIMEZONE scanning: treat users as due if their local scheduled time is within the last N minutes.
    private static final Duration USER_TZ_DUE_WINDOW = Duration.ofMinutes(5);
    private static final Duration USER_TZ_POLL_INTERVAL = Duration.ofMinutes(1);

    public CampaignRecurringScheduleRunner(
            CampaignRecurringScheduleRepository scheduleRepository,
            SegmentResolver segmentResolver,
            UserEndpointRepository userEndpointRepository,
            CampaignScheduleMaterializer materializer
    ) {
        this.scheduleRepository = scheduleRepository;
        this.segmentResolver = segmentResolver;
        this.userEndpointRepository = userEndpointRepository;
        this.materializer = materializer;
    }

    @Scheduled(fixedDelayString = "PT10S")
    @Transactional
    public void tick() {
        Instant now = Instant.now();
        List<CampaignRecurringScheduleEntity> due = scheduleRepository.pickDueForUpdate(now, PICK_LIMIT);
        for (CampaignRecurringScheduleEntity schedule : due) {
            processOne(schedule, now);
        }
    }

    private void processOne(CampaignRecurringScheduleEntity schedule, Instant now) {
        List<UUID> userIds = segmentResolver.resolveUserIds(schedule.getSegmentKey(), RECIPIENT_CAP);

        if (userIds.isEmpty()) {
            advanceNextRunAt(schedule, now);
            scheduleRepository.save(schedule);
            return;
        }

        if (schedule.getTimezoneMode() == TimezoneMode.SCHEDULE_TIMEZONE) {
            // One batch at the same instant
            materializer.materialize(schedule, userIds);
            advanceNextRunAt(schedule, now);
            scheduleRepository.save(schedule);
            return;
        }

        // USER_TIMEZONE: group by resolved timezone, send for groups that are due "now" (within window)
        ZoneId fallbackZone = safeZoneId(schedule.getScheduleTimezone()).orElse(ZoneOffset.UTC);
        Map<ZoneId, List<UUID>> byZone = groupByZone(userIds, fallbackZone);

        for (Map.Entry<ZoneId, List<UUID>> entry : byZone.entrySet()) {
            ZoneId zone = entry.getKey();
            List<UUID> groupUserIds = entry.getValue();

            if (isDueNowForZone(schedule, now, zone)) {
                materializer.materialize(schedule, groupUserIds);
            }
        }

        // Scan model: come back soon to catch other timezones / next local minute
        schedule.setNextRunAt(now.plus(USER_TZ_POLL_INTERVAL));
        scheduleRepository.save(schedule);
    }

    private Map<ZoneId, List<UUID>> groupByZone(List<UUID> userIds, ZoneId fallbackZone) {

        Map<ZoneId, List<UUID>> grouped = new HashMap<>();
        for (UUID userId : userIds) {
            ZoneId zone = userEndpointRepository.findAnyEnabledTimezoneByUserId(userId)
                    .flatMap(this::safeZoneId)
                    .orElse(fallbackZone);

            grouped.computeIfAbsent(zone, __ -> new ArrayList<>()).add(userId);
        }
        return grouped;
    }

    private boolean isDueNowForZone(CampaignRecurringScheduleEntity schedule, Instant now, ZoneId zone) {
        ZonedDateTime zonedNow = now.atZone(zone);


        ZonedDateTime lastOccurrence = computeLastOccurrence(schedule, zonedNow, zone);
        Duration age = Duration.between(lastOccurrence.toInstant(), now);

        return !age.isNegative() && age.compareTo(USER_TZ_DUE_WINDOW) <= 0;
    }

    private ZonedDateTime computeLastOccurrence(CampaignRecurringScheduleEntity schedule, ZonedDateTime zonedNow, ZoneId zone) {
        LocalTime tod = schedule.getTimeOfDay();

        if (schedule.getScheduleType() == RecurringScheduleType.DAILY) {
            ZonedDateTime todayAt = zonedNow.toLocalDate().atTime(tod).atZone(zone);
            return todayAt.isAfter(zonedNow) ? todayAt.minusDays(1) : todayAt;
        }

        Set<DayOfWeek> allowed = Optional.ofNullable(schedule.getDaysOfWeek())
                .map(EnumSet::copyOf)
                .orElse(EnumSet.allOf(DayOfWeek.class));

        for (int i = 0; i < 7; i++) {
            LocalDate date = zonedNow.toLocalDate().minusDays(i);
            if (!allowed.contains(date.getDayOfWeek())) continue;

            ZonedDateTime candidate = date.atTime(tod).atZone(zone);
            if (!candidate.isAfter(zonedNow)) {
                return candidate;
            }
        }

        return zonedNow.toLocalDate().minusDays(7).atTime(tod).atZone(zone);
    }

    private void advanceNextRunAt(CampaignRecurringScheduleEntity schedule, Instant now) {
        ZoneId zone = safeZoneId(schedule.getScheduleTimezone()).orElse(ZoneOffset.UTC);

        Set<DayOfWeek> days = Optional.ofNullable(schedule.getDaysOfWeek())
                .map(EnumSet::copyOf)
                .orElse(EnumSet.noneOf(DayOfWeek.class));

        RecurrenceCalculator.ScheduleType type = (schedule.getScheduleType() == RecurringScheduleType.DAILY)
                ? RecurrenceCalculator.ScheduleType.DAILY
                : RecurrenceCalculator.ScheduleType.WEEKLY;

        schedule.setNextRunAt(
                RecurrenceCalculator.computeNextRunAt(now, zone, type, schedule.getTimeOfDay(), days)
        );
    }

    private Optional<ZoneId> safeZoneId(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) return Optional.empty();
        try {
            return Optional.of(ZoneId.of(zoneId));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}