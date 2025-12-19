package tech.notification.service.channel;

import tech.notification.enums.Channel;

import java.util.Map;
import java.util.UUID;

public record DeliveryContext(
        UUID notificationId,
        UUID deliveryId,
        Channel channel,
        String destination,
        String templateKey,
        Map<String, Object> variables,
        String subject,
        String title,
        String body
) {}