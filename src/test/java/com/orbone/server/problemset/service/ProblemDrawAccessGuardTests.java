package com.orbone.server.problemset.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.practice.service.PracticeAlreadyEndedException;
import com.orbone.server.practice.service.PracticeNotFoundException;
import com.orbone.server.practice.time.PracticeTime;
import com.orbone.server.problemset.entity.ProblemSet;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProblemDrawAccessGuardTests {

  private final UUID groupId = UUID.randomUUID();
  private final UUID otherGroupId = UUID.randomUUID();
  private final UUID memberId = UUID.randomUUID();
  private final UUID problemSetId = UUID.randomUUID();
  private final UUID practiceId = UUID.randomUUID();

  @Mock private GroupMemberRepository memberships;
  @Mock private ProblemSetRepository problemSets;
  @Mock private PracticeRepository practices;

  private ProblemDrawAccessGuard guard;

  @BeforeEach
  void setUp() {
    guard = new ProblemDrawAccessGuard(memberships, problemSets, practices);
  }

  @Test
  void rejectsNonMemberBeforeLookingUpEitherResource() {
    assertThatThrownBy(() -> guard.requireDrawAccess(groupId, problemSetId, memberId, practiceId))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verifyNoInteractions(problemSets, practices);
  }

  @Test
  void allowsExistingGroupMemberToPreviewWithoutAnExistingPractice() {
    allowMemberAndProblemSet();

    assertThatCode(() -> guard.requireDrawAccess(groupId, problemSetId, memberId, null))
        .doesNotThrowAnyException();

    verifyNoInteractions(practices);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void treatsMissingAndOtherGroupProblemSetsAsNotFound(boolean existsInAnotherGroup) {
    when(memberships.existsByGroupIdAndUserId(groupId, memberId)).thenReturn(true);
    when(problemSets.findById(problemSetId))
        .thenReturn(
            existsInAnotherGroup
                ? Optional.of(new ProblemSet(otherGroupId, "다른 그룹 문제집", memberId))
                : Optional.empty());

    assertThatThrownBy(() -> guard.requireDrawAccess(groupId, problemSetId, memberId, practiceId))
        .isInstanceOf(ProblemSetNotFoundException.class);

    verifyNoInteractions(practices);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void treatsMissingAndOtherGroupPracticesAsNotFound(boolean existsInAnotherGroup) {
    allowMemberAndProblemSet();
    when(practices.findById(practiceId))
        .thenReturn(
            existsInAnotherGroup
                ? Optional.of(practiceEndingAt(otherGroupId, PracticeTime.nowUtc().minusDays(1)))
                : Optional.empty());

    assertThatThrownBy(() -> guard.requireDrawAccess(groupId, problemSetId, memberId, practiceId))
        .isInstanceOf(PracticeNotFoundException.class);
  }

  @Test
  void rejectsEndedPracticeInTheRequestedGroup() {
    allowMemberAndProblemSet();
    when(practices.findById(practiceId))
        .thenReturn(Optional.of(practiceEndingAt(groupId, PracticeTime.nowUtc().minusDays(1))));

    assertThatThrownBy(() -> guard.requireDrawAccess(groupId, problemSetId, memberId, practiceId))
        .isInstanceOf(PracticeAlreadyEndedException.class);
  }

  @Test
  void allowsPracticeThatHasNotEndedAfterGroupAndProblemSetChecks() {
    allowMemberAndProblemSet();
    when(practices.findById(practiceId))
        .thenReturn(Optional.of(practiceEndingAt(groupId, PracticeTime.nowUtc().plusDays(1))));

    assertThatCode(() -> guard.requireDrawAccess(groupId, problemSetId, memberId, practiceId))
        .doesNotThrowAnyException();

    var order = inOrder(memberships, problemSets, practices);
    order.verify(memberships).existsByGroupIdAndUserId(groupId, memberId);
    order.verify(problemSets).findById(problemSetId);
    order.verify(practices).findById(practiceId);
    order.verifyNoMoreInteractions();
  }

  private void allowMemberAndProblemSet() {
    when(memberships.existsByGroupIdAndUserId(groupId, memberId)).thenReturn(true);
    when(problemSets.findById(problemSetId))
        .thenReturn(Optional.of(new ProblemSet(groupId, "문제집", memberId)));
  }

  private Practice practiceEndingAt(UUID ownerGroupId, LocalDateTime endDate) {
    return new Practice(ownerGroupId, "연습", endDate.minusHours(2), endDate, memberId);
  }
}
