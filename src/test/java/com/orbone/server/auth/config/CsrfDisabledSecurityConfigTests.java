package com.orbone.server.auth.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CsrfDisabledSecurityConfigTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @Test
  void unsafeRequestWithoutCsrfTokenIsAllowedByDefault() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"updated-user\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nickname").value("updated-user"));
  }

  @Test
  void csrfEndpointRemainsAvailableWhenEnforcementIsDisabled() throws Exception {
    mockMvc
        .perform(get("/auth/csrf"))
        .andExpect(status().isOk())
        .andExpect(
            header()
                .string(
                    HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("XSRF-TOKEN=")))
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"));
  }
}
