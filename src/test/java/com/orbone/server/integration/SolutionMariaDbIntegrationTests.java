package com.orbone.server.integration;

import static com.orbone.server.support.fixture.ProblemFixture.problem;
import static com.orbone.server.support.fixture.UserAccountFixture.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import com.orbone.server.solution.dto.SolutionCreateRequest;
import com.orbone.server.solution.repository.ProblemSolutionRepository;
import com.orbone.server.solution.service.SolutionNotFoundException;
import com.orbone.server.solution.service.SolutionService;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SolutionMariaDbIntegrationTests extends MariaDbIntegrationTest {

  private static final String AUTHOR_ID = "10000000-0000-0000-0000-000000000001";
  private static final String VIEWER_ID = "10000000-0000-0000-0000-000000000002";

  @Autowired private SolutionService solutionService;
  @Autowired private ProblemSolutionRepository problemSolutionRepository;
  @Autowired private ProblemSetItemRepository problemSetItemRepository;
  @Autowired private ProblemSetRepository problemSetRepository;
  @Autowired private GroupMemberRepository groupMemberRepository;
  @Autowired private GroupRepository groupRepository;
  @Autowired private ProblemRepository problemRepository;
  @Autowired private UserAccountRepository userAccountRepository;

  @BeforeEach
  @AfterEach
  void clearDatabase() {
    problemSolutionRepository.deleteAll();
    problemSetItemRepository.deleteAll();
    problemSetRepository.deleteAll();
    groupMemberRepository.deleteAll();
    groupRepository.deleteAll();
    problemRepository.deleteAll();
    userAccountRepository.deleteAll();
  }

  @Test
  void returnsAuthorAndProblemMetadataFromMariaDb() {
    UUID problemId = registerAuthorAndProblem();
    UUID solutionId = createSolution(problemId);

    var listResponse = solutionService.getSolutions(VIEWER_ID, null, null, 0, 20);
    var summary = listResponse.solutions().get(0);
    var detail = solutionService.getSolutionDetail(VIEWER_ID, solutionId);

    assertThat(summary.solutionId()).isEqualTo(solutionId);
    assertThat(summary.authorNickname()).isEqualTo("algo_master");
    assertThat(summary.problemName()).isEqualTo("A+B");
    assertThat(summary.problemProvider()).isEqualTo(ProblemProvider.BOJ);
    assertThat(summary.problemNumber()).isEqualTo("1000");
    assertThat(summary.problemDifficulty()).isEqualTo("BRONZE_5");
    assertThat(detail.authorNickname()).isEqualTo("algo_master");
  }

  @Test
  void hidesScheduledDeletionAndRestoresTheSolution() {
    UUID problemId = registerAuthorAndProblem();
    UUID solutionId = createSolution(problemId);

    solutionService.deleteSolution(AUTHOR_ID, solutionId);

    assertThatThrownBy(() -> solutionService.getSolutionDetail(AUTHOR_ID, solutionId))
        .isInstanceOf(SolutionNotFoundException.class);

    solutionService.restoreSolution(AUTHOR_ID, solutionId);

    assertThat(solutionService.getSolutionDetail(AUTHOR_ID, solutionId).solutionId())
        .isEqualTo(solutionId);
  }

  private UUID registerAuthorAndProblem() {
    UUID problemId = UUID.randomUUID();
    userAccountRepository.save(user(AUTHOR_ID, "author@example.com", "algo_master"));
    userAccountRepository.save(user(VIEWER_ID, "viewer@example.com", "viewer"));
    problemRepository.save(
        problem(
            problemId,
            ProblemProvider.BOJ,
            "1000",
            "A+B",
            "https://www.acmicpc.net/problem/1000",
            "BRONZE_5"));
    return problemId;
  }

  private UUID createSolution(UUID problemId) {
    return solutionService
        .createSolution(
            AUTHOR_ID,
            new SolutionCreateRequest(
                problemId, "Java", "class Main {}", true, false, 512, 10, "풀이 설명"))
        .solutionId();
  }
}
