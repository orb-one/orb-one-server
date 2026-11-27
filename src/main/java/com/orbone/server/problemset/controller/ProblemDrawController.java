package com.orbone.server.problemset.controller;

import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.problemset.dto.ProblemDrawRequest;
import com.orbone.server.problemset.dto.ProblemDrawResponse;
import com.orbone.server.problemset.service.ProblemDrawService;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("db")
@RequireActiveUser
public class ProblemDrawController implements ProblemDrawApi {

  private final ProblemDrawService drawService;

  public ProblemDrawController(ProblemDrawService drawService) {
    this.drawService = drawService;
  }

  @Override
  public ResponseEntity<ProblemDrawResponse> drawProblems(
      UUID groupId, UUID problemSetId, String requesterId, ProblemDrawRequest request) {
    return ProblemDrawApi.preview(
        drawService.draw(groupId, problemSetId, UUID.fromString(requesterId), request));
  }
}
