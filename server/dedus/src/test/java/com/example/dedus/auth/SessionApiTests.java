package com.example.dedus.auth;

import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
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
        verify(mailSender).send(any(SimpleMailMessage.class));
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
