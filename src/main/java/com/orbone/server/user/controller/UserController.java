package com.orbone.server.user.controller;

import com.orbone.server.auth.dto.ErrorResponse;
import com.orbone.server.auth.dto.MessageResponse;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.auth.service.PasswordChangeService;
import com.orbone.server.common.security.ActiveUserNotFoundException;
import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.user.dto.PasswordChangeRequest;
import com.orbone.server.user.dto.UserMeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@Tag(name = "User", description = "사용자 API")
public class UserController {

  private static final UserMeResponse MOCK_USER_ME_RESPONSE =
      new UserMeResponse(
          UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
          "user@example.com",
          "orbone-user");

  private final ObjectProvider<PasswordChangeService> passwordChangeServiceProvider;
  private final ObjectProvider<UserAccountRepository> userAccountRepositoryProvider;

  public UserController(
      ObjectProvider<PasswordChangeService> passwordChangeServiceProvider,
      ObjectProvider<UserAccountRepository> userAccountRepositoryProvider) {
    this.passwordChangeServiceProvider = passwordChangeServiceProvider;
    this.userAccountRepositoryProvider = userAccountRepositoryProvider;
  }

  @Operation(summary = "내 정보 조회", description = "현재 인증된 사용자의 정보를 반환합니다.")
  @SecurityRequirement(name = "accessCookie")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "내 정보 조회 성공",
        content = @Content(schema = @Schema(implementation = UserMeResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @RequireActiveUser
  @GetMapping("/me")
  public ResponseEntity<UserMeResponse> getMe(@AuthenticationPrincipal String userId) {
    UserAccountRepository userAccountRepository = userAccountRepositoryProvider.getIfAvailable();
    if (userAccountRepository == null) {
      return ResponseEntity.ok(MOCK_USER_ME_RESPONSE);
    }

    UserAccount userAccount =
        userAccountRepository
            .findById(userId)
            .orElseThrow(ActiveUserNotFoundException::new);
    return ResponseEntity.ok(toUserMeResponse(userAccount));
  }

  @Operation(
      summary = "비밀번호 변경",
      description = "현재 비밀번호 검증 후 새 비밀번호로 변경합니다. db profile에서는 기존 Refresh Token을 모두 폐기합니다.")
  @SecurityRequirement(name = "accessCookie")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "비밀번호 변경 성공",
        content = @Content(schema = @Schema(implementation = MessageResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패 또는 현재 비밀번호 불일치",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @RequireActiveUser
  @PatchMapping("/me/password")
  public ResponseEntity<MessageResponse> changePassword(
      @AuthenticationPrincipal String userId, @Valid @RequestBody PasswordChangeRequest request) {
    passwordChangeServiceProvider.ifAvailable(
        passwordChangeService ->
            passwordChangeService.changePassword(
                userId, request.currentPassword(), request.newPassword()));

    return ResponseEntity.ok(new MessageResponse("Password changed successfully"));
  }

  private UserMeResponse toUserMeResponse(UserAccount userAccount) {
    return new UserMeResponse(
        UUID.fromString(userAccount.getId()), userAccount.getUsername(), userAccount.getNickname());
  }
}
