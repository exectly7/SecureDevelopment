package com.example.dedus.auth;

import com.example.dedus.auth.exeption.InvalidEmailCodeException;
import com.example.dedus.auth.request.ChangePasswordRequest;
import com.example.dedus.auth.request.LoginRequest;
import com.example.dedus.auth.request.RegisterRequest;
import com.example.dedus.auth.request.CodePasswordRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthRateLimit rateLimit;

    public AuthController(AuthService authService, AuthRateLimit rateLimit) {
        this.authService = authService;
        this.rateLimit = rateLimit;
    }

    @GetMapping("/ping")
    public String ping() {
        return "pong";
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@Valid @RequestBody RegisterRequest request) {
        try {
            authService.register(request);
        } catch (DataIntegrityViolationException ex) {
            // Две одновременные регистрации одного адреса.
            if (!(ex.getMostSpecificCause() instanceof SQLException sql)
                    || !"23505".equals(sql.getSQLState())) throw ex;
            authService.resendVerificationCode(request.email());
        }
    }

    @PostMapping(value = "/login", consumes = "application/json")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return sessionResponse(authService.login(request));
    }

    // Браузер не может добавить этот заголовок при отправке формы с другого сайта.
    @PostMapping(value = "/refresh", headers = "X-Requested-With=XMLHttpRequest")
    public ResponseEntity<AuthResponse> refresh(@CookieValue(name = "refreshToken", defaultValue = "") String refreshToken) {
        var session = authService.refresh(refreshToken);
        if (session == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
        }
        return sessionResponse(session);
    }

    @PostMapping(value = "/logout", headers = "X-Requested-With=XMLHttpRequest")
    public ResponseEntity<Void> logout(@CookieValue(name = "refreshToken", defaultValue = "") String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private ResponseEntity<AuthResponse> sessionResponse(AuthService.Session session) {
        Duration remaining = Duration.between(Instant.now(), session.expiresAt());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshToken(), remaining))
                .body(session.access());
    }

    private String cookie(String value, Duration lifetime) {
        return ResponseCookie.from("refreshToken", value)
                .httpOnly(true).secure(true).sameSite("Lax").path("/api/auth")
                .maxAge(lifetime.isNegative() ? Duration.ZERO : lifetime).build().toString();
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Void> handleStatus(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).build();
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(Long.parseLong(jwt.getSubject()), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyEmail(@Valid @RequestBody CodePasswordRequest request) {
        authService.verifyEmail(request);
    }

    @PostMapping("/resend-verification-code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resendVerificationCode(@Valid @RequestBody EmailRequest request) {
        authService.resendVerificationCode(request.email());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgotPassword(@Valid @RequestBody EmailRequest request) {
        authService.requestPasswordReset(request.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody CodePasswordRequest request) {
        authService.resetPassword(request);
    }

    public record EmailRequest(@NotBlank @Email @Size(max = 320) String email) {
        public EmailRequest {
            if (email != null) email = email.strip();
        }
    }

    @ExceptionHandler(InvalidEmailCodeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidCode() {}

    @ModelAttribute
    public void limitAttempts(HttpServletRequest http) {
        String path = http.getServletPath();
        String action = path.substring(path.lastIndexOf('/') + 1);
        if (action.equals("ping") || action.equals("refresh") || action.equals("logout")) return;
        if (!rateLimit.allow(action, http.getRemoteAddr())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
    }
}
