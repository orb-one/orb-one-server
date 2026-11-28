package com.orbone.server.problemset.service;

import com.orbone.server.problem.service.ProblemCatalogService;
import com.orbone.server.problemset.dto.ProblemDrawRequest;
import com.orbone.server.problemset.dto.ProblemDrawResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class ProblemDrawService {

  private final ProblemDrawCandidateReader candidateReader;
  private final ProblemCatalogService catalog;

  public ProblemDrawService(
      ProblemDrawCandidateReader candidateReader, ProblemCatalogService catalog) {
    this.candidateReader = candidateReader;
    this.catalog = catalog;
  }

  @Transactional(readOnly = true)
  public ProblemDrawResponse draw(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemDrawRequest request) {
    var candidates = candidateReader.readCandidates(groupId, problemSetId, requesterId, request);
    int count = request.count();
    if (candidates.size() < count) {
      throw new InsufficientProblemCandidatesException(count, candidates.size());
    }

    // Shuffle a copy, then hydrate only the requested number of catalog entries.
    var shuffled = new ArrayList<>(candidates);
    Collections.shuffle(shuffled, ThreadLocalRandom.current());
    return new ProblemDrawResponse(catalog.findAll(shuffled.subList(0, count)));
  }
}
