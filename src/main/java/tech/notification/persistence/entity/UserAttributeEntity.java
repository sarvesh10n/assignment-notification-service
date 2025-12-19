package tech.notification.persistence.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_attributes")
@IdClass(UserAttributeEntity.Pk.class)
public class UserAttributeEntity {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Id
    @Column(name = "attr_key", nullable = false, length = 200)
    private String key;

    @Column(name = "attr_value")
    private String value;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = OffsetDateTime.now();
    }

    public UUID getUserId() { return userId; }
    public String getKey() { return key; }
    public String getValue() { return value; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    public void setUserId(UUID userId) { this.userId = userId; }
    public void setKey(String key) { this.key = key; }
    public void setValue(String value) { this.value = value; }

    public static class Pk implements Serializable {
        private UUID userId;
        private String key;

        public Pk() {}

        public Pk(UUID userId, String key) {
            this.userId = userId;
            this.key = key;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Pk pk)) return false;
            return Objects.equals(userId, pk.userId) && Objects.equals(key, pk.key);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, key);
        }
    }
}