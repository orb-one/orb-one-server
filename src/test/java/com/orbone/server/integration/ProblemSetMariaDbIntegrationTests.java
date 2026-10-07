package com.orbone.server.integration;

import static com.orbone.server.support.fixture.UserAccountFixture.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.entity.Group;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetProblemsPatchRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemRequest;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import com.orbone.server.problemset.service.ProblemSetService;
import com.orbone.server.solution.repository.ProblemSolutionRepository;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ProblemSetMariaDbIntegrationTests extends MariaDbIntegrationTest {

  private static final UUID OWNER_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
  private static final UUID MEMBER_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");

  @Autowired private ProblemSetService problemSetService;
  @Autowired private ProblemSetItemRepository problemSetItemRepository;
  @Autowired private ProblemSetRepository problemSetRepository;
  @Autowired private GroupMemberRepository groupMemberRepository;
  @Autowired private GroupRepository groupRepository;
  @Autowired private ProblemSolutionRepository problemSolutionRepository;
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
  void returnsProblemSetListAndDetailToGroupMembers() {
    UUID groupId = registerGroupWithMember();
    UUID problemId =
        registerProblem(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    var created =
        problemSetService.createProblemSet(
            groupId, OWNER_ID, new ProblemSetCreateRequest("기초 문제", List.of(problemId)));

    var summaries = problemSetService.getProblemSets(groupId, MEMBER_ID);
    var detail = problemSetService.getProblemSetDetail(groupId, created.problemSetId(), MEMBER_ID);

    assertThat(summaries)
        .singleElement()
        .satisfies(
            summary -> {
              assertThat(summary.problemSetId()).isEqualTo(created.problemSetId());
              assertThat(summary.name()).isEqualTo("기초 문제");
              assertThat(summary.problemCount()).isEqualTo(1);
              assertThat(summary.createdBy()).isEqualTo(OWNER_ID);
            });
    assertThat(detail.problemSetId()).isEqualTo(created.problemSetId());
    assertThat(detail.groupId()).isEqualTo(groupId);
    assertThat(detail.name()).isEqualTo("기초 문제");
    assertThat(detail.createdBy()).isEqualTo(OWNER_ID);
    assertThat(detail.problems())
        .singleElement()
        .satisfies(
            problem -> {
              assertThat(problem.provider()).isEqualTo(ProblemProvider.BOJ);
              assertThat(problem.externalProblemId()).isEqualTo("1000");
              assertThat(problem.name()).isEqualTo("A+B");
              assertThat(problem.url()).isEqualTo("https://www.acmicpc.net/problem/1000");
              assertThat(problem.difficulty()).isEqualTo("BRONZE_5");
            });
  }

  @Test
  void groupMemberReplacesAndRemovesTheLastProblemWithoutChangingTheGlobalCatalog() {
    UUID groupId = registerGroupWithMember();
    UUID currentProblemId =
        registerProblem(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    UUID replacementProblemId =
        registerProblem(
            ProblemProvider.BOJ, "1001", "A-B", "https://www.acmicpc.net/problem/1001", "BRONZE_5");
    var sourceSet =
        problemSetService.createProblemSet(
            groupId, OWNER_ID, new ProblemSetCreateRequest("교체 대상 문제집", List.of(currentProblemId)));
    var catalogHolder =
        problemSetService.createProblemSet(
            groupId,
            OWNER_ID,
            new ProblemSetCreateRequest("교체 문제 보관 문제집", List.of(replacementProblemId)));

    problemSetService.replaceProblem(
        groupId,
        sourceSet.problemSetId(),
        currentProblemId,
        MEMBER_ID,
        new ProblemSetReplaceProblemRequest(replacementProblemId));

    assertThat(
            problemSetService
                .getProblemSetDetail(groupId, sourceSet.problemSetId(), MEMBER_ID)
                .problems())
        .extracting(problem -> problem.problemId())
        .containsExactly(replacementProblemId);
    assertThat(
            problemSetService
                .getProblemSetDetail(groupId, catalogHolder.problemSetId(), MEMBER_ID)
                .problems())
        .extracting(problem -> problem.problemId())
        .containsExactly(replacementProblemId);
    assertThat(problemRepository.count()).isEqualTo(2);

    problemSetService.removeProblem(
        groupId, sourceSet.problemSetId(), replacementProblemId, MEMBER_ID);

    assertThat(
            problemSetService
                .getProblemSetDetail(groupId, sourceSet.problemSetId(), MEMBER_ID)
                .problems())
        .isEmpty();
    assertThat(problemRepository.count()).isEqualTo(2);
  }

  @Test
  void groupMemberConnectsAnExistingGlobalProblemById() {
    UUID groupId = registerGroupWithMember();
    UUID problemId =
        registerProblem(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    var original =
        problemSetService.createProblemSet(
            groupId, OWNER_ID, new ProblemSetCreateRequest("원본 문제집", List.of(problemId)));

    var memberSet =
        problemSetService.createProblemSet(
            groupId, MEMBER_ID, new ProblemSetCreateRequest("멤버 문제집", List.of(problemId)));

    assertThat(problemRepository.count()).isEqualTo(1);
    assertThat(memberSet.problems())
        .singleElement()
        .satisfies(
            problem -> {
              assertThat(problem.problemId()).isEqualTo(original.problems().get(0).problemId());
              assertThat(problem.name()).isEqualTo("A+B");
              assertThat(problem.url()).isEqualTo("https://www.acmicpc.net/problem/1000");
              assertThat(problem.difficulty()).isEqualTo("BRONZE_5");
            });
  }

  @Test
  void groupMemberAppliesProblemBatchAtomically() {
    UUID groupId = registerGroupWithMember();
    UUID removeProblemId =
        registerProblem(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    UUID currentProblemId =
        registerProblem(
            ProblemProvider.BOJ, "1001", "A-B", "https://www.acmicpc.net/problem/1001", "BRONZE_5");
    UUID addProblemId =
        registerProblem(
            ProblemProvider.BOJ, "1002", "터렛", "https://www.acmicpc.net/problem/1002", "SILVER_3");
    UUID replacementProblemId =
        registerProblem(
            ProblemProvider.BOJ,
            "1003",
            "피보나치",
            "https://www.acmicpc.net/problem/1003",
            "SILVER_3");
    var problemSet =
        problemSetService.createProblemSet(
            groupId,
            OWNER_ID,
            new ProblemSetCreateRequest("일괄 수정", List.of(removeProblemId, currentProblemId)));

    problemSetService.patchProblems(
        groupId,
        problemSet.problemSetId(),
        MEMBER_ID,
        new ProblemSetProblemsPatchRequest(
            List.of(addProblemId),
            List.of(removeProblemId),
            List.of(
                new ProblemSetProblemsPatchRequest.Replacement(
                    currentProblemId, replacementProblemId))));

    assertThat(
            problemSetService
                .getProblemSetDetail(groupId, problemSet.problemSetId(), MEMBER_ID)
                .problems())
        .extracting(problem -> problem.problemId())
        .containsExactlyInAnyOrder(addProblemId, replacementProblemId);
    assertThat(problemRepository.count()).isEqualTo(4);
  }

  @Test
  void failedProblemBatchLeavesExistingConnectionsUntouched() {
    UUID groupId = registerGroupWithMember();
    UUID existingProblemId =
        registerProblem(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
    UUID missingProblemId = UUID.randomUUID();
    var problemSet =
        problemSetService.createProblemSet(
            groupId, OWNER_ID, new ProblemSetCreateRequest("원자성 확인", List.of(existingProblemId)));

    assertThatThrownBy(
            () ->
                problemSetService.patchProblems(
                    groupId,
                    problemSet.problemSetId(),
                    MEMBER_ID,
                    new ProblemSetProblemsPatchRequest(
                        List.of(missingProblemId), List.of(existingProblemId), null)))
        .isInstanceOf(ProblemNotFoundException.class);

    assertThat(
            problemSetService
                .getProblemSetDetail(groupId, problemSet.problemSetId(), MEMBER_ID)
                .problems())
        .extracting(problem -> problem.problemId())
        .containsExactly(existingProblemId);
  }

  private UUID registerGroupWithMember() {
    userAccountRepository.save(user(OWNER_ID.toString(), "owner@example.com", "owner"));
    userAccountRepository.save(user(MEMBER_ID.toString(), "member@example.com", "member"));

    Group group = groupRepository.save(new Group("알고리즘 스터디", OWNER_ID));
    groupMemberRepository.save(new GroupMember(group.getId(), OWNER_ID, GroupRole.OWNER));
    groupMemberRepository.save(new GroupMember(group.getId(), MEMBER_ID, GroupRole.MEMBER));
    return group.getId();
  }

  private UUID registerProblem(
      ProblemProvider provider,
      String externalProblemId,
      String name,
      String url,
      String difficulty) {
    Problem problem =
        problemRepository.save(
            new Problem(UUID.randomUUID(), provider, externalProblemId, name, url, difficulty));
    return problem.getId();
  }
}
