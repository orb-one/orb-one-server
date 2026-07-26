package com.orbone.server.group.repository;

import com.orbone.server.group.entity.GroupMember;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMemberRepository extends JpaRepository<GroupMember, UUID> {

  List<GroupMember> findAllByGroupId(UUID groupId);

  Optional<GroupMember> findByGroupIdAndUserId(UUID groupId, UUID userId);

  boolean existsByGroupIdAndUserId(UUID groupId, UUID userId);

  void deleteByUserId(UUID userId);
}
