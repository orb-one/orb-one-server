package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 문제집·연습 API의 문제 참조 형식을 기존 전역 문제로 변환하는 임시 호환 계층.
 *
 * <p>레거시 {@code problems} 입력은 기본적으로 조회만 허용한다. 운영 전환 스위치가 활성화된 경우에만
 * 미등록 문제를 생성하며, 프론트엔드의 {@code problemIds} 전환이 끝나면 스위치와 레거시 입력을 함께 제거한다.
 */
@Service
public class ProblemReferenceResolver {

  private final ProblemReferenceLookupService problemLookupService;
  private final boolean legacyAutoCreateEnabled;

  public ProblemReferenceResolver(
      ProblemReferenceLookupService problemLookupService,
      @Value("${app.problem-reference.legacy-auto-create-enabled:false}")
          boolean legacyAutoCreateEnabled) {
    this.problemLookupService = problemLookupService;
    this.legacyAutoCreateEnabled = legacyAutoCreateEnabled;
  }

  public List<ProblemResponse> resolveExisting(
      List<ProblemRequest> legacyProblems, List<UUID> problemIds) {
    boolean hasLegacyProblems = legacyProblems != null && !legacyProblems.isEmpty();
    boolean hasProblemIds = problemIds != null && !problemIds.isEmpty();

    if (hasLegacyProblems && hasProblemIds) {
      throw new InvalidProblemReferenceRequestException(
          "problems와 problemIds는 한 요청에서 함께 사용할 수 없습니다.");
    }
    if (hasProblemIds) {
      return problemLookupService.findAll(problemIds);
    }
    if (hasLegacyProblems) {
      List<ProblemResponse> resolvedProblems =
          legacyProblems.stream().map(this::resolveLegacyProblem).toList();
      if (resolvedProblems.stream().map(ProblemResponse::problemId).distinct().count()
          != resolvedProblems.size()) {
        throw new DuplicateProblemInRequestException("요청에 중복된 문제가 포함되어 있습니다.");
      }
      return resolvedProblems;
    }
    return List.of();
  }

  private ProblemResponse resolveLegacyProblem(ProblemRequest request) {
    if (legacyAutoCreateEnabled) {
      return problemLookupService.resolveOrCreateLegacy(request);
    }
    return problemLookupService.findExisting(request);
  }
}
