package com.orbone.server.group.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class GroupAuditConfigurationTests {

  private final ApplicationContextRunner contextRunner =
      new ApplicationContextRunner()
          .withUserConfiguration(GroupAuditLogger.class, GroupAuditFilter.class);

  @Test
  void disabledByDefault() {
    contextRunner.run(context -> assertThat(context).doesNotHaveBean(GroupAuditFilter.class));
  }

  @Test
  void enabledByConfiguration() {
    contextRunner
        .withPropertyValues("app.group.audit.enabled=true")
        .run(context -> assertThat(context).hasSingleBean(GroupAuditFilter.class));
  }
}
