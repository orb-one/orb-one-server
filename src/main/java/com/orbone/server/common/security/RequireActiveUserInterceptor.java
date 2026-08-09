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
public class RequireActiveUserInterceptor implements HandlerInterceptor {

  private final ObjectProvider<UserAccountRepository> userAccountRepositoryProvider;
  private final ObjectMapper objectMapper;

  public RequireActiveUserInterceptor(
      ObjectProvider<UserAccountRepository> userAccountRepositoryProvider,
      ObjectMapper objectMapper) {
    this.userAccountRepositoryProvider = userAccountRepositoryProvider;
    this.objectMapper = objectMapper;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {
    if (!requiresActiveUser(handler)) {
      return true;
    }

    UserAccountRepository userAccountRepository = userAccountRepositoryProvider.getIfAvailable();
    if (userAccountRepository == null) {
      return true;
    }

    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    if (!(principal instanceof String userId) || !userAccountRepository.existsById(userId)) {
      writeUnauthenticatedResponse(response);
      return false;
    }

    return true;
  }

  private boolean requiresActiveUser(Object handler) {
    if (!(handler instanceof HandlerMethod handlerMethod)) {
      return false;
    }

    return handlerMethod.hasMethodAnnotation(RequireActiveUser.class)
        || handlerMethod.getBeanType().isAnnotationPresent(RequireActiveUser.class);
  }

  private void writeUnauthenticatedResponse(HttpServletResponse response) throws Exception {
    ErrorCode errorCode = ErrorCode.UNAUTHENTICATED;
    response.setStatus(errorCode.status().value());
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(response.getWriter(), ErrorResponse.from(errorCode));
  }
}
