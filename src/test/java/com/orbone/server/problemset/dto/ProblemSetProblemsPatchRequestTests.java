package com.orbone.server.problemset.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProblemSetProblemsPatchRequestTests {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void requiresAtLeastOneOperation() {
    var request = new ProblemSetProblemsPatchRequest(null, List.of(), null);

    assertThat(validator.validate(request))
        .anySatisfy(
            violation ->
                assertThat(violation.getPropertyPath().toString()).isEqualTo("operation"));
  }

  @Test
  void acceptsIndependentAddRemoveAndReplacementOperations() {
    var request =
        new ProblemSetProblemsPatchRequest(
            List.of(UUID.randomUUID()),
            List.of(UUID.randomUUID()),
            List.of(
                new ProblemSetProblemsPatchRequest.Replacement(
                    UUID.randomUUID(), UUID.randomUUID())));

    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void rejectsDuplicateOrCrossOperationProblemIds() {
    UUID repeatedProblemId = UUID.randomUUID();
    var request =
        new ProblemSetProblemsPatchRequest(
            List.of(repeatedProblemId),
            List.of(),
            List.of(
                new ProblemSetProblemsPatchRequest.Replacement(
                    UUID.randomUUID(), repeatedProblemId)));

    assertThat(validator.validate(request))
        .anySatisfy(
            violation ->
                assertThat(violation.getPropertyPath().toString())
                    .isEqualTo("noDuplicateOrConflictingIds"));
  }

  @Test
  void rejectsNullIdsInsideOperations() {
    var request =
        new ProblemSetProblemsPatchRequest(
            java.util.Arrays.asList((UUID) null), List.of(), List.of());

    assertThat(validator.validate(request))
        .anySatisfy(
            violation ->
                assertThat(violation.getPropertyPath().toString())
                    .isEqualTo("addProblemIds[0].<list element>"));
  }
}
