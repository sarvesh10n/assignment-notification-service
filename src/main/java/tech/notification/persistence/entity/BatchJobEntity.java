package tech.notification.persistence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "batch_jobs")
public class BatchJobEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 200)
    private String name;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "segment_key", nullable = false, length = 200)
    private String segmentKey;

    @Column(name = "cap")
    private Integer cap;

    @Column(name = "template_key", nullable = false, length = 200)
    private String templateKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 30)
    private tech.notification.enums.Priority priority;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * JSONB array of strings, e.g. ["firstName","lastName"].
     * Null/empty means "no explicit variable names".
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "variables_json", columnDefinition = "jsonb")
    private List<String> variableNames;

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getSegmentKey() { return segmentKey; }
    public Integer getCap() { return cap; }
    public String getTemplateKey() { return templateKey; }
    public tech.notification.enums.Priority getPriority() { return priority; }
    public Instant getScheduledAt() { return scheduledAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public List<String> getVariableNames() {
        return variableNames == null ? List.of() : variableNames;
    }

    public void setName(String name) { this.name = name; }
    public void setStatus(String status) { this.status = status; }
    public void setSegmentKey(String segmentKey) { this.segmentKey = segmentKey; }
    public void setCap(Integer cap) { this.cap = cap; }
    public void setTemplateKey(String templateKey) { this.templateKey = templateKey; }
    public void setPriority(tech.notification.enums.Priority priority) { this.priority = priority; }
    public void setScheduledAt(Instant scheduledAt) { this.scheduledAt = scheduledAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public void setVariableNames(List<String> variableNames) {
        this.variableNames = (variableNames == null || variableNames.isEmpty()) ? null : variableNames;
    }
}