package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.notification.enums.Channel;
import tech.notification.persistence.entity.NotificationTemplateEntity;

import java.util.Optional;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplateEntity, Long> {
    Optional<NotificationTemplateEntity> findByTemplateKeyAndChannelAndActiveTrue(String templateKey, Channel channel);
    Optional<NotificationTemplateEntity> findByTemplateKeyAndActiveTrue(String templateKey);
}