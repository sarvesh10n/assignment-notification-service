package tech.notification.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tech.notification.api.dto.CreateCampaignRecurringScheduleRequest;
import tech.notification.enums.RecurringScheduleType;
import tech.notification.enums.TimezoneMode;
import tech.notification.persistence.entity.CampaignRecurringScheduleEntity;
import tech.notification.persistence.repository.CampaignRecurringScheduleRepository;
import tech.notification.service.recurring.RecurrenceCalculator;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;

@RestController
@RequestMapping("/api/campaign-recurring-schedules")
public class CampaignRecurringScheduleController {

    private final CampaignRecurringScheduleRepository repository;

    public CampaignRecurringScheduleController(CampaignRecurringScheduleRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignRecurringScheduleEntity create(@RequestBody CreateCampaignRecurringScheduleRequest req) {
        if (req.segmentKey == null || req.segmentKey.isBlank()) {
            throw new IllegalArgumentException("segmentKey is required");
        }
        if (req.scheduleTimezone == null || req.scheduleTimezone.isBlank()) {
            throw new IllegalArgumentException("scheduleTimezone is required");
        }
        if (req.scheduleType == null) {
            throw new IllegalArgumentException("scheduleType is required");
        }
        if (req.timeOfDay == null) {
            throw new IllegalArgumentException("timeOfDay is required");
        }
        if (req.scheduleType == RecurringScheduleType.WEEKLY && (req.daysOfWeek == null || req.daysOfWeek.isEmpty())) {
            throw new IllegalArgumentException("daysOfWeek is required for WEEKLY");
        }

        TimezoneMode tzMode = (req.timezoneMode == null) ? TimezoneMode.SCHEDULE_TIMEZONE : req.timezoneMode;

        ZoneId zone;
        try {
            zone = ZoneId.of(req.scheduleTimezone);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid scheduleTimezone: " + req.scheduleTimezone);
        }

        CampaignRecurringScheduleEntity e = new CampaignRecurringScheduleEntity();
        e.setName(req.name);
        e.setEnabled(true);
        e.setSegmentKey(req.segmentKey);
        e.setTimezoneMode(tzMode);
        e.setScheduleTimezone(req.scheduleTimezone);
        e.setScheduleType(req.scheduleType);
        e.setTimeOfDay(req.timeOfDay);
        e.setDaysOfWeek(req.daysOfWeek);

        Instant now = Instant.now();
        if (tzMode == TimezoneMode.USER_TIMEZONE) {
            // scan model: start soon
            e.setNextRunAt(now.plus(Duration.ofMinutes(1)));
        } else {
            Set<DayOfWeek> dows = (req.daysOfWeek == null) ? Set.of() : EnumSet.copyOf(req.daysOfWeek);
            RecurrenceCalculator.ScheduleType type = (req.scheduleType == RecurringScheduleType.DAILY)
                    ? RecurrenceCalculator.ScheduleType.DAILY
                    : RecurrenceCalculator.ScheduleType.WEEKLY;

            e.setNextRunAt(RecurrenceCalculator.computeNextRunAt(now, zone, type, req.timeOfDay, dows));
        }

        return repository.save(e);
    }
}