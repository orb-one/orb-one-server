package com.orbone.server.problemset.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problemset.dto.ProblemDrawRequest;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProblemDrawCandidateReaderTests {

  private final UUID groupId = UUID.randomUUID();
  private final UUID problemSetId = UUID.randomUUID();
  private final UUID memberId = UUID.randomUUID();
  private final UUID practiceId = UUID.randomUUID();

  @Mock private ProblemDrawAccessGuard accessGuard;
  @Mock private ProblemSetItemRepository items;

  private ProblemDrawCandidateReader reader;

  @BeforeEach
  void setUp() {
    reader = new ProblemDrawCandidateReader(accessGuard, items);
  }

  @Test
  void checksAccessBeforeQueryingCandidatesAndFiltersRequestExclusions() {
    UUID eligible = UUID.randomUUID();
    UUID excluded = UUID.randomUUID();
    UUID unknownExclusion = UUID.randomUUID();
    when(items.findDrawCandidateIds(problemSetId, ProblemProvider.SWEA, "d4", practiceId))
        .thenReturn(List.of(eligible, excluded));
    var request =
        new ProblemDrawRequest(
            1,
            ProblemProvider.SWEA,
            " d4 ",
            practiceId,
            List.of(excluded, excluded, unknownExclusion));

    assertThat(reader.readCandidates(groupId, problemSetId, memberId, request))
        .containsExactly(eligible);

    var order = inOrder(accessGuard, items);
    order.verify(accessGuard).requireDrawAccess(groupId, problemSetId, memberId, practiceId);
    order.verify(items).findDrawCandidateIds(problemSetId, ProblemProvider.SWEA, "d4", practiceId);
    order.verifyNoMoreInteractions();
  }

  @Test
  void doesNotReadCandidatesWhenAccessIsDenied() {
    doThrow(new ProblemSetForbiddenException("비멤버"))
        .when(accessGuard)
        .requireDrawAccess(groupId, problemSetId, memberId, practiceId);
    var request = new ProblemDrawRequest(1, null, null, practiceId, List.of());

    assertThatThrownBy(() -> reader.readCandidates(groupId, problemSetId, memberId, request))
        .isInstanceOf(ProblemSetForbiddenException.class);

    verifyNoInteractions(items);
  }

  @Test
  void returnsAllCandidatesWhenOptionalFiltersAreAbsent() {
    var candidates = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    when(items.findDrawCandidateIds(problemSetId, null, null, null)).thenReturn(candidates);
    var request = new ProblemDrawRequest(1, null, null, null, null);

    assertThat(reader.readCandidates(groupId, problemSetId, memberId, request))
        .containsExactlyElementsOf(candidates);
  }
}
