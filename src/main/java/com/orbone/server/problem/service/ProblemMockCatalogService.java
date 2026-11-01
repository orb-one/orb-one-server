package com.orbone.server.problem.service;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemListResponse;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
@Profile("mock")
public class ProblemMockCatalogService
    implements ProblemQueryService, ProblemReferenceLookupService {

  private static final List<ProblemResponse> PROBLEMS =
      List.of(
          new ProblemResponse(
              UUID.fromString("10000000-0000-0000-0000-000000000001"),
              ProblemProvider.BOJ,
              "1000",
              "A+B",
              "https://www.acmicpc.net/problem/1000",
              "BRONZE_5"),
          new ProblemResponse(
              UUID.fromString("10000000-0000-0000-0000-000000000002"),
              ProblemProvider.SWEA,
              "1204",
              "최빈수 구하기",
              "https://swexpertacademy.com/main/code/problem/problemDetail.do?problemLevel=3&contestProbId=AV13zo1KAAACFAYh",
              null));

  @Override
  public ProblemListResponse getProblems(
      String keyword, ProblemProvider provider, String difficulty, int page, int size) {
    String normalizedKeyword = normalize(keyword);
    String normalizedDifficulty = normalize(difficulty);
    List<ProblemResponse> sorted =
        PROBLEMS.stream()
            .filter(
                problem ->
                    normalizedKeyword == null
                        || problem.name().toLowerCase().contains(normalizedKeyword)
                        || problem.externalProblemId().toLowerCase().contains(normalizedKeyword))
            .filter(problem -> provider == null || problem.provider() == provider)
            .filter(
                problem ->
                    normalizedDifficulty == null
                        || (problem.difficulty() != null
                            && problem.difficulty().equalsIgnoreCase(normalizedDifficulty)))
            .sorted(
                Comparator.comparing(ProblemResponse::externalProblemId)
                    .thenComparing(response -> response.provider().name()))
            .toList();
    long offset = (long) page * size;
    int fromIndex = offset >= sorted.size() ? sorted.size() : (int) offset;
    int toIndex = Math.min(fromIndex + size, sorted.size());
    return ProblemListResponse.from(
        new PageImpl<>(
            sorted.subList(fromIndex, toIndex), PageRequest.of(page, size), sorted.size()));
  }

  @Override
  public ProblemResponse getProblem(UUID problemId) {
    return PROBLEMS.stream()
        .filter(problem -> problem.problemId().equals(problemId))
        .findFirst()
        .orElseThrow(() -> new ProblemNotFoundException("문제를 찾을 수 없습니다. problemId=" + problemId));
  }

  @Override
  public ProblemResponse findExisting(ProblemRequest request) {
    return PROBLEMS.stream()
        .filter(problem -> problem.provider() == request.provider())
        .filter(problem -> problem.externalProblemId().equals(request.externalProblemId()))
        .findFirst()
        .orElseThrow(
            () ->
                new ProblemNotFoundException(
                    "문제를 찾을 수 없습니다. provider="
                        + request.provider()
                        + ", externalProblemId="
                        + request.externalProblemId()));
  }

  @Override
  public ProblemResponse resolveOrCreateLegacy(ProblemRequest request) {
    try {
      return findExisting(request);
    } catch (ProblemNotFoundException ignored) {
      String identity = request.provider().name() + ":" + request.externalProblemId();
      return new ProblemResponse(
          UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)),
          request.provider(),
          request.externalProblemId(),
          request.name(),
          request.url(),
          request.difficulty());
    }
  }

  @Override
  public List<ProblemResponse> findAll(List<UUID> ids) {
    if (new HashSet<>(ids).size() != ids.size()) {
      throw new DuplicateProblemInRequestException("요청에 중복된 problemId가 포함되어 있습니다.");
    }
    return ids.stream().map(this::getProblem).toList();
  }

  private String normalize(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim().toLowerCase();
  }
}
