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
import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.repository.PracticeItemRepository;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.practice.service.PracticeService;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import com.orbone.server.problemset.service.ProblemSetService;
import com.orbone.server.solution.repository.ProblemSolutionRepository;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ProblemReferenceMariaDbIntegrationTests extends MariaDbIntegrationTest {

  private static final UUID OWNER_ID = UUID.fromString("21000000-0000-0000-0000-000000000001");
  private static final UUID MEMBER_ID = UUID.fromString("21000000-0000-0000-0000-000000000002");

  @Autowired private ProblemSetService problemSetService;
  @Autowired private PracticeService practiceService;
  @Autowired private ProblemSetItemRepository problemSetItemRepository;
  @Autowired private ProblemSetRepository problemSetRepository;
  @Autowired private PracticeItemRepository practiceItemRepository;
  @Autowired private PracticeRepository practiceRepository;
  @Autowired private ProblemSolutionRepository problemSolutionRepository;
  @Autowired private ProblemRepository problemRepository;
  @Autowired private GroupMemberRepository groupMemberRepository;
  @Autowired private GroupRepository groupRepository;
  @Autowired private UserAccountRepository userAccountRepository;

  @BeforeEach
  @AfterEach
  void clearDatabase() {
    problemSolutionRepository.deleteAll();
    practiceItemRepository.deleteAll();
    practiceRepository.deleteAll();
    problemSetItemRepository.deleteAll();
    problemSetRepository.deleteAll();
    groupMemberRepository.deleteAll();
    groupRepository.deleteAll();
    problemRepository.deleteAll();
    userAccountRepository.deleteAll();
  }

  @Test
  void problemSetLegacyCreateLinksExistingProblemWithoutChangingCatalogMetadata() {
    UUID groupId = registerGroupWithMember();
    Problem original = registerProblem("1000", "A+B", "https://www.acmicpc.net/problem/1000");

    var response =
        problemSetService.createProblemSet(
            groupId,
            MEMBER_ID,
            new ProblemSetCreateRequest("레거시 문제집", List.of(forgedLegacy("1000")), null));

    assertThat(response.problems())
        .extracting(problem -> problem.problemId())
        .containsExactly(original.getId());
    assertCatalogUnchanged(original.getId(), "A+B", "https://www.acmicpc.net/problem/1000");
    assertThat(problemRepository.count()).isEqualTo(1);
  }

  @Test
  void problemSetLegacyUpdateRollsBackNameAndConnectionsWhenReferenceIsMissing() {
    UUID groupId = registerGroupWithMember();
    Problem original = registerProblem("1000", "A+B", "https://www.acmicpc.net/problem/1000");
    var created =
        problemSetService.createProblemSet(
            groupId, OWNER_ID, new ProblemSetCreateRequest("원래 이름", List.of(original.getId())));

    assertThatThrownBy(
            () ->
                problemSetService.updateProblemSet(
                    groupId,
                    created.problemSetId(),
                    MEMBER_ID,
                    new ProblemSetUpdateRequest("바뀌면 안 됨", List.of(forgedLegacy("9999")))))
        .isInstanceOf(ProblemNotFoundException.class);

    assertThat(problemSetRepository.findById(created.problemSetId()).orElseThrow().getName())
        .isEqualTo("원래 이름");
    assertThat(problemSetItemRepository.findAllByProblemSetId(created.problemSetId()))
        .extracting(item -> item.getProblemId())
        .containsExactly(original.getId());
    assertThat(problemRepository.count()).isEqualTo(1);
  }

  @Test
  void problemSetAddRollsBackAllConnectionsWhenOneUuidIsMissing() {
    UUID groupId = registerGroupWithMember();
    Problem current = registerProblem("1000", "A+B", "https://www.acmicpc.net/problem/1000");
    Problem addable = registerProblem("1001", "A-B", "https://www.acmicpc.net/problem/1001");
    UUID missingProblemId = UUID.randomUUID();
    var created =
        problemSetService.createProblemSet(
            groupId, OWNER_ID, new ProblemSetCreateRequest("원자성", List.of(current.getId())));

    assertThatThrownBy(
            () ->
                problemSetService.addProblems(
                    groupId,
                    created.problemSetId(),
                    MEMBER_ID,
                    new ProblemSetAddProblemsRequest(List.of(addable.getId(), missingProblemId))))
        .isInstanceOf(ProblemNotFoundException.class);

    assertThat(problemSetItemRepository.findAllByProblemSetId(created.problemSetId()))
        .extracting(item -> item.getProblemId())
        .containsExactly(current.getId());
    assertThat(problemRepository.count()).isEqualTo(2);
  }

  @Test
  void practiceLegacyCreateLinksExistingProblemWithoutChangingCatalogMetadata() {
    UUID groupId = registerGroupWithMember();
    Problem original = registerProblem("1000", "A+B", "https://www.acmicpc.net/problem/1000");
    LocalDateTime start = LocalDateTime.now().plusHours(1);

    var response =
        practiceService.createPractice(
            groupId,
            MEMBER_ID,
            new PracticeCreateRequest(
                "레거시 연습", start, start.plusHours(1), List.of(forgedLegacy("1000")), null));

    assertThat(response.problems())
        .extracting(problem -> problem.problemId())
        .containsExactly(original.getId());
    assertCatalogUnchanged(original.getId(), "A+B", "https://www.acmicpc.net/problem/1000");
    assertThat(problemRepository.count()).isEqualTo(1);
  }

  @Test
  void practiceCreateRollsBackParentAndConnectionsWhenOneLegacyReferenceIsMissing() {
    UUID groupId = registerGroupWithMember();
    Problem original = registerProblem("1000", "A+B", "https://www.acmicpc.net/problem/1000");
    LocalDateTime start = LocalDateTime.now().plusHours(1);

    assertThatThrownBy(
            () ->
                practiceService.createPractice(
                    groupId,
                    MEMBER_ID,
                    new PracticeCreateRequest(
                        "생기면 안 됨",
                        start,
                        start.plusHours(1),
                        List.of(forgedLegacy("1000"), forgedLegacy("9999")),
                        null)))
        .isInstanceOf(ProblemNotFoundException.class);

    assertThat(practiceRepository.count()).isZero();
    assertThat(practiceItemRepository.count()).isZero();
    assertThat(problemRepository.count()).isEqualTo(1);
    assertCatalogUnchanged(original.getId(), "A+B", "https://www.acmicpc.net/problem/1000");
  }

  @Test
  void practiceAddRollsBackAllConnectionsWhenOneUuidIsMissing() {
    UUID groupId = registerGroupWithMember();
    Problem current = registerProblem("1000", "A+B", "https://www.acmicpc.net/problem/1000");
    Problem addable = registerProblem("1001", "A-B", "https://www.acmicpc.net/problem/1001");
    UUID missingProblemId = UUID.randomUUID();
    LocalDateTime start = LocalDateTime.now().plusHours(1);
    var created =
        practiceService.createPractice(
            groupId,
            OWNER_ID,
            new PracticeCreateRequest("원자성", start, start.plusHours(1), List.of(current.getId())));

    assertThatThrownBy(
            () ->
                practiceService.addProblems(
                    groupId,
                    created.practiceId(),
                    MEMBER_ID,
                    new PracticeAddProblemsRequest(List.of(addable.getId(), missingProblemId))))
        .isInstanceOf(ProblemNotFoundException.class);

    assertThat(practiceItemRepository.findAllByPracticeId(created.practiceId()))
        .extracting(item -> item.getProblemId())
        .containsExactly(current.getId());
    assertThat(problemRepository.count()).isEqualTo(2);
  }

  private UUID registerGroupWithMember() {
    userAccountRepository.save(user(OWNER_ID.toString(), "owner-ref@example.com", "owner-ref"));
    userAccountRepository.save(user(MEMBER_ID.toString(), "member-ref@example.com", "member-ref"));
    Group group = groupRepository.save(new Group("문제 참조 검증", OWNER_ID));
    groupMemberRepository.save(new GroupMember(group.getId(), OWNER_ID, GroupRole.OWNER));
    groupMemberRepository.save(new GroupMember(group.getId(), MEMBER_ID, GroupRole.MEMBER));
    return group.getId();
  }

  private Problem registerProblem(String externalId, String name, String url) {
    return problemRepository.save(
        new Problem(UUID.randomUUID(), ProblemProvider.BOJ, externalId, name, url, "BRONZE_5"));
  }

  private ProblemRequest forgedLegacy(String externalId) {
    return new ProblemRequest(
        ProblemProvider.BOJ,
        externalId,
        "위조된 이름",
        "https://example.com/forged/" + externalId,
        "GOLD_1");
  }

  private void assertCatalogUnchanged(UUID problemId, String name, String url) {
    Problem persisted = problemRepository.findById(problemId).orElseThrow();
    assertThat(persisted.getProvider()).isEqualTo(ProblemProvider.BOJ);
    assertThat(persisted.getExternalProblemId()).isEqualTo("1000");
    assertThat(persisted.getName()).isEqualTo(name);
    assertThat(persisted.getUrl()).isEqualTo(url);
    assertThat(persisted.getDifficulty()).isEqualTo("BRONZE_5");
  }
}
