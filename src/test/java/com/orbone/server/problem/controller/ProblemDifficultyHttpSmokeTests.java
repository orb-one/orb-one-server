package com.orbone.server.problem.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.orbone.server.auth.jwt.JwtProvider;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

/** Runs real HTTP requests against the local mock-profile server; no shared data is changed. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "management.server.port=0")
@ActiveProfiles("mock")
class ProblemDifficultyHttpSmokeTests {

  @Autowired private TestRestTemplate client;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private JwtProvider jwtProvider;

  @ParameterizedTest
  @CsvSource(
      value = {"BOJ, 1000, BRONZE_5, BRONZE_5", "SWEA, 1204, D3, NULL"},
      nullValues = "NULL")
  void returnsRegisteredDifficultyOverHttp(
      String provider,
      String externalProblemId,
      String requestedDifficulty,
      String registeredDifficulty) {
    String groupPath = "/groups/" + UUID.randomUUID();
    ObjectNode problem = objectMapper.createObjectNode();
    problem.put("provider", provider);
    problem.put("externalProblemId", externalProblemId);
    problem.put("name", "난이도 스모크 테스트");
    problem.put("difficulty", requestedDifficulty);

    ObjectNode request = objectMapper.createObjectNode();
    request.putArray("problems").add(problem);
    request.put("name", "난이도 문제집");
    request.put("title", "난이도 연습");
    request.put("startDate", OffsetDateTime.now(ZoneOffset.UTC).plusDays(1).toString());
    request.put("endDate", OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).toString());

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set(
        HttpHeaders.COOKIE,
        "access_token=" + jwtProvider.createAccessToken(UUID.randomUUID().toString()));

    for (String resource : new String[] {"problem-sets", "practices"}) {
      ObjectNode creation = request.deepCopy();
      if (resource.equals("problem-sets")) {
        creation.remove(java.util.List.of("title", "startDate", "endDate"));
      } else {
        creation.remove("name");
      }
      var created =
          client.postForEntity(
              groupPath + "/" + resource, new HttpEntity<>(creation, headers), JsonNode.class);
      assertThat(created.getStatusCode().value()).isEqualTo(201);
      assertThat(created.getBody()).isNotNull();
      assertRegisteredDifficulty(created.getBody(), registeredDifficulty);
      String idField = resource.equals("problem-sets") ? "problemSetId" : "practiceId";
      String id = created.getBody().path(idField).asText();
      assertThat(id).isNotBlank();

      ObjectNode addition = objectMapper.createObjectNode();
      ObjectNode anotherProblem = problem.deepCopy();
      addition.putArray("problems").add(anotherProblem);
      String addPath = groupPath + "/" + resource + "/" + id + "/problems";
      var added =
          client.postForEntity(addPath, new HttpEntity<>(addition, headers), JsonNode.class);
      assertThat(added.getStatusCode().value()).isEqualTo(200);
      assertThat(added.getBody()).isNotNull();
      assertRegisteredDifficulty(added.getBody(), registeredDifficulty);

      anotherProblem.remove("difficulty");
      creation.withArray("problems").removeAll().add(anotherProblem);
      assertThat(
              client
                  .postForEntity(
                      groupPath + "/" + resource,
                      new HttpEntity<>(creation, headers),
                      JsonNode.class)
                  .getStatusCode()
                  .value())
          .isEqualTo(400);
      assertThat(
              client
                  .postForEntity(addPath, new HttpEntity<>(addition, headers), JsonNode.class)
                  .getStatusCode()
                  .value())
          .isEqualTo(400);
    }
  }

  private void assertRegisteredDifficulty(JsonNode response, String registeredDifficulty) {
    JsonNode difficulty = response.path("problems").path(0).path("difficulty");
    if (registeredDifficulty == null) {
      assertThat(difficulty.isNull()).isTrue();
      return;
    }
    assertThat(difficulty.asText()).isEqualTo(registeredDifficulty);
  }
}
