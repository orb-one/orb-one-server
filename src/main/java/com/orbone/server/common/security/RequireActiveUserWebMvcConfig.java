package com.orbone.server.common.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RequireActiveUserWebMvcConfig implements WebMvcConfigurer {

  private final RequireActiveUserInterceptor requireActiveUserInterceptor;
  private final RequireAdminInterceptor requireAdminInterceptor;
  private final SolutionRateLimitInterceptor solutionRateLimitInterceptor;

  public RequireActiveUserWebMvcConfig(
      RequireActiveUserInterceptor requireActiveUserInterceptor,
      RequireAdminInterceptor requireAdminInterceptor,
      SolutionRateLimitInterceptor solutionRateLimitInterceptor) {
    this.requireActiveUserInterceptor = requireActiveUserInterceptor;
    this.requireAdminInterceptor = requireAdminInterceptor;
    this.solutionRateLimitInterceptor = solutionRateLimitInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(requireActiveUserInterceptor).order(0);
    registry.addInterceptor(requireAdminInterceptor).order(1);
    registry
        .addInterceptor(solutionRateLimitInterceptor)
        .addPathPatterns("/solutions", "/solutions/**")
        .order(2);
  }
}
