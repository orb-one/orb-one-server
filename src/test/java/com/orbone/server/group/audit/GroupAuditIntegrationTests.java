package com.orbone.server.group.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.service.GroupMembershipRequiredException;
import com.orbone.server.group.service.GroupOwnerRequiredException;
import com.orbone.server.group.service.GroupService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "app.group.audit.enabled=true")
@AutoConfigureMockMvc
class GroupAuditIntegrationTests {

  private static final UUID USER_ID = UUID.fromString("70000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("70000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;
  @MockitoBean private GroupService groupService;
  @MockitoBean private GroupAuditLogger auditLogger;

  @Test
  void logsForbiddenGroupHomeWithResponseRequestId() throws Exception {
    doThrow(new GroupMembershipRequiredException())
        .when(groupService)
        .getGroupHome(GROUP_ID, USER_ID);

    MvcResult response =
        mockMvc
            .perform(
                get("/groups/{groupId}", GROUP_ID)
                    .servletPath("/groups/" + GROUP_ID)
                    .cookie(accessTokenCookie()))
            .andExpect(status().isForbidden())
            .andReturn();

    GroupAuditEvent event = capturedEvent();
    assertThat(event.action()).isEqualTo(GroupAuditAction.GROUP_HOME_ACCESS);
    assertThat(event.result()).isEqualTo(GroupAuditResult.REJECTED_AUTHORIZATION);
    assertThat(event.requestId()).isEqualTo(response.getResponse().getHeader("X-Request-Id"));
  }

  @Test
  void logsOwnerPermissionFailureWithoutPathIds() throws Exception {
    doThrow(new GroupOwnerRequiredException())
        .when(groupService)
        .updateGroupName(any(), any(), any());

    mockMvc
        .perform(
            patch("/groups/{groupId}", GROUP_ID)
                .servletPath("/groups/" + GROUP_ID)
                .cookie(accessTokenCookie())
                .contentType("application/json")
                .content("{\"name\":\"Renamed group\"}"))
        .andExpect(status().isForbidden());

    GroupAuditEvent event = capturedEvent();
    assertThat(event.action()).isEqualTo(GroupAuditAction.GROUP_NAME_CHANGE);
    assertThat(event.result()).isEqualTo(GroupAuditResult.REJECTED_AUTHORIZATION);
  }

  @Test
  void doesNotLogSuccessfulGroupHomeRead() throws Exception {
    when(groupService.getGroupHome(GROUP_ID, USER_ID))
        .thenReturn(new GroupHomeResponse(GROUP_ID, "Group", List.of()));

    mockMvc
        .perform(
            get("/groups/{groupId}", GROUP_ID)
                .servletPath("/groups/" + GROUP_ID)
                .cookie(accessTokenCookie()))
        .andExpect(status().isOk());

    verify(auditLogger, never()).log(any());
  }

  private GroupAuditEvent capturedEvent() {
    ArgumentCaptor<GroupAuditEvent> captor = ArgumentCaptor.forClass(GroupAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    return captor.getValue();
  }

  private Cookie accessTokenCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(USER_ID.toString()));
  }
}
