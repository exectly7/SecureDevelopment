package com.example.dedus.auth;

import com.example.dedus.auth.exeption.EmailAlreadyInUseException;
import com.example.dedus.auth.exeption.InvalidEmailCodeException;
import com.example.dedus.auth.request.LoginRequest;
import com.example.dedus.auth.request.RegisterRequest;
import com.example.dedus.auth.request.VerifyEmailRequest;
import com.example.dedus.auth.smtp.VerificationMailSender;
import com.example.dedus.auth.verification.EmailVerificationCode;
import com.example.dedus.auth.verification.EmailVerificationCodeRepository;
import com.example.dedus.user.*;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final EmailVerificationCodeRepository emailVerificationCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokens;
    static final Duration SESSION_LIFETIME = Duration.ofDays(7);
    private static final long CODE_LIFETIME_SECONDS = 600;
    private static final long RESEND_COOLDOWN_SECONDS = 60;
    private final ApplicationEventPublisher eventPublisher;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       EmailVerificationCodeRepository emailVerificationCodeRepository, ApplicationEventPublisher eventPublisher,
                       RefreshTokenRepository refreshTokens) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailVerificationCodeRepository = emailVerificationCodeRepository;
        this.eventPublisher = eventPublisher;
        this.refreshTokens = refreshTokens;
    }

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyInUseException();
        }

        User user = new User(
                request.email(),
                passwordEncoder.encode(request.password())
        );
        userRepository.save(user);

        issueVerificationCode(user, null, Instant.now());
    }

    record Session(AuthResponse access, String refreshToken, Instant expiresAt) {}

    @Transactional
    public Session login(LoginRequest request) {
        User user = userRepository.findByEmailForUpdate(request.email()).orElse(null);
        if (user == null || request.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!user.isEmailVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Instant now = Instant.now();
        refreshTokens.deleteExpired(now);
        return issueSession(user, UUID.randomUUID(), now.plus(SESSION_LIFETIME));
    }

    @Transactional
    public Session refresh(String rawToken) {
        String hash = hashToken(rawToken);
        // Смена пароля, выход и обновление сессии берут блокировку пользователя в одном порядке.
        User user = refreshTokens.findOwner(hash).flatMap(userRepository::findForUpdateById).orElse(null);
        if (user == null || !user.isEmailVerified()) return null;

        var token = refreshTokens.findByTokenHash(hash).orElse(null);
        if (token == null || !Instant.now().isBefore(token.getExpiresAt())) return null;
        if (token.isUsed()) {
            refreshTokens.revokeFamily(token.getFamilyId());
            return null;
        }

        token.markUsed();
        return issueSession(user, token.getFamilyId(), token.getExpiresAt());
    }

    @Transactional
    public void logout(String rawToken) {
        String hash = hashToken(rawToken);
        if (refreshTokens.findOwner(hash).flatMap(userRepository::findForUpdateById).isPresent()) {
            refreshTokens.findByTokenHash(hash).ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId()));
        }
    }

    private Session issueSession(User user, UUID familyId, Instant expiresAt) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(hashToken(rawToken), user.getId(), familyId, expiresAt));
        var access = new AuthResponse(jwtService.createToken(user), TOKEN_TYPE, jwtService.getExpirationSeconds());
        return new Session(access, rawToken, expiresAt);
    }

    private String hashToken(String rawToken) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Transactional
    public void changePassword(long userId, String currentPassword, String newPassword) {
        User user = userRepository.findForUpdateById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (currentPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || newPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || currentPassword.equals(newPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        user.changePassword(passwordEncoder.encode(newPassword));
        refreshTokens.revokeAll(userId);
    }

    @Transactional(dontRollbackOn = InvalidEmailCodeException.class)
    public void verifyEmail(VerifyEmailRequest request) {
        User user = userRepository.findByEmailForUpdate(request.email()).orElse(null);
        if (user == null || user.isEmailVerified()) {
            throw new InvalidEmailCodeException();
        }

        var code = emailVerificationCodeRepository.findById(user.getId())
                .orElseThrow(InvalidEmailCodeException::new);

        if (!Instant.now().isBefore(code.getExpiresAt())
                || code.isLocked(Instant.now())) {
            throw new InvalidEmailCodeException();
        }

        if (!passwordEncoder.matches(request.code(), code.getCodeHash())) {
            code.recordFailedAttempt();
            throw new InvalidEmailCodeException();
        }

        user.markEmailVerified();
        emailVerificationCodeRepository.delete(code);
    }

    @Transactional
    public void resendVerificationCode(String email) {
        User user = userRepository.findByEmailForUpdate(email).orElse(null);
        if (user == null || user.isEmailVerified()) {
            return;
        }

        var currentCode = emailVerificationCodeRepository.findById(user.getId()).orElse(null);
        Instant now = Instant.now();

        if (currentCode != null) {
            Instant nextAllowedAt = currentCode.getExpiresAt()
                    .minusSeconds(CODE_LIFETIME_SECONDS)
                    .plusSeconds(RESEND_COOLDOWN_SECONDS);

            if (now.isBefore(nextAllowedAt) || currentCode.isLocked(now)) {
                return;
            }
        }

        issueVerificationCode(user, currentCode, now);
    }

    private void issueVerificationCode(User user, EmailVerificationCode currentCode, Instant now) {
        String rawCode;
        do {
            rawCode = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        } while (currentCode != null
                && passwordEncoder.matches(rawCode, currentCode.getCodeHash()));

        String codeHash = passwordEncoder.encode(rawCode);
        Instant expiresAt = now.plusSeconds(CODE_LIFETIME_SECONDS);

        if (currentCode == null) {
            emailVerificationCodeRepository.save(new EmailVerificationCode(user, codeHash, expiresAt));
        } else {
            currentCode.replaceCode(codeHash, expiresAt, now);
        }
        eventPublisher.publishEvent(
                new VerificationMailSender.CodeIssued(user.getEmail(), rawCode)
        );
    }

}
