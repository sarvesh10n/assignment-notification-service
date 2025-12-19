package tech.notification.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record UpsertSegmentMembersRequest(
        @NotBlank String segmentKey,
        @NotEmpty List<UUID> userIds
) {}