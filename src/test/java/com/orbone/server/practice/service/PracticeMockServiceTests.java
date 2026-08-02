package com.orbone.server.practice.service;

import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PracticeMockServiceTests {

  @Test
  void deletePracticeSupportsTheSameVoidContract() {
    assertThatCode(
            () ->
                new PracticeMockService()
                    .deletePractice(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
        .doesNotThrowAnyException();
  }
}
