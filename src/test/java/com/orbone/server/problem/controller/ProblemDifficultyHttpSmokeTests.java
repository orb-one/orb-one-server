package com.orbone.server.problem.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.auth.jwt.JwtProvider;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Runs real HTTP requests against the local mock-profile server; no shared data is changed. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "management.server.port=0")
@ActiveProfiles("mock")
@AutoConfigureRestTestClient
class ProblemDifficultyHttpSmokeTests {

  @Autowired private RestTestClient client;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private JwtProvider jwtProvider;

  @ParameterizedTest
  @CsvSource(
      value = {
        "10000000-0000-0000-0000-000000000001, BRONZE_5",
        "10000000-0000-0000-0000-000000000002, NULL"
      },
      nullValues = "NULL")
  void returnsRegisteredDifficultyOverHttp(UUID problemId, String registeredDifficulty) {
    String groupPath = "/groups/" + UUID.randomUUID();
    ObjectNode request = objectMapper.createObjectNode();
    request.putArray("problemIds").add(problemId.toString());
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
      JsonNode created = postProblemRequest(groupPath + "/" + resource, headers, creation, 201);
      assertRegisteredDifficulty(created, registeredDifficulty);
      String idField = resource.equals("problem-sets") ? "problemSetId" : "practiceId";
      String id = created.path(idField).asText();
      assertThat(id).isNotBlank();

      ObjectNode addition = objectMapper.createObjectNode();
      addition.putArray("problemIds").add(problemId.toString());
      String addPath = groupPath + "/" + resource + "/" + id + "/problems";
      JsonNode added = postProblemRequest(addPath, headers, addition, 200);
      assertRegisteredDifficulty(added, registeredDifficulty);
    }
  }

  private JsonNode postProblemRequest(
      String path, HttpHeaders headers, ObjectNode body, int status) {
    JsonNode response =
        client
            .post()
            .uri(path)
            .headers(requestHeaders -> requestHeaders.putAll(headers))
            .body(body)
            .exchange()
            .expectStatus()
            .isEqualTo(status)
            .expectBody(JsonNode.class)
            .returnResult()
            .getResponseBody();
    assertThat(response).isNotNull();
    return response;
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
