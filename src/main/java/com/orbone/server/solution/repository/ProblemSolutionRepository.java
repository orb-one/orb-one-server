package com.orbone.server.solution.repository;

import com.orbone.server.solution.entity.ProblemSolution;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProblemSolutionRepository extends JpaRepository<ProblemSolution, UUID> {

  @Query(
      """
      SELECT solution FROM ProblemSolution solution
      WHERE solution.userId = :userId
        AND (solution.isDraft IS NULL OR solution.isDraft = false OR solution.userId = :viewerId)
      """)
  Page<ProblemSolution> findVisibleByUserId(
      @Param("userId") String userId, @Param("viewerId") String viewerId, Pageable pageable);

  @Query(
      """
      SELECT solution FROM ProblemSolution solution
      WHERE solution.problemId = :problemId
        AND (solution.isDraft IS NULL OR solution.isDraft = false OR solution.userId = :viewerId)
      """)
  Page<ProblemSolution> findVisibleByProblemId(
      @Param("problemId") UUID problemId, @Param("viewerId") String viewerId, Pageable pageable);

  @Query(
      """
      SELECT solution FROM ProblemSolution solution
      WHERE solution.isDraft IS NULL OR solution.isDraft = false OR solution.userId = :viewerId
      """)
  Page<ProblemSolution> findAllVisibleByViewerId(
      @Param("viewerId") String viewerId, Pageable pageable);
}
