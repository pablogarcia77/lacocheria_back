package com.lacocheria.backend.security;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserManagementService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserManagementService(UserAccountRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserAccount> list() {
        return users.findAllByOrderByIdAsc();
    }

    @Transactional
    public UserAccount create(String requestedUsername, String password, UserRole role) {
        String username = requestedUsername.trim();
        ensureUsernameAvailable(username, null);
        UserAccount account = new UserAccount(username, passwordEncoder.encode(password), role);
        return save(account);
    }

    @Transactional
    public UserAccount update(Long id, String requestedUsername, String password, UserRole role) {
        UserAccount account = find(id);
        String username = requestedUsername.trim();
        ensureUsernameAvailable(username, id);
        account.setUsername(username);
        account.setRole(role);
        if (password != null) {
            if (password.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password cannot be blank");
            }
            account.setPasswordHash(passwordEncoder.encode(password));
        }
        return save(account);
    }

    @Transactional
    public void delete(Long id) {
        users.delete(find(id));
    }

    private UserAccount find(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void ensureUsernameAvailable(String username, Long exceptId) {
        users.findByUsername(username).ifPresent(existing -> {
            if (!existing.getId().equals(exceptId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
            }
        });
    }

    private UserAccount save(UserAccount account) {
        try {
            return users.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists", exception);
        }
    }
}
