package com.orbone.server.problem.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.orbone.server.auth.jwt.JwtProvider;
import java.time.LocalDateTime;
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
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("mock")
class ProblemDifficultyHttpSmokeTests {

  @Autowired private TestRestTemplate client;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private JwtProvider jwtProvider;

  @ParameterizedTest
  @CsvSource({"BOJ, BRONZE_5", "SWEA, D3", "LEETCODE, EASY"})
  void createsAndAddsProblemsWithDifficultyOverHttp(String provider, String difficulty) {
    String groupPath = "/groups/" + UUID.randomUUID();
    ObjectNode problem = objectMapper.createObjectNode();
    problem.put("provider", provider);
    problem.put("externalProblemId", "1000");
    problem.put("name", "난이도 스모크 테스트");
    problem.put("difficulty", difficulty);

    ObjectNode request = objectMapper.createObjectNode();
    request.putArray("problems").add(problem);
    request.put("name", "난이도 문제집");
    request.put("title", "난이도 연습");
    request.put("startDate", LocalDateTime.now().plusDays(1).toString());
    request.put("endDate", LocalDateTime.now().plusDays(2).toString());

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
      assertThat(created.getBody().path("problems").path(0).path("difficulty").asText())
          .isEqualTo(difficulty);
      String idField = resource.equals("problem-sets") ? "problemSetId" : "practiceId";
      String id = created.getBody().path(idField).asText();
      assertThat(id).isNotBlank();

      ObjectNode addition = objectMapper.createObjectNode();
      ObjectNode anotherProblem = problem.deepCopy();
      anotherProblem.put("externalProblemId", "1001");
      addition.putArray("problems").add(anotherProblem);
      String addPath = groupPath + "/" + resource + "/" + id + "/problems";
      var added =
          client.postForEntity(addPath, new HttpEntity<>(addition, headers), JsonNode.class);
      assertThat(added.getStatusCode().value()).isEqualTo(200);
      assertThat(added.getBody()).isNotNull();
      assertThat(added.getBody().path("problems").path(0).path("difficulty").asText())
          .isEqualTo(difficulty);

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
}
