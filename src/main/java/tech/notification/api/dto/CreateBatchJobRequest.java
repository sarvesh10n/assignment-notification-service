package tech.notification.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tech.notification.enums.Priority;

import java.time.Instant;
import java.util.List;

public record CreateBatchJobRequest(
        String name,
        @NotBlank String segmentKey,
        Integer cap,
        @NotBlank String templateKey,
        @NotNull Priority priority,
        List<String> variableNames,
        Instant scheduledAt
) {}