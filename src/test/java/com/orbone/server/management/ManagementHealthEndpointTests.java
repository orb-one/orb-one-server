package com.orbone.server.management;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "management.server.port=0")
class ManagementHealthEndpointTests extends MariaDbIntegrationTest {

  @LocalServerPort private int applicationPort;
  @LocalManagementPort private int managementPort;

  @Autowired private TestRestTemplate client;
  @Autowired private ObjectMapper objectMapper;

  @Test
  void readinessIncludesDatabaseWithoutExposingComponents() throws Exception {
    ResponseEntity<String> response =
        client.getForEntity(managementUrl("/actuator/health/readiness"), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    JsonNode body = objectMapper.readTree(response.getBody());
    assertThat(body.path("status").asText()).isEqualTo("UP");
    assertThat(body.has("components")).isFalse();
    assertThat(body.has("details")).isFalse();
  }

  @Test
  void livenessDoesNotExposeComponents() throws Exception {
    ResponseEntity<String> response =
        client.getForEntity(managementUrl("/actuator/health/liveness"), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    JsonNode body = objectMapper.readTree(response.getBody());
    assertThat(body.path("status").asText()).isEqualTo("UP");
    assertThat(body.has("components")).isFalse();
    assertThat(body.has("details")).isFalse();
  }

  @Test
  void managementEndpointIsNotServedFromTheApplicationPort() {
    ResponseEntity<String> response =
        client.getForEntity(applicationUrl("/actuator/health/readiness"), String.class);

    assertThat(response.getStatusCode().is2xxSuccessful()).isFalse();
    assertThat(response.getBody()).doesNotContain("\"status\":\"UP\"");
  }

  private String managementUrl(String path) {
    return "http://127.0.0.1:" + managementPort + path;
  }

  private String applicationUrl(String path) {
    return "http://127.0.0.1:" + applicationPort + path;
  }
}
