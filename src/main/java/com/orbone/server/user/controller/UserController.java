package com.orbone.server.user.controller;

import com.orbone.server.auth.cookie.AuthCookieService;
import com.orbone.server.auth.dto.MessageResponse;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.entity.UserRole;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.auth.service.PasswordChangeService;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.common.security.ActiveUserNotFoundException;
import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.group.dto.MyGroupResponse;
import com.orbone.server.group.service.GroupService;
import com.orbone.server.user.dto.NicknameUpdateRequest;
import com.orbone.server.user.dto.PasswordChangeRequest;
import com.orbone.server.user.dto.UserMeResponse;
import com.orbone.server.user.service.AccountDeletionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/users", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "User", description = "사용자 API")
public class UserController {

  private static final UserMeResponse MOCK_USER_ME_RESPONSE =
      new UserMeResponse(
          UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
          "user@example.com",
          "orbone-user",
          UserRole.USER);

  private final ObjectProvider<PasswordChangeService> passwordChangeServiceProvider;
  private final ObjectProvider<UserAccountRepository> userAccountRepositoryProvider;
  private final ObjectProvider<AccountDeletionService> accountDeletionServiceProvider;
  private final AuthCookieService authCookieService;
  private final GroupService groupService;

  public UserController(
      ObjectProvider<PasswordChangeService> passwordChangeServiceProvider,
      ObjectProvider<UserAccountRepository> userAccountRepositoryProvider,
      ObjectProvider<AccountDeletionService> accountDeletionServiceProvider,
      AuthCookieService authCookieService,
      GroupService groupService) {
    this.passwordChangeServiceProvider = passwordChangeServiceProvider;
    this.userAccountRepositoryProvider = userAccountRepositoryProvider;
    this.accountDeletionServiceProvider = accountDeletionServiceProvider;
    this.authCookieService = authCookieService;
    this.groupService = groupService;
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
        userAccountRepository.findById(userId).orElseThrow(ActiveUserNotFoundException::new);
    return ResponseEntity.ok(toUserMeResponse(userAccount));
  }

  @Operation(summary = "내 소속 그룹 조회", description = "현재 인증된 사용자가 소속된 그룹과 역할을 최신 생성순으로 반환합니다.")
  @SecurityRequirement(name = "accessCookie")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "내 소속 그룹 조회 성공",
        content =
            @Content(
                array = @ArraySchema(schema = @Schema(implementation = MyGroupResponse.class)))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @RequireActiveUser
  @GetMapping("/me/groups")
  public ResponseEntity<List<MyGroupResponse>> getMyGroups(@AuthenticationPrincipal String userId) {
    return ResponseEntity.ok(groupService.getMyGroups(UUID.fromString(userId)));
  }

  @Operation(summary = "내 닉네임 수정", description = "현재 인증된 사용자의 닉네임을 수정합니다.")
  @SecurityRequirement(name = "accessCookie")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "닉네임 수정 성공",
        content = @Content(schema = @Schema(implementation = UserMeResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패 또는 탈퇴 계정",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @RequireActiveUser
  @PatchMapping("/me")
  public ResponseEntity<UserMeResponse> updateNickname(
      @AuthenticationPrincipal String userId, @Valid @RequestBody NicknameUpdateRequest request) {
    UserAccountRepository userAccountRepository = userAccountRepositoryProvider.getIfAvailable();
    if (userAccountRepository == null) {
      return ResponseEntity.ok(
          new UserMeResponse(
              MOCK_USER_ME_RESPONSE.id(),
              MOCK_USER_ME_RESPONSE.email(),
              request.nickname(),
              MOCK_USER_ME_RESPONSE.role()));
    }

    UserAccount userAccount =
        userAccountRepository.findById(userId).orElseThrow(ActiveUserNotFoundException::new);
    userAccount.changeNickname(request.nickname(), LocalDateTime.now());
    userAccountRepository.save(userAccount);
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
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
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

  @Operation(
      summary = "회원탈퇴",
      description = "현재 사용자를 영구 삭제합니다. 소유 중인 그룹이 있으면 소유권을 이전하거나 그룹을 폐쇄한 뒤 탈퇴할 수 있습니다.")
  @SecurityRequirement(name = "accessCookie")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "회원탈퇴 성공"),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "소유 중인 그룹 존재",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @RequireActiveUser
  @DeleteMapping("/me")
  public ResponseEntity<Void> deleteMe(
      @AuthenticationPrincipal String userId, HttpServletResponse servletResponse) {
    AccountDeletionService accountDeletionService = accountDeletionServiceProvider.getIfAvailable();
    if (accountDeletionService != null) {
      accountDeletionService.deleteAccount(userId);
    }
    authCookieService.clearAuthCookies(servletResponse);
    return ResponseEntity.noContent().build();
  }

  private UserMeResponse toUserMeResponse(UserAccount userAccount) {
    return new UserMeResponse(
        UUID.fromString(userAccount.getId()),
        userAccount.getUsername(),
        userAccount.getNickname(),
        userAccount.getRole());
  }
}
