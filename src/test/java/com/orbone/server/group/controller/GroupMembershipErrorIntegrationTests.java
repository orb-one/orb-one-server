package com.orbone.server.group.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.common.dto.PageResponse;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupMemberResponse;
import com.orbone.server.group.service.GroupAlreadyJoinedException;
import com.orbone.server.group.service.GroupMemberNotFoundException;
import com.orbone.server.group.service.GroupMembershipRequiredException;
import com.orbone.server.group.service.GroupNotFoundException;
import com.orbone.server.group.service.GroupService;
import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class GroupMembershipErrorIntegrationTests {

  private static final UUID USER_ID = UUID.fromString("70000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("70000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private GroupService groupService;

  @Test
  void getAllGroupsIncludesCurrentUsersMembership() throws Exception {
    when(groupService.getAllGroups(USER_ID, 0, 20))
        .thenReturn(
            new PageResponse<>(
                List.of(
                    new com.orbone.server.group.dto.GroupSummaryResponse(
                        GROUP_ID, "알고리즘 스터디", "소유자", LocalDateTime.of(2026, 8, 20, 20, 0), true)),
                0,
                20,
                1,
                false));

    mockMvc
        .perform(get("/groups").cookie(accessTokenCookie()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].groupId").value(GROUP_ID.toString()))
        .andExpect(jsonPath("$.items[0].isMember").value(true))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(20))
        .andExpect(jsonPath("$.totalCount").value(1))
        .andExpect(jsonPath("$.hasNext").value(false));

    verify(groupService).getAllGroups(USER_ID, 0, 20);
  }

  @Test
  void getGroupHomeReturnsNotFoundErrorResponse() throws Exception {
    doThrow(new GroupNotFoundException()).when(groupService).getGroupHome(GROUP_ID, USER_ID);

    mockMvc
        .perform(get("/groups/{groupId}", GROUP_ID).cookie(accessTokenCookie()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void getGroupHomeReturnsForbiddenErrorResponseForNonMember() throws Exception {
    doThrow(new GroupMembershipRequiredException())
        .when(groupService)
        .getGroupHome(GROUP_ID, USER_ID);

    mockMvc
        .perform(get("/groups/{groupId}", GROUP_ID).cookie(accessTokenCookie()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("GROUP_MEMBERSHIP_REQUIRED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void getGroupHomeIncludesMemberEmailDisplayValue() throws Exception {
    UUID memberId = UUID.fromString("70000000-0000-0000-0000-000000000003");
    when(groupService.getGroupHome(GROUP_ID, USER_ID))
        .thenReturn(
            new GroupHomeResponse(
                GROUP_ID,
                "알고리즘 스터디",
                List.of(
                    new GroupMemberResponse(
                        memberId, "멤버", "me***@example.com", GroupRole.MEMBER))));

    mockMvc
        .perform(get("/groups/{groupId}", GROUP_ID).cookie(accessTokenCookie()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.members[0].userId").value(memberId.toString()))
        .andExpect(jsonPath("$.members[0].nickname").value("멤버"))
        .andExpect(jsonPath("$.members[0].email").value("me***@example.com"))
        .andExpect(jsonPath("$.members[0].role").value("MEMBER"));
  }

  @Test
  void joinGroupReturnsConflictErrorResponseForExistingMember() throws Exception {
    doThrow(new GroupAlreadyJoinedException()).when(groupService).joinGroup(GROUP_ID, USER_ID);

    mockMvc
        .perform(post("/groups/{groupId}/members", GROUP_ID).cookie(accessTokenCookie()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("GROUP_ALREADY_JOINED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void leaveGroupReturnsNotFoundErrorResponseForMissingMembership() throws Exception {
    doThrow(new GroupMemberNotFoundException()).when(groupService).leaveGroup(GROUP_ID, USER_ID);

    mockMvc
        .perform(delete("/groups/{groupId}/members/me", GROUP_ID).cookie(accessTokenCookie()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_MEMBER_NOT_FOUND"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void groupMembershipEndpointWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(post("/groups/{groupId}/members", GROUP_ID))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  private Cookie accessTokenCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(USER_ID.toString()));
  }
}
