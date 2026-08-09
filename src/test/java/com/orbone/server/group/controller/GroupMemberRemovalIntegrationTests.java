package com.orbone.server.group.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.service.GroupMemberNotFoundException;
import com.orbone.server.group.service.GroupNotFoundException;
import com.orbone.server.group.service.GroupOwnerRequiredException;
import com.orbone.server.group.service.GroupService;
import com.orbone.server.group.service.InvalidGroupMemberRemovalException;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class GroupMemberRemovalIntegrationTests {

  private static final UUID OWNER_ID = UUID.fromString("30000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("30000000-0000-0000-0000-000000000002");
  private static final UUID MEMBER_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private GroupService groupService;

  @Test
  void removeMemberReturnsNoContent() throws Exception {
    mockMvc.perform(removeMemberRequest()).andExpect(status().isNoContent());

    verify(groupService).removeMember(GROUP_ID, OWNER_ID, MEMBER_ID);
  }

  @Test
  void removeMemberReturnsBadRequestCodeForSelfRemoval() throws Exception {
    doThrow(new InvalidGroupMemberRemovalException())
        .when(groupService)
        .removeMember(GROUP_ID, OWNER_ID, OWNER_ID);

    mockMvc
        .perform(removeMemberRequest(OWNER_ID))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("GROUP_MEMBER_REMOVAL_INVALID"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void removeMemberReturnsForbiddenCodeForNonOwner() throws Exception {
    doThrow(new GroupOwnerRequiredException())
        .when(groupService)
        .removeMember(GROUP_ID, OWNER_ID, MEMBER_ID);

    mockMvc
        .perform(removeMemberRequest())
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("GROUP_OWNER_REQUIRED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void removeMemberReturnsNotFoundCodeForMissingGroup() throws Exception {
    doThrow(new GroupNotFoundException())
        .when(groupService)
        .removeMember(GROUP_ID, OWNER_ID, MEMBER_ID);

    mockMvc
        .perform(removeMemberRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void removeMemberReturnsNotFoundCodeForMissingMember() throws Exception {
    doThrow(new GroupMemberNotFoundException())
        .when(groupService)
        .removeMember(GROUP_ID, OWNER_ID, MEMBER_ID);

    mockMvc
        .perform(removeMemberRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_MEMBER_NOT_FOUND"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void removeMemberWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(delete("/groups/{groupId}/members/{memberId}", GROUP_ID, MEMBER_ID).with(csrf()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void removeMemberReturnsBadRequestForMalformedGroupId() throws Exception {
    mockMvc
        .perform(
            delete("/groups/{groupId}/members/{memberId}", "invalid-group-id", MEMBER_ID)
                .with(csrf())
                .cookie(
                    new Cookie("access_token", jwtProvider.createAccessToken(OWNER_ID.toString()))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PATH_VARIABLE"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());

    verifyNoInteractions(groupService);
  }

  private MockHttpServletRequestBuilder removeMemberRequest() {
    return removeMemberRequest(MEMBER_ID);
  }

  private MockHttpServletRequestBuilder removeMemberRequest(UUID memberId) {
    return delete("/groups/{groupId}/members/{memberId}", GROUP_ID, memberId)
        .with(csrf())
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(OWNER_ID.toString())));
  }
}
