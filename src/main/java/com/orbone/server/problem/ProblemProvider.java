package com.orbone.server.problem;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "코딩 문제 제공자")
public enum ProblemProvider {
  BOJ,
  JUNGOL,
  SWEA,
  PROGRAMMERS,
  LEETCODE
}
