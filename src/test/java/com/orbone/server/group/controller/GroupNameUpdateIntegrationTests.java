package com.orbone.server.group.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.dto.GroupNameUpdateRequest;
import com.orbone.server.group.dto.GroupNameUpdateResponse;
import com.orbone.server.group.service.GroupNotFoundException;
import com.orbone.server.group.service.GroupOwnerRequiredException;
import com.orbone.server.group.service.GroupService;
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
class GroupNameUpdateIntegrationTests {

  private static final UUID OWNER_ID = UUID.fromString("50000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("50000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private GroupService groupService;

  @Test
  void updateGroupNameReturnsUpdatedGroup() throws Exception {
    when(groupService.updateGroupName(GROUP_ID, OWNER_ID, new GroupNameUpdateRequest("변경된 그룹")))
        .thenReturn(new GroupNameUpdateResponse(GROUP_ID, "변경된 그룹"));

    mockMvc
        .perform(updateRequest("{\"name\":\"변경된 그룹\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.groupId").value(GROUP_ID.toString()))
        .andExpect(jsonPath("$.name").value("변경된 그룹"));

    verify(groupService).updateGroupName(GROUP_ID, OWNER_ID, new GroupNameUpdateRequest("변경된 그룹"));
  }

  @Test
  void updateGroupNameReturnsBadRequestForBlankName() throws Exception {
    mockMvc
        .perform(updateRequest("{\"name\":\"   \"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));

    verifyNoInteractions(groupService);
  }

  @Test
  void updateGroupNameReturnsForbiddenForNonOwner() throws Exception {
    when(groupService.updateGroupName(GROUP_ID, OWNER_ID, new GroupNameUpdateRequest("변경된 그룹")))
        .thenThrow(new GroupOwnerRequiredException());

    mockMvc
        .perform(updateRequest("{\"name\":\"변경된 그룹\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("GROUP_OWNER_REQUIRED"));
  }

  @Test
  void updateGroupNameReturnsNotFoundForMissingGroup() throws Exception {
    when(groupService.updateGroupName(GROUP_ID, OWNER_ID, new GroupNameUpdateRequest("변경된 그룹")))
        .thenThrow(new GroupNotFoundException());

    mockMvc
        .perform(updateRequest("{\"name\":\"변경된 그룹\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
  }

  @Test
  void updateGroupNameWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            patch("/groups/{groupId}", GROUP_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"변경된 그룹\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void updateGroupNameReturnsBadRequestForMalformedGroupId() throws Exception {
    mockMvc
        .perform(
            patch("/groups/{groupId}", "invalid-group-id")
                .cookie(accessTokenCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"변경된 그룹\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PATH_VARIABLE"));

    verifyNoInteractions(groupService);
  }

  private MockHttpServletRequestBuilder updateRequest(String content) {
    return patch("/groups/{groupId}", GROUP_ID)
        .cookie(accessTokenCookie())
        .contentType(MediaType.APPLICATION_JSON)
        .content(content);
  }

  private Cookie accessTokenCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(OWNER_ID.toString()));
  }
}
