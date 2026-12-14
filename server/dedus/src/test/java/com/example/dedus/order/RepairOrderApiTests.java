package com.example.dedus.order;

import com.example.dedus.auth.JwtService;
import com.example.dedus.device.DeviceRepository;
import com.example.dedus.order.notification.OrderNotificationSender;
import com.example.dedus.order.request.RepairInfoRequest;
import com.example.dedus.order.repository.RepairOrderRepository;
import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import com.example.dedus.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.mockito.ArgumentCaptor;
import com.example.dedus.order.photo.PhotoStorage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static com.example.dedus.order.model.RepairDecision.ACCEPT;
import static org.awaitility.Awaitility.await;

import static com.example.dedus.user.UserRole.ADMIN;
import static com.example.dedus.user.UserRole.CLIENT;
import static com.example.dedus.user.UserRole.ENGINEER;
import static com.example.dedus.user.UserRole.SUPERUSER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"orders.mail.initial-delay=1h", "orders.mail.retry-delay=0s", "orders.mail.max-attempts=2"})
class RepairOrderApiTests {
    @MockitoBean
    private JavaMailSender mailSender;
    @MockitoBean
    private PhotoStorage storage;
    @Autowired
    private OrderNotificationSender notificationSender;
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
    @Autowired
    private TransactionTemplate transactions;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void currentUserReturnsOnlyProfileAndCurrentRoles() throws Exception {
        String path = "/api/user/me";
        assertEquals(401, send("GET", path, null, null).statusCode());
        User actor = user(CLIENT, false);
        String token = jwtService.createToken(actor);
        var profile = json(sendWithToken("GET", path, token, null), 200);
        assertEquals(4, profile.size());
        assertEquals(actor.getId().longValue(), profile.get("id").asLong());
        assertEquals(actor.getEmail(), profile.get("email").stringValue());
        assertFalse(profile.get("emailVerified").asBoolean());
        assertEquals("CLIENT", profile.get("roles").get(0).stringValue());

        actor.addRole(ENGINEER);
        users.saveAndFlush(actor);
        assertEquals(2, json(sendWithToken("GET", path, token, null), 200).get("roles").size());
    }

    @Test
    void catalogsReturnWorksAndComponentsToAuthorizedUsers() throws Exception {
        User engineer = user(ENGINEER, true);
        User manager = user(SUPERUSER, true);
        int id = create(user(ADMIN, true), user(CLIENT, true));
        jdbc.update("insert into repair_works (id, description, price) values (?, 'Assembly', 400)", id);
        jdbc.update("insert into components (id, description, price) values (?, 'Screen', 2000)", id);

        for (String path : new String[]{"/api/works", "/api/components"}) {
            assertEquals(401, send("GET", path, null, null).statusCode());
            assertEquals(403, send("GET", path, user(CLIENT, true), null).statusCode());
            assertEquals(403, send("GET", path, user(ADMIN, true), null).statusCode());
            assertEquals(403, send("GET", path, user(ENGINEER, false), null).statusCode());
            var items = json(send("GET", path, engineer, null), 200);
            assertEquals(items, json(send("GET", path, manager, null), 200));
            var item = items.valueStream().filter(row -> row.get("id").asInt() == id).findFirst().orElseThrow();
            boolean works = path.equals("/api/works");
            assertEquals(works ? "Assembly" : "Screen", item.get("description").stringValue());
            assertEquals(works ? 400 : 2000, item.get("price").asLong());
        }
    }

    @Test
    void onlyEngineersSeeTheActiveRepairQueue() throws Exception {
        String path = ORDERS + "/repairs";
        User engineer = user(ENGINEER, true);
        User owner = user(CLIENT, true);
        int id = create(user(ADMIN, true), owner);
        assertEquals(401, send("GET", path, null, null).statusCode());
        assertEquals(403, send("GET", path, owner, null).statusCode());
        assertEquals(400, send("GET", path + "?page=-1", engineer, null).statusCode());
        assertFalse(containsOrder(json(send("GET", path, engineer, null), 200), id));

        jdbc.update("update repair_orders set repair_status = 'REPAIRING' where id = ?", id);
        var queue = json(send("GET", path, engineer, null), 200);
        assertTrue(containsOrder(queue, id));
        for (JsonNode order : queue) {
            assertEquals("REPAIRING", order.get("status").stringValue());
        }
        json(send("POST", ORDERS + "/" + id + "/complete", engineer, null), 200);
        assertFalse(containsOrder(json(send("GET", path, engineer, null), 200), id));
    }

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

