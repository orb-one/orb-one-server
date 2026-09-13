package com.orbone.server.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.captcha.CaptchaInvalidException;
import com.orbone.server.auth.captcha.CaptchaVerifier;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AuthCaptchaIntegrationTests {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private CaptchaVerifier captchaVerifier;

  @Test
  void loginVerifiesCaptchaWithLoginAction() throws Exception {
    mockMvc
        .perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody()))
        .andExpect(status().isOk());

    verify(captchaVerifier).verify(eq("captcha-token"), eq("login"), any(HttpServletRequest.class));
  }

  @Test
  void registerVerifiesCaptchaWithRegisterAction() throws Exception {
    mockMvc
        .perform(
            post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerBody()))
        .andExpect(status().isCreated());

    verify(captchaVerifier)
        .verify(eq("captcha-token"), eq("register"), any(HttpServletRequest.class));
  }

  @Test
  void invalidCaptchaReturnsCaptchaInvalid() throws Exception {
    doThrow(new CaptchaInvalidException())
        .when(captchaVerifier)
        .verify(eq("captcha-token"), eq("login"), any(HttpServletRequest.class));

    mockMvc
        .perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("CAPTCHA_INVALID"));
  }

  @Test
  void missingCaptchaTokenIsRejectedBeforeAuthentication() throws Exception {
    doThrow(new CaptchaInvalidException())
        .when(captchaVerifier)
        .verify(isNull(), eq("login"), any(HttpServletRequest.class));

    mockMvc
        .perform(
            post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@example.com\",\"password\":\"password123!\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("CAPTCHA_INVALID"));
  }

  @Test
  void registerWithoutCaptchaTokenReturnsCaptchaInvalid() throws Exception {
    doThrow(new CaptchaInvalidException())
        .when(captchaVerifier)
        .verify(isNull(), eq("register"), any(HttpServletRequest.class));

    mockMvc
        .perform(
            post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"email\":\"test@example.com\",\"password\":\"password123!\",\"nickname\":\"tester\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("CAPTCHA_INVALID"));
  }

  private String loginBody() {
    return """
        {
          "email": "test@example.com",
          "password": "password123!",
          "captchaToken": "captcha-token"
        }
        """;
  }

  private String registerBody() {
    return """
        {
          "email": "test@example.com",
          "password": "password123!",
          "nickname": "tester",
          "captchaToken": "captcha-token"
        }
        """;
  }
}
