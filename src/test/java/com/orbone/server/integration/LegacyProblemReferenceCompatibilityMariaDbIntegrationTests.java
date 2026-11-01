package com.orbone.server.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.problem.service.ProblemReferenceResolver;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.problem-reference.legacy-auto-create-enabled=true")
class LegacyProblemReferenceCompatibilityMariaDbIntegrationTests extends MariaDbIntegrationTest {

  @Autowired private ProblemReferenceResolver problemReferenceResolver;
  @Autowired private ProblemRepository problemRepository;

  @AfterEach
  void clearDatabase() {
    problemRepository.deleteAll();
  }

  @Test
  void createsUnknownLegacyProblemOnlyForCompatibilityRollout() {
    ProblemRequest request =
        new ProblemRequest(
            ProblemProvider.BOJ,
            "9999",
            "레거시 문제",
            "https://www.acmicpc.net/problem/9999",
            "GOLD_1");

    var result = problemReferenceResolver.resolveExisting(List.of(request), null);

    assertThat(result).hasSize(1);
    assertThat(problemRepository.count()).isEqualTo(1);
    var persisted = problemRepository.findAll().get(0);
    assertThat(persisted.getProvider()).isEqualTo(ProblemProvider.BOJ);
    assertThat(persisted.getExternalProblemId()).isEqualTo("9999");
    assertThat(persisted.getName()).isEqualTo("레거시 문제");
    assertThat(persisted.getUrl()).isEqualTo("https://www.acmicpc.net/problem/9999");
    assertThat(persisted.getDifficulty()).isEqualTo("GOLD_1");
  }
}
