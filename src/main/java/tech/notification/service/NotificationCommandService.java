package tech.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.api.dto.SendNotificationRequest;
import tech.notification.api.dto.SendNotificationResponse;
import tech.notification.enums.Channel;
import tech.notification.enums.DeliveryStatus;
import tech.notification.persistence.entity.NotificationDeliveryEntity;
import tech.notification.persistence.entity.NotificationEntity;
import tech.notification.persistence.entity.NotificationTemplateEntity;
import tech.notification.persistence.entity.UserEndpointEntity;
import tech.notification.persistence.repository.NotificationDeliveryRepository;
import tech.notification.persistence.repository.NotificationRepository;
import tech.notification.persistence.repository.NotificationTemplateRepository;
import tech.notification.persistence.repository.UserEndpointRepository;
import tech.notification.service.queue.DeliveryMessage;
import tech.notification.service.queue.PriorityDeliveryQueuePublisher;

import java.time.Instant;
import java.util.*;

@Service
public class NotificationCommandService {
    private final NotificationTemplateRepository templateRepository;
    private final UserEndpointRepository endpointRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryRepository deliveryRepository;
    private final TemplateVariableRules templateVariableRules;
    private final ObjectMapper objectMapper;
    private final PriorityDeliveryQueuePublisher priorityQueuePublisher;

    public NotificationCommandService(
            NotificationTemplateRepository templateRepository,
            UserEndpointRepository endpointRepository,
            NotificationRepository notificationRepository,
            NotificationDeliveryRepository deliveryRepository,
            TemplateVariableRules templateVariableRules,
            ObjectMapper objectMapper,
            PriorityDeliveryQueuePublisher priorityQueuePublisher
    ) {
        this.templateRepository = templateRepository;
        this.endpointRepository = endpointRepository;
        this.notificationRepository = notificationRepository;
        this.deliveryRepository = deliveryRepository;
        this.templateVariableRules = templateVariableRules;
        this.objectMapper = objectMapper;
        this.priorityQueuePublisher = priorityQueuePublisher;
    }

    @Transactional
    public SendNotificationResponse createNotification(SendNotificationRequest req) {
        Map<String, Object> variables = req.variables() == null ? Map.of() : req.variables();

        Map<Channel, List<String>> errorsByChannel = new EnumMap<>(Channel.class);

        Map<Channel, NotificationTemplateEntity> templates = new EnumMap<>(Channel.class);
        Map<Channel, UserEndpointEntity> endpoints = new EnumMap<>(Channel.class);

        for (Channel channel : req.channels()) {
            List<String> errors = new ArrayList<>();

            NotificationTemplateEntity template = templateRepository
                    .findByTemplateKeyAndChannelAndActiveTrue(req.templateKey(), channel)
                    .orElse(null);
            if (template == null) {
                errors.add("Missing active template for channel");
            } else {
                templates.put(channel, template);
                for (String key : templateVariableRules.parseRequiredVariables(template.getRequiredVariablesJson())) {
                    if (!variables.containsKey(key) || variables.get(key) == null) {
                        errors.add("Missing required variable: " + key);
                    }
                }
            }

            UserEndpointEntity endpoint = endpointRepository
                    .findByUserIdAndChannelAndEnabledTrue(req.userId(), channel)
                    .orElse(null);
            if (endpoint == null) {
                errors.add("Missing enabled user endpoint for channel");
            } else {
                endpoints.put(channel, endpoint);
            }

            if (!errors.isEmpty()) {
                errorsByChannel.put(channel, errors);
            }
        }

        if (!errorsByChannel.isEmpty()) {
            throw new ValidationException(req.templateKey(), errorsByChannel);
        }

        UUID notificationId = UUID.randomUUID();
        Instant now = Instant.now();

        NotificationEntity notification = new NotificationEntity();
        notification.setId(notificationId);
        notification.setUserId(req.userId());
        notification.setTemplateKey(req.templateKey());
        notification.setPriority(req.priority());
        notification.setScheduledAt(req.scheduledAt());
        notification.setCreatedAt(now);
        notification.setVariables(variables);
        notificationRepository.save(notification);

        Map<Channel, UUID> deliveryIds = new EnumMap<>(Channel.class);

        for (Channel channel : req.channels()) {
            UUID deliveryId = UUID.randomUUID();
            UserEndpointEntity endpoint = endpoints.get(channel);

            NotificationDeliveryEntity delivery = new NotificationDeliveryEntity();
            delivery.setId(deliveryId);
            delivery.setNotificationId(notificationId);
            delivery.setChannel(channel);
            delivery.setDestination(endpoint.getDestination());
            delivery.setStatus(DeliveryStatus.PENDING);
            delivery.setAttemptCount(0);

            Instant firstAttemptAt = req.scheduledAt() == null ? now : req.scheduledAt();
            delivery.setNextAttemptAt(firstAttemptAt);

            delivery.setLockedUntil(null);
            delivery.setLastError(null);
            delivery.setSentAt(null);
            delivery.setCreatedAt(now);
            delivery.setUpdatedAt(now);

            deliveryRepository.save(delivery);
            deliveryIds.put(channel, deliveryId);

            // Publish via the priority lane
            priorityQueuePublisher.send(req.priority(), new DeliveryMessage(deliveryId));
        }

        return new SendNotificationResponse(notificationId, deliveryIds);
    }
}