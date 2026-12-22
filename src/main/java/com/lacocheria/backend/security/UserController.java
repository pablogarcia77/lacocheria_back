package com.lacocheria.backend.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserManagementService service;

    public UserController(UserManagementService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserResponse> list() {
        return service.list().stream().map(UserResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return UserResponse.from(service.create(request.username(), request.password(), request.role()));
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return UserResponse.from(service.update(id, request.username(), request.password(), request.role()));
    }

    @PutMapping("/{id}/status")
    public UserResponse setStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return UserResponse.from(service.setStatus(id, request.active()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 100) String username,
            @NotBlank String password,
            @NotNull UserRole role) {
    }

    public record UpdateUserRequest(
            @NotBlank @Size(max = 100) String username,
            String password,
            @NotNull UserRole role) {
    }

    public record StatusRequest(@NotNull Boolean active) {
    }

    public record UserResponse(Long id, String username, UserRole role, boolean active) {
        public static UserResponse from(UserAccount account) {
            return new UserResponse(account.getId(), account.getUsername(), account.getRole(), account.isActive());
        }
    }
}
