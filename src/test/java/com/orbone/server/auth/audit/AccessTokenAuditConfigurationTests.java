package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AccessTokenAuditConfigurationTests {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withUserConfiguration(AccessTokenAuditLogger.class, AccessTokenAuditFilter.class);

  @Test
  void disabledByDefault() {
    contextRunner.run(context -> assertThat(context).doesNotHaveBean(AccessTokenAuditFilter.class));
  }

  @Test
  void enabledWithAccountAndTokenAuditSwitch() {
    contextRunner
        .withPropertyValues("app.auth.audit.events.enabled=true")
        .run(context -> assertThat(context).hasSingleBean(AccessTokenAuditFilter.class));
  }
}
