package com.example.dedus.user;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<CurrentUserResponse> list(@AuthenticationPrincipal Jwt jwt,
                                          @RequestParam(defaultValue = "") @Size(max = 320) String email,
                                          @RequestParam(defaultValue = "0") @Min(0) @Max(100000000) int page) {
        return userService.list(Long.parseLong(jwt.getSubject()), email.strip(), page);
    }

    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getCurrentUser(Long.parseLong(jwt.getSubject()));
    }

    @PutMapping("/{userId}/roles/{role}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void putRole(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long userId,
            @PathVariable UserRole role
    ) {
        Long actorId = Long.valueOf(Objects.requireNonNull(jwt.getSubject()));
        userService.giveRole(actorId, userId, role);
    }

    @DeleteMapping("/{userId}/roles/{role}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRole(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long userId,
            @PathVariable UserRole role
    ) {
        Long actorId = Long.valueOf(Objects.requireNonNull(jwt.getSubject()));
        userService.removeRole(actorId, userId, role);
    }
}
