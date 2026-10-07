package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.List;
import java.util.UUID;

/** 문제집·연습에서 기존 전역 문제를 참조하기 위한 조회 전용 계약. */
public interface ProblemReferenceLookupService {

  ProblemResponse findExisting(ProblemRequest request);

  List<ProblemResponse> findAll(List<UUID> ids);
}
