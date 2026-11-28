package com.orbone.server.problemset.service;

import com.orbone.server.problemset.dto.ProblemDrawRequest;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads eligible candidate IDs without writing or choosing any problems. */
@Service
@Profile("db")
public class ProblemDrawCandidateReader {

  private final ProblemDrawAccessGuard accessGuard;
  private final ProblemSetItemRepository problemSetItemRepository;

  public ProblemDrawCandidateReader(
      ProblemDrawAccessGuard accessGuard, ProblemSetItemRepository problemSetItemRepository) {
    this.accessGuard = accessGuard;
    this.problemSetItemRepository = problemSetItemRepository;
  }

  @Transactional(readOnly = true)
  public List<UUID> readCandidates(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemDrawRequest request) {
    accessGuard.requireDrawAccess(groupId, problemSetId, requesterId, request.practiceId());

    String difficulty = request.difficulty() == null ? null : request.difficulty().trim();
    List<UUID> candidates =
        problemSetItemRepository.findDrawCandidateIds(
            problemSetId, request.provider(), difficulty, request.practiceId());

    List<UUID> exclusions = request.excludeProblemIds();
    if (exclusions == null || exclusions.isEmpty()) {
      return List.copyOf(candidates);
    }
    // Keep request-provided exclusions out of the SQL parameter list.
    var excludedIds = new HashSet<>(exclusions);
    return candidates.stream().filter(id -> !excludedIds.contains(id)).toList();
  }
}
