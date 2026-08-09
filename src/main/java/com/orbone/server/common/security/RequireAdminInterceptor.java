package com.orbone.server.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RequireAdminInterceptor implements HandlerInterceptor {

  private final ObjectProvider<UserAccountRepository> userAccountRepositoryProvider;
  private final ObjectMapper objectMapper;

  public RequireAdminInterceptor(
      ObjectProvider<UserAccountRepository> userAccountRepositoryProvider,
      ObjectMapper objectMapper) {
    this.userAccountRepositoryProvider = userAccountRepositoryProvider;
    this.objectMapper = objectMapper;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {
    if (!requiresAdmin(handler)) {
      return true;
    }

    UserAccountRepository userAccountRepository = userAccountRepositoryProvider.getIfAvailable();
    if (userAccountRepository == null) {
      writeResponse(response, ErrorCode.FORBIDDEN);
      return false;
    }

    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    if (!(principal instanceof String userId)) {
      writeResponse(response, ErrorCode.UNAUTHENTICATED);
      return false;
    }

    var userAccount = userAccountRepository.findById(userId);
    if (userAccount.isEmpty()) {
      writeResponse(response, ErrorCode.UNAUTHENTICATED);
      return false;
    }
    if (!userAccount.get().isAdmin()) {
      writeResponse(response, ErrorCode.FORBIDDEN);
      return false;
    }
    return true;
  }

  private boolean requiresAdmin(Object handler) {
    if (!(handler instanceof HandlerMethod handlerMethod)) {
      return false;
    }
    return handlerMethod.hasMethodAnnotation(RequireAdmin.class)
        || handlerMethod.getBeanType().isAnnotationPresent(RequireAdmin.class);
  }

  private void writeResponse(HttpServletResponse response, ErrorCode errorCode) throws Exception {
    response.setStatus(errorCode.status().value());
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(response.getWriter(), ErrorResponse.from(errorCode));
  }
}
