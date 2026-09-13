package com.orbone.server.solution.service;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.solution.dto.SolutionCreateRequest;
import com.orbone.server.solution.dto.SolutionCreateResponse;
import com.orbone.server.solution.dto.SolutionDetailResponse;
import com.orbone.server.solution.dto.SolutionListResponse;
import com.orbone.server.solution.dto.SolutionSummaryResponse;
import com.orbone.server.solution.dto.SolutionUpdateRequest;
import com.orbone.server.solution.entity.ProblemSolution;
import com.orbone.server.solution.repository.ProblemSolutionRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * db profile에서 사용하는 Solution 서비스의 실제 구현체.
 * problem_solution 테이블을 직접 조회/저장한다.
 */
@Service
@Profile("db")
public class SolutionDbService implements SolutionService {

  private final ProblemSolutionRepository problemSolutionRepository;
  private final ProblemRepository problemRepository;
  private final UserAccountRepository userAccountRepository;

  public SolutionDbService(
      ProblemSolutionRepository problemSolutionRepository,
      ProblemRepository problemRepository,
      UserAccountRepository userAccountRepository) {
    this.problemSolutionRepository = problemSolutionRepository;
    this.problemRepository = problemRepository;
    this.userAccountRepository = userAccountRepository;
  }

  @Override
  @Transactional
  public SolutionCreateResponse createSolution(String authorId, SolutionCreateRequest request) {
    // problemId가 실제로 등록된 문제인지 확인한다.
    problemRepository
        .findById(request.problemId())
        .orElseThrow(
            () -> new ProblemNotFoundException("문제를 찾을 수 없습니다. problemId=" + request.problemId()));

    ProblemSolution solution =
        new ProblemSolution(
            authorId,
            request.problemId(),
            request.language(),
            request.code(),
            request.isSolved(),
            request.isDraft(),
            request.memoryUsage(),
            request.timeElapsed(),
            request.description());
    problemSolutionRepository.save(solution);

    return new SolutionCreateResponse(solution.getId());
  }

  @Override
  @Transactional
  public SolutionDetailResponse updateSolution(
      String editorId, UUID solutionId, SolutionUpdateRequest request) {
    ProblemSolution solution = findSolution(solutionId);
    assertEditableBy(solution, editorId, solutionId);
    if (!Boolean.TRUE.equals(solution.getIsDraft()) && Boolean.TRUE.equals(request.isDraft())) {
      throw new SolutionInvalidDraftTransitionException(
          "공개된 풀이는 임시 저장으로 되돌릴 수 없습니다. solutionId=" + solutionId);
    }

    solution.updateDetails(
        request.language(),
        request.code(),
        request.isSolved(),
        request.isDraft(),
        request.memoryUsage(),
        request.timeElapsed(),
        request.description());
    return toDetail(solution);
  }

  @Override
  @Transactional
  public void deleteSolution(String deleterId, UUID solutionId) {
    ProblemSolution solution = findSolution(solutionId);
    assertEditableBy(solution, deleterId, solutionId);
    solution.scheduleDeletion(LocalDateTime.now());
  }

  @Override
  @Transactional
  public void restoreSolution(String restorerId, UUID solutionId) {
    ProblemSolution solution = findSolution(solutionId);
    if (!solution.isDeleted() || solution.isDeletionExpired(LocalDateTime.now())) {
      throw new SolutionNotFoundException("풀이를 찾을 수 없습니다. solutionId=" + solutionId);
    }
    if (!solution.getUserId().equals(restorerId)) {
      throw new SolutionNotFoundException("풀이를 찾을 수 없습니다. solutionId=" + solutionId);
    }
    solution.restore();
  }

