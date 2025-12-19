package tech.notification.service.queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.enums.DeliveryStatus;
import tech.notification.persistence.entity.NotificationDeliveryEntity;
import tech.notification.persistence.entity.NotificationEntity;
import tech.notification.persistence.repository.NotificationDeliveryRepository;
import tech.notification.persistence.repository.NotificationRepository;

import java.time.Instant;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class DeliveryEnqueueScheduler {

    private static final Logger log = LoggerFactory.getLogger(DeliveryEnqueueScheduler.class);

    private final NotificationDeliveryRepository deliveryRepository;
    private final NotificationRepository notificationRepository;
    private final PriorityDeliveryQueuePublisher priorityQueuePublisher;
    private final int batchSize;
    private final long lockSeconds;

    public DeliveryEnqueueScheduler(
            NotificationDeliveryRepository deliveryRepository,
            NotificationRepository notificationRepository,
            PriorityDeliveryQueuePublisher priorityQueuePublisher,
            @Value("${app.scheduler.batchSize:50}") int batchSize,
            @Value("${app.scheduler.lockSeconds:60}") long lockSeconds
    ) {
        this.deliveryRepository = deliveryRepository;
        this.notificationRepository = notificationRepository;
        this.priorityQueuePublisher = priorityQueuePublisher;
        this.batchSize = batchSize;
        this.lockSeconds = lockSeconds;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.pollIntervalMs:2000}")
    @Transactional
    public void enqueueDueDeliveries() {
        Instant now = Instant.now();

        // 1) Initial enqueue for PENDING
        List<NotificationDeliveryEntity> duePending =
                deliveryRepository.pickDuePendingForUpdateSkipLocked(now, batchSize);
        for (NotificationDeliveryEntity d : duePending) {
            d.setStatus(DeliveryStatus.ENQUEUED);
            d.setLockedUntil(now.plusSeconds(lockSeconds));
            d.setUpdatedAt(now);
            deliveryRepository.save(d);

            NotificationEntity n = notificationRepository.findById(d.getNotificationId())
                    .orElseThrow(() -> new IllegalStateException("Notification not found"));

            priorityQueuePublisher.send(n.getPriority(), new DeliveryMessage(d.getId()));
            log.info("DELIVERY_ENQUEUED deliveryId={} statusFrom=PENDING priority={}", d.getId(), n.getPriority());
        }

        // 2) Recovery enqueue for stale ENQUEUED
        List<NotificationDeliveryEntity> staleEnqueued =
                deliveryRepository.pickStaleEnqueuedForUpdateSkipLocked(now, batchSize);
        for (NotificationDeliveryEntity d : staleEnqueued) {
            d.setStatus(DeliveryStatus.ENQUEUED);
            d.setLockedUntil(now.plusSeconds(lockSeconds));
            d.setUpdatedAt(now);
            deliveryRepository.save(d);

            NotificationEntity n = notificationRepository.findById(d.getNotificationId())
                    .orElseThrow(() -> new IllegalStateException("Notification not found"));

            priorityQueuePublisher.send(n.getPriority(), new DeliveryMessage(d.getId()));
            log.warn("DELIVERY_REENQUEUED_STALE deliveryId={} status=ENQUEUED priority={}", d.getId(), n.getPriority());
        }
    }
}