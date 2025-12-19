package tech.notification.api.dto;

import tech.notification.enums.RecurringScheduleType;
import tech.notification.enums.TimezoneMode;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public class CreateCampaignRecurringScheduleRequest {
    public String name;
    public String segmentKey;

    public TimezoneMode timezoneMode;         // default: SCHEDULE_TIMEZONE
    public String scheduleTimezone;           // required (default/fallback)

    public RecurringScheduleType scheduleType; // DAILY | WEEKLY
    public LocalTime timeOfDay;                // e.g. "09:00:00"
    public List<DayOfWeek> daysOfWeek;         // required for WEEKLY
}