  @Override
  public SolutionListResponse getSolutions(
      String viewerId, String userId, UUID problemId, int page, int size) {
    PageRequest pageRequest =
        PageRequest.of(page, size, Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
    Page<ProblemSolution> solutions;
    if (userId != null) {
      // 1순위: 특정 계정이 작성한 풀이 전체 조회
      solutions = problemSolutionRepository.findVisibleByUserId(userId, viewerId, pageRequest);
    } else if (problemId != null) {
      // 2순위: 특정 문제에 대한 전체 사용자 풀이 조회
      solutions =
          problemSolutionRepository.findVisibleByProblemId(problemId, viewerId, pageRequest);
    } else {
      // 3순위: 전체 풀이 조회 (다른 사람 풀이 포함)
      solutions = problemSolutionRepository.findAllVisibleByViewerId(viewerId, pageRequest);
    }

    return new SolutionListResponse(
        toSummaries(solutions.getContent()),
        solutions.getNumber(),
        solutions.getSize(),
        solutions.getTotalElements(),
        solutions.getTotalPages());
  }

  @Override
  public SolutionDetailResponse getSolutionDetail(String viewerId, UUID solutionId) {
    ProblemSolution solution = findSolution(solutionId);

    // 다른 사람의 임시 저장 풀이는 "존재하지 않는 것처럼" 처리한다 (존재 노출 방지).
    if (!isVisibleTo(solution, viewerId)) {
      throw new SolutionNotFoundException("풀이를 찾을 수 없습니다. solutionId=" + solutionId);
    }

    return toDetail(solution);
  }

  private ProblemSolution findSolution(UUID solutionId) {
    return problemSolutionRepository
        .findById(solutionId)
        .orElseThrow(
            () -> new SolutionNotFoundException("풀이를 찾을 수 없습니다. solutionId=" + solutionId));
  }

  private SolutionDetailResponse toDetail(ProblemSolution solution) {
    return new SolutionDetailResponse(
        solution.getId(),
        solution.getProblemId(),
        solution.getUserId(),
        findAuthorNickname(solution.getUserId()),
        solution.getLanguage(),
        solution.getCode(),
        solution.getSolution(),
        solution.getIsSolved(),
        solution.getIsDraft(),
        solution.getMemoryUsage(),
        solution.getTimeElapsed(),
        solution.getCreatedAt(),
        solution.getUpdatedAt());
  }

  /** 임시 저장(is_draft=true) 풀이는 작성자 본인에게만 보인다. 그 외에는 전부 공개. */
  private boolean isVisibleTo(ProblemSolution solution, String viewerId) {
    if (solution.isDeleted()) {
      return false;
    }
    boolean isDraft = Boolean.TRUE.equals(solution.getIsDraft());
    return !isDraft || solution.getUserId().equals(viewerId);
  }

  private void assertEditableBy(ProblemSolution solution, String editorId, UUID solutionId) {
    if (solution.isDeleted()
        || Boolean.TRUE.equals(solution.getIsDraft()) && !solution.getUserId().equals(editorId)) {
      throw new SolutionNotFoundException("풀이를 찾을 수 없습니다. solutionId=" + solutionId);
    }
    if (!solution.getUserId().equals(editorId)) {
      throw new SolutionForbiddenException("작성자만 풀이를 수정할 수 있습니다. solutionId=" + solutionId);
    }
  }

  private List<SolutionSummaryResponse> toSummaries(List<ProblemSolution> solutions) {
    if (solutions.isEmpty()) {
      return List.of();
    }

    Map<String, String> nicknamesByUserId =
        StreamSupport.stream(
                userAccountRepository
                    .findAllById(
                        solutions.stream().map(ProblemSolution::getUserId).distinct().toList())
                    .spliterator(),
                false)
            .collect(Collectors.toMap(UserAccount::getId, UserAccount::getNickname));
    Map<UUID, Problem> problemsById =
        StreamSupport.stream(
                problemRepository
                    .findAllById(
                        solutions.stream().map(ProblemSolution::getProblemId).distinct().toList())
                    .spliterator(),
                false)
            .collect(Collectors.toMap(Problem::getId, Function.identity()));

    return solutions.stream()
        .map(
            solution ->
                toSummary(
                    solution,
                    nicknamesByUserId.get(solution.getUserId()),
                    problemsById.get(solution.getProblemId())))
        .toList();
  }

  private String findAuthorNickname(String userId) {
    return userAccountRepository.findById(userId).map(UserAccount::getNickname).orElse(null);
  }

  private SolutionSummaryResponse toSummary(
      ProblemSolution solution, String authorNickname, Problem problem) {
    return new SolutionSummaryResponse(
        solution.getId(),
        solution.getProblemId(),
        solution.getUserId(),
        authorNickname,
        problem != null ? problem.getName() : null,
        problem != null ? problem.getProvider() : null,
        problem != null ? problem.getExternalProblemId() : null,
        problem != null ? problem.getDifficulty() : null,
        solution.getLanguage(),
        solution.getIsSolved(),
        solution.getIsDraft(),
        solution.getCreatedAt());
  }
}
