package com.orbone.server.problem.repository;

import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.entity.ProblemId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemRepository extends JpaRepository<Problem, ProblemId> {}
