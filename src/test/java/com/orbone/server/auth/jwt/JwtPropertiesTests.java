package com.orbone.server.auth.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class JwtPropertiesTests {

    private static final String VALID_SECRET =
            "test-jwt-secret-key-must-be-at-least-32-bytes";

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(
                            ValidationAutoConfiguration.class))
                    .withUserConfiguration(JwtConfig.class);

    @Test
    void acceptsValidJwtSecret() {
        contextRunner
                .withPropertyValues("app.auth.jwt.secret=" + VALID_SECRET)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(JwtProperties.class)
                            .getSecret())
                            .isEqualTo(VALID_SECRET);
                });
    }

    @Test
    void rejectsBlankJwtSecret() {
        contextRunner
                .withPropertyValues("app.auth.jwt.secret=")
                .run(context -> {
                    assertThat(context).hasFailed();
                    Throwable rootCause =
                            rootCause(context.getStartupFailure());
                    assertThat(rootCause)
                            .isInstanceOf(BindValidationException.class);
                    assertThat(rootCause.getMessage()).contains("secret");
                });
    }

    @Test
    void rejectsShortJwtSecret() {
        contextRunner
                .withPropertyValues("app.auth.jwt.secret=short-secret")
                .run(context -> {
                    assertThat(context).hasFailed();
                    Throwable rootCause =
                            rootCause(context.getStartupFailure());
                    assertThat(rootCause)
                            .isInstanceOf(BindValidationException.class);
                    assertThat(rootCause.getMessage()).contains("secret");
                });
    }

    private static Throwable rootCause(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
