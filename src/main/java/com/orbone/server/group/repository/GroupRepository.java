package com.orbone.server.group.repository;

import com.orbone.server.group.entity.Group;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupRepository extends JpaRepository<Group, UUID> {

  boolean existsByOwnerId(UUID ownerId);
}
