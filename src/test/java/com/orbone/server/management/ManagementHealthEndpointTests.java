package com.orbone.server.management;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.support.integration.MariaDbIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "management.server.port=0")
@AutoConfigureRestTestClient
class ManagementHealthEndpointTests extends MariaDbIntegrationTest {

  @LocalServerPort private int applicationPort;
  @LocalManagementPort private int managementPort;

  @Autowired private RestTestClient client;

  @Test
  void readinessIncludesDatabaseWithoutExposingComponents() {
    assertPublicProbe("/actuator/health/readiness");
  }

  @Test
  void livenessDoesNotExposeComponents() {
    assertPublicProbe("/actuator/health/liveness");
  }

  @Test
  void managementEndpointIsNotServedFromTheApplicationPort() {
    var response =
        client
            .get()
            .uri(applicationUrl("/actuator/health/readiness"))
            .exchange()
            .expectBody(String.class)
            .returnResult();

    assertThat(response.getStatus().is2xxSuccessful()).isFalse();
    assertThat(response.getResponseBody()).doesNotContain("\"status\":\"UP\"");
  }

  private void assertPublicProbe(String path) {
    JsonNode body =
        client
            .get()
            .uri(managementUrl(path))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(JsonNode.class)
            .returnResult()
            .getResponseBody();
    assertThat(body).isNotNull();
    assertThat(body.path("status").asText()).isEqualTo("UP");
    assertThat(body.has("components")).isFalse();
    assertThat(body.has("details")).isFalse();
  }

  private String managementUrl(String path) {
    return "http://127.0.0.1:" + managementPort + path;
  }

  private String applicationUrl(String path) {
    return "http://127.0.0.1:" + applicationPort + path;
  }
}
