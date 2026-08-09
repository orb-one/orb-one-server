package com.orbone.server.solution.service;

import com.orbone.server.solution.dto.SolutionCreateRequest;
import com.orbone.server.solution.dto.SolutionCreateResponse;
import com.orbone.server.solution.dto.SolutionDetailResponse;
import com.orbone.server.solution.dto.SolutionListResponse;
import com.orbone.server.solution.dto.SolutionUpdateRequest;
import java.util.UUID;

/**
 * 풀이(Solution) 관련 비즈니스 로직 인터페이스.
 * 작성자/조회자 id는 요청 body가 아니라 컨트롤러에서 인증 principal로부터 꺼내 전달한다.
 */
public interface SolutionService {

  /**
   * 풀이를 등록한다. 작성자는 인증된 사용자로 고정된다.
   *
   * @param authorId 인증된 작성자 ID
   * @param request  등록 요청 (문제 ID, 언어, 코드 등)
   * @return 생성된 풀이 ID
   */
  SolutionCreateResponse createSolution(String authorId, SolutionCreateRequest request);

  /** 작성자 본인이 풀이의 수정 가능 필드를 전체 교체한다. */
  SolutionDetailResponse updateSolution(
      String editorId, UUID solutionId, SolutionUpdateRequest request);

  /** 작성자 본인의 풀이를 즉시 숨기고 5분 뒤 물리 삭제 대상으로 예약한다. */
  void deleteSolution(String deleterId, UUID solutionId);

  /** 삭제 예약 후 5분 이내인 작성자 본인의 풀이를 복구한다. */
  void restoreSolution(String restorerId, UUID solutionId);

  /**
   * 풀이 목록을 조회한다. userId가 있으면 그 계정의 풀이를, 없고 problemId만 있으면 그 문제의
   * 전체 풀이를, 둘 다 없으면 전체 풀이를 조회한다. 어떤 경우든 다른 사람의 임시 저장 풀이는
   * 제외된다.
   *
   * @param viewerId  인증된 조회자 ID (본인 임시 저장 풀이 노출 판단에 사용)
   * @param userId    조회할 대상 계정 ID (선택, 없으면 null)
   * @param problemId 조회할 문제 ID (선택, 없으면 null)
   * @return 조회된 풀이 목록
   */
  SolutionListResponse getSolutions(
      String viewerId, String userId, UUID problemId, int page, int size);

  /**
   * 풀이 상세 정보를 조회한다. 다른 사람의 임시 저장 풀이는 조회할 수 없다 (404).
   *
   * @param viewerId   인증된 조회자 ID
   * @param solutionId 조회할 풀이 ID
   * @return 풀이 상세 정보
   */
  SolutionDetailResponse getSolutionDetail(String viewerId, UUID solutionId);
}
