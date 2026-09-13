package com.orbone.server.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "로그인 요청")
public class LoginRequest {

  @NotBlank
  @Email
  @Schema(description = "로그인 식별자로 사용하는 이메일", example = "user@example.com")
  private String email;

  @NotBlank
  @Schema(description = "비밀번호", example = "password123!")
  private String password;

  @NotBlank
  @Size(max = 2048)
  @Schema(description = "Cloudflare Turnstile 토큰")
  private String captchaToken;

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getCaptchaToken() {
    return captchaToken;
  }

  public void setCaptchaToken(String captchaToken) {
    this.captchaToken = captchaToken;
  }
}
