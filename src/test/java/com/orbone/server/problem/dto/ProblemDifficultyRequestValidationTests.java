package com.orbone.server.problem.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.problem.ProblemProvider;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProblemDifficultyRequestValidationTests {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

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
