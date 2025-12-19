package tech.notification.service.recurring;

import tech.notification.persistence.entity.CampaignRecurringScheduleEntity;

import java.util.List;
import java.util.UUID;

public interface CampaignScheduleMaterializer {

    /**
     * Create/enqueue notifications for the given users based on schedule definition.
     * Implement this by calling your existing notification command flow.
     */
    void materialize(CampaignRecurringScheduleEntity schedule, List<UUID> userIds);
}