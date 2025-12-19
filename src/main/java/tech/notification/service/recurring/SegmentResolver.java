package tech.notification.service.recurring;

import java.util.List;
import java.util.UUID;

public interface SegmentResolver {
    List<UUID> resolveUserIds(String segmentKey, int cap);
}