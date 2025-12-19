package tech.notification.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import tech.notification.enums.Channel;
import tech.notification.enums.Priority;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record SendNotificationRequest(
        @NotNull UUID userId,
        @NotBlank String templateKey,
        @NotEmpty List<Channel> channels,
        @NotNull Priority priority,
        Map<String, Object> variables,
        Instant scheduledAt
) {}
