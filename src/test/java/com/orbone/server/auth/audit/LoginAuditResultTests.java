package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoginAuditResultTests {

  @ParameterizedTest
  @CsvSource({
    "200, SUCCESS",
    "400, REJECTED_REQUEST",
    "401, REJECTED_CREDENTIALS",
    "403, REJECTED_REQUEST",
    "429, REJECTED_RATE_LIMIT",
    "500, SERVER_ERROR"
  })
  void mapsHttpStatusToAuditResult(int status, LoginAuditResult expected) {
    assertThat(LoginAuditResult.fromStatus(status)).isEqualTo(expected);
  }
}
