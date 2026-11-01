package com.orbone.server.problem.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProblemReferenceResolverTests {

  private final ProblemCatalogService problemCatalogService = mock(ProblemCatalogService.class);
  private final ProblemReferenceResolver resolver =
      new ProblemReferenceResolver(problemCatalogService, false);

  @Test
  void resolvesProblemIdsThroughCatalogLookup() {
    UUID problemId = UUID.randomUUID();
    ProblemResponse problem =
        new ProblemResponse(problemId, ProblemProvider.BOJ, "1000", "A+B", null);
    when(problemCatalogService.findAll(List.of(problemId))).thenReturn(List.of(problem));

    List<ProblemResponse> result = resolver.resolveExisting(null, List.of(problemId));

    assertThat(result).containsExactly(problem);
    verify(problemCatalogService).findAll(List.of(problemId));
  }

  @Test
  void resolvesLegacyIdentityWithoutCreatingCatalogProblem() {
    ProblemRequest legacyProblem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", null);
    ProblemResponse problem =
        new ProblemResponse(UUID.randomUUID(), ProblemProvider.BOJ, "1000", "A+B", null);
    when(problemCatalogService.findExisting(legacyProblem)).thenReturn(problem);

    List<ProblemResponse> result = resolver.resolveExisting(List.of(legacyProblem), null);

    assertThat(result).containsExactly(problem);
    verify(problemCatalogService).findExisting(legacyProblem);
  }

  @Test
  void createsUnknownLegacyIdentityOnlyWhenCompatibilitySwitchIsEnabled() {
    ProblemReferenceResolver compatibilityResolver =
        new ProblemReferenceResolver(problemCatalogService, true);
    ProblemRequest legacyProblem =
        new ProblemRequest(ProblemProvider.BOJ, "9999", "레거시 문제", "https://example.com/9999", null);
    ProblemResponse problem =
        new ProblemResponse(UUID.randomUUID(), ProblemProvider.BOJ, "9999", "레거시 문제", null);
    when(problemCatalogService.resolveOrCreateLegacy(legacyProblem)).thenReturn(problem);

    List<ProblemResponse> result =
        compatibilityResolver.resolveExisting(List.of(legacyProblem), null);

    assertThat(result).containsExactly(problem);
    verify(problemCatalogService).resolveOrCreateLegacy(legacyProblem);
  }

  @Test
  void rejectsMixedLegacyAndUuidReferences() {
    UUID problemId = UUID.randomUUID();
    ProblemRequest legacyProblem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", null);

    assertThatThrownBy(() -> resolver.resolveExisting(List.of(legacyProblem), List.of(problemId)))
        .isInstanceOf(InvalidProblemReferenceRequestException.class);

    verifyNoInteractions(problemCatalogService);
  }

  @Test
  void rejectsDuplicateLegacyReferencesAfterReadOnlyLookup() {
    ProblemRequest legacyProblem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", null);
    ProblemResponse problem =
        new ProblemResponse(UUID.randomUUID(), ProblemProvider.BOJ, "1000", "A+B", null);
    when(problemCatalogService.findExisting(legacyProblem)).thenReturn(problem);

    assertThatThrownBy(() -> resolver.resolveExisting(List.of(legacyProblem, legacyProblem), null))
        .isInstanceOf(DuplicateProblemInRequestException.class);

    verify(problemCatalogService, org.mockito.Mockito.times(2)).findExisting(legacyProblem);
  }

  @Test
  void returnsEmptyListWhenNoReferencesAreProvided() {
    assertThat(resolver.resolveExisting(null, null)).isEmpty();
    verifyNoInteractions(problemCatalogService);
  }
}
