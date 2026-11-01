package com.orbone.server.problem.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProblemMockCatalogServiceTests {

  private static final UUID BOJ_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
  private static final UUID SWEA_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");

  private final ProblemMockCatalogService service = new ProblemMockCatalogService();

  @Test
  void findAllReturnsRegisteredProblemsInRequestOrder() {
    assertThat(service.findAll(List.of(SWEA_ID, BOJ_ID)))
        .extracting(ProblemResponse::problemId)
        .containsExactly(SWEA_ID, BOJ_ID);
  }

  @Test
  void findAllRejectsUnknownAndDuplicateProblemIds() {
    assertThatThrownBy(() -> service.findAll(List.of(UUID.randomUUID())))
        .isInstanceOf(ProblemNotFoundException.class);
    assertThatThrownBy(() -> service.findAll(List.of(BOJ_ID, BOJ_ID)))
        .isInstanceOf(DuplicateProblemInRequestException.class);
  }

  @Test
  void findExistingUsesOnlyLegacyIdentityAndKeepsCatalogMetadata() {
    ProblemResponse response =
        service.findExisting(
            new ProblemRequest(
                ProblemProvider.BOJ, "1000", "위조된 이름", "https://example.com/forged", "GOLD_1"));

    assertThat(response.problemId()).isEqualTo(BOJ_ID);
    assertThat(response.name()).isEqualTo("A+B");
    assertThat(response.url()).isEqualTo("https://www.acmicpc.net/problem/1000");
    assertThat(response.difficulty()).isEqualTo("BRONZE_5");
  }

  @Test
  void findExistingRejectsUnknownLegacyIdentity() {
    assertThatThrownBy(
            () ->
                service.findExisting(
                    new ProblemRequest(
                        ProblemProvider.BOJ,
                        "9999",
                        "없는 문제",
                        "https://example.com/9999",
                        "UNKNOWN")))
        .isInstanceOf(ProblemNotFoundException.class);
  }

  @Test
  void resolveOrCreateLegacySynthesizesUnknownProblemForCompatibility() {
    ProblemResponse response =
        service.resolveOrCreateLegacy(
            new ProblemRequest(
                ProblemProvider.BOJ, "9999", "레거시 문제", "https://example.com/9999", "GOLD_1"));

    assertThat(response.provider()).isEqualTo(ProblemProvider.BOJ);
    assertThat(response.externalProblemId()).isEqualTo("9999");
    assertThat(response.name()).isEqualTo("레거시 문제");
    assertThat(response.difficulty()).isEqualTo("GOLD_1");
  }
}
