package com.orbone.server.solution.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.solution.dto.SolutionUpdateRequest;
import com.orbone.server.solution.entity.ProblemSolution;
import com.orbone.server.solution.repository.ProblemSolutionRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SolutionDbServiceTests {

  private static final String AUTHOR_ID = "10000000-0000-0000-0000-000000000001";
  private static final String OTHER_USER_ID = "10000000-0000-0000-0000-000000000002";

  private final ProblemSolutionRepository problemSolutionRepository =
      mock(ProblemSolutionRepository.class);
  private final SolutionDbService solutionDbService =
      new SolutionDbService(problemSolutionRepository, mock(ProblemRepository.class));

  @Test
  void updateSolutionReplacesAllEditableFieldsForAuthor() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    var response =
        solutionDbService.updateSolution(
            AUTHOR_ID,
            solutionId,
            new SolutionUpdateRequest("Kotlin", "fun main() {}", true, true, 512, 10, "수정된 풀이"));

    assertThat(response.solutionId()).isEqualTo(solutionId);
    assertThat(response.language()).isEqualTo("Kotlin");
    assertThat(response.code()).isEqualTo("fun main() {}");
    assertThat(response.isSolved()).isTrue();
    assertThat(response.isDraft()).isTrue();
    assertThat(response.memoryUsage()).isEqualTo(512);
    assertThat(response.timeElapsed()).isEqualTo(10);
    assertThat(response.description()).isEqualTo("수정된 풀이");
    assertThat(solution.getProblemId()).isNotNull();
  }

  @Test
  void updateSolutionRejectsOtherUsersPublicSolution() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(
            () -> solutionDbService.updateSolution(OTHER_USER_ID, solutionId, updateRequest()))
        .isInstanceOf(SolutionForbiddenException.class);
  }

  @Test
  void updateSolutionHidesOtherUsersDraftSolution() {
    ProblemSolution solution = solution(AUTHOR_ID, true);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(
            () -> solutionDbService.updateSolution(OTHER_USER_ID, solutionId, updateRequest()))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  @Test
  void updateSolutionThrowsWhenSolutionDoesNotExist() {
    UUID solutionId = UUID.randomUUID();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> solutionDbService.updateSolution(AUTHOR_ID, solutionId, updateRequest()))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  private ProblemSolution solution(String authorId, boolean isDraft) {
    return new ProblemSolution(
        authorId, UUID.randomUUID(), "Java", "class Main {}", false, isDraft, null, null, "기존 풀이");
  }

  private SolutionUpdateRequest updateRequest() {
    return new SolutionUpdateRequest("Java", "class Main {}", true, false, null, null, null);
  }
}
