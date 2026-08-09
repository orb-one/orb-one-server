package com.orbone.server.solution.service;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.solution.dto.SolutionCreateRequest;
import com.orbone.server.solution.dto.SolutionCreateResponse;
import com.orbone.server.solution.dto.SolutionDetailResponse;
import com.orbone.server.solution.dto.SolutionListResponse;
import com.orbone.server.solution.dto.SolutionSummaryResponse;
import com.orbone.server.solution.dto.SolutionUpdateRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * mock profile에서 사용하는 Solution 서비스 구현체.
 * DB 없이, 요청받은 값을 그대로 담아 응답하거나(등록), 고정된 더미 데이터를 반환한다(조회).
 */
@Service
@Profile("mock")
public class SolutionMockService implements SolutionService {

  @Override
  public SolutionCreateResponse createSolution(String authorId, SolutionCreateRequest request) {
    // 실제 DB 버전(SolutionDbService)에서는:
    //   1. problemId가 실제 등록된 문제인지 확인 (없으면 ProblemNotFoundException).
    //   2. ProblemSolution 엔티티를 생성해서 저장.
    // mock 단계에서는 이 과정 없이 새 UUID만 발급해서 응답한다.
    return new SolutionCreateResponse(UUID.randomUUID());
  }

  @Override
  public SolutionDetailResponse updateSolution(
      String editorId, UUID solutionId, SolutionUpdateRequest request) {
    LocalDateTime now = LocalDateTime.now();
    return new SolutionDetailResponse(
        solutionId,
        UUID.randomUUID(),
        editorId,
        "mock-author",
        request.language(),
        request.code(),
        request.description(),
        request.isSolved(),
        request.isDraft(),
        request.memoryUsage(),
        request.timeElapsed(),
        now.minusHours(2),
        now);
  }

  @Override
  public void deleteSolution(String deleterId, UUID solutionId) {
    // mock 단계에서는 삭제 상태를 유지하지 않는다.
  }

  @Override
  public void restoreSolution(String restorerId, UUID solutionId) {
    // mock 단계에서는 삭제 상태를 유지하지 않는다.
  }

  @Override
  public SolutionListResponse getSolutions(
      String viewerId, String userId, UUID problemId, int page, int size) {
    // 실제 DB 버전에서는 userId > problemId > 전체 순으로 조회하고, 다른 사람의 임시 저장
    // 풀이는 제외한다. mock 단계에서는 고정된 더미 목록 1개를 반환한다.
    SolutionSummaryResponse dummy =
        new SolutionSummaryResponse(
            UUID.randomUUID(),
            problemId != null ? problemId : UUID.randomUUID(),
            userId != null ? userId : viewerId,
            "mock-author",
            "A+B",
            ProblemProvider.BOJ,
            "1000",
            "BRONZE_5",
            "Java",
            true,
            false,
            LocalDateTime.now().minusHours(2));
    return new SolutionListResponse(List.of(dummy), page, size, 1, 1);
  }

  @Override
  public SolutionDetailResponse getSolutionDetail(String viewerId, UUID solutionId) {
    // mock 단계에서는 요청받은 solutionId를 그대로 담은 고정 더미 데이터를 반환한다.
    return new SolutionDetailResponse(
        solutionId,
        UUID.randomUUID(),
        viewerId,
        "mock-author",
        "Java",
        "public class Main { public static void main(String[] args) { } }",
        "간단한 완전탐색으로 풀었습니다. (Mock)",
        true,
        false,
        12_300,
        45,
        LocalDateTime.now().minusHours(2),
        LocalDateTime.now().minusHours(1));
  }
}
