package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tech.notification.enums.Channel;
import tech.notification.persistence.entity.UserEndpointEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserEndpointRepository extends JpaRepository<UserEndpointEntity, Long> {
    Optional<UserEndpointEntity> findByUserIdAndChannelAndEnabledTrue(UUID userId, Channel channel);

    @Query(value = """
        select ue.timezone
        from user_endpoints ue
        where ue.user_id = :userId
          and ue.is_enabled = true
          and ue.timezone is not null
        limit 1
        """, nativeQuery = true)
    Optional<String> findAnyEnabledTimezoneByUserId(@Param("userId") UUID userId);


    @Query("""
        select u
        from UserEndpointEntity u
        where u.enabled = true
          and u.userId in :userIds
        """)
    List<UserEndpointEntity> findEnabledByUserIdIn(@Param("userIds") List<UUID> userIds);

    List<UserEndpointEntity> findEnabledByUserIdInAndChannel(List<UUID> userIds, Channel channel);


}