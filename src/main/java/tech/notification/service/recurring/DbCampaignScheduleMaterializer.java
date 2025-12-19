package tech.notification.service.recurring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.enums.Channel;
import tech.notification.enums.DeliveryStatus;
import tech.notification.enums.Priority;
import tech.notification.persistence.entity.CampaignRecurringScheduleEntity;
import tech.notification.persistence.entity.NotificationDeliveryEntity;
import tech.notification.persistence.entity.NotificationEntity;
import tech.notification.persistence.entity.NotificationTemplateEntity;
import tech.notification.persistence.entity.UserAttributeEntity;
import tech.notification.persistence.entity.UserEndpointEntity;
import tech.notification.persistence.repository.NotificationDeliveryRepository;
import tech.notification.persistence.repository.NotificationRepository;
import tech.notification.persistence.repository.NotificationTemplateRepository;
import tech.notification.persistence.repository.UserAttributeRepository;
import tech.notification.persistence.repository.UserEndpointRepository;
import tech.notification.service.TemplateVariableRules;
import tech.notification.service.queue.DeliveryMessage;
import tech.notification.service.queue.DeliveryQueuePublisher;

import java.time.Instant;
import java.util.*;

@Service
public class DbCampaignScheduleMaterializer implements CampaignScheduleMaterializer {

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryRepository deliveryRepository;
    private final UserEndpointRepository userEndpointRepository;
    private final NotificationTemplateRepository templateRepository;
    private final UserAttributeRepository userAttributeRepository;
    private final TemplateVariableRules templateVariableRules;
    private final DeliveryQueuePublisher queuePublisher;

    private final String defaultTemplateKey;
    private final int chunkSize;

    public DbCampaignScheduleMaterializer(
            NotificationRepository notificationRepository,
            NotificationDeliveryRepository deliveryRepository,
            UserEndpointRepository userEndpointRepository,
            NotificationTemplateRepository templateRepository,
            UserAttributeRepository userAttributeRepository,
            TemplateVariableRules templateVariableRules,
            DeliveryQueuePublisher queuePublisher,
            @Value("${app.campaign.defaultTemplateKey:campaign.default}") String defaultTemplateKey,
            @Value("${app.campaign.materialize.chunkSize:500}") int chunkSize
    ) {
        this.notificationRepository = notificationRepository;
        this.deliveryRepository = deliveryRepository;
        this.userEndpointRepository = userEndpointRepository;
        this.templateRepository = templateRepository;
        this.userAttributeRepository = userAttributeRepository;
        this.templateVariableRules = templateVariableRules;
        this.queuePublisher = queuePublisher;
        this.defaultTemplateKey = defaultTemplateKey;
        this.chunkSize = Math.max(50, chunkSize);
    }

    @Override
    @Transactional
    public void materialize(CampaignRecurringScheduleEntity schedule, List<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) return;

        Instant now = Instant.now();

        String templateKey = resolveTemplateKey(schedule);
        NotificationTemplateEntity template = templateRepository.findByTemplateKeyAndActiveTrue(templateKey)
                .orElseThrow(() -> new IllegalStateException(
                        "Active template not found for templateKey=" + templateKey + " (scheduleId=" + schedule.getId() + ")"
                ));

        Channel channel = template.getChannel();

        // variable keys requested by the schedule + required by the template
        Set<String> keysToFetch = new LinkedHashSet<>();
        for (String k : schedule.getVariables()) {
            if (k != null && !k.isBlank()) keysToFetch.add(k.trim());
        }
        for (String required : templateVariableRules.parseRequiredVariables(template.getRequiredVariablesJson())) {
            if (required != null && !required.isBlank()) keysToFetch.add(required.trim());
        }

        for (int from = 0; from < userIds.size(); from += chunkSize) {
            int to = Math.min(userIds.size(), from + chunkSize);
            List<UUID> chunk = userIds.subList(from, to);

            // endpoints only for template channel
            List<UserEndpointEntity> endpoints = userEndpointRepository.findEnabledByUserIdInAndChannel(chunk, channel);
            Map<UUID, List<UserEndpointEntity>> endpointsByUser = new HashMap<>();
            for (UserEndpointEntity e : endpoints) {
                endpointsByUser.computeIfAbsent(e.getUserId(), __ -> new ArrayList<>()).add(e);
            }

            // attributes for chunk (only requested keys)
            Map<UUID, Map<String, Object>> varsByUser = new HashMap<>();
            if (!keysToFetch.isEmpty()) {
                List<UserAttributeEntity> attrs = userAttributeRepository.findByUserIdInAndKeyIn(chunk, keysToFetch);
                for (UserAttributeEntity a : attrs) {
                    varsByUser
                            .computeIfAbsent(a.getUserId(), __ -> new HashMap<>())
                            .put(a.getKey(), a.getValue()); // strings for now
                }
            }

            // create notifications
            for (UUID userId : chunk) {
                List<UserEndpointEntity> userEndpoints = endpointsByUser.getOrDefault(userId, List.of());
                if (userEndpoints.isEmpty()) continue;

                Map<String, Object> userVars = varsByUser.getOrDefault(userId, Map.of());

                // enforce required variables (skip user if missing)
                boolean missingRequired = false;
                for (String required : templateVariableRules.parseRequiredVariables(template.getRequiredVariablesJson())) {
                    if (!userVars.containsKey(required) || userVars.get(required) == null) {
                        missingRequired = true;
                        break;
                    }
                }
                if (missingRequired) continue;

                // You can optionally merge in system variables here, but keep them separate from user attributes if desired.
                Map<String, Object> finalVars = new HashMap<>(userVars);
                finalVars.put("scheduleId", schedule.getId());

                NotificationEntity n = new NotificationEntity();
                n.setId(UUID.randomUUID());
                n.setUserId(userId);
                n.setTemplateKey(templateKey);
                n.setVariables(finalVars);
                n.setPriority(Priority.NORMAL);
                n.setScheduledAt(now);
                n.setCreatedAt(now);

                notificationRepository.save(n);

                for (UserEndpointEntity ep : userEndpoints) {
                    NotificationDeliveryEntity d = new NotificationDeliveryEntity();
                    d.setId(UUID.randomUUID());
                    d.setNotificationId(n.getId());
                    d.setChannel(ep.getChannel());
                    d.setDestination(ep.getDestination());
                    d.setAttemptCount(0);
                    d.setNextAttemptAt(now);
                    d.setStatus(DeliveryStatus.PENDING);
                    d.setCreatedAt(now);
                    d.setUpdatedAt(now);
                    deliveryRepository.save(d);
                    queuePublisher.send(new DeliveryMessage(d.getId()));
                }
            }

            notificationRepository.flush();
            deliveryRepository.flush();
        }
    }

    private String resolveTemplateKey(CampaignRecurringScheduleEntity schedule) {
        String key = schedule.getTemplateKey();
        if (key == null || key.isBlank()) return defaultTemplateKey;
        return key.trim();
    }
}