package com.orbone.server.integration;

import static com.orbone.server.support.fixture.UserAccountFixture.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.entity.Group;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.entity.PracticeItem;
import com.orbone.server.practice.repository.PracticeItemRepository;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.practice.time.PracticeTime;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.problemset.dto.ProblemDrawRequest;
import com.orbone.server.problemset.entity.ProblemSet;
import com.orbone.server.problemset.entity.ProblemSetItem;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import com.orbone.server.problemset.service.ProblemDrawCandidateReader;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@AutoConfigureMockMvc
class ProblemDrawMariaDbIntegrationTests extends MariaDbIntegrationTest {

  @Autowired private MockMvc mvc;
  @Autowired private JwtProvider jwtProvider;
  @Autowired private ProblemDrawCandidateReader reader;
  @Autowired private ProblemSetRepository problemSets;
  @Autowired private ProblemSetItemRepository problemSetItems;
  @Autowired private PracticeRepository practices;
  @Autowired private PracticeItemRepository practiceItems;
  @Autowired private ProblemRepository problems;
  @Autowired private GroupRepository groups;
  @Autowired private GroupMemberRepository memberships;
  @Autowired private UserAccountRepository users;

  private UUID ownerId;
  private UUID groupId;
  private UUID problemSetId;

  @BeforeEach
  void prepareGroup() {
    ownerId = UUID.randomUUID();
    users.save(user(ownerId.toString(), "draw-" + ownerId + "@example.com", "추첨 테스트"));
    groupId = groups.save(new Group("추첨 그룹", ownerId)).getId();
    memberships.save(new GroupMember(groupId, ownerId, GroupRole.OWNER));
    problemSetId = problemSets.save(new ProblemSet(groupId, "추첨 문제집", ownerId)).getId();
  }

  @Test
  void readsAllPagesWorthOfProblemsFromOnlyTheRequestedProblemSet() {
    List<UUID> ids = new ArrayList<>();
    for (int i = 0; i < 24; i++) {
      ids.add(addProblem(problemSetId, ProblemProvider.SWEA, "D4"));
    }
    UUID otherSetId = problemSets.save(new ProblemSet(groupId, "다른 문제집", ownerId)).getId();
    UUID otherSetProblem = addProblem(otherSetId, ProblemProvider.SWEA, "D4");

    assertThat(
            reader.readCandidates(
                groupId, problemSetId, ownerId, new ProblemDrawRequest(3, null, null, null, null)))
        .containsExactlyInAnyOrderElementsOf(ids)
        .doesNotContain(otherSetProblem);
  }

  @Test
  void filtersProviderDifficultyAndBothSourcesOfExclusion() {
    UUID eligible = addProblem(problemSetId, ProblemProvider.SWEA, "D4");
    UUID inTargetPractice = addProblem(problemSetId, ProblemProvider.SWEA, "D4");
    UUID explicitlyExcluded = addProblem(problemSetId, ProblemProvider.SWEA, "D4");
    UUID onlyInOtherPractice = addProblem(problemSetId, ProblemProvider.SWEA, "D4");
    addProblem(problemSetId, ProblemProvider.SWEA, "D3");
    addProblem(problemSetId, ProblemProvider.BOJ, "D4");
    addProblem(problemSetId, ProblemProvider.SWEA, null);
    UUID targetPracticeId = createPractice("대상 연습");
    UUID otherPracticeId = createPractice("다른 연습");
    practiceItems.save(new PracticeItem(targetPracticeId, inTargetPractice));
    practiceItems.save(new PracticeItem(otherPracticeId, onlyInOtherPractice));

    var request =
        new ProblemDrawRequest(
            2, ProblemProvider.SWEA, " d4 ", targetPracticeId, List.of(explicitlyExcluded));

    assertThat(reader.readCandidates(groupId, problemSetId, ownerId, request))
        .containsExactlyInAnyOrder(eligible, onlyInOtherPractice);
  }

