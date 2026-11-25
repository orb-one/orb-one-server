package com.orbone.server.problem.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.orbone.server.problem.service.InvalidProblemReferenceRequestException;
import io.swagger.v3.oas.annotations.media.Schema;

/** Rejects the retired metadata field while leaving unrelated JSON binding rules unchanged. */
public interface UuidProblemReferenceRequest {

  @JsonSetter("problems")
  @Schema(hidden = true)
  default void rejectLegacyProblems(JsonNode ignored) {
    throw new InvalidProblemReferenceRequestException("Use problemIds instead of problems.");
  }
}
