package com.orbone.server.practice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PracticeMockServiceTests {

  @Test
  void getPracticesReturnsAListForTheRequestedGroup() {
    UUID groupId = UUID.randomUUID();

    assertThat(new PracticeMockService().getPractices(groupId, UUID.randomUUID()))
        .singleElement()
        .satisfies(
            practice -> {
              assertThat(practice.groupId()).isEqualTo(groupId);
              assertThat(practice.title()).isEqualTo("연습 예시 (Mock)");
            });
  }

  @Test
  void getPracticeReturnsProblemsForTheRequestedPractice() {
    UUID groupId = UUID.randomUUID();
    UUID practiceId = UUID.randomUUID();

    assertThat(new PracticeMockService().getPractice(groupId, practiceId, UUID.randomUUID()))
        .satisfies(
            practice -> {
              assertThat(practice.groupId()).isEqualTo(groupId);
              assertThat(practice.practiceId()).isEqualTo(practiceId);
              assertThat(practice.problems()).hasSize(1);
            });
  }

  @Test
  void deletePracticeSupportsTheSameVoidContract() {
    assertThatCode(
            () ->
                new PracticeMockService()
                    .deletePractice(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
        .doesNotThrowAnyException();
  }
}
