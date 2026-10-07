package com.orbone.server.problem.service;

import static com.orbone.server.support.fixture.ProblemFixture.problem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.AdminProblemRequest;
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

@SuppressWarnings("removal")
class ProblemCatalogServiceTests {

  private final ProblemRepository problemRepository = mock(ProblemRepository.class);
  private final ProblemCatalogService problemCatalogService =
      new ProblemCatalogService(problemRepository);

  @Test
  void resolveOrCreateCreatesProblemWhenProviderAndExternalProblemIdAreNew() {
    ProblemRequest request =
        new ProblemRequest(
            ProblemProvider.SWEA, "1204", "최빈수 구하기", "https://example.com/1204", "D3");
    when(problemRepository.findByProviderAndExternalProblemId(ProblemProvider.SWEA, "1204"))
        .thenReturn(Optional.empty());
    when(problemRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Problem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ProblemResponse response = problemCatalogService.resolveOrCreate(request);

    assertThat(response.provider()).isEqualTo(ProblemProvider.SWEA);
    assertThat(response.externalProblemId()).isEqualTo("1204");
    assertThat(response.name()).isEqualTo("최빈수 구하기");
    assertThat(response.url()).isEqualTo("https://example.com/1204");
    assertThat(response.difficulty()).isEqualTo("D3");
    verify(problemRepository).saveAndFlush(org.mockito.ArgumentMatchers.any(Problem.class));
  }

  @Test
  void resolveOrCreateKeepsGlobalMetadataWhenProblemAlreadyExists() {
    UUID problemId = UUID.randomUUID();
    var existing =
        problem(problemId, ProblemProvider.BOJ, "1000", "기존 제목", "https://old.example.com");
    when(problemRepository.findByProviderAndExternalProblemId(ProblemProvider.BOJ, "1000"))
        .thenReturn(Optional.of(existing));

    ProblemResponse response =
        problemCatalogService.resolveOrCreate(
            new ProblemRequest(
                ProblemProvider.BOJ, "1000", "A+B", "https://new.example.com", "GOLD_1"));

    assertThat(response)
        .isEqualTo(
            new ProblemResponse(
                problemId, ProblemProvider.BOJ, "1000", "기존 제목", "https://old.example.com"));
    verify(problemRepository).findByProviderAndExternalProblemId(ProblemProvider.BOJ, "1000");
    verifyNoMoreInteractions(problemRepository);
  }

  @Test
  void findExistingReturnsCatalogProblemWithoutWritingMetadata() {
    UUID problemId = UUID.randomUUID();
    ProblemRequest request =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "변경 시도", "https://new.example.com", "GOLD_1");
    var existing =
        problem(problemId, ProblemProvider.BOJ, "1000", "기존 제목", "https://old.example.com");
    when(problemRepository.findByProviderAndExternalProblemId(ProblemProvider.BOJ, "1000"))
        .thenReturn(Optional.of(existing));

    ProblemResponse response = problemCatalogService.findExisting(request);

    assertThat(response)
        .isEqualTo(
            new ProblemResponse(
                problemId, ProblemProvider.BOJ, "1000", "기존 제목", "https://old.example.com"));
    verify(problemRepository).findByProviderAndExternalProblemId(ProblemProvider.BOJ, "1000");
    verifyNoMoreInteractions(problemRepository);
  }

  @Test
  void findExistingRejectsUnknownCatalogIdentityWithoutCreatingProblem() {
    ProblemRequest request =
        new ProblemRequest(
            ProblemProvider.SWEA, "9999", "미등록 문제", "https://example.com/9999", "D3");
    when(problemRepository.findByProviderAndExternalProblemId(ProblemProvider.SWEA, "9999"))
        .thenReturn(Optional.empty());

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> problemCatalogService.findExisting(request))
        .isInstanceOf(ProblemNotFoundException.class)
        .hasMessageContaining("SWEA")
        .hasMessageContaining("9999");

