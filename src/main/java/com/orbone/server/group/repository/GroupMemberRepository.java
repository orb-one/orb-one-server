package com.orbone.server.group.repository;

import com.orbone.server.group.dto.MyGroupResponse;
import com.orbone.server.group.entity.GroupMember;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupMemberRepository extends JpaRepository<GroupMember, UUID> {

  List<GroupMember> findAllByGroupId(UUID groupId);

  @Query(
      """
      select new com.orbone.server.group.dto.MyGroupResponse(
          g.id, g.name, member.role, g.createdAt)
      from GroupMember member, Group g
      where member.groupId = g.id and member.userId = :userId
      order by g.createdAt desc
      """)
  List<MyGroupResponse> findMyGroupsByUserId(@Param("userId") UUID userId);

  @Query(
      """
      select member.groupId
      from GroupMember member
      where member.userId = :userId and member.groupId in :groupIds
      """)
  List<UUID> findGroupIdsByUserIdAndGroupIdIn(
      @Param("userId") UUID userId, @Param("groupIds") List<UUID> groupIds);

  Optional<GroupMember> findByGroupIdAndUserId(UUID groupId, UUID userId);

  boolean existsByGroupIdAndUserId(UUID groupId, UUID userId);

  void deleteByUserId(UUID userId);
}
