package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tech.notification.persistence.entity.NotificationDeliveryEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDeliveryEntity, UUID> {

    @Query(value = """
        select *
        from notification_deliveries d
        where d.status = 'PENDING'
          and d.next_attempt_at <= :now
          and (d.locked_until is null or d.locked_until < :now)
        order by d.next_attempt_at asc
        for update skip locked
        limit :limit
        """, nativeQuery = true)
    List<NotificationDeliveryEntity> pickDuePendingForUpdateSkipLocked(@Param("now") Instant now, @Param("limit") int limit);

    @Query(value = """
        select *
        from notification_deliveries d
        where d.status = 'ENQUEUED'
          and (d.locked_until is null or d.locked_until < :now)
        order by d.updated_at asc
        for update skip locked
        limit :limit
        """, nativeQuery = true)
    List<NotificationDeliveryEntity> pickStaleEnqueuedForUpdateSkipLocked(@Param("now") Instant now, @Param("limit") int limit);

    @Query(value = """
        select count(*)
        from notification_deliveries d
        where d.status = 'FAILED'
          and d.attempt_count >= :maxAttempts
          and d.updated_at >= :since
        """, nativeQuery = true)
    long countPermanentFailuresSince(@Param("since") Instant since, @Param("maxAttempts") int maxAttempts);

    @Query(value = """
        select d.channel as channel, count(*) as cnt
        from notification_deliveries d
        where d.status = 'FAILED'
          and d.attempt_count >= :maxAttempts
          and d.updated_at >= :since
        group by d.channel
        order by cnt desc
        """, nativeQuery = true)
    List<Object[]> countPermanentFailuresByChannelSince(@Param("since") Instant since, @Param("maxAttempts") int maxAttempts);

    @Query(value = """
        select d.id
        from notification_deliveries d
        where d.status = 'FAILED'
          and d.attempt_count >= :maxAttempts
          and d.updated_at >= :since
        order by d.updated_at desc
        limit :limit
        """, nativeQuery = true)
    List<UUID> findRecentPermanentFailureIdsSince(@Param("since") Instant since, @Param("maxAttempts") int maxAttempts, @Param("limit") int limit);

}