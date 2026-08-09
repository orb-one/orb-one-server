package com.orbone.server.solution.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.solution.dto.SolutionCreateRequest;
import com.orbone.server.solution.dto.SolutionUpdateRequest;
import com.orbone.server.solution.entity.ProblemSolution;
import com.orbone.server.solution.repository.ProblemSolutionRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

class SolutionDbServiceTests {

  private static final String AUTHOR_ID = "10000000-0000-0000-0000-000000000001";
  private static final String OTHER_USER_ID = "10000000-0000-0000-0000-000000000002";

  private final ProblemSolutionRepository problemSolutionRepository =
      mock(ProblemSolutionRepository.class);
  private final ProblemRepository problemRepository = mock(ProblemRepository.class);
  private final UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
  private final SolutionDbService solutionDbService =
      new SolutionDbService(problemSolutionRepository, problemRepository, userAccountRepository);

  @Test
  void createSolutionSavesRequestedDetailsForExistingProblem() {
    UUID problemId = UUID.randomUUID();
    SolutionCreateRequest request =
        new SolutionCreateRequest(
            problemId, "Kotlin", "fun main() {}", true, false, 512, 10, "새 풀이");
    when(problemRepository.findById(problemId)).thenReturn(Optional.of(mock(Problem.class)));

    var response = solutionDbService.createSolution(AUTHOR_ID, request);

    ArgumentCaptor<ProblemSolution> solutionCaptor = ArgumentCaptor.forClass(ProblemSolution.class);
    verify(problemSolutionRepository).save(solutionCaptor.capture());
    ProblemSolution saved = solutionCaptor.getValue();
    assertThat(response.solutionId()).isEqualTo(saved.getId());
    assertThat(saved.getUserId()).isEqualTo(AUTHOR_ID);
    assertThat(saved.getProblemId()).isEqualTo(problemId);
    assertThat(saved.getLanguage()).isEqualTo("Kotlin");
    assertThat(saved.getCode()).isEqualTo("fun main() {}");
    assertThat(saved.getSolution()).isEqualTo("새 풀이");
  }

  @Test
  void createSolutionRejectsMissingProblemBeforeSaving() {
    UUID problemId = UUID.randomUUID();
    SolutionCreateRequest request =
        new SolutionCreateRequest(
            problemId, "Java", "class Main {}", false, false, null, null, null);
    when(problemRepository.findById(problemId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> solutionDbService.createSolution(AUTHOR_ID, request))
        .isInstanceOf(ProblemNotFoundException.class);

    verify(problemSolutionRepository, never()).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void updateSolutionReplacesAllEditableFieldsForAuthor() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    var response =
        solutionDbService.updateSolution(
            AUTHOR_ID,
            solutionId,
            new SolutionUpdateRequest("Kotlin", "fun main() {}", true, false, 512, 10, "수정된 풀이"));

    assertThat(response.solutionId()).isEqualTo(solutionId);
    assertThat(response.language()).isEqualTo("Kotlin");
    assertThat(response.code()).isEqualTo("fun main() {}");
    assertThat(response.isSolved()).isTrue();
    assertThat(response.isDraft()).isFalse();
    assertThat(response.memoryUsage()).isEqualTo(512);
    assertThat(response.timeElapsed()).isEqualTo(10);
    assertThat(response.description()).isEqualTo("수정된 풀이");
    assertThat(solution.getProblemId()).isNotNull();
  }

  @Test
  void updateSolutionRejectsOtherUsersPublicSolution() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(
            () -> solutionDbService.updateSolution(OTHER_USER_ID, solutionId, updateRequest()))
        .isInstanceOf(SolutionForbiddenException.class);
  }

