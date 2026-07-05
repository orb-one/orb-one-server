package com.orbone.server.auth.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import com.orbone.server.auth.jwt.JwtProvider;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtProvider jwtProvider;

    @Test
    void protectedEndpointWithoutAccessTokenReturnsUnauthorizedJson()
            throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("인증이 필요합니다."));
    }

    @Test
    void protectedEndpointWithInvalidAccessTokenReturnsUnauthorizedJson()
            throws Exception {
        mockMvc.perform(get("/users/me")
                        .cookie(new Cookie(
                                "access_token",
                                "invalid-access-token")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("인증이 필요합니다."));
    }

    @Test
    void protectedEndpointWithValidAccessTokenReachesController()
            throws Exception {
        String accessToken = jwtProvider.createAccessToken(
                "00000000-0000-0000-0000-000000000001");

        mockMvc.perform(get("/users/me")
                        .cookie(new Cookie("access_token", accessToken)))
                .andExpect(status().isNotImplemented());
    }

    @Test
    void optionsRequestIsAllowedWithoutAccessToken() throws Exception {
        mockMvc.perform(options("/users/me")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(
                                HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                "GET"))
                .andExpect(status().isOk());
    }
}
