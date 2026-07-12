package com.orbone.server.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @Test
  void protectedEndpointWithoutAccessTokenReturnsUnauthorizedJson() throws Exception {
    mockMvc
        .perform(get("/users/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."))
        .andExpect(
            result ->
                assertThat(result.getResponse().getCharacterEncoding())
                    .isEqualTo(StandardCharsets.UTF_8.name()));
  }

  @Test
  void protectedEndpointWithInvalidAccessTokenReturnsUnauthorizedJson() throws Exception {
    mockMvc
        .perform(get("/users/me").cookie(new Cookie("access_token", "invalid-access-token")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.message").value("인증이 필요합니다."));
  }

  @Test
  void userMeWithValidAccessTokenReturnsMockUser() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(get("/users/me").cookie(new Cookie("access_token", accessToken)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("550e8400-e29b-41d4-a716-446655440000"))
        .andExpect(jsonPath("$.email").value("user@example.com"))
        .andExpect(jsonPath("$.nickname").value("orbone-user"));
  }

  @Test
  void optionsRequestIsAllowedWithoutAccessToken() throws Exception {
    mockMvc
        .perform(
            options("/users/me")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
        .andExpect(status().isOk());
  }

  @Test
  void registerRequestIsAllowedWithoutAccessTokenAndValidated() throws Exception {
    mockMvc
        .perform(
            post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {
                                  "email": "",
                                  "password": "",
                                  "nickname": ""
                                }
                                """))
        .andExpect(status().isBadRequest());
  }

  @Test
  void passwordChangeRequiresAccessToken() throws Exception {
    mockMvc
        .perform(
            patch("/users/me/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "currentPassword": "old-password123!",
                      "newPassword": "new-password123!"
                    }
                    """))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void passwordChangeWithValidAccessTokenReturnsSuccess() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(
            patch("/users/me/password")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "currentPassword": "old-password123!",
                      "newPassword": "new-password123!"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Password changed successfully"));
  }

  @Test
  void passwordChangeWithInvalidRequestReturnsBadRequest() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(
            patch("/users/me/password")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "currentPassword": "",
                      "newPassword": "short"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }
}
