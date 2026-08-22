package com.orbone.server.integration;

import static com.orbone.server.support.fixture.ProblemFixture.problem;
import static com.orbone.server.support.fixture.UserAccountFixture.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.auth.entity.RefreshToken;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.RefreshTokenRepository;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.entity.Group;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.solution.entity.ProblemSolution;
import com.orbone.server.solution.repository.ProblemSolutionRepository;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import com.orbone.server.user.controller.UserController;
import com.orbone.server.user.service.AccountDeletionService;
import com.orbone.server.user.service.UserOwnsGroupException;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;

class AccountDeletionMariaDbIntegrationTests extends MariaDbIntegrationTest {

  private static final String USER_ID = "20000000-0000-0000-0000-000000000001";

  @Autowired private UserController userController;
  @Autowired private AccountDeletionService accountDeletionService;
  @Autowired private ProblemSolutionRepository problemSolutionRepository;
  @Autowired private RefreshTokenRepository refreshTokenRepository;
  @Autowired private GroupMemberRepository groupMemberRepository;
  @Autowired private GroupRepository groupRepository;
  @Autowired private ProblemRepository problemRepository;
  @Autowired private UserAccountRepository userAccountRepository;

  @BeforeEach
  @AfterEach
  void clearDatabase() {
    problemSolutionRepository.deleteAll();
    refreshTokenRepository.deleteAll();
    groupMemberRepository.deleteAll();
    groupRepository.deleteAll();
    problemRepository.deleteAll();
    userAccountRepository.deleteAll();
  }

  @Test
  void deletesUserSolutionsAndRefreshTokensWhenAccountIsDeleted() {
    UserAccount userAccount = registerUserWithSolutionAndRefreshToken();
    UUID problemId = problemSolutionRepository.findAll().get(0).getProblemId();
    MockHttpServletResponse servletResponse = new MockHttpServletResponse();

    var response = userController.deleteMe(userAccount.getId(), servletResponse);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    assertThat(userAccountRepository.existsById(USER_ID)).isFalse();
    assertThat(problemSolutionRepository.count()).isZero();
    assertThat(refreshTokenRepository.count()).isZero();
    assertThat(problemRepository.existsById(problemId)).isTrue();
  }

  @Test
  void keepsUserDataWhenAccountOwnerStillOwnsAGroup() {
    registerUserWithSolutionAndRefreshToken();
    groupRepository.save(new Group("owner-group", UUID.fromString(USER_ID)));

    assertThatThrownBy(() -> accountDeletionService.deleteAccount(USER_ID))
        .isInstanceOf(UserOwnsGroupException.class);

    assertThat(userAccountRepository.existsById(USER_ID)).isTrue();
    assertThat(problemSolutionRepository.count()).isEqualTo(1);
    assertThat(refreshTokenRepository.count()).isEqualTo(1);
  }

  private UserAccount registerUserWithSolutionAndRefreshToken() {
    UserAccount userAccount =
        userAccountRepository.save(user(USER_ID, "withdraw@example.com", "withdraw-user"));
    Problem savedProblem = problemRepository.save(problem());
    problemSolutionRepository.save(
        new ProblemSolution(
            USER_ID, savedProblem.getId(), "Java", "class Main {}", true, false, 512, 10, "풀이 설명"));
    refreshTokenRepository.save(
        RefreshToken.create(
            userAccount,
            "account-deletion-token-hash",
            UUID.randomUUID().toString(),
            LocalDateTime.now().plusDays(7)));
    return userAccount;
  }
}