    verify(problemRepository).findByProviderAndExternalProblemId(ProblemProvider.SWEA, "9999");
    verifyNoMoreInteractions(problemRepository);
  }

  @Test
  void getProblemsUsesExternalProblemIdThenProviderAscendingOrder() {
    var problem =
        problem(UUID.randomUUID(), ProblemProvider.BOJ, "1000", "A+B", "https://example.com/1000");
    when(problemRepository.search(
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(problem), PageRequest.of(1, 10), 11));

    var response = problemCatalogService.getProblems(null, null, null, 1, 10);

    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(problemRepository)
        .search(
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.isNull(),
            pageableCaptor.capture());
    Pageable pageable = pageableCaptor.getValue();
    assertThat(pageable.getPageNumber()).isEqualTo(1);
    assertThat(pageable.getPageSize()).isEqualTo(10);
    assertThat(pageable.getSort().toString()).isEqualTo("externalProblemId: ASC,provider: ASC");
    assertThat(response.problems()).hasSize(1);
    assertThat(response.totalElements()).isEqualTo(11);
  }

  @Test
  void getProblemsNormalizesFiltersBeforeSearching() {
    when(problemRepository.search(
            org.mockito.ArgumentMatchers.anyString(),
            org.mockito.ArgumentMatchers.eq(ProblemProvider.BOJ),
            org.mockito.ArgumentMatchers.anyString(),
            org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of()));

    problemCatalogService.getProblems("  1000  ", ProblemProvider.BOJ, "  BRONZE_5  ", 0, 20);

    verify(problemRepository)
        .search(
            org.mockito.ArgumentMatchers.eq("1000"),
            org.mockito.ArgumentMatchers.eq(ProblemProvider.BOJ),
            org.mockito.ArgumentMatchers.eq("BRONZE_5"),
            org.mockito.ArgumentMatchers.any(Pageable.class));
  }

  @Test
  void getProblemThrowsWhenProblemDoesNotExist() {
    UUID problemId = UUID.randomUUID();
    when(problemRepository.findById(problemId)).thenReturn(Optional.empty());

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> problemCatalogService.getProblem(problemId))
        .isInstanceOf(ProblemNotFoundException.class);
  }

  @Test
  void findAllReturnsProblemsInRequestedOrder() {
    UUID firstProblemId = UUID.randomUUID();
    UUID secondProblemId = UUID.randomUUID();
    var firstProblem =
        problem(firstProblemId, ProblemProvider.BOJ, "1000", "A+B", "https://example.com/1000");
    var secondProblem =
        problem(
            secondProblemId, ProblemProvider.SWEA, "1204", "최빈수 구하기", "https://example.com/1204");
    when(problemRepository.findAllById(List.of(firstProblemId, secondProblemId)))
        .thenReturn(List.of(secondProblem, firstProblem));

    List<ProblemResponse> response =
        problemCatalogService.findAll(List.of(firstProblemId, secondProblemId));

    assertThat(response)
        .extracting(ProblemResponse::problemId)
        .containsExactly(firstProblemId, secondProblemId);
  }

  @Test
  void findAllThrowsWhenAnyProblemDoesNotExist() {
    UUID existingProblemId = UUID.randomUUID();
    UUID missingProblemId = UUID.randomUUID();
    var existingProblem =
        problem(existingProblemId, ProblemProvider.BOJ, "1000", "A+B", "https://example.com/1000");
    when(problemRepository.findAllById(List.of(existingProblemId, missingProblemId)))
        .thenReturn(List.of(existingProblem));

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> problemCatalogService.findAll(List.of(existingProblemId, missingProblemId)))
        .isInstanceOf(ProblemNotFoundException.class)
        .hasMessageContaining(missingProblemId.toString());
  }

  @Test
  void findAllRejectsDuplicateProblemIdsBeforeQueryingRepository() {
    UUID problemId = UUID.randomUUID();

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> problemCatalogService.findAll(List.of(problemId, problemId)))
        .isInstanceOf(DuplicateProblemInRequestException.class);

    verifyNoInteractions(problemRepository);
  }

  @Test
  void createProblemStoresDifficultyWhenProblemIdentityIsNew() {
    AdminProblemRequest request =
        new AdminProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    when(problemRepository.existsByProviderAndExternalProblemId(ProblemProvider.BOJ, "1000"))
        .thenReturn(false);
    when(problemRepository.save(org.mockito.ArgumentMatchers.any(Problem.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ProblemResponse response = problemCatalogService.createProblem(request);

    assertThat(response.difficulty()).isEqualTo("BRONZE_5");
    verify(problemRepository).save(org.mockito.ArgumentMatchers.any(Problem.class));
  }

  @Test
  void updateProblemChangesAllCatalogFields() {
    UUID problemId = UUID.randomUUID();
    var problem = problem(problemId, ProblemProvider.BOJ, "1000", "A+B", "https://old.example.com");
    when(problemRepository.findById(problemId)).thenReturn(Optional.of(problem));
    when(problemRepository.findByProviderAndExternalProblemId(ProblemProvider.SWEA, "1204"))
        .thenReturn(Optional.empty());

    ProblemResponse response =
        problemCatalogService.updateProblem(
            problemId,
            new AdminProblemRequest(
                ProblemProvider.SWEA, "1204", "최빈수 구하기", "https://example.com/1204", "D3"));

    assertThat(response)
        .isEqualTo(
            new ProblemResponse(
                problemId,
                ProblemProvider.SWEA,
                "1204",
                "최빈수 구하기",
                "https://example.com/1204",
                "D3"));
  }

  @Test
  void deleteProblemDeletesExistingProblem() {
    UUID problemId = UUID.randomUUID();
    var problem =
        problem(problemId, ProblemProvider.BOJ, "1000", "A+B", "https://example.com/1000");
    when(problemRepository.findById(problemId)).thenReturn(Optional.of(problem));

    problemCatalogService.deleteProblem(problemId);

    verify(problemRepository).delete(problem);
  }
}
