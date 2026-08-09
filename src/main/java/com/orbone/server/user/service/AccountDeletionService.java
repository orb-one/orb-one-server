package com.orbone.server.user.service;

import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.common.security.ActiveUserNotFoundException;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class AccountDeletionService {

  private final UserAccountRepository userAccountRepository;
  private final GroupRepository groupRepository;
  private final GroupMemberRepository groupMemberRepository;

  public AccountDeletionService(
      UserAccountRepository userAccountRepository,
      GroupRepository groupRepository,
      GroupMemberRepository groupMemberRepository) {
    this.userAccountRepository = userAccountRepository;
    this.groupRepository = groupRepository;
    this.groupMemberRepository = groupMemberRepository;
  }

  @Transactional
  public void deleteAccount(String userId) {
    UUID groupOwnerId = UUID.fromString(userId);
    if (groupRepository.existsByOwnerId(groupOwnerId)) {
      throw new UserOwnsGroupException();
    }

    if (!userAccountRepository.existsById(userId)) {
      throw new ActiveUserNotFoundException();
    }

    groupMemberRepository.deleteByUserId(groupOwnerId);
    userAccountRepository.deleteById(userId);
  }
}
