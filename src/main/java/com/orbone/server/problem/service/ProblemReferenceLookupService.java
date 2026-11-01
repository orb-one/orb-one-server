package com.orbone.server.problem.service;

import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import java.util.List;
import java.util.UUID;

/** 문제집·연습에서 전역 문제를 참조하고 전환 기간의 레거시 요청을 처리하는 계약. */
public interface ProblemReferenceLookupService {

  ProblemResponse findExisting(ProblemRequest request);

  ProblemResponse resolveOrCreateLegacy(ProblemRequest request);

  List<ProblemResponse> findAll(List<UUID> ids);
}