  @Test
  void updateSolutionDoesNotAllowPublicSolutionToBecomeDraftAgain() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(
            () ->
                solutionDbService.updateSolution(
                    AUTHOR_ID,
                    solutionId,
                    new SolutionUpdateRequest(
                        "Java", "class Main {}", true, true, null, null, null)))
        .isInstanceOf(SolutionInvalidDraftTransitionException.class);
  }

  @Test
  void updateSolutionHidesOtherUsersDraftSolution() {
    ProblemSolution solution = solution(AUTHOR_ID, true);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(
            () -> solutionDbService.updateSolution(OTHER_USER_ID, solutionId, updateRequest()))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  @Test
  void updateSolutionThrowsWhenSolutionDoesNotExist() {
    UUID solutionId = UUID.randomUUID();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> solutionDbService.updateSolution(AUTHOR_ID, solutionId, updateRequest()))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  @Test
  void deleteSolutionSchedulesAuthorsSolutionForDeletion() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    solutionDbService.deleteSolution(AUTHOR_ID, solutionId);

    assertThat(solution.isDeleted()).isTrue();
    assertThat(solution.getDeleteScheduledAt()).isNotNull();
  }

  @Test
  void deleteSolutionRejectsOtherUsersPublicSolution() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(() -> solutionDbService.deleteSolution(OTHER_USER_ID, solutionId))
        .isInstanceOf(SolutionForbiddenException.class);
  }

  @Test
  void deleteSolutionHidesOtherUsersDraftSolution() {
    ProblemSolution solution = solution(AUTHOR_ID, true);
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(() -> solutionDbService.deleteSolution(OTHER_USER_ID, solutionId))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  @Test
  void restoreSolutionRestoresAuthorsDeletionWithinGracePeriod() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    solution.scheduleDeletion(LocalDateTime.now().minusMinutes(4));
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    solutionDbService.restoreSolution(AUTHOR_ID, solutionId);

    assertThat(solution.isDeleted()).isFalse();
  }

  @Test
  void restoreSolutionHidesExpiredDeletion() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    solution.scheduleDeletion(LocalDateTime.now().minusMinutes(5));
    UUID solutionId = solution.getId();
    when(problemSolutionRepository.findById(solutionId)).thenReturn(Optional.of(solution));

    assertThatThrownBy(() -> solutionDbService.restoreSolution(AUTHOR_ID, solutionId))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  @Test
  void getSolutionsPrioritizesUserIdAndDelegatesDraftVisibilityToQuery() {
    UUID problemId = UUID.randomUUID();
    ProblemSolution publicSolution = solution(AUTHOR_ID, false);
    when(problemSolutionRepository.findVisibleByUserId(
            org.mockito.ArgumentMatchers.eq(AUTHOR_ID),
            org.mockito.ArgumentMatchers.eq(OTHER_USER_ID),
            org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(publicSolution)));

    var response = solutionDbService.getSolutions(OTHER_USER_ID, AUTHOR_ID, problemId, 2, 10);

    assertThat(response.solutions())
        .extracting(solution -> solution.solutionId())
        .containsExactly(publicSolution.getId());
    assertThat(response.page()).isEqualTo(0);
    ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
    verify(problemSolutionRepository)
        .findVisibleByUserId(
            org.mockito.ArgumentMatchers.eq(AUTHOR_ID),
            org.mockito.ArgumentMatchers.eq(OTHER_USER_ID),
            pageableCaptor.capture());
    assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(2);
    assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(10);
    assertThat(pageableCaptor.getValue().getSort().toString())
        .isEqualTo("updatedAt: DESC,id: DESC");
    verify(problemSolutionRepository, never())
        .findVisibleByProblemId(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any());
    verify(problemSolutionRepository, never())
        .findAllVisibleByViewerId(
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void getSolutionsShowsViewersOwnDraftAndUsesProblemFilterWhenUserIsAbsent() {
    UUID problemId = UUID.randomUUID();
    ProblemSolution draftSolution = solution(AUTHOR_ID, true);
    when(problemSolutionRepository.findVisibleByProblemId(
            org.mockito.ArgumentMatchers.eq(problemId),
            org.mockito.ArgumentMatchers.eq(AUTHOR_ID),
            org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(draftSolution)));

    var response = solutionDbService.getSolutions(AUTHOR_ID, null, problemId, 0, 20);

    assertThat(response.solutions())
        .extracting(solution -> solution.solutionId())
        .containsExactly(draftSolution.getId());
    verify(problemSolutionRepository)
        .findVisibleByProblemId(
            org.mockito.ArgumentMatchers.eq(problemId),
            org.mockito.ArgumentMatchers.eq(AUTHOR_ID),
            org.mockito.ArgumentMatchers.any(Pageable.class));
  }

  @Test
  void getSolutionsUsesAllSolutionsWhenNoFilterIsProvided() {
    ProblemSolution publicSolution = solution(AUTHOR_ID, false);
    Problem problem =
        new Problem(
            publicSolution.getProblemId(), ProblemProvider.BOJ, "1000", "A+B", null, "BRONZE_5");
    when(userAccountRepository.findAllById(org.mockito.ArgumentMatchers.any()))
        .thenReturn(List.of(userAccount(AUTHOR_ID, "algo_master")));
    when(problemRepository.findAllById(org.mockito.ArgumentMatchers.any()))
        .thenReturn(List.of(problem));
    when(problemSolutionRepository.findAllVisibleByViewerId(
            org.mockito.ArgumentMatchers.eq(OTHER_USER_ID),
            org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(publicSolution)));

    var response = solutionDbService.getSolutions(OTHER_USER_ID, null, null, 0, 20);

    assertThat(response.solutions())
        .extracting(solution -> solution.solutionId())
        .containsExactly(publicSolution.getId());
    assertThat(response.solutions().get(0))
        .extracting(
            solution -> solution.authorNickname(),
            solution -> solution.problemName(),
            solution -> solution.problemProvider(),
            solution -> solution.problemNumber(),
            solution -> solution.problemDifficulty())
        .containsExactly("algo_master", "A+B", ProblemProvider.BOJ, "1000", "BRONZE_5");
    verify(problemSolutionRepository)
        .findAllVisibleByViewerId(
            org.mockito.ArgumentMatchers.eq(OTHER_USER_ID),
            org.mockito.ArgumentMatchers.any(Pageable.class));
  }

  @Test
  void getSolutionDetailReturnsPublicSolution() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    when(problemSolutionRepository.findById(solution.getId())).thenReturn(Optional.of(solution));
    when(userAccountRepository.findById(AUTHOR_ID))
        .thenReturn(Optional.of(userAccount(AUTHOR_ID, "algo_master")));

    var response = solutionDbService.getSolutionDetail(OTHER_USER_ID, solution.getId());

    assertThat(response.solutionId()).isEqualTo(solution.getId());
    assertThat(response.authorNickname()).isEqualTo("algo_master");
    assertThat(response.code()).isEqualTo("class Main {}");
  }

  @Test
  void getSolutionDetailAllowsAuthorToViewOwnDraft() {
    ProblemSolution solution = solution(AUTHOR_ID, true);
    when(problemSolutionRepository.findById(solution.getId())).thenReturn(Optional.of(solution));

    var response = solutionDbService.getSolutionDetail(AUTHOR_ID, solution.getId());

    assertThat(response.solutionId()).isEqualTo(solution.getId());
    assertThat(response.isDraft()).isTrue();
  }

  @Test
  void getSolutionDetailHidesDraftFromOtherUsers() {
    ProblemSolution solution = solution(AUTHOR_ID, true);
    when(problemSolutionRepository.findById(solution.getId())).thenReturn(Optional.of(solution));

    assertThatThrownBy(() -> solutionDbService.getSolutionDetail(OTHER_USER_ID, solution.getId()))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  @Test
  void getSolutionDetailHidesDeletionScheduledSolutionFromAuthor() {
    ProblemSolution solution = solution(AUTHOR_ID, false);
    solution.scheduleDeletion(LocalDateTime.now());
    when(problemSolutionRepository.findById(solution.getId())).thenReturn(Optional.of(solution));

    assertThatThrownBy(() -> solutionDbService.getSolutionDetail(AUTHOR_ID, solution.getId()))
        .isInstanceOf(SolutionNotFoundException.class);
  }

  private ProblemSolution solution(String authorId, boolean isDraft) {
    return new ProblemSolution(
        authorId, UUID.randomUUID(), "Java", "class Main {}", false, isDraft, null, null, "기존 풀이");
  }

  private SolutionUpdateRequest updateRequest() {
    return new SolutionUpdateRequest("Java", "class Main {}", true, false, null, null, null);
  }

  private UserAccount userAccount(String userId, String nickname) {
    return new UserAccount(
        userId,
        "user@example.com",
        nickname,
        "hashed",
        LocalDateTime.of(2026, 8, 1, 0, 0),
        LocalDateTime.of(2026, 8, 1, 0, 0));
  }
}
