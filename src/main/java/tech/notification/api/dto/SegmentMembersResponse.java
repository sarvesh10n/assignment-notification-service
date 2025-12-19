package tech.notification.api.dto;

import java.util.List;
import java.util.UUID;

public record SegmentMembersResponse(
        String segmentKey,
        List<UUID> userIds,
        int returned
) {}