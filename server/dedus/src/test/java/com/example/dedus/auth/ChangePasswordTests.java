package com.example.dedus.auth;

import com.example.dedus.auth.verification.EmailVerificationCodeRepository;
import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChangePasswordTests {
    private final UserRepository users = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AuthService service = new AuthService(users, encoder, null,
            mock(EmailVerificationCodeRepository.class), null, mock(RefreshTokenRepository.class));
    private final User user = new User("client@example.com", encoder.encode("old-password"));

    @Test
    void replacesPasswordHash() {
        when(users.findForUpdateById(1L)).thenReturn(Optional.of(user));
        service.changePassword(1L, "old-password", "new-password");

        assertTrue(encoder.matches("new-password", user.getPasswordHash()));
        assertFalse(encoder.matches("old-password", user.getPasswordHash()));
    }

    @Test
    void rejectsWrongCurrentPasswordAndKeepsHash() {
        when(users.findForUpdateById(1L)).thenReturn(Optional.of(user));
        String hash = user.getPasswordHash();
        var error = assertThrows(ResponseStatusException.class, () ->
                service.changePassword(1L, "wrong-password", "new-password"));

        assertEquals(403, error.getStatusCode().value());
        assertEquals(hash, user.getPasswordHash());
    }
}
