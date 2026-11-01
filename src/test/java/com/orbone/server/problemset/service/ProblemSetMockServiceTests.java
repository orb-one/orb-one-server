package com.orbone.server.problemset.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.problem.service.ProblemMockCatalogService;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.problem.service.ProblemReferenceResolver;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProblemSetMockServiceTests {

  @Test
  void deleteProblemSetSupportsTheSameVoidContract() {
    assertThatCode(
            () ->
                service().deleteProblemSet(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
        .doesNotThrowAnyException();
  }

  @Test
  void createProblemSetRejectsUnknownProblemId() {
    assertThatThrownBy(
            () ->
                service()
                    .createProblemSet(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new ProblemSetCreateRequest("문제집", List.of(UUID.randomUUID()))))
        .isInstanceOf(ProblemNotFoundException.class);
  }

  private ProblemSetMockService service() {
    return new ProblemSetMockService(
        new ProblemReferenceResolver(new ProblemMockCatalogService(), false));
  }
}
