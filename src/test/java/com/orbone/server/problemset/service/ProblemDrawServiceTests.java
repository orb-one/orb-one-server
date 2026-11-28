package com.orbone.server.problemset.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.ProblemCatalogService;
import com.orbone.server.problemset.dto.ProblemDrawRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProblemDrawServiceTests {

  private final UUID groupId = UUID.randomUUID();
  private final UUID problemSetId = UUID.randomUUID();
  private final UUID requesterId = UUID.randomUUID();
  private final ProblemDrawRequest request = new ProblemDrawRequest(2, null, null, null, null);

  @Mock private ProblemDrawCandidateReader candidateReader;
  @Mock private ProblemCatalogService catalog;

  @Test
  void selectsOnlyTheRequestedNumberOfDistinctCandidateIds() {
    var candidates = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    when(candidateReader.readCandidates(groupId, problemSetId, requesterId, request))
        .thenReturn(candidates);
    when(catalog.findAll(anyList()))
        .thenAnswer(
            invocation -> {
              List<UUID> selected = invocation.getArgument(0);
              assertThat(selected).hasSize(2).doesNotHaveDuplicates().isSubsetOf(candidates);
              return selected.stream()
                  .map(id -> new ProblemResponse(id, ProblemProvider.SWEA, "1249", "문제", null))
                  .toList();
            });

    var items = service().draw(groupId, problemSetId, requesterId, request).items();

    assertThat(items).hasSize(2).extracting(ProblemResponse::problemId).doesNotHaveDuplicates();
  }

  @Test
  void rejectsInsufficientCandidatesBeforeLoadingCatalogDetails() {
    when(candidateReader.readCandidates(groupId, problemSetId, requesterId, request))
        .thenReturn(List.of(UUID.randomUUID()));

    assertThatThrownBy(() -> service().draw(groupId, problemSetId, requesterId, request))
        .isInstanceOf(InsufficientProblemCandidatesException.class);

    verifyNoInteractions(catalog);
  }

  private ProblemDrawService service() {
    return new ProblemDrawService(candidateReader, catalog);
  }
}
