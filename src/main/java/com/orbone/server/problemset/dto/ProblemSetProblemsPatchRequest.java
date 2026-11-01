package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 문제집의 문제 연결을 한 트랜잭션에서 추가·삭제·교체하는 PATCH 요청. */
@Schema(description = "문제집 문제 연결 일괄 수정 요청")
public record ProblemSetProblemsPatchRequest(
    @Schema(description = "추가할 기존 전역 문제 ID 목록") List<@NotNull UUID> addProblemIds,
    @Schema(description = "삭제할 문제집 내 문제 ID 목록") List<@NotNull UUID> removeProblemIds,
    @Valid @Schema(description = "교체할 문제 연결 목록") List<@NotNull Replacement> replacements) {

  @JsonCreator
  public ProblemSetProblemsPatchRequest(
      @JsonProperty("addProblemIds") List<UUID> addProblemIds,
      @JsonProperty("removeProblemIds") List<UUID> removeProblemIds,
      @JsonProperty("replacements") List<Replacement> replacements) {
    this.addProblemIds = addProblemIds;
    this.removeProblemIds = removeProblemIds;
    this.replacements = replacements;
  }

  @AssertTrue(message = "추가, 삭제 또는 교체 작업이 최소 1개 이상이어야 합니다.")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean hasOperation() {
    return !safe(addProblemIds).isEmpty()
        || !safe(removeProblemIds).isEmpty()
        || !safe(replacements).isEmpty();
  }

  @AssertTrue(message = "같은 문제 ID를 중복되거나 충돌하는 작업에 사용할 수 없습니다.")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean hasNoDuplicateOrConflictingIds() {
    Set<UUID> usedIds = new HashSet<>();
    for (UUID problemId : safe(addProblemIds)) {
      if (problemId != null && !usedIds.add(problemId)) {
        return false;
      }
    }
    for (UUID problemId : safe(removeProblemIds)) {
      if (problemId != null && !usedIds.add(problemId)) {
        return false;
      }
    }
    for (Replacement replacement : safe(replacements)) {
      if (replacement == null) {
        continue;
      }
      UUID problemId = replacement.problemId();
      UUID replacementProblemId = replacement.replacementProblemId();
      if (problemId != null && !usedIds.add(problemId)) {
        return false;
      }
      if (replacementProblemId != null && !usedIds.add(replacementProblemId)) {
        return false;
      }
    }
    return true;
  }

  private static <T> List<T> safe(List<T> values) {
    return values == null ? List.of() : values;
  }

  @Schema(description = "문제 연결 교체 작업")
  public record Replacement(
      @NotNull @Schema(description = "현재 문제집에 포함된 원본 문제 ID") UUID problemId,
      @NotNull @Schema(description = "교체할 기존 전역 문제 ID") UUID replacementProblemId) {}
}
