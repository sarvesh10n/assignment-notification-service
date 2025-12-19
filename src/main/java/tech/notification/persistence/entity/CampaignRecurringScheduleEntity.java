package tech.notification.persistence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tech.notification.enums.RecurringScheduleType;
import tech.notification.enums.TimezoneMode;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "campaign_recurring_schedules")
public class CampaignRecurringScheduleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 200)
    private String name;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "segment_key", nullable = false, length = 200)
    private String segmentKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "timezone_mode", nullable = false, length = 32)
    private TimezoneMode timezoneMode;

    @Column(name = "schedule_timezone", nullable = false, length = 64)
    private String scheduleTimezone;

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_type", nullable = false, length = 16)
    private RecurringScheduleType scheduleType;

    @Column(name = "time_of_day", nullable = false)
    private LocalTime timeOfDay;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "days_of_week", columnDefinition = "jsonb")
    private List<String> daysOfWeek; // ["MONDAY","WEDNESDAY"] or null for DAILY

    @Column(name = "next_run_at", nullable = false)
    private Instant nextRunAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "template_key", length = 200)
    private String templateKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "variables_json", columnDefinition = "jsonb")
    private List<String> variables; // ["name","email"] etc.

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public List<DayOfWeek> getDaysOfWeek() {
        if (daysOfWeek == null) return null;
        return daysOfWeek.stream().map(DayOfWeek::valueOf).toList();
    }

    public void setDaysOfWeek(List<DayOfWeek> daysOfWeek) {
        this.daysOfWeek = (daysOfWeek == null) ? null : daysOfWeek.stream().map(DayOfWeek::name).toList();
    }

    public List<String> getVariables() {
        return variables == null ? List.of() : variables;
    }

    public void setVariables(List<String> variables) {
        this.variables = (variables == null || variables.isEmpty()) ? null : variables;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public String getSegmentKey() { return segmentKey; }
    public TimezoneMode getTimezoneMode() { return timezoneMode; }
    public String getScheduleTimezone() { return scheduleTimezone; }
    public RecurringScheduleType getScheduleType() { return scheduleType; }
    public LocalTime getTimeOfDay() { return timeOfDay; }
    public Instant getNextRunAt() { return nextRunAt; }
    public String getTemplateKey() { return templateKey; }

    public void setName(String name) { this.name = name; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setSegmentKey(String segmentKey) { this.segmentKey = segmentKey; }
    public void setTimezoneMode(TimezoneMode timezoneMode) { this.timezoneMode = timezoneMode; }
    public void setScheduleTimezone(String scheduleTimezone) { this.scheduleTimezone = scheduleTimezone; }
    public void setScheduleType(RecurringScheduleType scheduleType) { this.scheduleType = scheduleType; }
    public void setTimeOfDay(LocalTime timeOfDay) { this.timeOfDay = timeOfDay; }
    public void setNextRunAt(Instant nextRunAt) { this.nextRunAt = nextRunAt; }
    public void setTemplateKey(String templateKey) { this.templateKey = templateKey; }
}