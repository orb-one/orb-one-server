package com.orbone.server.auth.jwt;

import com.orbone.server.auth.audit.AccessTokenAuditMarker;
import com.orbone.server.auth.cookie.AuthCookieService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtFilter extends OncePerRequestFilter {

  private final JwtProvider jwtProvider;
  private final AuthCookieService authCookieService;

  public JwtFilter(JwtProvider jwtProvider, AuthCookieService authCookieService) {
    this.jwtProvider = jwtProvider;
    this.authCookieService = authCookieService;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    String token = authCookieService.getAccessToken(request);
    if (StringUtils.hasText(token)) {
      JwtValidationResult validation = jwtProvider.validateAccessToken(token);
      if (!validation.isValid()) {
        AccessTokenAuditMarker.mark(request, validation.failureReason());
      } else if (SecurityContextHolder.getContext().getAuthentication() == null) {
        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(validation.claims().subject(), null, List.of());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
      }
    }

    filterChain.doFilter(request, response);
  }
}
