package tech.notification.persistence.entity;

import jakarta.persistence.*;
import tech.notification.enums.Channel;

import java.util.UUID;

@Entity
@Table(name = "user_endpoints",
        uniqueConstraints = @UniqueConstraint(name = "uq_user_channel", columnNames = {"user_id", "channel"}))
public class UserEndpointEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 50)
    private Channel channel;

    @Column(name = "destination", nullable = false, length = 500)
    private String destination;

    @Column(name = "timezone", length = 64)
    private String timezone;

    @Column(name = "is_enabled", nullable = false)
    private boolean enabled = true;

    public Long getId() { return id; }
    public UUID getUserId() { return userId; }
    public Channel getChannel() { return channel; }
    public String getDestination() { return destination; }
    public String getTimezone() { return timezone; }
    public boolean isEnabled() { return enabled; }

    public void setUserId(UUID userId) { this.userId = userId; }
    public void setChannel(Channel channel) { this.channel = channel; }
    public void setDestination(String destination) { this.destination = destination; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
