package com.orbone.server.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import com.orbone.server.auth.audit.AccessTokenAuditLogger;
import com.orbone.server.auth.audit.AccountAuditLogger;
import com.orbone.server.auth.audit.LoginAuditLogger;
import com.orbone.server.group.audit.GroupAuditLogger;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

@SpringBootTest
class SecurityAuditLoggingIntegrationTests {

  @Autowired private Environment environment;

  @Test
  void routesEverySecurityAuditLoggerToConsoleAndRollingFile() {
    List<Class<?>> auditLoggers =
        List.of(
            LoginAuditLogger.class,
            AccountAuditLogger.class,
            AccessTokenAuditLogger.class,
            GroupAuditLogger.class,
            AbuseAuditLogger.class);

    for (Class<?> auditLogger : auditLoggers) {
      Logger logger = (Logger) LoggerFactory.getLogger(auditLogger);
      assertThat(logger.isAdditive()).isFalse();
      assertThat(logger.getAppender("CONSOLE")).isNotNull();
      assertThat(logger.getAppender("SECURITY_AUDIT")).isNotNull();
    }
  }

  @Test
  void startsConfiguredSizeAndTimeRollingPolicy() {
    Logger logger = (Logger) LoggerFactory.getLogger(LoginAuditLogger.class);
    Appender<?> appender = logger.getAppender("SECURITY_AUDIT");

    assertThat(appender).isInstanceOf(RollingFileAppender.class);
    RollingFileAppender<?> rollingFileAppender = (RollingFileAppender<?>) appender;
    assertThat(rollingFileAppender.isStarted()).isTrue();
    assertThat(rollingFileAppender.getRollingPolicy())
        .isInstanceOf(SizeAndTimeBasedRollingPolicy.class);

    SizeAndTimeBasedRollingPolicy<?> rollingPolicy =
        (SizeAndTimeBasedRollingPolicy<?>) rollingFileAppender.getRollingPolicy();
    assertThat(rollingPolicy.isStarted()).isTrue();
    assertThat(rollingPolicy.getMaxHistory()).isEqualTo(14);
    assertThat(environment.getProperty("app.audit.file.max-file-size")).isEqualTo("20MB");
    assertThat(environment.getProperty("app.audit.file.total-size-cap")).isEqualTo("256MB");
  }
}
