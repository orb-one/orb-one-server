package com.orbone.server.solution.repository;

import com.orbone.server.solution.entity.ProblemSolution;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemSolutionRepository extends JpaRepository<ProblemSolution, UUID> {

  /** 특정 계정이 작성한 풀이 전체 조회 (userId 우선순위 조회용) */
  List<ProblemSolution> findAllByUserId(String userId);

  /** 특정 문제에 대한 풀이 전체 조회 (userId 없을 때 problemId 기준 조회용) */
  List<ProblemSolution> findAllByProblemId(UUID problemId);
}
