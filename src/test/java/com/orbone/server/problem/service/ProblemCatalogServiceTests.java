package com.orbone.server.problem.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProblemCatalogServiceTests {

  private final ProblemRepository problemRepository = mock(ProblemRepository.class);
  private final ProblemCatalogService problemCatalogService =
      new ProblemCatalogService(problemRepository);

  @Test
  void resolveOrUpdateCreatesProblemWhenProviderAndExternalProblemIdAreNew() {
    ProblemRequest request =
        new ProblemRequest(ProblemProvider.SWEA, "1204", "최빈수 구하기", "https://example.com/1204");
    when(problemRepository.findByProviderAndExternalProblemId(ProblemProvider.SWEA, "1204"))
        .thenReturn(Optional.empty());
    when(problemRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Problem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ProblemResponse response = problemCatalogService.resolveOrUpdate(request);

    assertThat(response.provider()).isEqualTo(ProblemProvider.SWEA);
    assertThat(response.externalProblemId()).isEqualTo("1204");
    assertThat(response.name()).isEqualTo("최빈수 구하기");
    assertThat(response.url()).isEqualTo("https://example.com/1204");
    verify(problemRepository).saveAndFlush(org.mockito.ArgumentMatchers.any(Problem.class));
  }

  @Test
  void resolveOrUpdateUpdatesMetadataWhenProblemAlreadyExists() {
    UUID problemId = UUID.randomUUID();
    Problem existing =
        new Problem(problemId, ProblemProvider.BOJ, "1000", "기존 제목", "https://old.example.com");
    when(problemRepository.findByProviderAndExternalProblemId(ProblemProvider.BOJ, "1000"))
        .thenReturn(Optional.of(existing));

    ProblemResponse response =
        problemCatalogService.resolveOrUpdate(
            new ProblemRequest(ProblemProvider.BOJ, "1000", "A+B", "https://new.example.com"));

    assertThat(response)
        .isEqualTo(
            new ProblemResponse(
                problemId, ProblemProvider.BOJ, "1000", "A+B", "https://new.example.com"));
    verify(problemRepository).findByProviderAndExternalProblemId(ProblemProvider.BOJ, "1000");
    verifyNoMoreInteractions(problemRepository);
  }
}
