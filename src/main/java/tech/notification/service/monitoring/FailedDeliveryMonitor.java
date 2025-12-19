package tech.notification.service.monitoring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tech.notification.persistence.repository.NotificationDeliveryRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class FailedDeliveryMonitor {

    private static final Logger log = LoggerFactory.getLogger(FailedDeliveryMonitor.class);

    private final NotificationDeliveryRepository deliveryRepository;
    private final int maxAttempts;
    private final int windowMinutes;
    private final int sampleSize;

    public FailedDeliveryMonitor(
            NotificationDeliveryRepository deliveryRepository,
            @Value("${app.delivery.maxAttempts:3}") int maxAttempts,
            @Value("${app.monitoring.failed.windowMinutes:5}") int windowMinutes,
            @Value("${app.monitoring.failed.sampleSize:10}") int sampleSize
    ) {
        this.deliveryRepository = deliveryRepository;
        this.maxAttempts = maxAttempts;
        this.windowMinutes = windowMinutes;
        this.sampleSize = sampleSize;
    }

    @Scheduled(fixedDelayString = "${app.monitoring.failed.intervalMs:60000}")
    public void logFailureSummary() {
        Instant since = Instant.now().minus(windowMinutes, ChronoUnit.MINUTES);

        long total = deliveryRepository.countPermanentFailuresSince(since, maxAttempts);
        if (total == 0) {
            return;
        }

        List<Object[]> byChannel = deliveryRepository.countPermanentFailuresByChannelSince(since, maxAttempts);
        String channelBreakdown = byChannel.stream()
                .map(row -> row[0] + "=" + row[1])
                .collect(Collectors.joining(", "));

        List<UUID> sampleIds = deliveryRepository.findRecentPermanentFailureIdsSince(since, maxAttempts, sampleSize);

        log.error(
                "FAILED_DELIVERY_SUMMARY windowMinutes={} totalPermanentFailures={} byChannel={} sampleDeliveryIds={}",
                windowMinutes, total, channelBreakdown, sampleIds
        );
    }
}