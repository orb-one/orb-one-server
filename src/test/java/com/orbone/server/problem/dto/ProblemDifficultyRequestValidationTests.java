package com.orbone.server.problem.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProblemDifficultyRequestValidationTests {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void difficultyIsRequiredWhenCreatingProblemSet() {
    assertDifficultyViolation(
        new ProblemSetCreateRequest("문제집", List.of(problemWithoutDifficulty())));
  }

  @Test
  void difficultyIsRequiredWhenCreatingPractice() {
    LocalDateTime startDate = LocalDateTime.now().plusDays(1);
    assertDifficultyViolation(
        new PracticeCreateRequest(
            "연습", startDate, startDate.plusHours(1), List.of(problemWithoutDifficulty())));
  }

  @Test
  void difficultyIsRequiredWhenAddingProblemToProblemSet() {
    assertDifficultyViolation(
        new ProblemSetAddProblemsRequest(List.of(problemWithoutDifficulty())));
  }

  @Test
  void difficultyIsRequiredWhenAddingProblemToPractice() {
    assertDifficultyViolation(new PracticeAddProblemsRequest(List.of(problemWithoutDifficulty())));
  }

  private void assertDifficultyViolation(Object request) {
    assertThat(validator.validate(request))
        .anySatisfy(
            violation ->
                assertThat(violation.getPropertyPath().toString())
                    .isEqualTo("problems[0].difficulty"));
  }

  private ProblemRequest problemWithoutDifficulty() {
    return new ProblemRequest(
        ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", null);
  }
}
