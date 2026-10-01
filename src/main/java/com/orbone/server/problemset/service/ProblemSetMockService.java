package com.orbone.server.problemset.service;

import com.orbone.server.common.dto.PageResponse;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsResponse;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateResponse;
import com.orbone.server.problemset.dto.ProblemSetDetailResponse;
import com.orbone.server.problemset.dto.ProblemSetNamePatchRequest;
import com.orbone.server.problemset.dto.ProblemSetProblemsPatchRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemResponse;
import com.orbone.server.problemset.dto.ProblemSetSummaryResponse;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.dto.ProblemSetUpdateResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/** mock profile에서 사용하는 ProblemSet 서비스 구현체. DB 없이, 요청받은 값을 그대로 담아 응답한다. */
@Service
@Profile("mock")
public class ProblemSetMockService implements ProblemSetService {

  @Override
  public ProblemSetCreateResponse createProblemSet(
      UUID groupId, UUID creatorId, ProblemSetCreateRequest request) {
    // 실제 DB 버전(ProblemSetDbService)에서는:
    //   1. ProblemSet 엔티티를 생성 (group_id, name, created_by=creatorId).
    //   2. 요청받은 레거시 problems와 problemIds 각각에 대해 ProblemSetItem을 함께 저장한다.
    // mock 단계에서는 이 과정 없이 새 UUID만 발급해서 응답한다.
    UUID problemSetId = UUID.randomUUID();
    return new ProblemSetCreateResponse(
        problemSetId,
        groupId,
        request.name(),
        combineResponses(request.problems(), request.problemIds()),
        creatorId,
        LocalDateTime.now());
  }

  @Override
  public ProblemSetUpdateResponse updateProblemSet(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetUpdateRequest request) {
    // 실제 DB 버전에서는:
    //   1. problemSetId + groupId로 문제집을 조회 (없으면 404).
    //   2. requesterId가 현재 그룹 멤버가 아니면 수정 거부 (403).
    //   3. 이름 수정 + 기존 ProblemSetItem 전부 삭제 후 새 목록으로 재저장 (전체 교체).
    // mock 단계에서는 이 과정 없이 받은 값을 그대로 반영한 것처럼 응답한다.
    return new ProblemSetUpdateResponse(
        problemSetId,
        groupId,
        request.name(),
        toResponses(request.problems()),
        LocalDateTime.now());
  }

  @Override
  public void updateProblemSetName(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetNamePatchRequest request) {
    // mock profile은 저장 상태가 없으므로 성공 응답(204)을 위한 호출만 지원한다.
  }

  @Override
  public void patchProblems(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetProblemsPatchRequest request) {
    // mock profile은 저장 상태가 없으므로 요청 검증 후 204 응답만 지원한다.
  }

  @Override
  public ProblemSetAddProblemsResponse addProblems(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetAddProblemsRequest request) {
    // 실제 DB 버전에서는:
    //   1. problemSetId + groupId로 문제집 조회 (없으면 404), requesterId가 created_by와
    //      다르면 거부 (403).
    //   2. 요청받은 problems 중 이미 등록된 항목이 있으면 요청 전체를 거부하고,
    //      없으면 모두 저장한다.
    //   3. 응답에는 추가 후 "전체" 문제 id 목록을 담아야 하는데, mock은 기존 목록을 모르므로
    //      이번에 요청받은 problems만 담아 반환한다 (실제 DB 버전과 달리 누적 목록이 아님에 주의).
    return new ProblemSetAddProblemsResponse(
        problemSetId,
        groupId,
        combineResponses(request.problems(), request.problemIds()),
        LocalDateTime.now());
  }

  @Override
  public ProblemSetReplaceProblemResponse replaceProblem(
      UUID groupId,
      UUID problemSetId,
      UUID currentProblemId,
      UUID requesterId,
      ProblemSetReplaceProblemRequest request) {
    ProblemResponse replacement =
        new ProblemResponse(
            request.replacementProblemId(),
            ProblemProvider.SWEA,
            "mock-replacement",
            "교체된 문제 (Mock)",
            null);
    return new ProblemSetReplaceProblemResponse(
        problemSetId, groupId, currentProblemId, replacement, LocalDateTime.now());
  }

  @Override
  public void removeProblem(UUID groupId, UUID problemSetId, UUID problemId, UUID requesterId) {
    // mock profile은 저장 상태가 없으므로 성공 응답(204)을 위한 호출만 지원한다.
  }

  @Override
  public void deleteProblemSet(UUID groupId, UUID problemSetId, UUID requesterId) {
    // 실제 DB 버전에서는 문제집의 그룹 소속과 요청자의 현재 멤버십을 확인한 뒤,
    // 생성자 또는 그룹 OWNER만 problem_set_item과 problem_set을 순서대로 삭제한다.
    // mock은 저장 상태가 없으므로 성공 응답(204)을 위한 호출만 지원한다.
  }

  @Override
  public List<ProblemSetSummaryResponse> getProblemSets(UUID groupId, UUID viewerId) {
    // 실제 DB 버전에서는 groupId로 문제집들을 조회하고 문제집별 문제 개수를 센다.
    // mock 단계에서는 고정된 더미 목록 1개를 반환한다.
    return List.of(
        new ProblemSetSummaryResponse(
            UUID.randomUUID(), "예제 문제집 (Mock)", 3, viewerId, LocalDateTime.now().minusDays(1)));
  }

  @Override
  public PageResponse<ProblemSetSummaryResponse> getProblemSets(
      UUID groupId, UUID viewerId, int page, int size) {
    List<ProblemSetSummaryResponse> problemSets = getProblemSets(groupId, viewerId);
    int from = (int) Math.min((long) page * size, problemSets.size());
    int to = Math.min(from + size, problemSets.size());
    return PageResponse.from(
        new PageImpl<>(
            problemSets.subList(from, to), PageRequest.of(page, size), problemSets.size()));
  }

  @Override
  public ProblemSetDetailResponse getProblemSetDetail(
      UUID groupId, UUID problemSetId, UUID viewerId) {
    return getProblemSetDetail(groupId, problemSetId, viewerId, 0, 20);
  }

  @Override
  public ProblemSetDetailResponse getProblemSetDetail(
      UUID groupId, UUID problemSetId, UUID viewerId, int page, int size) {
    // mock 단계에서는 요청받은 groupId/problemSetId를 그대로 담은 고정 더미 데이터를 반환한다.
    return new ProblemSetDetailResponse(
        problemSetId,
        groupId,
        "예제 문제집 (Mock)",
        List.of(),
        page,
        size,
        0,
        false,
        viewerId,
        LocalDateTime.now().minusDays(1),
        LocalDateTime.now());
  }

  private List<ProblemResponse> toResponses(List<ProblemRequest> problems) {
    return problems.stream().map(ProblemResponse::from).toList();
  }

  private List<ProblemResponse> toResponsesById(List<UUID> problemIds) {
    return problemIds.stream()
        .map(
            problemId ->
                new ProblemResponse(
                    problemId, ProblemProvider.SWEA, "mock-problem", "예제 문제 (Mock)", null))
        .toList();
  }

  private List<ProblemResponse> combineResponses(
      List<ProblemRequest> problems, List<UUID> problemIds) {
    List<ProblemResponse> legacyResponses =
        problems == null || problems.isEmpty() ? List.of() : toResponses(problems);
    List<ProblemResponse> referencedResponses =
        problemIds == null || problemIds.isEmpty() ? List.of() : toResponsesById(problemIds);
    return java.util.stream.Stream.concat(legacyResponses.stream(), referencedResponses.stream())
        .toList();
  }
}
