package com.orbone.server.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

class RateLimitPropertiesValidationTests {

  private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
  private static final Validator VALIDATOR = FACTORY.getValidator();

  @AfterAll
  static void closeValidatorFactory() {
    FACTORY.close();
  }

  @Test
  void validNestedPropertiesPassValidation() {
    assertThat(VALIDATOR.validate(RateLimitTestProperties.withLimit(10))).isEmpty();
  }

  @Test
  void invalidWindowStillFailsCascadedValidation() {
    var policy = new RateLimitProperties.Policy(List.of(new RateLimitProperties.Window(0, null)));
    assertThat(VALIDATOR.validate(policy))
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsExactlyInAnyOrder("limits[0].maximumRequests", "limits[0].duration");
  }

  @Test
  void emptyPolicyStillFailsValidation() {
    assertThat(VALIDATOR.validate(new RateLimitProperties.Policy(List.of())))
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsExactly("limits");
  }

  @Test
  void validPolicyPassesValidation() {
    var policy =
        new RateLimitProperties.Policy(
            List.of(new RateLimitProperties.Window(1, Duration.ofMinutes(1))));
    assertThat(VALIDATOR.validate(policy)).isEmpty();
  }
}
