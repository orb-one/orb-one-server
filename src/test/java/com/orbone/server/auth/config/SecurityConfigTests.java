package com.orbone.server.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
        .andExpect(header().exists("X-Request-Id"))
        .andExpect(jsonPath("$.requestId").isNotEmpty())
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
        .andExpect(jsonPath("$.nickname").value("orbone-user"))
        .andExpect(jsonPath("$.role").value("USER"));
  }

  @Test
  void optionsRequestIsAllowedWithoutAccessToken() throws Exception {
    mockMvc
        .perform(
            options("/users/me")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600"));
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
                                  "nickname": "",
                                  "captchaToken": ""
                                }
                                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
        .andExpect(jsonPath("$.fieldErrors.length()").value(3))
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void registerRejectsNicknameLongerThanFiftyCharacters() throws Exception {
    String nickname = "a".repeat(51);

    mockMvc
        .perform(
            post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "test@example.com",
                      "password": "password123!",
                      "nickname": "%s",
                      "captchaToken": "captcha-token"
                    }
                    """
                        .formatted(nickname)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
        .andExpect(jsonPath("$.fieldErrors[0].field").value("nickname"))
        .andExpect(jsonPath("$.fieldErrors[0].reason").value("INVALID_LENGTH"));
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
  void nicknameChangeRequiresAccessToken() throws Exception {
    mockMvc
        .perform(
            patch("/users/me")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"updated-user\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void nicknameChangeWithValidAccessTokenReturnsUpdatedMockUser() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"updated-user\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("550e8400-e29b-41d4-a716-446655440000"))
        .andExpect(jsonPath("$.email").value("user@example.com"))
        .andExpect(jsonPath("$.nickname").value("updated-user"))
        .andExpect(jsonPath("$.role").value("USER"));
  }

  @Test
  void nicknameChangeWithInvalidRequestReturnsBadRequest() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
        .andExpect(jsonPath("$.fieldErrors[0].field").value("nickname"));
  }

  @Test
  void accountDeletionRequiresAccessToken() throws Exception {
    mockMvc
        .perform(delete("/users/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void accountDeletionWithValidMockAccessTokenClearsCookies() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(delete("/users/me").cookie(new Cookie("access_token", accessToken)))
        .andExpect(status().isNoContent())
        .andExpect(
            result ->
                assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE)).hasSize(2));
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
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
        .andExpect(jsonPath("$.fieldErrors.length()").value(2));
  }

  @Test
  void malformedJsonReturnsStructuredBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"test@example.com\""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
  }

  @Test
  void invalidPathVariableReturnsStructuredBadRequest() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(get("/groups/not-a-uuid").cookie(new Cookie("access_token", accessToken)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PATH_VARIABLE"))
        .andExpect(jsonPath("$.fieldErrors[0].field").value("groupId"))
        .andExpect(jsonPath("$.fieldErrors[0].reason").value("INVALID_FORMAT"));
  }

  @Test
  void groupJoinUsesAuthenticatedPrincipalInsteadOfRequestBodyUserId() throws Exception {
    String userId = "00000000-0000-0000-0000-000000000002";
    String accessToken = jwtProvider.createAccessToken(userId);
    String groupId = "00000000-0000-0000-0000-000000000003";

    mockMvc
        .perform(
            post("/groups/{groupId}/members", groupId)
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"00000000-0000-0000-0000-000000000099\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value(userId));
  }

  @Test
  void groupCreationUsesAuthenticatedPrincipalInsteadOfRequestBodyOwnerId() throws Exception {
    String userId = "00000000-0000-0000-0000-000000000004";
    String accessToken = jwtProvider.createAccessToken(userId);

    mockMvc
        .perform(
            post("/groups")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"principal-group\",\"ownerId\":\"00000000-0000-0000-0000-000000000099\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.ownerId").value(userId));
  }

  @Test
  void unsupportedContentTypeReturnsStructuredBadRequest() throws Exception {
    mockMvc
        .perform(post("/auth/register").contentType(MediaType.TEXT_PLAIN).content("not-json"))
        .andExpect(status().isUnsupportedMediaType())
        .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
  }

  @Test
  void unsupportedMethodReturnsStructuredMethodNotAllowed() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(post("/users/me").cookie(new Cookie("access_token", accessToken)))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
        .andExpect(
            result ->
                assertThat(result.getResponse().getHeader(HttpHeaders.ALLOW))
                    .contains("GET")
                    .contains("DELETE"));
  }
}
