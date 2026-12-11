package com.example.dedus.order;

import com.example.dedus.device.Device;
import com.example.dedus.device.DeviceRepository;
import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import com.example.dedus.user.UserRole;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.example.dedus.order.RepairStatus.DIAGNOSING;
import static com.example.dedus.user.UserRole.ADMIN;
import static com.example.dedus.user.UserRole.CLIENT;
import static com.example.dedus.user.UserRole.ENGINEER;

@Service
@Transactional(readOnly = true)
public class RepairOrderService {
    static final int PAGE_SIZE = 50;

    private final RepairOrderRepository orders;
    private final DeviceRepository devices;
    private final UserRepository users;

    public RepairOrderService(RepairOrderRepository orders, DeviceRepository devices, UserRepository users) {
        this.orders = orders;
        this.devices = devices;
        this.users = users;
    }

    public List<RepairClientResponse> listClients(long actorId, String email, int page) {
        requireRole(actorId, ADMIN);
        var pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("id"));
        var clients = email == null
                ? users.findByEmailVerifiedTrueAndRolesContaining(CLIENT, pageable)
                : users.findByEmailAndEmailVerifiedTrueAndRolesContaining(email, CLIENT, pageable);
        return clients.stream().map(RepairClientResponse::from).toList();
    }

    @Transactional
    public RepairOrderResponse create(long actorId, long clientId, String model, String description) {
        requireRole(actorId, ADMIN);
        User client = findEligibleClient(clientId);
        Device device = devices.save(new Device(model.strip()));
        var order = orders.save(new RepairOrder(client, device, description.strip()));
        return RepairOrderResponse.from(order);
    }

    public List<RepairOrderResponse> listOwnOrders(long actorId, int page) {
        requireRole(actorId, CLIENT);
        var pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("createdAt", "id").descending());
        return orders.findByClient_Id(actorId, pageable).stream()
                .map(RepairOrderResponse::from)
                .toList();
    }

    public List<RepairOrderResponse> listDiagnostics(long actorId, int page) {
        requireRole(actorId, ENGINEER);
        var pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("createdAt", "id"));
        return orders.findByRepairStatus(DIAGNOSING, pageable).stream()
                .map(RepairOrderResponse::from)
                .toList();
    }

    public RepairOrderResponse getOrder(long actorId, int orderId) {
        Set<UserRole> roles = loadRoles(actorId);
        Optional<RepairOrder> visibleOrder;
        if (roles.contains(ENGINEER)) {
            visibleOrder = orders.findOneById(orderId);
        } else if (roles.contains(ADMIN)) {
            visibleOrder = orders.findOneById(orderId)
                    .filter(order -> order.getRepairStatus() == DIAGNOSING
                            || (roles.contains(CLIENT) && order.getClient().getId() == actorId));
        } else if (roles.contains(CLIENT)) {
            visibleOrder = orders.findByIdAndClient_Id(orderId, actorId);
        } else {
            throw accessDenied();
        }
        return RepairOrderResponse.from(visibleOrder.orElseThrow(this::orderNotFound));
    }

    @Transactional
    public RepairOrderResponse updateIntake(long actorId, int orderId, String model, String description) {
        RepairOrder order = lockIntakeOrder(actorId, orderId);
        order.updateIntake(model.strip(), description.strip());
        return RepairOrderResponse.from(order);
    }

    @Transactional
    public RepairOrderResponse updateClient(long actorId, int orderId, long clientId) {
        RepairOrder order = lockIntakeOrder(actorId, orderId);
        order.changeClient(findEligibleClient(clientId));
        return RepairOrderResponse.from(order);
    }

    private RepairOrder lockIntakeOrder(long actorId, int orderId) {
        requireRole(actorId, ADMIN);
        RepairOrder order = orders.findByIdForUpdate(orderId).orElseThrow(this::orderNotFound);
        if (order.getRepairStatus() != DIAGNOSING) {
            throw newOrderException(HttpStatus.CONFLICT, "INTAKE_CLOSED",
                    "Данные приёмки можно менять только во время диагностики");
        }
        return order;
    }

    private User findEligibleClient(long clientId) {
        return users.findByIdAndEmailVerifiedTrueAndRolesContaining(clientId, CLIENT)
                .orElseThrow(() -> newOrderException(HttpStatus.NOT_FOUND, "CLIENT_NOT_FOUND",
                        "Подтверждённый аккаунт клиента не найден"));
    }

    private void requireRole(long actorId, UserRole role) {
        if (!loadRoles(actorId).contains(role)) {
            throw accessDenied();
        }
    }

    private Set<UserRole> loadRoles(long actorId) {
        User actor = users.findById(actorId)
                .orElseThrow(() -> newOrderException(HttpStatus.UNAUTHORIZED,
                        "ACCOUNT_NOT_FOUND", "Войдите в аккаунт"));
        if (!actor.isEmailVerified()) {
            throw newOrderException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Подтвердите почту для доступа к заявкам");
        }
        return actor.getRole();
    }

    private ResponseStatusException orderNotFound() {
        return newOrderException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Заявка не найдена");
    }

    private ResponseStatusException accessDenied() {
        return newOrderException(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                "У аккаунта нет доступа к этой операции");
    }

    private ResponseStatusException newOrderException(HttpStatus status, String code, String message) {
        var exception = new ResponseStatusException(status, message);
        exception.getBody().setProperty("code", code);
        return exception;
    }
}
