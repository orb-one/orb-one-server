package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.orbone.server.common.ratelimit.ClientIpResolver;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class LoginAuditConfigurationTests {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withUserConfiguration(
              LoginAuditConfiguration.class, LoginAuditLogger.class, LoginAttemptAuditFilter.class)
          .withBean(ClientIpResolver.class, () -> mock(ClientIpResolver.class));

  @Test
  void doesNotRegisterLoginAuditFilterByDefault() {
    contextRunner.run(
        context -> assertThat(context).doesNotHaveBean(LoginAttemptAuditFilter.class));
  }

  @Test
  void registersLoginAuditFilterWhenEnabled() {
    contextRunner
        .withPropertyValues(
            "app.auth.audit.login.enabled=true", "app.auth.audit.login.include-client-ip=true")
        .run(
            context -> {
              assertThat(context).hasSingleBean(LoginAttemptAuditFilter.class);
              assertThat(context.getBean(LoginAuditProperties.class).includeClientIp()).isTrue();
            });
  }
}
