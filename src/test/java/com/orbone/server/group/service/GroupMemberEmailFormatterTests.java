package com.orbone.server.group.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GroupMemberEmailFormatterTests {

  @Test
  void returnsFullEmailWhenRequesterCanViewIt() {
    assertThat(GroupMemberEmailFormatter.format("member@example.com", true))
        .isEqualTo("member@example.com");
  }

  @Test
  void masksAllButFirstTwoLocalPartCharactersForMember() {
    assertThat(GroupMemberEmailFormatter.format("member@example.com", false))
        .isEqualTo("me***@example.com");
  }

  @Test
  void masksOneCharacterLocalPartSafely() {
    assertThat(GroupMemberEmailFormatter.format("m@example.com", false))
        .isEqualTo("m***@example.com");
  }

  @Test
  void hidesMalformedEmailCompletely() {
    assertThat(GroupMemberEmailFormatter.format("not-an-email", false)).isEqualTo("***");
  }
}
