package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.AdminProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.UUID;

public interface ProblemAdminService {

  ProblemResponse createProblem(AdminProblemRequest request);

  ProblemResponse updateProblem(UUID problemId, AdminProblemRequest request);

  void deleteProblem(UUID problemId);
}
