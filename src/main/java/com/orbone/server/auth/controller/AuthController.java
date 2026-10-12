package com.orbone.server.auth.controller;

import com.orbone.server.auth.captcha.CaptchaVerifier;
import com.orbone.server.auth.cookie.AuthCookieService;
import com.orbone.server.auth.dto.CsrfTokenResponse;
import com.orbone.server.auth.dto.LoginRequest;
import com.orbone.server.auth.dto.MessageResponse;
import com.orbone.server.auth.dto.RegisterRequest;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.ratelimit.AuthRateLimitService;
import com.orbone.server.auth.service.LoginResult;
import com.orbone.server.auth.service.LoginService;
import com.orbone.server.auth.service.LogoutService;
import com.orbone.server.auth.service.RegisterService;
import com.orbone.server.auth.service.TokenRefreshService;
import com.orbone.server.common.error.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@Validated
@Tag(name = "Auth", description = "회원가입, 로그인, 토큰 갱신 및 로그아웃 API")
public class AuthController {

  private static final String MOCK_USER_ID = "550e8400-e29b-41d4-a716-446655440000";
  private static final String MOCK_REFRESH_TOKEN = "mock-refresh-token";

  private final AuthCookieService authCookieService;
  private final JwtProvider jwtProvider;
  private final ObjectProvider<LoginService> loginServiceProvider;
  private final ObjectProvider<RegisterService> registerServiceProvider;
  private final ObjectProvider<TokenRefreshService> tokenRefreshServiceProvider;
  private final ObjectProvider<LogoutService> logoutServiceProvider;
  private final AuthRateLimitService authRateLimitService;
  private final CaptchaVerifier captchaVerifier;

  public AuthController(
      AuthCookieService authCookieService,
      JwtProvider jwtProvider,
      ObjectProvider<LoginService> loginServiceProvider,
      ObjectProvider<RegisterService> registerServiceProvider,
      ObjectProvider<TokenRefreshService> tokenRefreshServiceProvider,
      ObjectProvider<LogoutService> logoutServiceProvider,
      AuthRateLimitService authRateLimitService,
      CaptchaVerifier captchaVerifier) {
    this.authCookieService = authCookieService;
    this.jwtProvider = jwtProvider;
    this.loginServiceProvider = loginServiceProvider;
    this.registerServiceProvider = registerServiceProvider;
    this.tokenRefreshServiceProvider = tokenRefreshServiceProvider;
    this.logoutServiceProvider = logoutServiceProvider;
    this.authRateLimitService = authRateLimitService;
    this.captchaVerifier = captchaVerifier;
  }

  @GetMapping("/csrf")
  public CsrfTokenResponse csrf(CsrfToken csrfToken) {
    return new CsrfTokenResponse(csrfToken.getToken(), csrfToken.getHeaderName());
  }

  @Operation(
      summary = "회원가입",
      description = "db profile에서는 회원 정보를 저장하고, mock profile에서는 고정응답을 반환합니다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "회원가입 성공",
        content = @Content(schema = @Schema(implementation = MessageResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 오류 또는 CAPTCHA 검증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "이미 가입된 이메일",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/register")
  public ResponseEntity<MessageResponse> register(
      @Valid @RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
    authRateLimitService.checkRegister(servletRequest);
    captchaVerifier.verify(request.captchaToken(), "register", servletRequest);
    registerServiceProvider.ifAvailable(registerService -> registerService.register(request));

    MessageResponse response = new MessageResponse("Registration successful");
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @Operation(
      summary = "로그인",
      description =
          "db profile에서는 사용자 검증 후 실제 인증 Cookie를 발급하고, mock profile에서는 Mock 인증 Cookie를 반환합니다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "로그인 성공",
        content = @Content(schema = @Schema(implementation = MessageResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 오류 또는 CAPTCHA 검증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "로그인 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/login")
  public ResponseEntity<MessageResponse> login(
      @Valid @RequestBody LoginRequest request,
      HttpServletRequest servletRequest,
      HttpServletResponse servletResponse) {

    authRateLimitService.checkLogin(request.getEmail(), servletRequest);
    captchaVerifier.verify(request.getCaptchaToken(), "login", servletRequest);

    LoginService loginService = loginServiceProvider.getIfAvailable();
    LoginResult loginResult =
        loginService == null ? createMockLoginResult() : loginService.login(request);

    MessageResponse response = new MessageResponse("Login successful");

    authCookieService.addAuthCookies(
        servletResponse, loginResult.accessToken(), loginResult.refreshToken());

    return ResponseEntity.ok(response);
  }

  @Operation(
      summary = "토큰 갱신",
      description =
          "db profile에서는 Refresh Token Cookie 검증 후 Access Token과 Refresh Token을 함께 재발급하고, mock profile에서는 Mock 인증 Cookie를 반환합니다.")
  @SecurityRequirement(name = "refreshCookie")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "토큰 갱신 성공",
        content = @Content(schema = @Schema(implementation = MessageResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Refresh Token이 없거나 유효하지 않음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/refresh")
  public ResponseEntity<MessageResponse> refresh(
      HttpServletRequest servletRequest, HttpServletResponse servletResponse) {

    String refreshToken = authCookieService.getRefreshToken(servletRequest);
    authRateLimitService.checkRefresh(refreshToken, servletRequest);

    TokenRefreshService tokenRefreshService = tokenRefreshServiceProvider.getIfAvailable();
    LoginResult refreshResult =
        tokenRefreshService == null
            ? createMockLoginResult()
            : tokenRefreshService.refresh(refreshToken);

    MessageResponse response = new MessageResponse("Token refreshed");

    authCookieService.addAuthCookies(
        servletResponse, refreshResult.accessToken(), refreshResult.refreshToken());

    return ResponseEntity.ok(response);
  }

  @Operation(
      summary = "로그아웃",
      description =
          "db profile에서는 현재 Refresh Token을 폐기하고 인증 Cookie 삭제 응답을 반환합니다. mock profile에서는 Cookie 삭제 응답만 반환합니다.")
  @SecurityRequirement(name = "refreshCookie")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "로그아웃 성공",
        content = @Content(schema = @Schema(implementation = MessageResponse.class)))
  })
  @PostMapping("/logout")
  public ResponseEntity<MessageResponse> logout(
      HttpServletRequest servletRequest, HttpServletResponse servletResponse) {

    LogoutService logoutService = logoutServiceProvider.getIfAvailable();
    if (logoutService != null) {
      logoutService.logout(authCookieService.getRefreshToken(servletRequest));
    }

    MessageResponse response = new MessageResponse("Logout successful");

    authCookieService.clearAuthCookies(servletResponse);

    return ResponseEntity.ok(response);
  }

  private LoginResult createMockLoginResult() {
    return new LoginResult(jwtProvider.createAccessToken(MOCK_USER_ID), MOCK_REFRESH_TOKEN);
  }
}
