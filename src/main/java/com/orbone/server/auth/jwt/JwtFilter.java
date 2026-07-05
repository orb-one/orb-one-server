package com.orbone.server.auth.jwt;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
 * 헤더를 읽어서
	토큰 존재 여부 확인
	토큰 검증
	사용자 정보 추출
	Spring Security에 로그인 상태 등록
	을 하기위해
 */
@Component
public class JwtFilter extends OncePerRequestFilter {
	
	private final JwtProvider jwtProvider;
	
	public JwtFilter(JwtProvider jwtProvider) {
		this.jwtProvider = jwtProvider;
	}
	
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {
    	
    	
    	String authorization =
                request.getHeader("Authorization");
    	
    	if (authorization != null
    	        && authorization.startsWith("Bearer ")) {

    	    String token = authorization.substring(7);
    	    
    	    if (jwtProvider.validateToken(token)) {
    	    	System.out.println("JwtFilter 실행");
    	    	
    	    	String subject = jwtProvider.getSubject(token);

    	    	System.out.println(subject);
    	    }

    	}

        filterChain.doFilter(request, response);
    }
    
}
