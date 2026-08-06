package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.ProblemListResponse;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@Profile("db")
public class ProblemCatalogService implements ProblemQueryService {

  private final ProblemRepository problemRepository;

  public ProblemCatalogService(ProblemRepository problemRepository) {
    this.problemRepository = problemRepository;
  }

  public ProblemResponse resolveOrUpdate(ProblemRequest request) {
    Problem problem =
        problemRepository
            .findByProviderAndExternalProblemId(request.provider(), request.externalProblemId())
            .map(
                existing -> {
                  existing.updateDetails(request.name(), request.url());
                  return existing;
                })
            .orElseGet(
                () ->
                    problemRepository.saveAndFlush(
                        new Problem(
                            UUID.randomUUID(),
                            request.provider(),
                            request.externalProblemId(),
                            request.name(),
                            request.url())));
    return toResponse(problem);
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
  public ProblemListResponse getProblems(int page, int size) {
    PageRequest pageRequest =
        PageRequest.of(
            page,
            size,
            Sort.by("externalProblemId").ascending().and(Sort.by("provider").ascending()));
    return ProblemListResponse.from(
        problemRepository.findAll(pageRequest).map(ProblemCatalogService::toResponse));
  }

  @Override
  public ProblemResponse getProblem(UUID problemId) {
    return problemRepository
        .findById(problemId)
        .map(ProblemCatalogService::toResponse)
        .orElseThrow(() -> new ProblemNotFoundException("문제를 찾을 수 없습니다. problemId=" + problemId));
  }

  public List<ProblemResponse> findAll(List<UUID> ids) {
    return ids.stream()
        .map(
            id ->
                problemRepository
                    .findById(id)
                    .map(ProblemCatalogService::toResponse)
                    .orElseThrow(() -> new IllegalStateException("등록된 문제를 찾을 수 없습니다: " + id)))
        .toList();
  }
}
