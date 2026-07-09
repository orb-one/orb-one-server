package com.orbone.server.common.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RequireActiveUserWebMvcConfig implements WebMvcConfigurer {

  private final RequireActiveUserInterceptor requireActiveUserInterceptor;

  public RequireActiveUserWebMvcConfig(RequireActiveUserInterceptor requireActiveUserInterceptor) {
    this.requireActiveUserInterceptor = requireActiveUserInterceptor;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(requireActiveUserInterceptor);
  }
}
