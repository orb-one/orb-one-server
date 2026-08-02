package com.orbone.server.practice.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.group.GroupRole;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.repository.PracticeItemRepository;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.problem.service.ProblemCatalogService;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

  private PracticeDbService service() {
    return new PracticeDbService(
        practiceRepository, practiceItemRepository, problemCatalogService, groupMemberRepository);
  }

  private Practice practice(UUID groupId, UUID creatorId, LocalDateTime endDate) {
    return new Practice(groupId, "연습", endDate.minusDays(1), endDate, creatorId);
  }
}
