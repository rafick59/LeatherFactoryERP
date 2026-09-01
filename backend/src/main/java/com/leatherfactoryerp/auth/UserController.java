package com.leatherfactoryerp.auth;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public List<UserResponse> findUsers() {
        return authService.findUsers();
    }

    @GetMapping("/roles")
    public List<RoleResponse> findRoles() {
        return RoleResponse.all();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return authService.createUser(request);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        return authService.updateUser(id, request);
    }

    @PutMapping("/{id}/status")
    public UserResponse setUserActive(@PathVariable UUID id, @Valid @RequestBody UpdateUserStatusRequest request) {
        return authService.setUserActive(id, request.active());
    }

    @PutMapping("/{id}/password")
    public UserResponse changePassword(@PathVariable UUID id, @Valid @RequestBody ChangePasswordRequest request) {
        return authService.changePassword(id, request.password());
    }
}
