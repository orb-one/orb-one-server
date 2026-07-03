package com.orbone.server.auth.service;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.orbone.server.auth.dto.RegisterRequest;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;

@Service
@Profile("db")
public class RegisterService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public RegisterService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegisterRequest request) {
        if (userAccountRepository.existsByUsername(request.email())) {
            throw new DuplicateEmailException(request.email());
        }

        String hashedPassphrase = passwordEncoder.encode(request.password());
        UserAccount userAccount = UserAccount.create(
                request.email(),
                request.nickname(),
                hashedPassphrase);

        try {
            userAccountRepository.saveAndFlush(userAccount);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateEmailException(request.email());
        }
    }
}
