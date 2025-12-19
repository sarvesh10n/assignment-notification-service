package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tech.notification.persistence.entity.CampaignRecurringScheduleEntity;

import java.time.Instant;
import java.util.List;

public interface CampaignRecurringScheduleRepository extends JpaRepository<CampaignRecurringScheduleEntity, Long> {

    @Query(value = """
        select *
        from campaign_recurring_schedules
        where enabled = true
          and next_run_at <= :now
        order by next_run_at asc
        for update skip locked
        limit :limit
        """, nativeQuery = true)
    List<CampaignRecurringScheduleEntity> pickDueForUpdate(@Param("now") Instant now,
                                                          @Param("limit") int limit);
}