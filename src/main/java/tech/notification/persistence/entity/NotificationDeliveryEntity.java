package tech.notification.persistence.entity;

import jakarta.persistence.*;
import tech.notification.enums.Channel;
import tech.notification.enums.DeliveryStatus;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_deliveries",
        uniqueConstraints = @UniqueConstraint(name = "uq_notification_channel", columnNames = {"notification_id", "channel"}))
public class NotificationDeliveryEntity {
    @Id
    private UUID id;

    @Column(name = "notification_id", nullable = false)
    private UUID notificationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 50)
    private Channel channel;

    @Column(name = "destination", nullable = false, length = 500)
    private String destination;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private DeliveryStatus status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UUID getId() { return id; }
    public UUID getNotificationId() { return notificationId; }
    public Channel getChannel() { return channel; }
    public String getDestination() { return destination; }
    public DeliveryStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public Instant getLockedUntil() { return lockedUntil; }
    public String getLastError() { return lastError; }
    public Instant getSentAt() { return sentAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setId(UUID id) { this.id = id; }
    public void setNotificationId(UUID notificationId) { this.notificationId = notificationId; }
    public void setChannel(Channel channel) { this.channel = channel; }
    public void setDestination(String destination) { this.destination = destination; }
    public void setStatus(DeliveryStatus status) { this.status = status; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }
    public void setNextAttemptAt(Instant nextAttemptAt) { this.nextAttemptAt = nextAttemptAt; }
    public void setLockedUntil(Instant lockedUntil) { this.lockedUntil = lockedUntil; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
