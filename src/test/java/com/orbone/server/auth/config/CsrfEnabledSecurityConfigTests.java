package com.orbone.server.auth.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.security.csrf.enabled=true")
@AutoConfigureMockMvc
class CsrfEnabledSecurityConfigTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @Test
  void unsafeRequestWithoutCsrfTokenIsForbiddenWhenEnabled() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"updated-user\"}"))
        .andExpect(status().isForbidden());
  }
}
