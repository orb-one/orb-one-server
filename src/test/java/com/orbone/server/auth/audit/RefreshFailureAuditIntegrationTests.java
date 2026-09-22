package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.ratelimit.AuthRateLimitService;
import com.orbone.server.auth.service.InvalidRefreshTokenException;
import com.orbone.server.auth.service.RefreshFailureReason;
import com.orbone.server.auth.service.TokenRefreshService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "app.auth.audit.events.enabled=true")
@AutoConfigureMockMvc
class RefreshFailureAuditIntegrationTests {

  @Autowired private MockMvc mockMvc;
  @MockitoBean private TokenRefreshService tokenRefreshService;
  @MockitoBean private AuthRateLimitService authRateLimitService;
  @MockitoBean private AccountAuditLogger auditLogger;

  @Test
  void reusedTokenIsDistinguishedInAuditLogButNotInApiResponse() throws Exception {
    when(tokenRefreshService.refresh("old-token"))
        .thenThrow(new InvalidRefreshTokenException(RefreshFailureReason.REUSED));

    MvcResult response =
        mockMvc
            .perform(
                post("/auth/refresh")
                    .servletPath("/auth/refresh")
                    .cookie(new Cookie("refresh_token", "old-token")))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"))
            .andReturn();

    ArgumentCaptor<AccountAuditEvent> captor = ArgumentCaptor.forClass(AccountAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    assertThat(captor.getValue().action()).isEqualTo(AccountAuditAction.REFRESH);
    assertThat(captor.getValue().refreshFailureReason()).isEqualTo(RefreshFailureReason.REUSED);
    assertThat(captor.getValue().requestId())
        .isEqualTo(response.getResponse().getHeader("X-Request-Id"));
  }
}
