package com.orbone.server.common.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RequireActiveUserWebMvcConfig implements WebMvcConfigurer {

  private final RequireActiveUserInterceptor requireActiveUserInterceptor;
  private final SolutionRateLimitInterceptor solutionRateLimitInterceptor;

  public RequireActiveUserWebMvcConfig(
      RequireActiveUserInterceptor requireActiveUserInterceptor,
      SolutionRateLimitInterceptor solutionRateLimitInterceptor) {
    this.requireActiveUserInterceptor = requireActiveUserInterceptor;
    this.solutionRateLimitInterceptor = solutionRateLimitInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(requireActiveUserInterceptor).order(0);
    registry
        .addInterceptor(solutionRateLimitInterceptor)
        .addPathPatterns("/solutions", "/solutions/**")
        .order(1);
  }
}
