package com.orbone.server.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.OrbOneApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.web.SecurityFilterChain;

class NonWebSecurityConfigurationTests {

  @Test
  void excludesServletSecurityConfigurationFromNonWebMigrationMode() {
    try (ConfigurableApplicationContext context =
        new SpringApplicationBuilder(OrbOneApplication.class)
            .web(WebApplicationType.NONE)
            .profiles("mock")
            .properties("spring.main.banner-mode=off")
            .run()) {
      assertThat(context.getBeansOfType(SecurityFilterChain.class)).isEmpty();
    }
  }
}
