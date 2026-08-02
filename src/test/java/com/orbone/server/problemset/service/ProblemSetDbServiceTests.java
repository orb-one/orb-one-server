package com.orbone.server.problemset.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.group.GroupRole;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.problem.service.ProblemCatalogService;
import com.orbone.server.problemset.entity.ProblemSet;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProblemSetDbServiceTests {

  @Mock private ProblemSetRepository problemSetRepository;
  @Mock private ProblemSetItemRepository problemSetItemRepository;
  @Mock private ProblemCatalogService problemCatalogService;
  @Mock private GroupMemberRepository groupMemberRepository;

  @Test
  void deleteProblemSetDeletesItemsAndProblemSetForCurrentCreator() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    ProblemSet problemSet = problemSet(groupId, creatorId);
    when(problemSetRepository.findById(problemSetId)).thenReturn(Optional.of(problemSet));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));

    service().deleteProblemSet(groupId, problemSetId, creatorId);

    verify(problemSetItemRepository).deleteAllByProblemSetId(problemSetId);
    verify(problemSetRepository).delete(problemSet);
    verify(problemCatalogService, never()).resolveOrUpdate(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void deleteProblemSetAllowsGroupOwnerToDeleteAnotherMembersProblemSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    ProblemSet problemSet = problemSet(groupId, creatorId);
    when(problemSetRepository.findById(problemSetId)).thenReturn(Optional.of(problemSet));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(new GroupMember(groupId, ownerId, GroupRole.OWNER)));

    service().deleteProblemSet(groupId, problemSetId, ownerId);

    verify(problemSetItemRepository).deleteAllByProblemSetId(problemSetId);
    verify(problemSetRepository).delete(problemSet);
  }

  @Test
  void deleteProblemSetRejectsGeneralMemberWhoIsNotCreator() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));

    assertThatThrownBy(() -> service().deleteProblemSet(groupId, problemSetId, requesterId))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetItemRepository, never()).deleteAllByProblemSetId(problemSetId);
    verify(problemSetRepository, never())
        .delete(org.mockito.ArgumentMatchers.any(ProblemSet.class));
  }

  @Test
  void deleteProblemSetRejectsFormerCreatorWhoIsNoLongerMember() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, creatorId)));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().deleteProblemSet(groupId, problemSetId, creatorId))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetItemRepository, never()).deleteAllByProblemSetId(problemSetId);
  }

  @Test
  void deleteProblemSetRejectsMissingProblemSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().deleteProblemSet(groupId, problemSetId, UUID.randomUUID()))
        .isInstanceOf(ProblemSetNotFoundException.class);

    verify(groupMemberRepository, never())
        .findByGroupIdAndUserId(
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void deleteProblemSetRejectsProblemSetFromAnotherGroup() {
    UUID requestedGroupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(UUID.randomUUID(), UUID.randomUUID())));

    assertThatThrownBy(
            () -> service().deleteProblemSet(requestedGroupId, problemSetId, UUID.randomUUID()))
        .isInstanceOf(ProblemSetNotFoundException.class);

    verify(groupMemberRepository, never())
        .findByGroupIdAndUserId(
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  private ProblemSetDbService service() {
    return new ProblemSetDbService(
        problemSetRepository,
        problemSetItemRepository,
        problemCatalogService,
        groupMemberRepository);
  }

  private ProblemSet problemSet(UUID groupId, UUID creatorId) {
    return new ProblemSet(groupId, "문제집", creatorId);
  }
}
