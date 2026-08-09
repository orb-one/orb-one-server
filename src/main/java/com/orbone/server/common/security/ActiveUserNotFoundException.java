package com.orbone.server.common.security;

/**
 * JWT에는 유효한 사용자 ID가 있지만 해당 사용자가 더 이상 존재하지 않을 때 발생한다.
 *
 * <p>HTTP 요청에서는 {@link RequireActiveUserInterceptor}가 먼저 이 상태를 차단한다. 컨트롤러의 조회
 * 시점에도 동일한 상황을 방어하기 위해 사용한다.</p>
 */
public class ActiveUserNotFoundException extends RuntimeException {}
