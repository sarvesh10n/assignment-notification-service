package tech.notification.service.queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.enums.DeliveryStatus;
import tech.notification.persistence.entity.NotificationDeliveryEntity;
import tech.notification.persistence.entity.NotificationEntity;
import tech.notification.persistence.entity.NotificationTemplateEntity;
import tech.notification.persistence.repository.NotificationDeliveryRepository;
import tech.notification.persistence.repository.NotificationRepository;
import tech.notification.persistence.repository.NotificationTemplateRepository;
import tech.notification.service.TemplateRenderer;
import tech.notification.service.channel.ChannelSenderRegistry;
import tech.notification.service.channel.DeliveryContext;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class DeliveryHandler {

    private static final Logger log = LoggerFactory.getLogger(DeliveryHandler.class);

    private final NotificationDeliveryRepository deliveryRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final TemplateRenderer renderer;
    private final ChannelSenderRegistry senderRegistry;
    private final PriorityDeliveryQueuePublisher priorityQueuePublisher;

    private final int maxAttempts;
    private final int backoffBaseSeconds;

    public DeliveryHandler(
            NotificationDeliveryRepository deliveryRepository,
            NotificationRepository notificationRepository,
            NotificationTemplateRepository templateRepository,
            TemplateRenderer renderer,
            ChannelSenderRegistry senderRegistry,
            PriorityDeliveryQueuePublisher priorityQueuePublisher,
            @Value("${app.delivery.maxAttempts:3}") int maxAttempts,
            @Value("${app.delivery.backoffBaseSeconds:3}") int backoffBaseSeconds
    ) {
        this.deliveryRepository = deliveryRepository;
        this.notificationRepository = notificationRepository;
        this.templateRepository = templateRepository;
        this.renderer = renderer;
        this.senderRegistry = senderRegistry;
        this.priorityQueuePublisher = priorityQueuePublisher;
        this.maxAttempts = maxAttempts;
        this.backoffBaseSeconds = backoffBaseSeconds;
    }

    @Transactional
    public void handle(DeliveryMessage message) {
        UUID deliveryId = message.deliveryId();
        Instant now = Instant.now();

        NotificationDeliveryEntity delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new IllegalStateException("Delivery not found"));

        // idempotency
        if (delivery.getStatus() == DeliveryStatus.SENT) {
            return;
        }

        if (delivery.getLockedUntil() != null && delivery.getLockedUntil().isAfter(now)) {
            log.info("DELIVERY_SKIP_LOCKED deliveryId={} lockedUntil={}", deliveryId, delivery.getLockedUntil());
            return;
        }
        if (delivery.getNextAttemptAt() != null && delivery.getNextAttemptAt().isAfter(now)) {
            log.info("DELIVERY_SKIP_NOT_DUE deliveryId={} nextAttemptAt={}", deliveryId, delivery.getNextAttemptAt());
            return;
        }

        NotificationEntity notification = notificationRepository.findById(delivery.getNotificationId())
                .orElseThrow(() -> new IllegalStateException("Notification not found"));

        NotificationTemplateEntity template = templateRepository
                .findByTemplateKeyAndChannelAndActiveTrue(notification.getTemplateKey(), delivery.getChannel())
                .orElseThrow(() -> new IllegalStateException("Template not found for channel"));

        Map<String, Object> variables = notification.getVariables() == null ? Map.of() : notification.getVariables();

        String subject = renderer.render(template.getSubjectTemplate(), variables);
        String title = renderer.render(template.getTitleTemplate(), variables);
        String body = renderer.render(template.getBodyTemplate(), variables);

        // processing lock
        delivery.setLockedUntil(now.plusSeconds(30));
        delivery.setUpdatedAt(now);
        deliveryRepository.save(delivery);

        try {
            senderRegistry.senderFor(delivery.getChannel()).send(new DeliveryContext(
                    notification.getId(),
                    delivery.getId(),
                    delivery.getChannel(),
                    delivery.getDestination(),
                    notification.getTemplateKey(),
                    variables,
                    subject,
                    title,
                    body
            ));

            delivery.setStatus(DeliveryStatus.SENT);
            delivery.setSentAt(now);
            delivery.setLastError(null);
            delivery.setLockedUntil(null);
            delivery.setUpdatedAt(now);
            deliveryRepository.save(delivery);

            log.info("DELIVERY_SENT deliveryId={} notificationId={} channel={}",
                    delivery.getId(), notification.getId(), delivery.getChannel());

        } catch (Exception ex) {
            int nextAttemptNumber = delivery.getAttemptCount() + 1;
            delivery.setAttemptCount(nextAttemptNumber);
            delivery.setLastError(ex.getClass().getSimpleName() + ": " + safeMessage(ex.getMessage()));
            delivery.setLockedUntil(null);
            delivery.setUpdatedAt(now);

            if (nextAttemptNumber >= maxAttempts) {
                delivery.setStatus(DeliveryStatus.FAILED);
                delivery.setNextAttemptAt(now);
                deliveryRepository.save(delivery);

                log.error("DELIVERY_FAILED_PERMANENT deliveryId={} notificationId={} channel={} attempts={} error={}",
                        delivery.getId(), notification.getId(), delivery.getChannel(), nextAttemptNumber, delivery.getLastError());
                log.error("ALERT_NOTIFICATION_DELIVERY_FAILED deliveryId={} notificationId={} channel={}",
                        delivery.getId(), notification.getId(), delivery.getChannel());
                return;
            }

            Duration delay = RetryPolicy.backoff(nextAttemptNumber, backoffBaseSeconds);
            Instant nextAttemptAt = now.plus(delay);

            delivery.setStatus(DeliveryStatus.FAILED);
            delivery.setNextAttemptAt(nextAttemptAt);
            deliveryRepository.save(delivery);

            log.warn("DELIVERY_RETRY_SCHEDULED deliveryId={} notificationId={} channel={} attempt={} nextAttemptAt={} delaySeconds={} error={}",
                    delivery.getId(), notification.getId(), delivery.getChannel(), nextAttemptNumber, nextAttemptAt, delay.toSeconds(), delivery.getLastError());

            // Re-enqueue on the same priority lane as the notification.
            priorityQueuePublisher.sendWithDelay(notification.getPriority(), new DeliveryMessage(delivery.getId()), delay);
        }
    }

    private String safeMessage(String msg) {
        if (msg == null) return "";
        return msg.length() > 1000 ? msg.substring(0, 1000) : msg;
    }
}