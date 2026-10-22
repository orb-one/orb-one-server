package com.orbone.server.problem.service;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.AdminProblemRequest;
import com.orbone.server.problem.dto.ProblemListResponse;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@Profile("db")
public class ProblemCatalogService
    implements ProblemQueryService, ProblemAdminService, ProblemReferenceLookupService {

  private final ProblemRepository problemRepository;

  public ProblemCatalogService(ProblemRepository problemRepository) {
    this.problemRepository = problemRepository;
  }

  /**
   * Resolves a problem for group-scoped features, creating it only when the catalog identity is
   * new. Existing global catalog metadata is intentionally left unchanged; only admin APIs may
   * update it. Kept temporarily for migration rollback only; group-scoped services no longer call
   * this method.
   */
  @Deprecated(forRemoval = true)
  public ProblemResponse resolveOrCreate(ProblemRequest request) {
    Problem problem =
        problemRepository
            .findByProviderAndExternalProblemId(request.provider(), request.externalProblemId())
            .orElseGet(
                () ->
                    problemRepository.saveAndFlush(
                        new Problem(
                            UUID.randomUUID(),
                            request.provider(),
                            request.externalProblemId(),
                            request.name(),
                            request.url(),
                            request.difficulty())));
    return toResponse(problem);
  }

  /**
   * Finds an existing global problem by its legacy catalog identity without creating or updating
   * catalog data.
   */
  @Override
  public ProblemResponse findExisting(ProblemRequest request) {
    return problemRepository
        .findByProviderAndExternalProblemId(request.provider(), request.externalProblemId())
        .map(ProblemCatalogService::toResponse)
        .orElseThrow(
            () ->
                new ProblemNotFoundException(
                    "문제를 찾을 수 없습니다. provider="
                        + request.provider()
                        + ", externalProblemId="
                        + request.externalProblemId()));
  }

  @Override
  public ProblemResponse createProblem(AdminProblemRequest request) {
    if (problemRepository.existsByProviderAndExternalProblemId(
        request.provider(), request.externalProblemId())) {
      throw new DuplicateProblemException("이미 등록된 문제입니다.");
    }
    Problem problem =
        problemRepository.save(
            new Problem(
                UUID.randomUUID(),
                request.provider(),
                request.externalProblemId(),
                request.name(),
                request.url(),
                request.difficulty()));
    return toResponse(problem);
  }

  @Override
  public ProblemResponse updateProblem(UUID problemId, AdminProblemRequest request) {
    Problem problem = findProblem(problemId);
    problemRepository
        .findByProviderAndExternalProblemId(request.provider(), request.externalProblemId())
        .filter(existing -> !existing.getId().equals(problemId))
        .ifPresent(
            existing -> {
              throw new DuplicateProblemException("이미 등록된 문제입니다.");
            });
    problem.updateDetails(
        request.provider(),
        request.externalProblemId(),
        request.name(),
        request.url(),
        request.difficulty());
    return toResponse(problem);
  }

  @Override
  public void deleteProblem(UUID problemId) {
    problemRepository.delete(findProblem(problemId));
  }

  public static ProblemResponse toResponse(Problem problem) {
    return new ProblemResponse(
        problem.getId(),
        problem.getProvider(),
        problem.getExternalProblemId(),
        problem.getName(),
        problem.getUrl(),
        problem.getDifficulty());
  }

  @Override
  public ProblemListResponse getProblems(
      String keyword, ProblemProvider provider, String difficulty, int page, int size) {
    PageRequest pageRequest =
        PageRequest.of(
            page,
            size,
            Sort.by("externalProblemId").ascending().and(Sort.by("provider").ascending()));
    return ProblemListResponse.from(
        problemRepository
            .search(normalizeFilter(keyword), provider, normalizeFilter(difficulty), pageRequest)
            .map(ProblemCatalogService::toResponse));
  }

  @Override
  public ProblemResponse getProblem(UUID problemId) {
    return toResponse(findProblem(problemId));
  }

  @Override
  public List<ProblemResponse> findAll(List<UUID> ids) {
    if (new HashSet<>(ids).size() != ids.size()) {
      throw new DuplicateProblemInRequestException("요청에 중복된 problemId가 포함되어 있습니다.");
    }

    Map<UUID, Problem> problemsById = new HashMap<>();
    problemRepository
        .findAllById(ids)
        .forEach(problem -> problemsById.put(problem.getId(), problem));

    return ids.stream().map(id -> requireProblem(problemsById, id)).toList();
  }

  private ProblemResponse requireProblem(Map<UUID, Problem> problemsById, UUID problemId) {
    Problem problem = problemsById.get(problemId);
    if (problem == null) {
      throw new ProblemNotFoundException("문제를 찾을 수 없습니다. problemId=" + problemId);
    }
    return toResponse(problem);
  }

  private Problem findProblem(UUID problemId) {
    return problemRepository
        .findById(problemId)
        .orElseThrow(() -> new ProblemNotFoundException("문제를 찾을 수 없습니다. problemId=" + problemId));
  }

  private String normalizeFilter(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
