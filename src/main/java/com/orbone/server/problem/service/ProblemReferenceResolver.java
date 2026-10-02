package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문제집·연습 API의 문제 참조 형식을 기존 전역 문제로 변환하는 임시 호환 계층.
 *
 * <p>레거시 {@code problems} 입력도 조회만 허용하며, 이 경로에서는 전역 문제를 생성하지 않는다.
 * 프론트엔드의 {@code problemIds} 전환이 끝나면 이 계층과 레거시 입력을 함께 제거할 수 있다.
 */
@Service
@Profile("db")
public class ProblemReferenceResolver {

  private final ProblemCatalogService problemCatalogService;

  public ProblemReferenceResolver(ProblemCatalogService problemCatalogService) {
    this.problemCatalogService = problemCatalogService;
  }

  @Transactional(readOnly = true)
  public List<ProblemResponse> resolveExisting(
      List<ProblemRequest> legacyProblems, List<UUID> problemIds) {
    boolean hasLegacyProblems = legacyProblems != null && !legacyProblems.isEmpty();
    boolean hasProblemIds = problemIds != null && !problemIds.isEmpty();

    if (hasLegacyProblems && hasProblemIds) {
      throw new InvalidProblemReferenceRequestException(
          "problems와 problemIds는 한 요청에서 함께 사용할 수 없습니다.");
    }
    if (hasProblemIds) {
      return problemCatalogService.findAll(problemIds);
    }
    if (hasLegacyProblems) {
      List<ProblemResponse> resolvedProblems =
          legacyProblems.stream().map(problemCatalogService::findExisting).toList();
      if (resolvedProblems.stream().map(ProblemResponse::problemId).distinct().count()
          != resolvedProblems.size()) {
        throw new DuplicateProblemInRequestException("요청에 중복된 문제가 포함되어 있습니다.");
      }
      return resolvedProblems;
    }
    return List.of();
  }
}
