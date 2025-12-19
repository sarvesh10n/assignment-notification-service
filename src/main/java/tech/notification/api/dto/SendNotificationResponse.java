package tech.notification.api.dto;

import tech.notification.enums.Channel;

import java.util.Map;
import java.util.UUID;

public record SendNotificationResponse(
        UUID notificationId,
        Map<Channel, UUID> deliveryIds
) {}
