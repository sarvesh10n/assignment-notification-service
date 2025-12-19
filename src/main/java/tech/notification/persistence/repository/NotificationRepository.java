package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.notification.persistence.entity.NotificationEntity;

import java.util.UUID;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {}