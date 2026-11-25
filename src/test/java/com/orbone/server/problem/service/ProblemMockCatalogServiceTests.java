package com.orbone.server.problem.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
}
