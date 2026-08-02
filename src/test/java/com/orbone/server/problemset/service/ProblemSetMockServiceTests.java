package com.orbone.server.problemset.service;

import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProblemSetMockServiceTests {

  @Test
  void deleteProblemSetSupportsTheSameVoidContract() {
    assertThatCode(
            () ->
                new ProblemSetMockService()
                    .deleteProblemSet(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
        .doesNotThrowAnyException();
  }
}
