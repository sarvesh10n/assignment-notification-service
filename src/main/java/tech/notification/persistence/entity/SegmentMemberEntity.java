package tech.notification.persistence.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "segments",
        uniqueConstraints = @UniqueConstraint(name = "uq_segment_user", columnNames = {"segment_key", "user_id"})
)
public class SegmentMemberEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "segment_key", nullable = false, length = 200)
    private String segmentKey;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public Long getId() { return id; }
    public String getSegmentKey() { return segmentKey; }
    public UUID getUserId() { return userId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

    public void setSegmentKey(String segmentKey) { this.segmentKey = segmentKey; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}