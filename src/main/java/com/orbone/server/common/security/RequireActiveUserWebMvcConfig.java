package com.orbone.server.common.security;

import com.orbone.server.common.ratelimit.ApiRateLimitInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RequireActiveUserWebMvcConfig implements WebMvcConfigurer {

  private final RequireActiveUserInterceptor requireActiveUserInterceptor;
  private final RequireAdminInterceptor requireAdminInterceptor;
  private final ApiRateLimitInterceptor apiRateLimitInterceptor;

  public RequireActiveUserWebMvcConfig(
      RequireActiveUserInterceptor requireActiveUserInterceptor,
      RequireAdminInterceptor requireAdminInterceptor,
      ApiRateLimitInterceptor apiRateLimitInterceptor) {
    this.requireActiveUserInterceptor = requireActiveUserInterceptor;
    this.requireAdminInterceptor = requireAdminInterceptor;
    this.apiRateLimitInterceptor = apiRateLimitInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(requireActiveUserInterceptor).order(0);
    registry.addInterceptor(requireAdminInterceptor).order(1);
    registry
        .addInterceptor(apiRateLimitInterceptor)
        .addPathPatterns("/users/**", "/groups", "/groups/**", "/solutions", "/solutions/**")
        .order(2);
  }
}
