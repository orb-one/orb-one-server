package com.orbone.server.problem.service;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemListResponse;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.UUID;

/** 문제 카탈로그 조회 API가 사용하는 서비스 계약. */
public interface ProblemQueryService {

  ProblemListResponse getProblems(
      String keyword, ProblemProvider provider, String difficulty, int page, int size);

  ProblemResponse getProblem(UUID problemId);
}
