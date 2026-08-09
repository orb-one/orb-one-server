package com.orbone.server.group.repository;

import com.orbone.server.group.entity.Group;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupRepository extends JpaRepository<Group, UUID> {

  boolean existsByOwnerId(UUID ownerId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select g from Group g where g.id = :groupId")
  Optional<Group> findByIdForUpdate(@Param("groupId") UUID groupId);
}
