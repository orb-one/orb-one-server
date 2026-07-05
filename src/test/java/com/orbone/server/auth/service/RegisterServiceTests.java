package com.orbone.server.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.orbone.server.auth.dto.RegisterRequest;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;

class RegisterServiceTests {

    private final UserAccountRepository userAccountRepository =
            mock(UserAccountRepository.class);
    private final PasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();
    private final RegisterService registerService =
            new RegisterService(userAccountRepository, passwordEncoder);

    @Test
    void registerStoresUserWithHashedPassword() {
        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "password123!",
                "tester");

        when(userAccountRepository.existsByUsername(request.email()))
                .thenReturn(false);

        registerService.register(request);

        ArgumentCaptor<UserAccount> captor =
                ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountRepository).saveAndFlush(captor.capture());

        UserAccount userAccount = captor.getValue();
        assertThat(userAccount.getId()).isNotBlank();
        assertThat(userAccount.getUsername()).isEqualTo(request.email());
        assertThat(userAccount.getNickname()).isEqualTo(request.nickname());
        assertThat(userAccount.getHashedPassphrase())
                .isNotEqualTo(request.password());
        assertThat(passwordEncoder.matches(
                request.password(),
                userAccount.getHashedPassphrase())).isTrue();
        assertThat(userAccount.getCreatedAt()).isNotNull();
        assertThat(userAccount.getUpdatedAt()).isNotNull();
    }

    @Test
    void registerRejectsExistingEmailBeforeSaving() {
        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "password123!",
                "tester");

        when(userAccountRepository.existsByUsername(request.email()))
                .thenReturn(true);

        assertThatThrownBy(() -> registerService.register(request))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void registerConvertsUniqueConstraintViolationToDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "password123!",
                "tester");

        when(userAccountRepository.existsByUsername(request.email()))
                .thenReturn(false);
        when(userAccountRepository.saveAndFlush(any(UserAccount.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> registerService.register(request))
                .isInstanceOf(DuplicateEmailException.class);
    }
}
