package com.orbone.server.problemset.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.group.GroupRole;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.ProblemCatalogService;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.problem.service.ProblemReferenceResolver;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetNamePatchRequest;
import com.orbone.server.problemset.dto.ProblemSetProblemsPatchRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemRequest;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.entity.ProblemSet;
import com.orbone.server.problemset.entity.ProblemSetItem;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProblemSetDbServiceTests {

  @Mock private ProblemSetRepository problemSetRepository;
  @Mock private ProblemSetItemRepository problemSetItemRepository;
  @Mock private ProblemCatalogService problemCatalogService;
  @Mock private GroupMemberRepository groupMemberRepository;

  @Test
  void createProblemSetAllowsCurrentGroupMember() {
    UUID groupId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));
    when(problemCatalogService.findAll(List.of(problemId))).thenReturn(List.of(problem));

    service()
        .createProblemSet(
            groupId, creatorId, new ProblemSetCreateRequest("문제집", List.of(problemId)));

    ArgumentCaptor<ProblemSet> problemSetCaptor = ArgumentCaptor.forClass(ProblemSet.class);
    ArgumentCaptor<ProblemSetItem> itemCaptor = ArgumentCaptor.forClass(ProblemSetItem.class);
    verify(problemSetRepository).save(problemSetCaptor.capture());
    verify(problemCatalogService).findAll(List.of(problemId));
    verify(problemSetItemRepository).save(itemCaptor.capture());
    assertThat(itemCaptor.getValue().getProblemSetId())
        .isEqualTo(problemSetCaptor.getValue().getId());
    assertThat(itemCaptor.getValue().getProblemId()).isEqualTo(problemId);
  }

  @Test
  void createProblemSetResolvesLegacyProblemWithoutCreatingCatalogData() {
    UUID groupId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemRequest legacyProblem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));
    when(problemCatalogService.findExisting(legacyProblem)).thenReturn(problem);

    service()
        .createProblemSet(
            groupId, creatorId, new ProblemSetCreateRequest("문제집", List.of(legacyProblem), null));

    verify(problemCatalogService).findExisting(legacyProblem);
    verify(problemSetItemRepository)
        .save(org.mockito.ArgumentMatchers.argThat(item -> item.getProblemId().equals(problemId)));
  }

  @Test
  void createProblemSetRejectsNonMemberBeforeSaving() {
    UUID groupId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .createProblemSet(
                        groupId, creatorId, new ProblemSetCreateRequest("문제집", List.of())))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetRepository, never()).save(org.mockito.ArgumentMatchers.any(ProblemSet.class));
    verifyNoInteractions(problemCatalogService, problemSetItemRepository);
  }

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
    verify(problemCatalogService, never()).findExisting(org.mockito.ArgumentMatchers.any());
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
  void deleteProblemSetRejectsMemberWhoIsNotCreator() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.of(new GroupMember(groupId, memberId, GroupRole.MEMBER)));

    assertThatThrownBy(() -> service().deleteProblemSet(groupId, problemSetId, memberId))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetItemRepository, never()).deleteAllByProblemSetId(problemSetId);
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

  @Test
  void updateProblemSetAllowsCurrentCreator() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    ProblemSet problemSet = problemSet(groupId, creatorId);
    when(problemSetRepository.findById(problemSetId)).thenReturn(Optional.of(problemSet));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));

    service()
        .updateProblemSet(
            groupId, problemSetId, creatorId, new ProblemSetUpdateRequest("수정된 문제집", List.of()));

    assertThat(problemSet.getName()).isEqualTo("수정된 문제집");
    verify(problemSetItemRepository).deleteAllByProblemSetId(problemSetId);
  }

  @Test
  void updateProblemSetNameChangesOnlyNameForCurrentMember() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    ProblemSet problemSet = problemSet(groupId, UUID.randomUUID());
    when(problemSetRepository.findById(problemSetId)).thenReturn(Optional.of(problemSet));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));

    service()
        .updateProblemSetName(
            groupId, problemSetId, requesterId, new ProblemSetNamePatchRequest("수정된 이름"));

    assertThat(problemSet.getName()).isEqualTo("수정된 이름");
    verifyNoInteractions(problemSetItemRepository, problemCatalogService);
  }

  @Test
  void patchProblemsValidatesEverythingBeforeApplyingBatch() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID removeProblemId = UUID.randomUUID();
    UUID currentProblemId = UUID.randomUUID();
    UUID addProblemId = UUID.randomUUID();
    UUID replacementProblemId = UUID.randomUUID();
    ProblemSetItem removeItem = new ProblemSetItem(problemSetId, removeProblemId);
    ProblemSetItem replacementItem = new ProblemSetItem(problemSetId, currentProblemId);
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findAllByProblemSetId(problemSetId))
        .thenReturn(List.of(removeItem, replacementItem));
    when(problemCatalogService.findAll(List.of(addProblemId, replacementProblemId)))
        .thenReturn(List.of());

    service()
        .patchProblems(
            groupId,
            problemSetId,
            requesterId,
            new ProblemSetProblemsPatchRequest(
                List.of(addProblemId),
                List.of(removeProblemId),
                List.of(
                    new ProblemSetProblemsPatchRequest.Replacement(
                        currentProblemId, replacementProblemId))));

    InOrder mutationOrder = inOrder(problemCatalogService, problemSetItemRepository);
    mutationOrder
        .verify(problemCatalogService)
        .findAll(List.of(addProblemId, replacementProblemId));
    mutationOrder.verify(problemSetItemRepository).deleteAll(List.of(removeItem));
    assertThat(replacementItem.getProblemId()).isEqualTo(replacementProblemId);
    ArgumentCaptor<ProblemSetItem> savedItems = ArgumentCaptor.forClass(ProblemSetItem.class);
    verify(problemSetItemRepository, org.mockito.Mockito.times(2)).save(savedItems.capture());
    assertThat(savedItems.getAllValues())
        .extracting(ProblemSetItem::getProblemId)
        .containsExactlyInAnyOrder(replacementProblemId, addProblemId);
  }

  @Test
  void patchProblemsAllowsRemovingLastProblem() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemSetItem item = new ProblemSetItem(problemSetId, problemId);
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findAllByProblemSetId(problemSetId)).thenReturn(List.of(item));

    service()
        .patchProblems(
            groupId,
            problemSetId,
            requesterId,
            new ProblemSetProblemsPatchRequest(null, List.of(problemId), null));

    verify(problemSetItemRepository).deleteAll(List.of(item));
    verifyNoInteractions(problemCatalogService);
  }

  @Test
  void patchProblemsRejectsMissingSourceWithoutMutation() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID missingProblemId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findAllByProblemSetId(problemSetId)).thenReturn(List.of());

    assertThatThrownBy(
            () ->
                service()
                    .patchProblems(
                        groupId,
                        problemSetId,
                        requesterId,
                        new ProblemSetProblemsPatchRequest(null, List.of(missingProblemId), null)))
        .isInstanceOf(ProblemNotInSetException.class);

    verify(problemSetItemRepository, never()).deleteAll(org.mockito.ArgumentMatchers.anyList());
    verify(problemSetItemRepository, never()).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void patchProblemsRejectsMissingGlobalTargetWithoutMutation() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID missingProblemId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findAllByProblemSetId(problemSetId)).thenReturn(List.of());
    when(problemCatalogService.findAll(List.of(missingProblemId)))
        .thenThrow(new ProblemNotFoundException("missing"));

    assertThatThrownBy(
            () ->
                service()
                    .patchProblems(
                        groupId,
                        problemSetId,
                        requesterId,
                        new ProblemSetProblemsPatchRequest(List.of(missingProblemId), null, null)))
        .isInstanceOf(ProblemNotFoundException.class);

    verify(problemSetItemRepository, never()).deleteAll(org.mockito.ArgumentMatchers.anyList());
    verify(problemSetItemRepository, never()).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void patchProblemsRejectsTargetAlreadyInSetWithoutMutation() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID existingProblemId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findAllByProblemSetId(problemSetId))
        .thenReturn(List.of(new ProblemSetItem(problemSetId, existingProblemId)));
    when(problemCatalogService.findAll(List.of(existingProblemId))).thenReturn(List.of());

    assertThatThrownBy(
            () ->
                service()
                    .patchProblems(
                        groupId,
                        problemSetId,
                        requesterId,
                        new ProblemSetProblemsPatchRequest(List.of(existingProblemId), null, null)))
        .isInstanceOf(ProblemAlreadyInSetException.class);

    verify(problemSetItemRepository, never()).deleteAll(org.mockito.ArgumentMatchers.anyList());
    verify(problemSetItemRepository, never()).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void patchProblemsRejectsNonMemberBeforeReadingItems() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .patchProblems(
                        groupId,
                        problemSetId,
                        requesterId,
                        new ProblemSetProblemsPatchRequest(List.of(UUID.randomUUID()), null, null)))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetItemRepository, never()).findAllByProblemSetId(problemSetId);
    verifyNoInteractions(problemCatalogService);
  }

  @Test
  void addProblemsAllowsGroupOwnerForAnotherMembersProblemSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(new GroupMember(groupId, ownerId, GroupRole.OWNER)));

    service()
        .addProblems(groupId, problemSetId, ownerId, new ProblemSetAddProblemsRequest(List.of()));

    verify(problemSetItemRepository).findAllByProblemSetId(problemSetId);
  }

  @Test
  void updateProblemSetAllowsGroupOwnerForAnotherMembersProblemSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    ProblemSet problemSet = problemSet(groupId, UUID.randomUUID());
    when(problemSetRepository.findById(problemSetId)).thenReturn(Optional.of(problemSet));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(new GroupMember(groupId, ownerId, GroupRole.OWNER)));

    service()
        .updateProblemSet(
            groupId, problemSetId, ownerId, new ProblemSetUpdateRequest("OWNER 수정", List.of()));

    assertThat(problemSet.getName()).isEqualTo("OWNER 수정");
  }

  @Test
  void addProblemsAllowsCurrentMemberForAnotherMembersProblemSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemCatalogService.findAll(List.of(problemId))).thenReturn(List.of(problem));

    service()
        .addProblems(
            groupId,
            problemSetId,
            requesterId,
            new ProblemSetAddProblemsRequest(List.of(problemId)));

    ArgumentCaptor<ProblemSetItem> itemCaptor = ArgumentCaptor.forClass(ProblemSetItem.class);
    verify(problemCatalogService).findAll(List.of(problemId));
    verify(problemSetItemRepository).save(itemCaptor.capture());
    assertThat(itemCaptor.getValue().getProblemSetId()).isEqualTo(problemSetId);
    assertThat(itemCaptor.getValue().getProblemId()).isEqualTo(problemId);
    verify(problemSetItemRepository).findAllByProblemSetId(problemSetId);
  }

  @Test
  void addProblemsResolvesLegacyProblemWithoutCreatingCatalogData() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemRequest legacyProblem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemCatalogService.findExisting(legacyProblem)).thenReturn(problem);
    when(problemSetItemRepository.findAllByProblemSetId(problemSetId)).thenReturn(List.of());

    service()
        .addProblems(
            groupId,
            problemSetId,
            requesterId,
            new ProblemSetAddProblemsRequest(List.of(legacyProblem), null));

    verify(problemCatalogService).findExisting(legacyProblem);
    verify(problemSetItemRepository)
        .save(org.mockito.ArgumentMatchers.argThat(item -> item.getProblemId().equals(problemId)));
  }

  @Test
  void updateProblemSetAllowsCurrentMemberForAnotherMembersProblemSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));

    service()
        .updateProblemSet(
            groupId, problemSetId, requesterId, new ProblemSetUpdateRequest("수정", List.of()));

    verify(problemSetItemRepository).deleteAllByProblemSetId(problemSetId);
  }

  @Test
  void addProblemsRejectsFormerCreatorWhoIsNoLongerMember() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, creatorId)));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .addProblems(
                        groupId,
                        problemSetId,
                        creatorId,
                        new ProblemSetAddProblemsRequest(List.of())))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetItemRepository, never()).findAllByProblemSetId(problemSetId);
  }

  @Test
  void updateProblemSetRejectsFormerCreatorWhoIsNoLongerMember() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, creatorId)));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .updateProblemSet(
                        groupId,
                        problemSetId,
                        creatorId,
                        new ProblemSetUpdateRequest("수정", List.of())))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetItemRepository, never()).deleteAllByProblemSetId(problemSetId);
  }

  @Test
  void replaceProblemAllowsCurrentGroupMemberAndOnlyChangesTheConnection() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID currentProblemId = UUID.randomUUID();
    UUID replacementProblemId = UUID.randomUUID();
    ProblemSetItem item = new ProblemSetItem(problemSetId, currentProblemId);
    ProblemResponse replacement =
        new ProblemResponse(
            replacementProblemId,
            ProblemProvider.BOJ,
            "1001",
            "A-B",
            "https://www.acmicpc.net/problem/1001");
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findByProblemSetIdAndProblemId(problemSetId, currentProblemId))
        .thenReturn(Optional.of(item));
    when(problemCatalogService.getProblem(replacementProblemId)).thenReturn(replacement);
    when(problemSetItemRepository.saveAndFlush(item)).thenReturn(item);

    var response =
        service()
            .replaceProblem(
                groupId,
                problemSetId,
                currentProblemId,
                requesterId,
                new ProblemSetReplaceProblemRequest(replacementProblemId));

    assertThat(item.getProblemId()).isEqualTo(replacementProblemId);
    assertThat(response.previousProblemId()).isEqualTo(currentProblemId);
    assertThat(response.problem()).isEqualTo(replacement);
    verify(problemSetItemRepository).saveAndFlush(item);
    verify(problemCatalogService, never()).findExisting(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void replaceProblemReturnsCurrentConnectionWhenIdsAreEqual() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemSetItem item = new ProblemSetItem(problemSetId, problemId);
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findByProblemSetIdAndProblemId(problemSetId, problemId))
        .thenReturn(Optional.of(item));
    when(problemCatalogService.getProblem(problemId)).thenReturn(problem);

    var response =
        service()
            .replaceProblem(
                groupId,
                problemSetId,
                problemId,
                requesterId,
                new ProblemSetReplaceProblemRequest(problemId));

    assertThat(response.problem()).isEqualTo(problem);
    verify(problemSetItemRepository, never())
        .saveAndFlush(org.mockito.ArgumentMatchers.any(ProblemSetItem.class));
  }

  @Test
  void replaceProblemRejectsAProblemAlreadyInTheSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID currentProblemId = UUID.randomUUID();
    UUID replacementProblemId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findByProblemSetIdAndProblemId(problemSetId, currentProblemId))
        .thenReturn(Optional.of(new ProblemSetItem(problemSetId, currentProblemId)));
    when(problemCatalogService.getProblem(replacementProblemId))
        .thenReturn(
            new ProblemResponse(replacementProblemId, ProblemProvider.BOJ, "1001", "A-B", null));
    when(problemSetItemRepository.existsByProblemSetIdAndProblemId(
            problemSetId, replacementProblemId))
        .thenReturn(true);

    assertThatThrownBy(
            () ->
                service()
                    .replaceProblem(
                        groupId,
                        problemSetId,
                        currentProblemId,
                        requesterId,
                        new ProblemSetReplaceProblemRequest(replacementProblemId)))
        .isInstanceOf(ProblemAlreadyInSetException.class);
  }

  @Test
  void replaceProblemRejectsAProblemNotInTheSet() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID currentProblemId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findByProblemSetIdAndProblemId(problemSetId, currentProblemId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .replaceProblem(
                        groupId,
                        problemSetId,
                        currentProblemId,
                        requesterId,
                        new ProblemSetReplaceProblemRequest(UUID.randomUUID())))
        .isInstanceOf(ProblemNotInSetException.class);

    verify(problemCatalogService, never()).getProblem(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void removeProblemAllowsAGroupMemberToDeleteTheLastConnection() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemSetItem item = new ProblemSetItem(problemSetId, problemId);
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemSetItemRepository.findByProblemSetIdAndProblemId(problemSetId, problemId))
        .thenReturn(Optional.of(item));

    service().removeProblem(groupId, problemSetId, problemId, requesterId);

    verify(problemSetItemRepository).delete(item);
    verify(problemSetItemRepository, never()).countByProblemSetId(problemSetId);
    verify(problemCatalogService, never()).deleteProblem(problemId);
  }

  @Test
  void removeProblemRejectsANonMember() {
    UUID groupId = UUID.randomUUID();
    UUID problemSetId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(problemSetRepository.findById(problemSetId))
        .thenReturn(Optional.of(problemSet(groupId, UUID.randomUUID())));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> service().removeProblem(groupId, problemSetId, UUID.randomUUID(), requesterId))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verify(problemSetItemRepository, never())
        .delete(org.mockito.ArgumentMatchers.any(ProblemSetItem.class));
  }

  private ProblemSetDbService service() {
    return new ProblemSetDbService(
        problemSetRepository,
        problemSetItemRepository,
        problemCatalogService,
        new ProblemReferenceResolver(problemCatalogService, false),
        groupMemberRepository);
  }

  private ProblemSet problemSet(UUID groupId, UUID creatorId) {
    return new ProblemSet(groupId, "문제집", creatorId);
  }
}
