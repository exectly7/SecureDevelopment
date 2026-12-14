package com.example.dedus.auth;

import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.timeout;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "orders.mail.initial-delay=1h")
class SessionApiTests {
    @LocalServerPort
    private int port;
    @Autowired
    private UserRepository users;
    @Autowired
    private PasswordEncoder encoder;
    @MockitoBean
    private JavaMailSender mailSender;

    private final HttpClient http = HttpClient.newHttpClient();
    private final String email = UUID.randomUUID() + "@example.org";

    @Test
    void rotationRejectsReplayAndRevokesTheFamily() throws Exception {
        var login = loginVerified();
        String cookie = login.headers().firstValue("Set-Cookie").orElseThrow();
        assertTrue(cookie.contains("HttpOnly") && cookie.contains("Secure") && cookie.contains("SameSite=Lax"));
        String first = cookie.split(";")[0];
        var rotated = post("refresh", first, null, "");
        assertEquals(200, rotated.statusCode());
        String second = cookie(rotated);
        assertNotEquals(first, second);
        assertEquals(401, post("refresh", first, null, "").statusCode());
        assertEquals(401, post("refresh", second, null, "").statusCode());
    }

    @Test
    void cookieAloneCannotRotateOrLogout() throws Exception {
        String cookie = cookie(loginVerified());
        for (String action : new String[]{"refresh", "logout"}) {
            var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/" + action))
                    .header("Cookie", cookie)
                    .POST(HttpRequest.BodyPublishers.noBody()).build();
            assertTrue(http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() >= 400);
        }
        assertEquals(200, post("refresh", cookie, null, "").statusCode());
    }

    @Test
    void logoutAndPasswordChangeRevokeRefreshTokens() throws Exception {
        String first = cookie(loginVerified());
        assertEquals(204, post("logout", first, null, "").statusCode());
        assertEquals(401, post("refresh", first, null, "").statusCode());

        var login = login();
        String token = new ObjectMapper().readTree(login.body()).get("token").stringValue();
        String body = """
                {"currentPassword":"password1","newPassword":"password2"}
                """;
        assertEquals(204, post("change-password", cookie(login), token, body).statusCode());
        assertEquals(401, post("refresh", cookie(login), null, "").statusCode());
    }

    @Test
    void unverifiedAccountCanRequestCodeWithoutPasswordButCannotLogin() throws Exception {
        users.saveAndFlush(new User(email, encoder.encode("password1")));
        assertEquals(403, login().statusCode());
        String body = """
                {"email":"%s"}
                """.formatted(email);
        assertEquals(204, post("resend-verification-code", null, null, body).statusCode());
        assertEquals(204, post("resend-verification-code", null, null, body).statusCode());
        verify(mailSender, timeout(2000)).send(any(SimpleMailMessage.class));
    }

    private String sentCode() {
        var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(2000)).send(message.capture());
        assertEquals(email, message.getValue().getTo()[0]);
        var matcher = java.util.regex.Pattern.compile("[0-9]{6}").matcher(message.getValue().getText());
        assertTrue(matcher.find());
        return matcher.group();
    }

    @Test
    void duplicateRegistrationIsNeutralAndConfirmationBindsPassword() throws Exception {
        String body = """
                {"email":" %s ","password":"password2"}
                """.formatted(email.toUpperCase());
        assertEquals(204, post("register", null, null, body).statusCode());
        assertEquals(204, post("register", null, null, body.toLowerCase()).statusCode());
        String code = """
                {"email":"%s","password":"password1","code":"%s"}
                """.formatted(email, sentCode());
        assertEquals(400, post("reset-password", null, null, code).statusCode());
        assertEquals(204, post("verify-email", null, null, code).statusCode());
        assertEquals(400, post("verify-email", null, null, code).statusCode());
        assertEquals(204, post("register", null, null, body).statusCode());
        assertEquals(200, login().statusCode());
    }

    private String registerAndGetCode() throws Exception {
        String body = """
                {"email":"%s","password":"password1"}
                """.formatted(email);
        assertEquals(204, post("register", null, null, body).statusCode());
        return sentCode();
    }

    private int confirm(String code) throws Exception {
        return post("verify-email", null, null, """
                {"email":"%s","password":"password1","code":"%s"}
                """.formatted(email, code)).statusCode();
    }

    @Test
    void expiredCodeCannotActivateAccount(@Autowired JdbcTemplate jdbc) throws Exception {
        String code = registerAndGetCode();
        assertEquals(1, jdbc.update("""
                update email_verification_codes set expires_at = now() - interval '1 minute'
                where user_id = (select id from users where email = ?)
                """, email));
        assertEquals(400, confirm(code));
        assertEquals(403, login().statusCode());
    }

    @Test
    void fiveWrongAttemptsLockEvenTheCorrectCode() throws Exception {
        String code = registerAndGetCode();
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) assertEquals(400, confirm(wrong));
        assertEquals(400, confirm(code));
        assertEquals(403, login().statusCode());
    }

    @Test
    void resetIsSingleUseAndRevokesSessions() throws Exception {
        String cookie = cookie(loginVerified());
        String request = """
                {"email":"%s"}
                """;
        for (String address : new String[]{UUID.randomUUID() + "@example.org", email, email}) {
            assertEquals(204, post("forgot-password", null, null, request.formatted(address)).statusCode());
        }
        String body = """
                {"email":"%s","code":"%s","password":"password2"}
                """.formatted(email, sentCode());
        assertEquals(400, post("verify-email", null, null, body).statusCode());
        assertEquals(204, post("reset-password", null, null, body).statusCode());
        assertEquals(400, post("reset-password", null, null, body).statusCode());
        assertEquals(401, post("refresh", cookie, null, "").statusCode());
        assertEquals(401, login().statusCode());
        assertEquals(200, post("login", null, null, """
                {"email":"%s","password":"password2"}
                """.formatted(email)).statusCode());
    }

    private HttpResponse<String> loginVerified() throws Exception {
        User user = new User(email, encoder.encode("password1"));
        user.markEmailVerified();
        users.saveAndFlush(user);
        return login();
    }

    private HttpResponse<String> login() throws Exception {
        return post("login", null, null, """
                {"email":"%s","password":"password1"}
                """.formatted(email));
    }

    private String cookie(HttpResponse<String> response) {
        return response.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
    }

    private HttpResponse<String> post(String path, String cookie, String token, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/" + path))
                .header("Content-Type", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (cookie != null) request.header("Cookie", cookie);
        if (token != null) request.header("Authorization", "Bearer " + token);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
