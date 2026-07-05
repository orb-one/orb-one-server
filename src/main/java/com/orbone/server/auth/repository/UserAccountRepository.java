package com.orbone.server.auth.repository;

import com.orbone.server.auth.entity.UserAccount;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

@Profile("db")
public interface UserAccountRepository extends JpaRepository<UserAccount, String> {

  Optional<UserAccount> findByUsername(String username);

  boolean existsByUsername(String username);
}
