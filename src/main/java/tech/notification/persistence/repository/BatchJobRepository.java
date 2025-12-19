package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tech.notification.persistence.entity.BatchJobEntity;

import java.time.Instant;
import java.util.List;

public interface BatchJobRepository extends JpaRepository<BatchJobEntity, Long> {

    @Query(value = """
        select *
        from batch_jobs
        where status = 'PENDING'
          and (scheduled_at is null or scheduled_at <= :now)
        order by coalesce(scheduled_at, created_at), id
        limit :limit
        for update skip locked
        """, nativeQuery = true)
    List<BatchJobEntity> pickDuePendingForUpdateSkipLocked(@Param("now") Instant now, @Param("limit") int limit);
}