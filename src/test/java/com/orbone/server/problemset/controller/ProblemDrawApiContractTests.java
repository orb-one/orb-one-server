package com.orbone.server.problemset.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.common.error.GlobalExceptionHandler;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problemset.dto.ProblemDrawRequest;
import com.orbone.server.problemset.dto.ProblemDrawResponse;
import com.orbone.server.problemset.service.InsufficientProblemCandidatesException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RestController;

class ProblemDrawApiContractTests {

  private static final UUID GROUP_ID = UUID.randomUUID();
  private static final UUID SET_ID = UUID.randomUUID();
  private static final UUID PROBLEM_ID = UUID.randomUUID();
  private static final String PATH =
      "/groups/" + GROUP_ID + "/problem-sets/" + SET_ID + "/problems/draw";

  private final ContractController controller = new ContractController();
  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(controller)
          .setControllerAdvice(new ProblemSetExceptionHandler(), new GlobalExceptionHandler())
          .build();

  @Test
  void bindsGetQueryAndDisablesResponseCaching() throws Exception {
    UUID practiceId = UUID.randomUUID();
    UUID firstExcludedId = UUID.randomUUID();
    UUID secondExcludedId = UUID.randomUUID();

    mvc.perform(
            get(PATH)
                .queryParam("count", "1")
                .queryParam("provider", "SWEA")
                .queryParam("difficulty", "D4")
                .queryParam("practiceId", practiceId.toString())
                .queryParam(
                    "excludeProblemIds", firstExcludedId.toString(), secondExcludedId.toString()))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].problemId").value(PROBLEM_ID.toString()));

    assertThat(controller.lastRequest)
        .isEqualTo(
            new ProblemDrawRequest(
                1,
                ProblemProvider.SWEA,
                "D4",
                practiceId,
                List.of(firstExcludedId, secondExcludedId)));
  }

  @Test
  void acceptsCountWithoutOptionalFilters() throws Exception {
    mvc.perform(get(PATH).queryParam("count", "1")).andExpect(status().isOk());
    assertThat(controller.lastRequest.provider()).isNull();
    assertThat(controller.lastRequest.practiceId()).isNull();
  }

  @Test
  void rejectsMissingCountAndDifficultyWithoutProvider() throws Exception {
    mvc.perform(get(PATH))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
    mvc.perform(get(PATH).queryParam("count", "1").queryParam("difficulty", "D4"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
    assertThat(controller.lastRequest).isNull();
  }

  @ParameterizedTest
  @CsvSource({
    "count,0",
    "count,21",
    "count,nope",
    "provider,OTHER",
    "practiceId,nope",
    "excludeProblemIds,nope"
  })
  void rejectsInvalidQueryValues(String name, String value) throws Exception {
    var request = get(PATH).queryParam(name, value);
    if (!name.equals("count")) {
      request.queryParam("count", "1");
    }
    mvc.perform(request)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
    assertThat(controller.lastRequest).isNull();
  }

  @Test
  void mapsInsufficientCandidatesToConflictWithoutExposingCounts() throws Exception {
    mvc.perform(get(PATH).queryParam("count", "20"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_PROBLEM_CANDIDATES"))
        .andExpect(jsonPath("$.message").value("조건에 맞는 문제가 부족합니다."))
        .andExpect(jsonPath("$.availableCount").doesNotExist());
  }

  @Test
  void onlyPublishesGetInTheContract() throws Exception {
    mvc.perform(post(PATH)).andExpect(status().isMethodNotAllowed());
  }

  @RestController
  @TestComponent
  private static class ContractController implements ProblemDrawApi {
    private ProblemDrawRequest lastRequest;

    @Override
    public ResponseEntity<ProblemDrawResponse> drawProblems(
        UUID groupId, UUID problemSetId, String requesterId, ProblemDrawRequest request) {
      lastRequest = request;
      if (request.count() > 1) {
        throw new InsufficientProblemCandidatesException(request.count(), 1);
      }
      return ProblemDrawApi.preview(
          new ProblemDrawResponse(
              List.of(
                  new ProblemResponse(
                      PROBLEM_ID,
                      ProblemProvider.SWEA,
                      "1249",
                      "예제 문제",
                      "https://example.com/problems/1249",
                      "D4"))));
    }
  }
}
