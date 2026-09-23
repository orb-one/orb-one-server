package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.AccessTokenFailureReason;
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
class AccessTokenAuditIntegrationTests {

  @Autowired private MockMvc mockMvc;
  @MockitoBean private AccessTokenAuditLogger auditLogger;

  @Test
  void malformedAccessTokenIsAuditedWithoutChangingUnauthorizedResponse() throws Exception {
    MvcResult response =
        mockMvc
            .perform(get("/users/me").cookie(new Cookie("access_token", "not-a-jwt")))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
            .andReturn();

    ArgumentCaptor<AccessTokenAuditEvent> captor =
        ArgumentCaptor.forClass(AccessTokenAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    assertThat(captor.getValue().reason()).isEqualTo(AccessTokenFailureReason.MALFORMED);
    assertThat(captor.getValue().status()).isEqualTo(401);
    assertThat(captor.getValue().requestId())
        .isEqualTo(response.getResponse().getHeader("X-Request-Id"));
  }

  @Test
  void missingAccessTokenIsNotAuditedAsInvalid() throws Exception {
    mockMvc.perform(get("/users/me")).andExpect(status().isUnauthorized());

    verifyNoInteractions(auditLogger);
  }
}
