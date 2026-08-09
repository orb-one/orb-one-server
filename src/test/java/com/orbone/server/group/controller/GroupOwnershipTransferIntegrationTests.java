package com.orbone.server.group.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.dto.GroupOwnershipTransferResponse;
import com.orbone.server.group.service.GroupMemberNotFoundException;
import com.orbone.server.group.service.GroupNotFoundException;
import com.orbone.server.group.service.GroupOwnerRequiredException;
import com.orbone.server.group.service.GroupService;
import com.orbone.server.group.service.InvalidGroupOwnershipTransferException;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class GroupOwnershipTransferIntegrationTests {

  private static final UUID REQUESTER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
  private static final UUID NEW_OWNER_ID = UUID.fromString("10000000-0000-0000-0000-000000000003");

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private GroupService groupService;

  @Test
  void transferOwnershipReturnsOkResponse() throws Exception {
    when(groupService.transferOwnership(GROUP_ID, REQUESTER_ID, NEW_OWNER_ID))
        .thenReturn(
            new GroupOwnershipTransferResponse(
                GROUP_ID, REQUESTER_ID, NEW_OWNER_ID, "그룹 소유권이 이전되었습니다."));

    mockMvc
        .perform(ownershipTransferRequest())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.groupId").value(GROUP_ID.toString()))
        .andExpect(jsonPath("$.previousOwnerId").value(REQUESTER_ID.toString()))
        .andExpect(jsonPath("$.newOwnerId").value(NEW_OWNER_ID.toString()))
        .andExpect(jsonPath("$.message").value("그룹 소유권이 이전되었습니다."));

    verify(groupService).transferOwnership(GROUP_ID, REQUESTER_ID, NEW_OWNER_ID);
  }

  @Test
  void transferOwnershipReturnsBadRequestCodeForSameOwnerTarget() throws Exception {
    when(groupService.transferOwnership(GROUP_ID, REQUESTER_ID, REQUESTER_ID))
        .thenThrow(new InvalidGroupOwnershipTransferException());

    mockMvc
        .perform(ownershipTransferRequest(REQUESTER_ID))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("GROUP_OWNERSHIP_TRANSFER_INVALID"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void transferOwnershipReturnsForbiddenCodeForNonOwnerRequester() throws Exception {
    when(groupService.transferOwnership(GROUP_ID, REQUESTER_ID, NEW_OWNER_ID))
        .thenThrow(new GroupOwnerRequiredException());

    mockMvc
        .perform(ownershipTransferRequest())
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("GROUP_OWNER_REQUIRED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void transferOwnershipReturnsNotFoundCodeForNonMemberTarget() throws Exception {
    when(groupService.transferOwnership(GROUP_ID, REQUESTER_ID, NEW_OWNER_ID))
        .thenThrow(new GroupMemberNotFoundException());

    mockMvc
        .perform(ownershipTransferRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_MEMBER_NOT_FOUND"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void transferOwnershipReturnsNotFoundCodeForMissingGroup() throws Exception {
    when(groupService.transferOwnership(GROUP_ID, REQUESTER_ID, NEW_OWNER_ID))
        .thenThrow(new GroupNotFoundException());

    mockMvc
        .perform(ownershipTransferRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void transferOwnershipWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            patch("/groups/{groupId}/owner", GROUP_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newOwnerId\":\"" + NEW_OWNER_ID + "\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void transferOwnershipReturnsBadRequestForMalformedGroupId() throws Exception {
    mockMvc
        .perform(
            patch("/groups/{groupId}/owner", "invalid-group-id")
                .with(csrf())
                .cookie(accessTokenCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"newOwnerId\":\"" + NEW_OWNER_ID + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PATH_VARIABLE"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());

    verifyNoInteractions(groupService);
  }

  private MockHttpServletRequestBuilder ownershipTransferRequest() {
    return ownershipTransferRequest(NEW_OWNER_ID);
  }

  private MockHttpServletRequestBuilder ownershipTransferRequest(UUID newOwnerId) {
    return patch("/groups/{groupId}/owner", GROUP_ID)
        .with(csrf())
        .cookie(accessTokenCookie())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"newOwnerId\":\"" + newOwnerId + "\"}");
  }

  private Cookie accessTokenCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString()));
  }
}
