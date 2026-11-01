package com.orbone.server.practice.service;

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
import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeDetailResponse;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.entity.PracticeItem;
import com.orbone.server.practice.repository.PracticeItemRepository;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.ProblemCatalogService;
import com.orbone.server.problem.service.ProblemReferenceResolver;
import java.time.LocalDateTime;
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
class PracticeDbServiceTests {

  @Mock private PracticeRepository practiceRepository;
  @Mock private PracticeItemRepository practiceItemRepository;
  @Mock private ProblemCatalogService problemCatalogService;
  @Mock private GroupMemberRepository groupMemberRepository;

  @Test
  void createPracticeAllowsCurrentGroupMember() {
    UUID groupId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    LocalDateTime endDate = LocalDateTime.now().plusDays(1);
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));
    when(problemCatalogService.findAll(List.of(problemId))).thenReturn(List.of(problem));

    service()
        .createPractice(
            groupId,
            creatorId,
            new PracticeCreateRequest("연습", endDate.minusHours(1), endDate, List.of(problemId)));

    ArgumentCaptor<Practice> practiceCaptor = ArgumentCaptor.forClass(Practice.class);
    ArgumentCaptor<PracticeItem> itemCaptor = ArgumentCaptor.forClass(PracticeItem.class);
    verify(practiceRepository).save(practiceCaptor.capture());
    verify(problemCatalogService).findAll(List.of(problemId));
    verify(practiceItemRepository).save(itemCaptor.capture());
    assertThat(itemCaptor.getValue().getPracticeId()).isEqualTo(practiceCaptor.getValue().getId());
    assertThat(itemCaptor.getValue().getProblemId()).isEqualTo(problemId);
  }

  @Test
  void createPracticeRejectsNonMemberBeforeSaving() {
    UUID groupId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    LocalDateTime endDate = LocalDateTime.now().plusDays(1);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .createPractice(
                        groupId,
                        creatorId,
                        new PracticeCreateRequest("연습", endDate.minusHours(1), endDate, List.of())))
        .isInstanceOf(PracticeForbiddenException.class);

    verify(practiceRepository, never()).save(org.mockito.ArgumentMatchers.any(Practice.class));
    verifyNoInteractions(problemCatalogService, practiceItemRepository);
  }

  @Test
  void createPracticeResolvesLegacyProblemWithoutCreatingCatalogData() {
    UUID groupId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    LocalDateTime endDate = LocalDateTime.now().plusDays(1);
    ProblemRequest legacyProblem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));
    when(problemCatalogService.findExisting(legacyProblem)).thenReturn(problem);

    service()
        .createPractice(
            groupId,
            creatorId,
            new PracticeCreateRequest(
                "연습", endDate.minusHours(1), endDate, List.of(legacyProblem), null));

    verify(problemCatalogService).findExisting(legacyProblem);
    verify(practiceItemRepository)
        .save(org.mockito.ArgumentMatchers.argThat(item -> item.getProblemId().equals(problemId)));
  }

  @Test
  void createPracticeRejectsEqualOrReversedTimeRangeBeforeSaving() {
    UUID groupId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    LocalDateTime future = LocalDateTime.now().plusDays(1);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));

    assertThatThrownBy(
            () ->
                service()
                    .createPractice(
                        groupId,
                        creatorId,
                        new PracticeCreateRequest("같은 시각", future, future, List.of())))
        .isInstanceOf(PracticeInvalidEndDateException.class);
    assertThatThrownBy(
            () ->
                service()
                    .createPractice(
                        groupId,
                        creatorId,
                        new PracticeCreateRequest(
                            "역전 시각", future.plusMinutes(1), future, List.of())))
        .isInstanceOf(PracticeInvalidEndDateException.class);

    verify(practiceRepository, never()).save(org.mockito.ArgumentMatchers.any());
    verifyNoInteractions(problemCatalogService, practiceItemRepository);
  }

  @Test
  void removeProblemDeletesExistingItemForCurrentMember() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    PracticeItem item = new PracticeItem(practiceId, problemId);
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(practiceItemRepository.findByPracticeIdAndProblemId(practiceId, problemId))
        .thenReturn(Optional.of(item));
    when(practiceItemRepository.countByPracticeId(practiceId)).thenReturn(2L);

    service().removeProblem(groupId, practiceId, problemId, requesterId);

    verify(practiceItemRepository).delete(item);
  }

  @Test
  void removeProblemRejectsProblemNotIncludedInPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(practiceItemRepository.findByPracticeIdAndProblemId(practiceId, problemId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().removeProblem(groupId, practiceId, problemId, requesterId))
        .isInstanceOf(ProblemNotInPracticeException.class);

    verify(practiceItemRepository, never()).delete(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void removeProblemRejectsRemovingLastProblem() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    PracticeItem item = new PracticeItem(practiceId, problemId);
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(practiceItemRepository.findByPracticeIdAndProblemId(practiceId, problemId))
        .thenReturn(Optional.of(item));
    when(practiceItemRepository.countByPracticeId(practiceId)).thenReturn(1L);

    assertThatThrownBy(() -> service().removeProblem(groupId, practiceId, problemId, requesterId))
        .isInstanceOf(PracticeMinimumProblemRequiredException.class);

    verify(practiceItemRepository, never()).delete(item);
  }

  @Test
  void getPracticesReturnsStartDateDescendingForCurrentMember() {
    UUID groupId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    Practice later = practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(3));
    later.updateInfo("나중 연습", LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(3));
    Practice earlier = practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(2));
    earlier.updateInfo("먼저 연습", LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(practiceRepository.findAllByGroupIdOrderByStartDateDesc(groupId))
        .thenReturn(List.of(later, earlier));

    assertThat(
            service().getPractices(groupId, requesterId).stream()
                .map(practice -> practice.title())
                .toList())
        .containsExactly("나중 연습", "먼저 연습");
  }

  @Test
  void getPracticesRejectsNonMemberBeforeQueryingPractices() {
    UUID groupId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().getPractices(groupId, requesterId))
        .isInstanceOf(PracticeForbiddenException.class);

    verify(practiceRepository, never()).findAllByGroupIdOrderByStartDateDesc(groupId);
  }

  @Test
  void getPracticeReturnsProblemsForCurrentMember() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    Practice practice = practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1));
    when(practiceRepository.findById(practiceId)).thenReturn(Optional.of(practice));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(practiceItemRepository.findAllByPracticeId(practiceId))
        .thenReturn(
            List.of(new com.orbone.server.practice.entity.PracticeItem(practiceId, problemId)));
    when(problemCatalogService.findAll(List.of(problemId))).thenReturn(List.of());

    PracticeDetailResponse response = service().getPractice(groupId, practiceId, requesterId);

    assertThat(response.groupId()).isEqualTo(groupId);
    assertThat(response.problems()).isEmpty();
    verify(problemCatalogService).findAll(List.of(problemId));
  }

  @Test
  void deletePracticeDeletesItemsBeforeEndedPracticeForCurrentCreator() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    Practice practice = practice(groupId, creatorId, LocalDateTime.now().minusDays(1));
    when(practiceRepository.findById(practiceId)).thenReturn(Optional.of(practice));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));

    service().deletePractice(groupId, practiceId, creatorId);

    InOrder deletionOrder = inOrder(practiceItemRepository, practiceRepository);
    deletionOrder.verify(practiceItemRepository).deleteAllByPracticeId(practiceId);
    deletionOrder.verify(practiceRepository).delete(practice);
    verifyNoInteractions(problemCatalogService);
  }

  @Test
  void deletePracticeAllowsGroupOwnerToDeleteAnotherMembersPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    Practice practice = practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1));
    when(practiceRepository.findById(practiceId)).thenReturn(Optional.of(practice));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(new GroupMember(groupId, ownerId, GroupRole.OWNER)));

    service().deletePractice(groupId, practiceId, ownerId);

    verify(practiceItemRepository).deleteAllByPracticeId(practiceId);
    verify(practiceRepository).delete(practice);
  }

  @Test
  void deletePracticeRejectsGeneralMemberWhoIsNotCreator() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));

    assertThatThrownBy(() -> service().deletePractice(groupId, practiceId, requesterId))
        .isInstanceOf(PracticeForbiddenException.class);

    verify(practiceItemRepository, never()).deleteAllByPracticeId(practiceId);
    verify(practiceRepository, never()).delete(org.mockito.ArgumentMatchers.any(Practice.class));
  }

  @Test
  void deletePracticeRejectsMemberWhoIsNotCreator() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.of(new GroupMember(groupId, memberId, GroupRole.MEMBER)));

    assertThatThrownBy(() -> service().deletePractice(groupId, practiceId, memberId))
        .isInstanceOf(PracticeForbiddenException.class);

    verify(practiceItemRepository, never()).deleteAllByPracticeId(practiceId);
  }

  @Test
  void deletePracticeRejectsFormerCreatorWhoIsNoLongerMember() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(Optional.of(practice(groupId, creatorId, LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().deletePractice(groupId, practiceId, creatorId))
        .isInstanceOf(PracticeForbiddenException.class);

    verify(practiceItemRepository, never()).deleteAllByPracticeId(practiceId);
  }

  @Test
  void deletePracticeRejectsMissingPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().deletePractice(groupId, practiceId, UUID.randomUUID()))
        .isInstanceOf(PracticeNotFoundException.class);

    verify(groupMemberRepository, never())
        .findByGroupIdAndUserId(
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void deletePracticeRejectsPracticeFromAnotherGroup() {
    UUID requestedGroupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(
                practice(UUID.randomUUID(), UUID.randomUUID(), LocalDateTime.now().plusDays(1))));

    assertThatThrownBy(
            () -> service().deletePractice(requestedGroupId, practiceId, UUID.randomUUID()))
        .isInstanceOf(PracticeNotFoundException.class);

    verify(groupMemberRepository, never())
        .findByGroupIdAndUserId(
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void updatePracticeAllowsCurrentCreator() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    Practice practice = practice(groupId, creatorId, LocalDateTime.now().plusDays(1));
    when(practiceRepository.findById(practiceId)).thenReturn(Optional.of(practice));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.of(new GroupMember(groupId, creatorId, GroupRole.MEMBER)));
    LocalDateTime updatedEndDate = LocalDateTime.now().plusDays(2);

    service()
        .updatePractice(
            groupId,
            practiceId,
            creatorId,
            new PracticeUpdateRequest("수정된 연습", updatedEndDate.minusDays(1), updatedEndDate));

    assertThat(practice.getName()).isEqualTo("수정된 연습");
  }

  @Test
  void addProblemsAllowsGroupOwnerForAnotherMembersPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(new GroupMember(groupId, ownerId, GroupRole.OWNER)));

    service().addProblems(groupId, practiceId, ownerId, new PracticeAddProblemsRequest(List.of()));

    verify(practiceItemRepository).findAllByPracticeId(practiceId);
  }

  @Test
  void updatePracticeAllowsGroupOwnerForAnotherMembersPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    Practice practice = practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1));
    when(practiceRepository.findById(practiceId)).thenReturn(Optional.of(practice));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(new GroupMember(groupId, ownerId, GroupRole.OWNER)));
    LocalDateTime endDate = LocalDateTime.now().plusDays(2);

    service()
        .updatePractice(
            groupId,
            practiceId,
            ownerId,
            new PracticeUpdateRequest("OWNER 수정", endDate.minusDays(1), endDate));

    assertThat(practice.getName()).isEqualTo("OWNER 수정");
  }

  @Test
  void addProblemsAllowsCurrentMemberForAnotherMembersPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemCatalogService.findAll(List.of(problemId))).thenReturn(List.of(problem));

    service()
        .addProblems(
            groupId, practiceId, requesterId, new PracticeAddProblemsRequest(List.of(problemId)));

    ArgumentCaptor<PracticeItem> itemCaptor = ArgumentCaptor.forClass(PracticeItem.class);
    verify(problemCatalogService).findAll(List.of(problemId));
    verify(practiceItemRepository).save(itemCaptor.capture());
    assertThat(itemCaptor.getValue().getPracticeId()).isEqualTo(practiceId);
    assertThat(itemCaptor.getValue().getProblemId()).isEqualTo(problemId);
    verify(practiceItemRepository).findAllByPracticeId(practiceId);
  }

  @Test
  void addProblemsResolvesLegacyProblemWithoutCreatingCatalogData() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID problemId = UUID.randomUUID();
    ProblemRequest legacyProblem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    when(problemCatalogService.findExisting(legacyProblem)).thenReturn(problem);
    when(practiceItemRepository.findAllByPracticeId(practiceId)).thenReturn(List.of());

    service()
        .addProblems(
            groupId,
            practiceId,
            requesterId,
            new PracticeAddProblemsRequest(List.of(legacyProblem), null));

    verify(problemCatalogService).findExisting(legacyProblem);
    verify(practiceItemRepository)
        .save(org.mockito.ArgumentMatchers.argThat(item -> item.getProblemId().equals(problemId)));
  }

  @Test
  void updatePracticeAllowsCurrentMemberForAnotherMembersPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));
    LocalDateTime endDate = LocalDateTime.now().plusDays(2);

    service()
        .updatePractice(
            groupId,
            practiceId,
            requesterId,
            new PracticeUpdateRequest("수정", endDate.minusDays(1), endDate));
  }

  @Test
  void updatePracticeRejectsEqualOrReversedTimeRange() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    LocalDateTime future = LocalDateTime.now().plusDays(2);
    Practice practice = practice(groupId, UUID.randomUUID(), LocalDateTime.now().plusDays(1));
    when(practiceRepository.findById(practiceId)).thenReturn(Optional.of(practice));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, requesterId))
        .thenReturn(Optional.of(new GroupMember(groupId, requesterId, GroupRole.MEMBER)));

    assertThatThrownBy(
            () ->
                service()
                    .updatePractice(
                        groupId,
                        practiceId,
                        requesterId,
                        new PracticeUpdateRequest("같은 시각", future, future)))
        .isInstanceOf(PracticeInvalidEndDateException.class);
    assertThatThrownBy(
            () ->
                service()
                    .updatePractice(
                        groupId,
                        practiceId,
                        requesterId,
                        new PracticeUpdateRequest("역전 시각", future.plusMinutes(1), future)))
        .isInstanceOf(PracticeInvalidEndDateException.class);

    assertThat(practice.getName()).isEqualTo("연습");
  }

  @Test
  void addProblemsRejectsFormerCreatorWhoIsNoLongerMember() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(Optional.of(practice(groupId, creatorId, LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .addProblems(
                        groupId, practiceId, creatorId, new PracticeAddProblemsRequest(List.of())))
        .isInstanceOf(PracticeForbiddenException.class);

    verify(practiceItemRepository, never()).findAllByPracticeId(practiceId);
  }

  @Test
  void updatePracticeRejectsFormerCreatorWhoIsNoLongerMember() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID creatorId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(Optional.of(practice(groupId, creatorId, LocalDateTime.now().plusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, creatorId))
        .thenReturn(Optional.empty());
    LocalDateTime endDate = LocalDateTime.now().plusDays(2);

    assertThatThrownBy(
            () ->
                service()
                    .updatePractice(
                        groupId,
                        practiceId,
                        creatorId,
                        new PracticeUpdateRequest("수정", endDate.minusDays(1), endDate)))
        .isInstanceOf(PracticeForbiddenException.class);
  }

  @Test
  void updatePracticeKeepsEndedPracticeRestrictionForGroupOwner() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().minusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(new GroupMember(groupId, ownerId, GroupRole.OWNER)));
    LocalDateTime endDate = LocalDateTime.now().plusDays(2);

    assertThatThrownBy(
            () ->
                service()
                    .updatePractice(
                        groupId,
                        practiceId,
                        ownerId,
                        new PracticeUpdateRequest("수정", endDate.minusDays(1), endDate)))
        .isInstanceOf(PracticeAlreadyEndedException.class);
  }

  @Test
  void addProblemsKeepsEndedPracticeRestrictionForCurrentMember() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    when(practiceRepository.findById(practiceId))
        .thenReturn(
            Optional.of(practice(groupId, UUID.randomUUID(), LocalDateTime.now().minusDays(1))));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.of(new GroupMember(groupId, memberId, GroupRole.MEMBER)));

    assertThatThrownBy(
            () ->
                service()
                    .addProblems(
                        groupId, practiceId, memberId, new PracticeAddProblemsRequest(List.of())))
        .isInstanceOf(PracticeAlreadyEndedException.class);
  }

  private PracticeDbService service() {
    return new PracticeDbService(
        practiceRepository,
        practiceItemRepository,
        problemCatalogService,
        new ProblemReferenceResolver(problemCatalogService, false),
        groupMemberRepository);
  }

  private Practice practice(UUID groupId, UUID creatorId, LocalDateTime endDate) {
    return new Practice(groupId, "연습", endDate.minusDays(1), endDate, creatorId);
  }
}
