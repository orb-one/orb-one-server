package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.entity.ProblemId;
import com.orbone.server.problem.repository.ProblemRepository;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("db")
public class ProblemCatalogService {

  private final ProblemRepository problemRepository;

  public ProblemCatalogService(ProblemRepository problemRepository) {
    this.problemRepository = problemRepository;
  }

  public ProblemResponse resolveOrUpdate(ProblemRequest request) {
    ProblemId id = new ProblemId(request.provider(), request.problemId());
    Problem problem =
        problemRepository
            .findById(id)
            .map(
                existing -> {
                  existing.updateDetails(request.name(), request.url());
                  return existing;
                })
            .orElseGet(() -> problemRepository.saveAndFlush(new Problem(id, request.name(), request.url())));
    return toResponse(problem);
  }

  public static ProblemResponse toResponse(Problem problem) {
    return new ProblemResponse(
        problem.getId().getProvider(), problem.getId().getProblemId(), problem.getName(), problem.getUrl());
  }

  public List<ProblemResponse> findAll(List<ProblemId> ids) {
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