    @Test
    void ownerSeesPublishedTermsAndCanAcceptOnlyTheCurrentVersion() throws Exception {
        User owner = user(CLIENT, true);
        User engineer = user(ENGINEER, true);
        int id = create(user(ADMIN, true), owner);
        String path = ORDERS + "/" + id;
        String accept = """
                {"decision":"ACCEPT","proposalVersion":1}
                """;
        assertEquals(409, send("POST", path + "/decision", owner, accept).statusCode());
        jdbc.update("insert into repair_works (id, description, price) values (?, 'Replacement', 500)", id);
        jdbc.update("insert into components (id, description, price) values (?, 'Battery', 1500)", id);
        String proposal = """
                {"repairWorksIds":[%d],"componentsIds":[%d],"diagnosis":"Bad battery","estimatedDays":2}
                """.formatted(id, id);
        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        jdbc.update("update components set price = 1800 where id = ?", id);
        var details = json(send("GET", path, owner, null), 200);
        assertEquals(id, details.get("id").asInt());
        assertEquals(1, details.get("proposalVersion").asLong());
        var terms = details.get("proposal");
        assertEquals("Bad battery", terms.get("diagnosis").stringValue());
        assertEquals(2, terms.get("estimatedDays").asInt());
        assertEquals(2000, terms.get("totalPrice").asLong());
        assertEquals(500, terms.get("repairWorks").get(0).get("price").asLong());
        assertEquals(1500, terms.get("components").get(0).get("price").asLong());
        assertEquals(1, terms.get("components").get(0).get("quantity").asInt());

        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        var stale = json(send("POST", path + "/decision", owner, accept), 409);
        assertEquals("STALE_PROPOSAL", stale.get("code").stringValue());
        var updated = json(send("GET", path, owner, null), 200);
        assertEquals(2, updated.get("proposalVersion").asLong());
        assertEquals(2300, updated.get("proposal").get("totalPrice").asLong());
        String current = """
                {"decision":"ACCEPT","proposalVersion":2}
                """;
        var result = json(send("POST", path + "/decision", owner, current), 200);
        assertEquals("REPAIRING", result.get("status").stringValue());
        assertEquals(result, json(send("POST", path + "/decision", owner, current), 200));
        assertEquals(409, send("POST", path + "/decision", owner, current.replace("ACCEPT", "DECLINE")).statusCode());
        assertEquals(409, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        assertEquals(result, json(send("GET", path, owner, null), 200));
    }

    private static final String ACCEPT_V1 = """
            {"decision":"ACCEPT","proposalVersion":1}
            """;
    private static final String UPDATED_TERMS = """
            {"repairWorks":[],"components":[],"diagnosis":"Inspection","estimatedDays":2}
            """;

    private RepairInfoRequest terms(int days) {
        return new RepairInfoRequest(List.of(), List.of(), "Inspection", days, null);
    }

    // Не отпускаем первую транзакцию, пока PostgreSQL не подтвердит ожидание блокировки.
    private HttpResponse<String> compete(Runnable first, Callable<HttpResponse<String>> second) throws Exception {
        try (var worker = Executors.newSingleThreadExecutor()) {
            var response = transactions.execute(status -> {
                first.run();
                var pending = worker.submit(second);
                await().pollInSameThread().atMost(Duration.ofSeconds(3)).until(() -> jdbc.queryForObject("""
                        select exists (select 1 from pg_locks
                            where not granted and pg_backend_pid() = any(pg_blocking_pids(pid)))
                        """, Boolean.class));
                return pending;
            });
            return response.get();
        }
    }

    @Test
    void concurrentEditMakesPendingConsentStale() throws Exception {
        User owner = user(CLIENT, true);
        User engineer = user(ENGINEER, true);
        int id = create(user(ADMIN, true), owner);
        String path = ORDERS + "/" + id;
        service.publishProposal(engineer.getId(), id, terms(1));

        var response = compete(
                () -> service.publishProposal(engineer.getId(), id, terms(2)),
                () -> send("POST", path + "/decision", owner, ACCEPT_V1));

        assertEquals("STALE_PROPOSAL", json(response, 409).get("code").stringValue());
        var order = json(send("GET", path, owner, null), 200);
        assertEquals(2, order.get("proposalVersion").asLong());
        assertEquals("WAITING_FOR_CLIENT", order.get("status").stringValue());
        assertTrue(order.get("decision").isNull());
    }

    @Test
    void concurrentConsentPreventsPendingEdit() throws Exception {
        User owner = user(CLIENT, true);
        User engineer = user(ENGINEER, true);
        int id = create(user(ADMIN, true), owner);
        String path = ORDERS + "/" + id;
        service.publishProposal(engineer.getId(), id, terms(1));

        var response = compete(
                () -> service.decide(owner.getId(), id, ACCEPT, 1),
                () -> send("PUT", path + "/proposal", engineer, UPDATED_TERMS));

        assertEquals("PROPOSAL_CLOSED", json(response, 409).get("code").stringValue());
        var order = json(send("GET", path, owner, null), 200);
        assertEquals(1, order.get("proposalVersion").asLong());
        assertEquals(1, order.get("proposal").get("estimatedDays").asInt());
        assertEquals("REPAIRING", order.get("status").stringValue());
    }

    @Test
    void concurrentDuplicateConsentReturnsTheSameDecision() throws Exception {
        User owner = user(CLIENT, true);
        int id = create(user(ADMIN, true), owner);
        String path = ORDERS + "/" + id;
        service.publishProposal(user(ENGINEER, true).getId(), id, terms(1));

        var response = compete(
                () -> service.decide(owner.getId(), id, ACCEPT, 1),
                () -> send("POST", path + "/decision", owner, ACCEPT_V1));

        var result = json(response, 200);
        assertEquals("ACCEPT", result.get("decision").stringValue());
        assertEquals("REPAIRING", result.get("status").stringValue());
        assertEquals(result, json(send("GET", path, owner, null), 200));
    }

    @Test
    void onlyEngineerCanChangePublishedTerms() throws Exception {
        User owner = user(CLIENT, true);
        User admin = user(ADMIN, true);
        User engineer = user(ENGINEER, true);
        int id = create(admin, owner);
        String path = ORDERS + "/" + id;
        service.publishProposal(engineer.getId(), id, terms(1));
        var original = json(send("GET", path, owner, null), 200);

        assertEquals(401, send("PUT", path + "/proposal", null, UPDATED_TERMS).statusCode());
        for (User actor : List.of(owner, admin, user(SUPERUSER, true))) {
            assertEquals(403, send("PUT", path + "/proposal", actor, UPDATED_TERMS).statusCode());
        }
        assertEquals(original, json(send("GET", path, owner, null), 200));
        assertEquals(200, send("PUT", path + "/proposal", engineer, UPDATED_TERMS).statusCode());
        assertEquals(2, json(send("GET", path, owner, null), 200).get("proposalVersion").asLong());
    }

    @Test
    void onlyOwnerCanCancelDuringDiagnosis() throws Exception {
        User owner = user(CLIENT, true);
        String path = ORDERS + "/" + create(user(ADMIN, true), owner);
        String cancel = path + "/cancel";

        assertEquals(401, send("POST", cancel, null, null).statusCode());
        assertEquals(403, send("POST", cancel, user(ENGINEER, true), null).statusCode());
        assertEquals(404, send("POST", cancel, user(CLIENT, true), null).statusCode());

        var result = json(send("POST", cancel, owner, null), 200);
        assertEquals("CANCELLED", result.get("status").stringValue());
        assertTrue(result.path("decision").isNull());
        var closed = json(send("POST", cancel, owner, null), 409);
        assertEquals("ORDER_CLOSED", closed.get("code").stringValue());
        assertEquals(result, json(send("GET", path, owner, null), 200));
    }

    @Test
    void cannotCancelAfterDiagnosis() throws Exception {
        User owner = user(CLIENT, true);
        int id = create(user(ADMIN, true), owner);
        publishDiagnosis(id);
        String path = ORDERS + "/" + id;

        var error = json(send("POST", path + "/cancel", owner, null), 409);
        assertEquals("CANCELLATION_CLOSED", error.get("code").stringValue());
        assertEquals("WAITING_FOR_CLIENT", json(send("GET", path, owner, null), 200).get("status").stringValue());
    }

    @Test
    void onlyOwnerCanDeclinePublishedProposal() throws Exception {
        User owner = user(CLIENT, true);
        User engineer = user(ENGINEER, true);
        String path = ORDERS + "/" + create(user(ADMIN, true), owner);
        String proposal = """
                {"repairWorksIds":[],"componentsIds":[],"diagnosis":"Inspection","estimatedDays":1}
                """;
        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        String decisionPath = path + "/decision";
        String decline = """
                {"decision":"DECLINE","proposalVersion":1}
                """;
        assertEquals(401, send("POST", decisionPath, null, decline).statusCode());
        assertEquals(403, send("POST", decisionPath, engineer, decline).statusCode());
        assertEquals(404, send("POST", decisionPath, user(CLIENT, true), decline).statusCode());
        assertEquals(400, send("POST", decisionPath, owner, "{}").statusCode());
        assertEquals(400, send("POST", decisionPath, owner, decline.replace("\"DECLINE\"", "0")).statusCode());
        assertEquals(400, send("POST", decisionPath, owner, decline.replace("DECLINE", "OTHER")).statusCode());
        var result = json(send("POST", decisionPath, owner, decline), 200);
        assertEquals("CANCELLED", result.get("status").stringValue());
        assertEquals("DECLINE", result.get("decision").stringValue());
        var closed = json(send("POST", path + "/complete", engineer, null), 409);
        assertEquals("ORDER_CLOSED", closed.get("code").stringValue());
        assertEquals(result, json(send("GET", path, owner, null), 200));
    }

    @Test
    void priceCoversAllUnitsAndChangesRequireNewConsent() throws Exception {
        User owner = user(CLIENT, true);
        User engineer = user(ENGINEER, true);
        int id = create(user(ADMIN, true), owner);
        String path = ORDERS + "/" + id;
        String publish = path + "/proposal";
        jdbc.update("insert into repair_works (id, description, price) values (?, 'Install', 500)", id);
        jdbc.update("insert into components (id, description, price) values (?, 'RAM', 1500)", id);
        String proposal = """
                {"repairWorks":[{"id":%d,"quantity":2}],"components":[{"id":%d,"quantity":3}],
                 "diagnosis":"Memory fault","estimatedDays":1,"totalPrice":5500}
                """.formatted(id, id);
        var low = json(send("PUT", publish, engineer, proposal.replace("5500", "5499")), 400);
        assertEquals("INVALID_PROPOSAL_PRICE", low.get("code").stringValue());
        assertEquals(400, send("PUT", publish, engineer, proposal.replace("\"quantity\":2", "\"quantity\":0")).statusCode());
        assertEquals(200, send("PUT", publish, engineer, proposal).statusCode());
        String markup = proposal.replace("5500", "6000");
        assertEquals(200, send("PUT", publish, engineer, markup).statusCode());
        var result = json(send("GET", path, owner, null), 200);
        assertEquals(2, result.get("proposalVersion").asLong());
        var terms = result.get("proposal");
        assertEquals(6000, terms.get("totalPrice").asLong());
        assertEquals(2, terms.get("repairWorks").get(0).get("quantity").asInt());
        assertEquals(3, terms.get("components").get(0).get("quantity").asInt());
        assertEquals(1500, terms.get("components").get(0).get("price").asLong());
        String fewer = markup.replace("\"quantity\":3", "\"quantity\":2");
        assertEquals(200, send("PUT", publish, engineer, fewer).statusCode());
        assertEquals(3, json(send("GET", path, owner, null), 200).get("proposalVersion").asLong());
        jdbc.update("update components set price = ? where id = ?", Long.MAX_VALUE, id);
        assertEquals(400, send("PUT", publish, engineer, fewer).statusCode());
    }

    @Test
    void onlyEngineerCanCompleteAnActiveRepairOnce() throws Exception {
        User admin = user(ADMIN, true);
        User owner = user(CLIENT, true);
        User engineer = user(ENGINEER, true);
        String path = ORDERS + "/" + create(admin, owner);
        String complete = path + "/complete";
        assertEquals(401, send("POST", complete, null, null).statusCode());
        assertEquals(404, send("POST", ORDERS + "/" + Integer.MAX_VALUE + "/complete", engineer, null).statusCode());
        var early = json(send("POST", complete, engineer, null), 409);
        assertEquals("REPAIR_NOT_STARTED", early.get("code").stringValue());
        String proposal = """
                {"repairWorksIds":[],"componentsIds":[],"diagnosis":"Inspection","estimatedDays":1}
                """;
        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        assertEquals(409, send("POST", complete, engineer, null).statusCode());
        String accept = """
                {"decision":"ACCEPT","proposalVersion":1}
                """;
        json(send("POST", path + "/decision", owner, accept), 200);
        for (User actor : new User[]{owner, admin, user(SUPERUSER, true)}) {
            assertEquals(403, send("POST", complete, actor, null).statusCode());
        }
        var ready = json(send("POST", complete, engineer, null), 200);
        assertEquals("READY", ready.get("status").stringValue());
        assertEquals("ACCEPT", ready.get("decision").stringValue());
        var repeated = json(send("POST", complete, engineer, null), 409);
        assertEquals("ORDER_CLOSED", repeated.get("code").stringValue());
        assertEquals(ready, json(send("GET", path, owner, null), 200));
    }

    @Test
    void notificationsFollowActualChangesAndRetryIndependently() throws Exception {
        User owner = user(CLIENT, true);
        User engineer = user(ENGINEER, true);
        int orderId = create(user(ADMIN, true), owner);
        String path = ORDERS + "/" + orderId;
        String proposal = """
                {"repairWorksIds":[],"componentsIds":[],"diagnosis":"Private result","estimatedDays":1}
                """;
        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal).statusCode());
        assertEquals(200, send("PUT", path + "/proposal", engineer, proposal.replace("Days\":1", "Days\":2")).statusCode());
        json(send("POST", path + "/decision", owner, "{\"decision\":\"ACCEPT\",\"proposalVersion\":2}"), 200);
        json(send("POST", path + "/complete", engineer, null), 200);
        assertEquals(3, jdbc.queryForObject("select count(*) from order_notifications where order_id = ?",
                Integer.class, orderId));

