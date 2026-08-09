package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.AdminProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** DB 프로필이 아닌 환경에서는 관리자 카탈로그 변경을 허용하지 않는다. */
@Service
@Profile("mock")
public class ProblemMockAdminService implements ProblemAdminService {

  @Override
  public ProblemResponse createProblem(AdminProblemRequest request) {
    throw new UnsupportedOperationException("관리자 문제 카탈로그 변경은 DB 프로필에서만 지원합니다.");
  }

  @Override
  public ProblemResponse updateProblem(UUID problemId, AdminProblemRequest request) {
    throw new UnsupportedOperationException("관리자 문제 카탈로그 변경은 DB 프로필에서만 지원합니다.");
  }

  @Override
  public void deleteProblem(UUID problemId) {
    throw new UnsupportedOperationException("관리자 문제 카탈로그 변경은 DB 프로필에서만 지원합니다.");
  }
}
