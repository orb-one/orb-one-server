package com.orbone.server.problem.repository;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.entity.Problem;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProblemRepository extends JpaRepository<Problem, UUID> {

  Optional<Problem> findByProviderAndExternalProblemId(
      ProblemProvider provider, String externalProblemId);

  boolean existsByProviderAndExternalProblemId(ProblemProvider provider, String externalProblemId);

  @Query(
      """
      select problem
      from Problem problem
      where (
          :keyword is null
          or lower(problem.name) like lower(concat('%', :keyword, '%'))
          or lower(problem.externalProblemId) like lower(concat('%', :keyword, '%'))
      )
      and (:provider is null or problem.provider = :provider)
      and (:difficulty is null or lower(problem.difficulty) = lower(:difficulty))
      """)
  Page<Problem> search(
      @Param("keyword") String keyword,
      @Param("provider") ProblemProvider provider,
      @Param("difficulty") String difficulty,
      Pageable pageable);
}
