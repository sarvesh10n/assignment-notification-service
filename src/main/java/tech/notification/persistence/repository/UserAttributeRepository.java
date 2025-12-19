package tech.notification.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tech.notification.persistence.entity.UserAttributeEntity;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface UserAttributeRepository extends JpaRepository<UserAttributeEntity, UserAttributeEntity.Pk> {

    List<UserAttributeEntity> findByUserIdInAndKeyIn(Collection<UUID> userIds, Collection<String> keys);
}