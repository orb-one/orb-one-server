package com.orbone.server.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AbuseAuditConfigurationTests {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withUserConfiguration(AbuseAuditLogger.class, AbuseAuditFilter.class);

  @Test
  void disabledByDefault() {
    contextRunner.run(context -> assertThat(context).doesNotHaveBean(AbuseAuditFilter.class));
  }

  @Test
  void enabledByConfiguration() {
    contextRunner
        .withPropertyValues("app.audit.abuse.enabled=true")
        .run(context -> assertThat(context).hasSingleBean(AbuseAuditFilter.class));
  }
}
