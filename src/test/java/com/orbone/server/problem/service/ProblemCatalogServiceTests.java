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
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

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

  @Test
  void getProblemsUsesExternalProblemIdThenProviderAscendingOrder() {
    Problem problem =
        new Problem(
            UUID.randomUUID(), ProblemProvider.BOJ, "1000", "A+B", "https://example.com/1000");
    when(problemRepository.findAll(org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(problem), PageRequest.of(1, 10), 11));

    var response = problemCatalogService.getProblems(1, 10);

    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(problemRepository).findAll(pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(1);
    assertThat(pageable.getPageSize()).isEqualTo(10);
    assertThat(pageable.getSort().toString()).isEqualTo("externalProblemId: ASC,provider: ASC");
    assertThat(response.problems()).hasSize(1);
    assertThat(response.totalElements()).isEqualTo(11);
  }

  @Test
  void getProblemThrowsWhenProblemDoesNotExist() {
    UUID problemId = UUID.randomUUID();
    when(problemRepository.findById(problemId)).thenReturn(Optional.empty());

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> problemCatalogService.getProblem(problemId))
        .isInstanceOf(ProblemNotFoundException.class);
  }
}
