package com.example.dedus.order;

import com.example.dedus.auth.JwtService;
import com.example.dedus.device.DeviceRepository;
import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import com.example.dedus.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import static com.example.dedus.user.UserRole.ADMIN;
import static com.example.dedus.user.UserRole.CLIENT;
import static com.example.dedus.user.UserRole.ENGINEER;
import static com.example.dedus.user.UserRole.SUPERUSER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RepairOrderApiTests {
    private static final String ORDERS = "/api/orders";
    private static final ObjectMapper JSON = new ObjectMapper();

    @LocalServerPort
    private int port;
    @Autowired
    private UserRepository users;
    @Autowired
    private DeviceRepository devices;
    @Autowired
    private RepairOrderRepository orders;
    @Autowired
    private RepairOrderService service;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void onlyAdminCanFindEligibleClientsAndCreateOrders() throws Exception {
        User admin = user(ADMIN, true);
        User engineer = user(ENGINEER, true);
        User owner = user(CLIENT, true);
        User unconfirmed = user(CLIENT, false);
        User superuser = user(SUPERUSER, true);
        String clientLookup = ORDERS + "/clients?email=" + owner.getEmail();

        assertEquals(401, send("GET", clientLookup, null, null).statusCode());
        assertEquals(401, send("POST", ORDERS, null, orderBody(owner)).statusCode());
        for (User actor : new User[]{owner, engineer, superuser}) {
            assertEquals(403, send("GET", clientLookup, actor, null).statusCode());
            assertEquals(403, send("POST", ORDERS, actor, orderBody(owner)).statusCode());
        }

        var found = json(send("GET", clientLookup, admin, null), 200);
        assertEquals(1, found.size());
        assertEquals(owner.getId().longValue(), found.get(0).get("id").asLong());
        assertEquals(owner.getEmail(), found.get(0).get("email").stringValue());
        assertFalse(found.get(0).has("passwordHash"));
        assertTrue(json(send("GET", ORDERS + "/clients", admin, null), 200).isArray());
        assertTrue(json(send("GET", clientLookup + "&page=1", admin, null), 200).isEmpty());
        var unconfirmedLookup = send("GET", ORDERS + "/clients?email=" + unconfirmed.getEmail(), admin, null);
        assertTrue(json(unconfirmedLookup, 200).isEmpty());

        long deviceCount = devices.count();
        long orderCount = orders.count();
        assertEquals(404, send("POST", ORDERS, admin, orderBody(unconfirmed)).statusCode());
        assertEquals(404, send("POST", ORDERS, admin, orderBody(engineer)).statusCode());
        assertEquals(404, send("POST", ORDERS, admin,
                "{\"clientId\":9223372036854775807,\"model\":\"X\",\"description\":\"X\"}").statusCode());
        assertEquals(400, send("POST", ORDERS, admin, "{\"model\":\"X\",\"description\":\"X\"}").statusCode());
        assertEquals(400, send("POST", ORDERS, admin, """
                {"clientId":%d,"clientIds":[%d],"model":"X","description":"X"}
                """.formatted(owner.getId(), unconfirmed.getId())).statusCode());
        assertEquals(400, send("POST", ORDERS, admin, """
                {"clientId":%d,"model":" ","description":"X"}
                """.formatted(owner.getId())).statusCode());
        assertEquals(deviceCount, devices.count());
        assertEquals(orderCount, orders.count());

        var created = send("POST", ORDERS, admin, orderBody(owner));
        var order = json(created, 201);
        assertEquals("DIAGNOSING", order.get("status").stringValue());
        assertEquals(owner.getId().longValue(), order.get("clientId").asLong());
        assertTrue(order.hasNonNull("createdAt"));
        assertEquals(ORDERS + "/" + order.get("id").asInt(), created.headers().firstValue("location").orElseThrow());
        assertEquals(deviceCount + 1, devices.count());
        assertEquals(orderCount + 1, orders.count());
    }

    @Test
    void clientsSeeOnlyTheirOrdersAndEngineersSeeTheDiagnosticQueue() throws Exception {
        User admin = user(ADMIN, true);
        User engineer = user(ENGINEER, true);
        User owner = user(CLIENT, true);
        User other = user(CLIENT, true);
        int id = create(admin, owner);
        int foreignId = create(admin, other);

        var own = json(send("GET", ORDERS, owner, null), 200);
        assertEquals(1, own.size());
        assertEquals(id, own.get(0).get("id").asInt());
        json(send("GET", ORDERS + "/" + id, owner, null), 200);
        var foreign = json(send("GET", ORDERS + "/" + foreignId, owner, null), 404);
        var missing = json(send("GET", ORDERS + "/" + Integer.MAX_VALUE, owner, null), 404);
        assertEquals("ORDER_NOT_FOUND", missing.get("code").stringValue());
        assertEquals(missing.get("code"), foreign.get("code"));
        assertEquals(missing.get("detail"), foreign.get("detail"));
        assertEquals(401, send("GET", ORDERS + "/" + id, null, null).statusCode());

        String queue = ORDERS + "/diagnostics";
        assertEquals(403, send("GET", queue, owner, null).statusCode());
        assertEquals(403, send("GET", queue, admin, null).statusCode());
        json(send("GET", ORDERS + "/" + id, admin, null), 200);
        json(send("GET", ORDERS + "/" + foreignId, engineer, null), 200);
        assertTrue(containsOrder(json(send("GET", queue, engineer, null), 200), id));

        publishDiagnosis(id);
        assertFalse(containsOrder(json(send("GET", queue, engineer, null), 200), id));
        json(send("GET", ORDERS + "/" + id, engineer, null), 200);
        assertEquals(404, send("GET", ORDERS + "/" + id, admin, null).statusCode());

        owner.addRole(ADMIN);
        users.saveAndFlush(owner);
        json(send("GET", ORDERS + "/" + id, owner, null), 200);
    }

    @Test
    void adminCanCorrectIntakeAndOwnerOnlyDuringDiagnosis() throws Exception {
        User admin = user(ADMIN, true);
        User engineer = user(ENGINEER, true);
        User oldOwner = user(CLIENT, true);
        User newOwner = user(CLIENT, true);
        int id = create(admin, oldOwner);
        String orderPath = ORDERS + "/" + id;
        String intake = "{\"model\":\"ThinkPad T14\",\"description\":\"No power\"}";
        String owner = "{\"clientId\":" + newOwner.getId() + "}";

        var forbidden = json(send("PUT", orderPath + "/intake", engineer, intake), 403);
        assertEquals("ACCESS_DENIED", forbidden.get("code").stringValue());
        assertEquals(403, send("PUT", orderPath + "/client", oldOwner, owner).statusCode());
        var updated = json(send("PUT", orderPath + "/intake", admin, intake), 200);
        assertEquals("ThinkPad T14", updated.get("model").stringValue());
        assertEquals("No power", updated.get("description").stringValue());
        json(send("PUT", orderPath + "/client", admin, owner), 200);
        assertEquals(404, send("GET", orderPath, oldOwner, null).statusCode());
        json(send("GET", orderPath, newOwner, null), 200);

        publishDiagnosis(id);
        var conflict = json(send("PUT", orderPath + "/intake", admin, intake), 409);
        assertEquals("INTAKE_CLOSED", conflict.get("code").stringValue());
        assertEquals(409, send("PUT", orderPath + "/client", admin, owner).statusCode());
    }

    @Test
    void roleRevocationTakesEffectWithTheSameJwt() throws Exception {
        User admin = user(ADMIN, true);
        User owner = user(CLIENT, true);
        String token = jwtService.createToken(admin);
        String request = orderBody(owner);
        assertEquals(201, sendWithToken("POST", ORDERS, token, request).statusCode());

        admin.removeRole(ADMIN);
        users.saveAndFlush(admin);
        assertEquals(403, sendWithToken("POST", ORDERS, token, request).statusCode());
    }

    @Test
    void orderInsertFailureRollsBackTheDevice() {
        User admin = user(ADMIN, true);
        User owner = user(CLIENT, true);
        long deviceCount = devices.count();
        long orderCount = orders.count();
        jdbc.execute("""
                alter table repair_orders add constraint repair_order_test_failure
                check (description <> 'reject-this-order-insert')
                """);
        try {
            assertThrows(DataIntegrityViolationException.class, () -> service.create(
                    admin.getId(), owner.getId(), "Test Device", "reject-this-order-insert"));
            assertEquals(deviceCount, devices.count());
            assertEquals(orderCount, orders.count());
        } finally {
            jdbc.execute("alter table repair_orders drop constraint repair_order_test_failure");
        }
    }

    private User user(UserRole role, boolean verified) {
        User user = new User(UUID.randomUUID() + "@example.test", "unused-test-password-hash");
        if (role != CLIENT) {
            user.removeRole(CLIENT);
            user.addRole(role);
        }
        if (verified) {
            user.markEmailVerified();
        }
        return users.saveAndFlush(user);
    }

    private void publishDiagnosis(int orderId) {
        jdbc.update("update repair_orders set repair_status = 'WAITING_FOR_CLIENT' where id = ?", orderId);
    }

    private int create(User admin, User owner) throws Exception {
        return json(send("POST", ORDERS, admin, orderBody(owner)), 201).get("id").asInt();
    }

    private String orderBody(User owner) {
        return """
                {"clientId":%d,"model":"ThinkPad T480","description":"Will not charge"}
                """.formatted(owner.getId());
    }

    private HttpResponse<String> send(String method, String path, User actor, String body) throws Exception {
        return sendWithToken(method, path, actor == null ? null : jwtService.createToken(actor), body);
    }

    private HttpResponse<String> sendWithToken(String method, String path, String token, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(5));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response, int status) {
        assertEquals(status, response.statusCode(), response::body);
        return JSON.readTree(response.body());
    }

    private boolean containsOrder(JsonNode list, int id) {
        for (JsonNode order : list) {
            if (order.get("id").asInt() == id) {
                return true;
            }
        }
        return false;
    }
}