  @Test
  void previewsWithoutWritingAndCanConfirmUsingTheExistingPracticePost() throws Exception {
    UUID eligible = addProblem(problemSetId, ProblemProvider.SWEA, "D4");
    UUID excluded = addProblem(problemSetId, ProblemProvider.SWEA, "D4");
    UUID practiceId = createPractice("대상 연습");
    long beforeSetItems = problemSetItems.count();
    long beforePracticeItems = practiceItems.count();
    long beforeCatalog = problems.count();

    mvc.perform(
            get(drawPath())
                .cookie(accessCookie(ownerId))
                .queryParam("count", "1")
                .queryParam("practiceId", practiceId.toString())
                .queryParam("excludeProblemIds", excluded.toString()))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].problemId").value(eligible.toString()));

    assertThat(problemSetItems.count()).isEqualTo(beforeSetItems);
    assertThat(practiceItems.count()).isEqualTo(beforePracticeItems);
    assertThat(problems.count()).isEqualTo(beforeCatalog);

    mvc.perform(
            post("/groups/{groupId}/practices/{practiceId}/problems", groupId, practiceId)
                .cookie(accessCookie(ownerId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"problemIds\":[\"" + eligible + "\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.problems[0].problemId").value(eligible.toString()));
    assertThat(practiceItems.count()).isEqualTo(beforePracticeItems + 1);
  }

  @Test
  void requiresAuthenticationAndCurrentGroupMembership() throws Exception {
    UUID nonMember = UUID.randomUUID();
    users.save(user(nonMember.toString(), "draw-" + nonMember + "@example.com", "비멤버"));

    mvc.perform(get(drawPath()).queryParam("count", "1"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    mvc.perform(get(drawPath()).cookie(accessCookie(nonMember)).queryParam("count", "1"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PROBLEM_SET_FORBIDDEN"));
  }

  @Test
  void mapsEndedPracticeAndInsufficientCandidatesToDistinctConflicts() throws Exception {
    UUID endedPracticeId = createPracticeEndingAt("종료 연습", PracticeTime.nowUtc().minusDays(1));

    mvc.perform(
            get(drawPath())
                .cookie(accessCookie(ownerId))
                .queryParam("count", "1")
                .queryParam("practiceId", endedPracticeId.toString()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PRACTICE_ALREADY_ENDED"));
    mvc.perform(get(drawPath()).cookie(accessCookie(ownerId)).queryParam("count", "1"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_PROBLEM_CANDIDATES"));
  }

  @Test
  void openApiPublishesQueryOnlyDrawContractInDbProfile() throws Exception {
    String operation = "$.paths['/groups/{groupId}/problem-sets/{problemSetId}/problems/draw'].get";
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath(operation + ".requestBody").doesNotExist())
        .andExpect(
            jsonPath(
                operation + ".parameters[?(@.in == 'query')].name",
                hasItems("count", "provider", "difficulty", "practiceId", "excludeProblemIds")))
        .andExpect(jsonPath(operation + ".responses['200'].headers['Cache-Control']").exists())
        .andExpect(jsonPath(operation + ".responses['409']").exists());
  }

  private UUID addProblem(UUID setId, ProblemProvider provider, String difficulty) {
    UUID id = UUID.randomUUID();
    problems.save(new Problem(id, provider, id.toString(), "예제 문제", null, difficulty));
    problemSetItems.save(new ProblemSetItem(setId, id));
    return id;
  }

  private UUID createPractice(String name) {
    return createPracticeEndingAt(name, PracticeTime.nowUtc().plusDays(1));
  }

  private UUID createPracticeEndingAt(String name, LocalDateTime end) {
    return practices.save(new Practice(groupId, name, end.minusHours(1), end, ownerId)).getId();
  }

  private String drawPath() {
    return "/groups/" + groupId + "/problem-sets/" + problemSetId + "/problems/draw";
  }

  private Cookie accessCookie(UUID userId) {
    return new Cookie("access_token", jwtProvider.createAccessToken(userId.toString()));
  }
}
