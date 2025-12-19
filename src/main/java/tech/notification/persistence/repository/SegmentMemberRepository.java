package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tech.notification.persistence.entity.SegmentMemberEntity;

import java.util.List;
import java.util.UUID;

public interface SegmentMemberRepository extends JpaRepository<SegmentMemberEntity, Long> {

    @Query(value = """
        select s.user_id
        from segments s
        where s.segment_key = :segmentKey
        order by s.user_id
        limit :limit
        """, nativeQuery = true)
    List<UUID> findUserIdsBySegmentKeyCapped(@Param("segmentKey") String segmentKey,
                                             @Param("limit") int limit);

    @Modifying
    @Query(value = """
        insert into segments(segment_key, user_id, created_at)
        values (:segmentKey, :userId, now())
        on conflict (segment_key, user_id) do nothing
        """, nativeQuery = true)
    void insertIgnore(@Param("segmentKey") String segmentKey, @Param("userId") UUID userId);

    @Modifying
    @Query(value = """
        delete from segments
        where segment_key = :segmentKey
          and user_id = :userId
        """, nativeQuery = true)
    int deleteMember(@Param("segmentKey") String segmentKey, @Param("userId") UUID userId);
}