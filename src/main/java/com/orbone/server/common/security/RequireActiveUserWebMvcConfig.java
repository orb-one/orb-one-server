package com.orbone.server.common.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RequireActiveUserWebMvcConfig implements WebMvcConfigurer {

  private final RequireActiveUserInterceptor requireActiveUserInterceptor;
  private final RequireAdminInterceptor requireAdminInterceptor;

  public RequireActiveUserWebMvcConfig(
      RequireActiveUserInterceptor requireActiveUserInterceptor,
      RequireAdminInterceptor requireAdminInterceptor) {
    this.requireActiveUserInterceptor = requireActiveUserInterceptor;
    this.requireAdminInterceptor = requireAdminInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(requireActiveUserInterceptor);
    registry.addInterceptor(requireAdminInterceptor);
  }
}
