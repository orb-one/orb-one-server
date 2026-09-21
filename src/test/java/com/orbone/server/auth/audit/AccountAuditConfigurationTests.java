package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AccountAuditConfigurationTests {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withUserConfiguration(AccountAuditLogger.class, AccountAuditFilter.class);

  @Test
  void disabledByDefault() {
    contextRunner.run(context -> assertThat(context).doesNotHaveBean(AccountAuditFilter.class));
  }

  @Test
  void enabledByConfiguration() {
    contextRunner
        .withPropertyValues("app.auth.audit.events.enabled=true")
        .run(context -> assertThat(context).hasSingleBean(AccountAuditFilter.class));
  }
}
