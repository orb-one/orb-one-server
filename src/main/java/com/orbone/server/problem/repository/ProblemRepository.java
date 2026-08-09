package com.orbone.server.problem.repository;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.entity.Problem;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemRepository extends JpaRepository<Problem, UUID> {

  Optional<Problem> findByProviderAndExternalProblemId(
      ProblemProvider provider, String externalProblemId);

  boolean existsByProviderAndExternalProblemId(ProblemProvider provider, String externalProblemId);
}
