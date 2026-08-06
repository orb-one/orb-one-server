package com.orbone.server.problem.service;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemListResponse;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
@Profile("mock")
public class ProblemMockCatalogService implements ProblemQueryService {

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
  public ProblemListResponse getProblems(int page, int size) {
    List<ProblemResponse> sorted =
        PROBLEMS.stream()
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
}
