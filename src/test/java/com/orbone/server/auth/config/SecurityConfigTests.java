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

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "app.security.csrf.enabled=true")
@AutoConfigureMockMvc
class SecurityConfigTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @Autowired private ObjectMapper objectMapper;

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
  void optionsRequestFromDisallowedOriginIsRejected() throws Exception {
    mockMvc
        .perform(
            options("/users/me")
                .header(HttpHeaders.ORIGIN, "https://untrusted.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH"))
        .andExpect(status().isForbidden())
        .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
  }

  @Test
  void registerRequestIsAllowedWithoutAccessTokenAndValidated() throws Exception {
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/auth/register")
                .cookie(csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {
                                  "email": "",
                                  "password": "",
                                  "nickname": ""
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
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/auth/register")
                .cookie(csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "test@example.com",
                      "password": "password123!",
                      "nickname": "%s"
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
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            patch("/users/me/password")
                .cookie(csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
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
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"updated-user\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void nicknameChangeWithValidAccessTokenReturnsUpdatedMockUser() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"updated-user\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("550e8400-e29b-41d4-a716-446655440000"))
        .andExpect(jsonPath("$.email").value("user@example.com"))
        .andExpect(jsonPath("$.nickname").value("updated-user"));
  }

  @Test
  void nicknameChangeWithInvalidRequestReturnsBadRequest() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
        .andExpect(jsonPath("$.fieldErrors[0].field").value("nickname"));
  }

  @Test
  void accountDeletionRequiresAccessToken() throws Exception {
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            delete("/users/me")
                .cookie(csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void accountDeletionWithValidMockAccessTokenClearsCookies() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            delete("/users/me")
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token()))
        .andExpect(status().isNoContent())
        .andExpect(
            result ->
                assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                    .hasSize(3)
                    .anySatisfy(
                        cookie ->
                            assertThat(cookie).contains("XSRF-TOKEN=").contains("Max-Age=0")));
  }

  @Test
  void passwordChangeWithValidAccessTokenReturnsSuccess() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            patch("/users/me/password")
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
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
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            patch("/users/me/password")
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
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
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/auth/register")
                .cookie(csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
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
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/groups/{groupId}/members", groupId)
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"00000000-0000-0000-0000-000000000099\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value(userId));
  }

  @Test
  void groupCreationUsesAuthenticatedPrincipalInsteadOfRequestBodyOwnerId() throws Exception {
    String userId = "00000000-0000-0000-0000-000000000004";
    String accessToken = jwtProvider.createAccessToken(userId);
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/groups")
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"principal-group\",\"ownerId\":\"00000000-0000-0000-0000-000000000099\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.ownerId").value(userId));
  }

  @Test
  void unsupportedContentTypeReturnsStructuredBadRequest() throws Exception {
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/auth/register")
                .cookie(csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token())
                .contentType(MediaType.TEXT_PLAIN)
                .content("not-json"))
        .andExpect(status().isUnsupportedMediaType())
        .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
  }

  @Test
  void unsupportedMethodReturnsStructuredMethodNotAllowed() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/users/me")
                .cookie(new Cookie("access_token", accessToken), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token()))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
        .andExpect(
            result ->
                assertThat(result.getResponse().getHeader(HttpHeaders.ALLOW))
                    .contains("GET")
                    .contains("DELETE"));
  }

  @Test
  void csrfEndpointIssuesCookieAndReturnsHeaderName() throws Exception {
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

  @Test
  void unsafeRequestWithoutCsrfTokenIsForbidden() throws Exception {
    String accessToken = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    mockMvc
        .perform(
            patch("/users/me")
                .cookie(new Cookie("access_token", accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"updated-user\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void refreshRequiresCsrfToken() throws Exception {
    mockMvc
        .perform(post("/auth/refresh").cookie(new Cookie("refresh_token", "mock-refresh-token")))
        .andExpect(status().isForbidden());
  }

  @Test
  void refreshAcceptsTokenIssuedByCsrfEndpoint() throws Exception {
    CsrfTokenFixture csrfToken = csrfToken();

    mockMvc
        .perform(
            post("/auth/refresh")
                .cookie(new Cookie("refresh_token", "mock-refresh-token"), csrfToken.cookie())
                .header("X-XSRF-TOKEN", csrfToken.token()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Token refreshed"));
  }

  private CsrfTokenFixture csrfToken() throws Exception {
    MvcResult result = mockMvc.perform(get("/auth/csrf")).andExpect(status().isOk()).andReturn();
    Cookie csrfCookie = result.getResponse().getCookie("XSRF-TOKEN");
    assertThat(csrfCookie).isNotNull();
    String token =
        objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    return new CsrfTokenFixture(csrfCookie, token);
  }

  private record CsrfTokenFixture(Cookie cookie, String token) {}
}
