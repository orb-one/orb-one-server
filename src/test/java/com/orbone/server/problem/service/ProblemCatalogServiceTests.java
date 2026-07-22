package com.orbone.server.problem.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.entity.ProblemId;
import com.orbone.server.problem.repository.ProblemRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProblemCatalogServiceTests {

  private final ProblemRepository problemRepository = mock(ProblemRepository.class);
  private final ProblemCatalogService problemCatalogService =
      new ProblemCatalogService(problemRepository);

  @Test
  void resolveOrUpdateCreatesProblemWhenProviderAndProblemIdAreNew() {
    ProblemRequest request =
        new ProblemRequest(ProblemProvider.SWEA, "1204", "최빈수 구하기", "https://example.com/1204");
    when(problemRepository.findById(any(ProblemId.class))).thenReturn(Optional.empty());
    when(problemRepository.saveAndFlush(any(Problem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ProblemResponse response = problemCatalogService.resolveOrUpdate(request);

    assertThat(response).isEqualTo(ProblemResponse.from(request));
    verify(problemRepository).saveAndFlush(any(Problem.class));
  }

  @Test
  void resolveOrUpdateUpdatesMetadataWhenProblemAlreadyExists() {
    ProblemId id = new ProblemId(ProblemProvider.BOJ, "1000");
    Problem existing = new Problem(id, "기존 제목", "https://old.example.com");
    when(problemRepository.findById(id)).thenReturn(Optional.of(existing));

    ProblemResponse response =
        problemCatalogService.resolveOrUpdate(
            new ProblemRequest(ProblemProvider.BOJ, "1000", "A+B", "https://new.example.com"));

    assertThat(response)
        .isEqualTo(
            new ProblemResponse(ProblemProvider.BOJ, "1000", "A+B", "https://new.example.com"));
    verify(problemRepository).findById(id);
    verifyNoMoreInteractions(problemRepository);
  }
}
