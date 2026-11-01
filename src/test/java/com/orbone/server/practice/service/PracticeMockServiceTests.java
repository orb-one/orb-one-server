package com.orbone.server.practice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.problem.service.ProblemMockCatalogService;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.problem.service.ProblemReferenceResolver;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PracticeMockServiceTests {

  @Test
  void getPracticesReturnsAListForTheRequestedGroup() {
    UUID groupId = UUID.randomUUID();

    assertThat(service().getPractices(groupId, UUID.randomUUID()))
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

    assertThat(service().getPractice(groupId, practiceId, UUID.randomUUID()))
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
            () -> service().deletePractice(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
        .doesNotThrowAnyException();
  }

  @Test
  void createPracticeRejectsUnknownProblemId() {
    LocalDateTime start = LocalDateTime.now().plusHours(1);

    assertThatThrownBy(
            () ->
                service()
                    .createPractice(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new PracticeCreateRequest(
                            "연습", start, start.plusHours(1), List.of(UUID.randomUUID()))))
        .isInstanceOf(ProblemNotFoundException.class);
  }

  @Test
  void createPracticeRejectsEqualOrReversedTimeRange() {
    LocalDateTime future = LocalDateTime.now().plusDays(1);

    assertThatThrownBy(
            () ->
                service()
                    .createPractice(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new PracticeCreateRequest("같은 시각", future, future, List.of())))
        .isInstanceOf(PracticeInvalidEndDateException.class);
    assertThatThrownBy(
            () ->
                service()
                    .createPractice(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new PracticeCreateRequest(
                            "역전 시각", future.plusMinutes(1), future, List.of())))
        .isInstanceOf(PracticeInvalidEndDateException.class);
  }

  @Test
  void updatePracticeRejectsEqualOrReversedTimeRange() {
    LocalDateTime future = LocalDateTime.now().plusDays(1);

    assertThatThrownBy(
            () ->
                service()
                    .updatePractice(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new PracticeUpdateRequest("같은 시각", future, future)))
        .isInstanceOf(PracticeInvalidEndDateException.class);
    assertThatThrownBy(
            () ->
                service()
                    .updatePractice(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new PracticeUpdateRequest("역전 시각", future.plusMinutes(1), future)))
        .isInstanceOf(PracticeInvalidEndDateException.class);
  }

  private PracticeMockService service() {
    return new PracticeMockService(
        new ProblemReferenceResolver(new ProblemMockCatalogService(), false));
  }
}
