package com.orbone.server.practice.service;

import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeAddProblemsResponse;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeCreateResponse;
import com.orbone.server.practice.dto.PracticeDetailResponse;
import com.orbone.server.practice.dto.PracticeSummaryResponse;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.dto.PracticeUpdateResponse;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.DuplicateProblemInRequestException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * mock profile에서 사용하는 Practice 서비스 구현체.
 * DB가 없어 "기존에 저장된 연습" 자체를 알 수 없으므로, 생성자 확인/종료 여부 확인 같은
 * 저장된 상태 기반 검증은 db profile(PracticeDbService)에서만 이뤄진다.
 * 대신 입력값만으로 확인 가능한 검증(종료 시각이 과거인지, 요청 안에서 문제 id가 중복인지)은
 * mock에서도 동일하게 적용해서, 실제 동작과 최대한 비슷하게 만들었다.
 */
@Service
@Profile("mock")
public class PracticeMockService implements PracticeService {

  private static final UUID MOCK_PRACTICE_ID =
      UUID.fromString("40000000-0000-0000-0000-000000000001");
  private static final UUID MOCK_PROBLEM_ID =
      UUID.fromString("40000000-0000-0000-0000-000000000002");

  @Override
  public List<PracticeSummaryResponse> getPractices(UUID groupId, UUID requesterId) {
    LocalDateTime now = LocalDateTime.now();
    return List.of(
        new PracticeSummaryResponse(
            MOCK_PRACTICE_ID,
            groupId,
            "연습 예시 (Mock)",
            now.minusDays(1),
            now.plusDays(6),
            requesterId,
            now.minusDays(2),
            now));
  }

  @Override
  public PracticeDetailResponse getPractice(UUID groupId, UUID practiceId, UUID requesterId) {
    LocalDateTime now = LocalDateTime.now();
    return new PracticeDetailResponse(
        practiceId,
        groupId,
        "연습 예시 (Mock)",
        now.minusDays(1),
        now.plusDays(6),
        List.of(
            new ProblemResponse(
                MOCK_PROBLEM_ID,
                com.orbone.server.problem.ProblemProvider.BOJ,
                "1000",
                "A+B",
                "https://www.acmicpc.net/problem/1000")),
        requesterId,
        now.minusDays(2),
        now);
  }

  @Override
  public PracticeCreateResponse createPractice(
      UUID groupId, UUID creatorId, PracticeCreateRequest request) {
    validateEndDateNotInPast(request.endDate());

    UUID practiceId = UUID.randomUUID();
    return new PracticeCreateResponse(
        practiceId,
        groupId,
        request.title(),
        request.startDate(),
        request.endDate(),
        combineResponses(request.problems(), request.problemIds()),
        creatorId,
        LocalDateTime.now());
  }

  @Override
  public PracticeUpdateResponse updatePractice(
      UUID groupId, UUID practiceId, UUID requesterId, PracticeUpdateRequest request) {
    // 실제 DB 버전(PracticeDbService)에서는 여기서 추가로:
    //   1. practiceId + groupId로 연습 조회 (없으면 PracticeNotFoundException)
    //   2. requesterId가 현재 그룹 멤버가 아니면 PracticeForbiddenException
    //   3. 기존 연습이 이미 종료됐으면(Practice.isEnded()) PracticeAlreadyEndedException
    // mock 단계에서는 저장된 상태가 없어 이 검증들은 하지 않고, 입력값 검증만 한다.
    validateEndDateNotInPast(request.endDate());

    return new PracticeUpdateResponse(
        practiceId,
        groupId,
        request.title(),
        request.startDate(),
        request.endDate(),
        LocalDateTime.now());
  }

  @Override
  public PracticeAddProblemsResponse addProblems(
      UUID groupId, UUID practiceId, UUID requesterId, PracticeAddProblemsRequest request) {
    // 실제 DB 버전에서는 여기서 추가로:
    //   1. practiceId + groupId로 연습 조회, requesterId 확인, 종료 여부 확인
    //   2. 이미 등록된 문제인지 DB에서 확인 (하나라도 겹치면 ProblemAlreadyInPracticeException)
    // mock 단계에서는 "이번 요청 안에서의 중복"만 확인한다.
    validateNoDuplicateProblems(request);

    return new PracticeAddProblemsResponse(
        practiceId,
        groupId,
        combineResponses(request.problems(), request.problemIds()),
        LocalDateTime.now());
  }

  @Override
  public void removeProblem(UUID groupId, UUID practiceId, UUID problemId, UUID requesterId) {
    // mock은 저장 상태가 없어 실제 포함 여부와 최소 문제 수를 검증할 수 없다.
    // API 흐름 확인을 위한 성공 응답(204)만 지원한다.
  }

  @Override
  public void deletePractice(UUID groupId, UUID practiceId, UUID requesterId) {
    // 실제 DB 버전에서는 연습의 그룹 소속과 요청자의 현재 멤버십을 확인한 뒤,
    // 생성자 또는 그룹 OWNER만 practice_item과 practice를 순서대로 삭제한다.
    // 종료된 연습도 삭제 가능하며, mock은 저장 상태가 없으므로 성공 응답(204)을 위한 호출만 지원한다.
  }

  private List<ProblemResponse> toResponsesById(List<UUID> problemIds) {
    return problemIds.stream()
        .map(
            problemId ->
                new ProblemResponse(
                    problemId,
                    com.orbone.server.problem.ProblemProvider.SWEA,
                    "mock-problem",
                    "예제 문제 (Mock)",
                    null))
        .toList();
  }

  private List<ProblemResponse> toResponses(List<ProblemRequest> problems) {
    return problems.stream().map(ProblemResponse::from).toList();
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

  private void validateNoDuplicateProblems(PracticeAddProblemsRequest request) {
    if (request.problemIds() != null
        && request.problemIds().stream().distinct().count() != request.problemIds().size()) {
      throw new DuplicateProblemInRequestException("요청 안에 같은 problemId가 중복으로 들어있습니다.");
    }

    Set<ProblemKey> seen = new HashSet<>();
    if (request.problems() != null) {
      for (ProblemRequest problem : request.problems()) {
        ProblemKey key = new ProblemKey(problem.provider(), problem.externalProblemId());
        if (!seen.add(key)) {
          throw new DuplicateProblemInRequestException("요청 안에 같은 문제가 중복으로 들어있습니다: " + key);
        }
      }
    }
  }

  private record ProblemKey(
      com.orbone.server.problem.ProblemProvider provider, String externalProblemId) {}

  private void validateEndDateNotInPast(LocalDateTime endDate) {
    if (endDate.isBefore(LocalDateTime.now())) {
      throw new PracticeInvalidEndDateException("종료 시각은 현재 시각보다 이후여야 합니다. endDate=" + endDate);
    }
  }
}
