package com.orbone.server.user.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.MyGroupResponse;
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
class UserMyGroupsIntegrationTests {

  private static final UUID USER_ID = UUID.fromString("60000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("60000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private GroupService groupService;

  @Test
  void getMyGroupsReturnsAuthenticatedUsersGroups() throws Exception {
    when(groupService.getMyGroups(USER_ID))
        .thenReturn(
            List.of(
                new MyGroupResponse(
                    GROUP_ID, "알고리즘 스터디", GroupRole.MEMBER, LocalDateTime.of(2026, 8, 4, 12, 0))));

    mockMvc
        .perform(get("/users/me/groups").cookie(accessTokenCookie()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].groupId").value(GROUP_ID.toString()))
        .andExpect(jsonPath("$[0].name").value("알고리즘 스터디"))
        .andExpect(jsonPath("$[0].role").value("MEMBER"))
        .andExpect(jsonPath("$[0].createdAt").isNotEmpty());

    verify(groupService).getMyGroups(USER_ID);
  }

  @Test
  void getMyGroupsWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(get("/users/me/groups"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  private Cookie accessTokenCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(USER_ID.toString()));
  }
}
