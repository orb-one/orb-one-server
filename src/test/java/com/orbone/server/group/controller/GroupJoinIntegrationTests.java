package com.orbone.server.group.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.service.GroupNotFoundException;
import com.orbone.server.group.service.GroupService;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class GroupJoinIntegrationTests {

  private static final UUID USER_ID = UUID.fromString("50000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("50000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private GroupService groupService;

  @Test
  void joinGroupReturnsNotFoundCodeForMissingGroup() throws Exception {
    when(groupService.joinGroup(GROUP_ID, USER_ID)).thenThrow(new GroupNotFoundException());

    mockMvc
        .perform(
            post("/groups/{groupId}/members", GROUP_ID)
                .with(csrf())
                .cookie(
                    new Cookie("access_token", jwtProvider.createAccessToken(USER_ID.toString()))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
  }
}
