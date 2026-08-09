package com.orbone.server.group.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.service.GroupNotEmptyException;
import com.orbone.server.group.service.GroupNotFoundException;
import com.orbone.server.group.service.GroupOwnerRequiredException;
import com.orbone.server.group.service.GroupService;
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
class GroupClosureIntegrationTests {

  private static final UUID OWNER_ID = UUID.fromString("40000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("40000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private GroupService groupService;

  @Test
  void closeGroupReturnsNoContent() throws Exception {
    mockMvc.perform(closeGroupRequest()).andExpect(status().isNoContent());

    verify(groupService).closeGroup(GROUP_ID, OWNER_ID);
  }

  @Test
  void closeGroupReturnsForbiddenCodeForNonOwner() throws Exception {
    doThrow(new GroupOwnerRequiredException()).when(groupService).closeGroup(GROUP_ID, OWNER_ID);

    mockMvc
        .perform(closeGroupRequest())
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("GROUP_OWNER_REQUIRED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void closeGroupReturnsNotFoundCodeForMissingGroup() throws Exception {
    doThrow(new GroupNotFoundException()).when(groupService).closeGroup(GROUP_ID, OWNER_ID);

    mockMvc
        .perform(closeGroupRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void closeGroupReturnsConflictCodeWhenOtherMembersRemain() throws Exception {
    doThrow(new GroupNotEmptyException()).when(groupService).closeGroup(GROUP_ID, OWNER_ID);

    mockMvc
        .perform(closeGroupRequest())
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_EMPTY"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void closeGroupWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(delete("/groups/{groupId}", GROUP_ID).with(csrf()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void closeGroupReturnsBadRequestForMalformedGroupId() throws Exception {
    mockMvc
        .perform(
            delete("/groups/{groupId}", "invalid-group-id")
                .with(csrf())
                .cookie(
                    new Cookie("access_token", jwtProvider.createAccessToken(OWNER_ID.toString()))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PATH_VARIABLE"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());

    verifyNoInteractions(groupService);
  }

  private MockHttpServletRequestBuilder closeGroupRequest() {
    return delete("/groups/{groupId}", GROUP_ID)
        .with(csrf())
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(OWNER_ID.toString())));
  }
}