        org.mockito.Mockito.doThrow(new MailSendException("offline")).doNothing()
                .when(mailSender).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
        for (int attempt = 0; attempt < 4; attempt++) {
            // Ставим задания этой заявки перед заданиями других тестов.
            jdbc.update("""
                    update order_notifications set next_attempt_at = timestamp '2000-01-01'
                    where order_id = ? and status = 'PENDING'
                    """, orderId);
            notificationSender.sendNext();
        }
        var messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        org.mockito.Mockito.verify(mailSender, org.mockito.Mockito.times(4)).send(messages.capture());
        for (var message : messages.getAllValues()) {
            assertEquals(owner.getEmail(), message.getTo()[0]);
            assertFalse(message.getText().contains("Private result"));
            assertFalse(message.getText().contains("ThinkPad"));
        }
        assertEquals(3, jdbc.queryForObject("""
                select count(*) from order_notifications where order_id = ? and status = 'SENT'
                """, Integer.class, orderId));
        assertEquals("READY", json(send("GET", path, owner, null), 200).get("status").stringValue());
    }

    @Test
    void onlyVerifiedSuperuserCanGrantStaffRoles() throws Exception {
        var client = user(CLIENT, true);
        String path = "/api/user/" + client.getId() + "/roles/ENGINEER";
        assertEquals(401, send("PUT", path, null, null).statusCode());
        for (User actor : List.of(client, user(ADMIN, true), user(ENGINEER, true), user(SUPERUSER, false))) {
            assertEquals(403, send("PUT", path, actor, null).statusCode());
        }
        assertEquals(403, send("GET", ORDERS + "/diagnostics", client, null).statusCode());
        assertEquals(204, send("PUT", path, user(SUPERUSER, true), null).statusCode());
        assertEquals(200, send("GET", ORDERS + "/diagnostics", client, null).statusCode());
    }

    @Test
    void onlyVerifiedSuperuserCanSearchAccounts() throws Exception {
        var target = user(CLIENT, true);
        String query = "/api/user?email=" + target.getEmail().substring(0, 20).toUpperCase();
        assertEquals(403, send("GET", query, user(ADMIN, true), null).statusCode());
        assertEquals(403, send("GET", query, user(SUPERUSER, false), null).statusCode());
        var result = json(send("GET", query, user(SUPERUSER, true), null), 200);
        assertEquals(1, result.size());
        assertEquals(4, result.get(0).size());
        assertEquals(target.getEmail(), result.get(0).get("email").stringValue());
    }

    @Test
    void queuesRespectRolesAndProposalRequiresDiagnosisAndDuration() throws Exception {
        var admin = user(ADMIN, true);
        var engineer = user(ENGINEER, true);
        int id = create(admin, user(CLIENT, true));
        assertEquals(403, send("GET", ORDERS + "/intake", engineer, null).statusCode());
        assertEquals(403, send("GET", ORDERS + "/waiting", admin, null).statusCode());
        assertTrue(containsOrder(json(send("GET", ORDERS + "/intake", admin, null), 200), id));
        String proposal = ORDERS + "/" + id + "/proposal";
        for (String body : new String[]{
                """
                {"repairWorks":[],"components":[],"diagnosis":" ","estimatedDays":2}
                """,
                """
                {"repairWorks":[],"components":[],"diagnosis":"OK"}
                """}) {
            assertEquals(400, send("PUT", proposal, engineer, body).statusCode());
        }
        publishDiagnosis(id);
        assertTrue(containsOrder(json(send("GET", ORDERS + "/waiting", engineer, null), 200), id));
    }

    @Test
    void photosRequireIntakeAndOrderAccess() throws Exception {
        var owner = user(CLIENT, true);
        var admin = user(ADMIN, true);
        int id = create(admin, owner);
        String path = ORDERS + "/" + id + "/photos";
        org.mockito.Mockito.when(storage.enabled()).thenReturn(true);
        var image = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", image);
        assertEquals(403, upload(path, owner, image.toByteArray()).statusCode());
        assertEquals(400, upload(path, admin, new byte[3]).statusCode());
        String photo = json(upload(path, admin, image.toByteArray()), 201).stringValue();
        var jpeg = ArgumentCaptor.forClass(byte[].class);
        org.mockito.Mockito.verify(storage).save(org.mockito.Mockito.eq(UUID.fromString(photo)), jpeg.capture());
        assertEquals(255, jpeg.getValue()[0] & 255);
        org.mockito.Mockito.when(storage.read(UUID.fromString(photo))).thenReturn(jpeg.getValue());
        assertEquals(404, send("GET", path + "/" + photo, user(CLIENT, true), null).statusCode());
        assertEquals(200, send("GET", path + "/" + photo, owner, null).statusCode());
        var engineer = user(ENGINEER, true);
        String other = ORDERS + "/" + create(admin, owner) + "/photos/" + photo;
        assertEquals(404, send("GET", other, engineer, null).statusCode());
        assertEquals(200, send("GET", path + "/" + photo, engineer, null).statusCode());

        var next = user(CLIENT, true);
        service.updateClient(admin.getId(), id, next.getId());
        assertEquals(404, send("GET", path, owner, null).statusCode());
        assertEquals(404, send("GET", path + "/" + photo, owner, null).statusCode());
        assertEquals(200, send("GET", path + "/" + photo, next, null).statusCode());
        publishDiagnosis(id);
        assertEquals(409, upload(path, admin, image.toByteArray()).statusCode());
    }

    private HttpResponse<String> upload(String path, User actor, byte[] bytes) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "image/png")
                .header("Authorization", "Bearer " + jwtService.createToken(actor))
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes)).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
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
