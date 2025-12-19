package tech.notification.service.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.enums.BatchJobStatus;
import tech.notification.enums.Channel;
import tech.notification.enums.DeliveryStatus;
import tech.notification.persistence.entity.*;
import tech.notification.persistence.repository.*;
import tech.notification.service.TemplateVariableRules;
import tech.notification.service.queue.DeliveryMessage;
import tech.notification.service.queue.DeliveryQueuePublisher;
import tech.notification.service.recurring.SegmentResolver;

import java.time.Instant;
import java.util.*;

@Component
public class BatchJobRunner {

    private static final Logger log = LoggerFactory.getLogger(BatchJobRunner.class);

    private final BatchJobRepository batchJobRepository;
    private final SegmentResolver segmentResolver;

    private final NotificationTemplateRepository templateRepository;
    private final UserEndpointRepository userEndpointRepository;
    private final UserAttributeRepository userAttributeRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryRepository deliveryRepository;
    private final TemplateVariableRules templateVariableRules;
    private final DeliveryQueuePublisher queuePublisher;

    private final int chunkSize;

    public BatchJobRunner(
            BatchJobRepository batchJobRepository,
            SegmentResolver segmentResolver,
            NotificationTemplateRepository templateRepository,
            UserEndpointRepository userEndpointRepository,
            UserAttributeRepository userAttributeRepository,
            NotificationRepository notificationRepository,
            NotificationDeliveryRepository deliveryRepository,
            TemplateVariableRules templateVariableRules,
            DeliveryQueuePublisher queuePublisher,
            @Value("${app.batchJobs.chunkSize:500}") int chunkSize
    ) {
        this.batchJobRepository = batchJobRepository;
        this.segmentResolver = segmentResolver;
        this.templateRepository = templateRepository;
        this.userEndpointRepository = userEndpointRepository;
        this.userAttributeRepository = userAttributeRepository;
        this.notificationRepository = notificationRepository;
        this.deliveryRepository = deliveryRepository;
        this.templateVariableRules = templateVariableRules;
        this.queuePublisher = queuePublisher;
        this.chunkSize = Math.max(50, chunkSize);
    }

    @Scheduled(fixedDelayString = "${app.batchJobs.pollIntervalMs:2000}")
    @Transactional
    public void runDueJobs() {
        Instant now = Instant.now();
        List<BatchJobEntity> jobs = batchJobRepository.pickDuePendingForUpdateSkipLocked(now, 5);

        for (BatchJobEntity job : jobs) {
            if (BatchJobStatus.CANCELLED.name().equals(job.getStatus())) continue;

            try {
                job.setStatus(BatchJobStatus.RUNNING.name());
                job.setStartedAt(now);
                job.setUpdatedAt(now);
                batchJobRepository.save(job);

                runOne(job);

                job.setStatus(BatchJobStatus.COMPLETED.name());
                job.setCompletedAt(Instant.now());
                job.setUpdatedAt(Instant.now());
                batchJobRepository.save(job);

            } catch (Exception ex) {
                log.error("Batch job failed id={}", job.getId(), ex);
                job.setStatus(BatchJobStatus.FAILED.name());
                job.setLastError(ex.getMessage());
                job.setUpdatedAt(Instant.now());
                batchJobRepository.save(job);
            }
        }
    }

    private void runOne(BatchJobEntity job) {
        Instant now = Instant.now();

        NotificationTemplateEntity template = templateRepository
                .findByTemplateKeyAndActiveTrue(job.getTemplateKey())
                .orElseThrow(() -> new IllegalStateException(
                        "Active template not found for templateKey=" + job.getTemplateKey()
                ));

        Channel channel = template.getChannel();
        List<String> required = templateVariableRules.parseRequiredVariables(template.getRequiredVariablesJson());

        Set<String> keysToFetch = new LinkedHashSet<>();
        for (String k : job.getVariableNames()) {
            if (k != null && !k.isBlank()) keysToFetch.add(k.trim());
        }
        for (String k : required) {
            if (k != null && !k.isBlank()) keysToFetch.add(k.trim());
        }

        int cap = job.getCap() == null ? Integer.MAX_VALUE : job.getCap();
        List<UUID> userIds = segmentResolver.resolveUserIds(job.getSegmentKey(), cap);
        if (userIds.isEmpty()) return;

        for (int from = 0; from < userIds.size(); from += chunkSize) {
            int to = Math.min(userIds.size(), from + chunkSize);
            List<UUID> chunk = userIds.subList(from, to);

            // endpoints for template channel
            List<UserEndpointEntity> endpoints = userEndpointRepository.findEnabledByUserIdInAndChannel(chunk, channel);
            Map<UUID, List<UserEndpointEntity>> endpointsByUser = new HashMap<>();
            for (UserEndpointEntity e : endpoints) {
                endpointsByUser.computeIfAbsent(e.getUserId(), __ -> new ArrayList<>()).add(e);
            }

            // attributes for requested keys
            Map<UUID, Map<String, Object>> varsByUser = new HashMap<>();
            if (!keysToFetch.isEmpty()) {
                List<UserAttributeEntity> attrs = userAttributeRepository.findByUserIdInAndKeyIn(chunk, keysToFetch);
                for (UserAttributeEntity a : attrs) {
                    varsByUser.computeIfAbsent(a.getUserId(), __ -> new HashMap<>())
                            .put(a.getKey(), a.getValue()); // strings for now
                }
            }

            for (UUID userId : chunk) {
                List<UserEndpointEntity> userEndpoints = endpointsByUser.getOrDefault(userId, List.of());
                if (userEndpoints.isEmpty()) continue;

                Map<String, Object> userVars = varsByUser.getOrDefault(userId, Map.of());

                boolean missingRequired = false;
                for (String req : required) {
                    if (!userVars.containsKey(req) || userVars.get(req) == null) {
                        missingRequired = true;
                        break;
                    }
                }
                if (missingRequired) continue;

                // optional: include batchJobId as a system variable
                Map<String, Object> finalVars = new HashMap<>(userVars);
                finalVars.put("batchJobId", job.getId());

                UUID notificationId = UUID.randomUUID();
                NotificationEntity n = new NotificationEntity();
                n.setId(notificationId);
                n.setUserId(userId);
                n.setTemplateKey(job.getTemplateKey());
                n.setVariables(finalVars);
                n.setPriority(job.getPriority());
                n.setScheduledAt(null);
                n.setCreatedAt(now);

                notificationRepository.save(n);

                for (UserEndpointEntity ep : userEndpoints) {
                    NotificationDeliveryEntity d = new NotificationDeliveryEntity();
                    UUID deliveryId = UUID.randomUUID();

                    d.setId(deliveryId);
                    d.setNotificationId(notificationId);
                    d.setChannel(ep.getChannel());
                    d.setDestination(ep.getDestination());
                    d.setAttemptCount(0);
                    d.setCreatedAt(now);
                    d.setUpdatedAt(now);
                    d.setStatus(DeliveryStatus.PENDING);
                    d.setNextAttemptAt(now);

                    deliveryRepository.save(d);
                    queuePublisher.send(new DeliveryMessage(deliveryId));
                }
            }

            notificationRepository.flush();
            deliveryRepository.flush();
        }
    }
}