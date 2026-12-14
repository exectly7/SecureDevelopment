package com.example.dedus.order;

import com.example.dedus.order.model.Component;
import com.example.dedus.order.model.RepairDecision;
import com.example.dedus.order.model.RepairOrder;
import com.example.dedus.order.model.RepairProposal;
import com.example.dedus.order.model.RepairStatus;
import com.example.dedus.order.model.RepairWork;
import com.example.dedus.order.notification.NotificationType;
import com.example.dedus.order.notification.OrderNotification;
import com.example.dedus.order.notification.OrderNotificationRepository;
import com.example.dedus.order.repository.ComponentRepository;
import com.example.dedus.order.repository.RepairOrderRepository;
import com.example.dedus.order.repository.RepairWorkRepository;
import com.example.dedus.order.request.RepairInfoRequest;
import com.example.dedus.order.response.CatalogItemResponse;
import com.example.dedus.order.response.RepairClientResponse;
import com.example.dedus.order.response.RepairOrderDetails;
import com.example.dedus.order.response.RepairOrderResponse;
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

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static com.example.dedus.order.model.RepairStatus.DIAGNOSING;
import static com.example.dedus.order.model.RepairStatus.WAITING_FOR_CLIENT;
import static com.example.dedus.user.UserRole.ADMIN;
import static com.example.dedus.user.UserRole.CLIENT;
import static com.example.dedus.user.UserRole.ENGINEER;
import static com.example.dedus.user.UserRole.SUPERUSER;

@Service
@Transactional(readOnly = true)
public class RepairOrderService {
    static final int PAGE_SIZE = 50;

    private final RepairOrderRepository orders;
    private final DeviceRepository devices;
    private final UserRepository users;
    private final RepairWorkRepository works;
    private final ComponentRepository components;
    private final OrderNotificationRepository notifications;

    public RepairOrderService(
            RepairOrderRepository orders,
            DeviceRepository devices,
            UserRepository users,
            RepairWorkRepository works,
            ComponentRepository components,
            OrderNotificationRepository notifications
    ) {
        this.orders = orders;
        this.devices = devices;
        this.users = users;
        this.works = works;
        this.components = components;
        this.notifications = notifications;
    }

    public List<RepairClientResponse> listClients(long actorId, String email, int page) {
        requireRole(actorId, ADMIN);
        var pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("id"));
        var clients = email == null
                ? users.findByEmailVerifiedTrueAndRolesContaining(CLIENT, pageable)
                : users.findByEmailIgnoreCaseAndEmailVerifiedTrueAndRolesContaining(email, CLIENT, pageable);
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

    public List<CatalogItemResponse> listWorks(long actorId) {
        requireCatalogAccess(actorId);
        return works.findAllByOrderByIdAsc();
    }

    public List<CatalogItemResponse> listComponents(long actorId) {
        requireCatalogAccess(actorId);
        return components.findAllByOrderByIdAsc();
    }

    public List<RepairOrderResponse> listDiagnostics(long actorId, int page) {
        return listQueue(actorId, ENGINEER, DIAGNOSING, page);
    }

    public List<RepairOrderResponse> listRepairs(long actorId, int page) {
        return listQueue(actorId, ENGINEER, RepairStatus.REPAIRING, page);
    }

    public List<RepairOrderResponse> listWaiting(long actorId, int page) {
        return listQueue(actorId, ENGINEER, WAITING_FOR_CLIENT, page);
    }

    public List<RepairOrderResponse> listIntake(long actorId, int page) {
        return listQueue(actorId, ADMIN, DIAGNOSING, page);
    }

    private List<RepairOrderResponse> listQueue(long actorId, UserRole role, RepairStatus status, int page) {
        requireRole(actorId, role);
        var pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("createdAt", "id"));
        return orders.findByRepairStatus(status, pageable).stream()
                .map(RepairOrderResponse::from)
                .toList();
    }

    public RepairOrderDetails getOrder(long actorId, int orderId) {
        return RepairOrderDetails.from(visibleOrder(actorId, orderId));
    }

    public List<UUID> photos(long actorId, int orderId) {
        return visibleOrder(actorId, orderId).getPhotos();
    }

    @Transactional
    public void checkPhotoUpload(long actorId, int orderId) {
        photoTarget(actorId, orderId);
    }

    @Transactional
    public void attachPhoto(long actorId, int orderId, UUID id) {
        photoTarget(actorId, orderId).addPhoto(id);
    }

    private RepairOrder photoTarget(long actorId, int orderId) {
        var order = lockIntakeOrder(actorId, orderId);
        if (order.getPhotos().size() >= 6) {
            throw newOrderException(HttpStatus.CONFLICT, "PHOTO_LIMIT", "Можно добавить до шести фотографий");
        }
        return order;
    }

    private RepairOrder visibleOrder(long actorId, int orderId) {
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
        return visibleOrder.orElseThrow(this::orderNotFound);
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

    @Transactional
    public void publishProposal(long actorId, int orderId, RepairInfoRequest request) {
        requireRole(actorId, ENGINEER);
        RepairOrder order = orders.findByIdForUpdate(orderId).orElseThrow(this::orderNotFound);
        if (order.getRepairStatus() != DIAGNOSING && order.getRepairStatus() != WAITING_FOR_CLIENT) {
            throw newOrderException(HttpStatus.CONFLICT, "PROPOSAL_CLOSED",
                    "Условия ремонта уже нельзя изменить");
        }
        var workQuantities = quantitiesById(request.repairWorks());
        var componentQuantities = quantitiesById(request.components());
        Set<RepairWork> repairWorks = new HashSet<>(works.findAllById(workQuantities.keySet()));
        Set<Component> componentsSet = new HashSet<>(components.findAllById(componentQuantities.keySet()));
        if (repairWorks.size() != workQuantities.size() || componentsSet.size() != componentQuantities.size()) {
            throw newOrderException(HttpStatus.BAD_REQUEST, "UNKNOWN_PROPOSAL_ITEM",
                    "Одна или несколько работ или деталей не найдены");
        }
        RepairProposal proposal;
        try {
            var workItems = repairWorks.stream()
                    .map(work -> work.snapshot(workQuantities.get(work.getId())))
                    .toList();
            var componentItems = componentsSet.stream()
                    .map(component -> component.snapshot(componentQuantities.get(component.getId())))
                    .toList();
            proposal = RepairProposal.snapshot(request.diagnosis(), request.estimatedDays(),
                    workItems, componentItems, request.totalPrice());
        } catch (IllegalArgumentException | ArithmeticException ex) {
            throw newOrderException(HttpStatus.BAD_REQUEST, "INVALID_PROPOSAL_PRICE",
                    "Проверьте цены. Итог не может быть ниже суммы работ и деталей с учётом количества");
        }
        var event = order.getRepairStatus() == DIAGNOSING
                ? NotificationType.DIAGNOSIS_COMPLETED : NotificationType.PROPOSAL_CHANGED;
        if (order.publishProposal(repairWorks, componentsSet, proposal)) {
            notifications.save(new OrderNotification(order, event));
        }
    }

    private Map<Integer, Integer> quantitiesById(List<RepairInfoRequest.Item> items) {
        Map<Integer, Integer> quantities = new HashMap<>();
        for (var item : items) {
            if (quantities.putIfAbsent(item.id(), item.quantity()) != null) {
                throw newOrderException(HttpStatus.BAD_REQUEST, "DUPLICATE_PROPOSAL_ITEM",
                        "Укажите количество в одной позиции вместо повторения ID");
            }
        }
        return quantities;
    }

    @Transactional
    public RepairOrderDetails decide(long actorId, int orderId, RepairDecision decision, long version) {
        requireRole(actorId, CLIENT);
        RepairOrder order = orders.findForUpdateByIdAndClient_Id(orderId, actorId)
                .orElseThrow(this::orderNotFound);

        RepairProposal proposal = order.getProposal();
        if (proposal == null || proposal.diagnosis() == null || proposal.diagnosis().isBlank()
                || proposal.estimatedDays() == null) {
            throw newOrderException(HttpStatus.CONFLICT, "PROPOSAL_NOT_AVAILABLE",
                    "Инженеру нужно опубликовать результат диагностики и срок ремонта");
        }
        if (!order.getProposalVersion().equals(version)) {
            throw newOrderException(HttpStatus.CONFLICT, "STALE_PROPOSAL",
                    "Условия изменились. Откройте заявку заново");
        }
        if (order.getDecision() == decision) {
            return RepairOrderDetails.from(order);
        }
        if (order.getDecision() != null || order.getRepairStatus() != WAITING_FOR_CLIENT) {
            throw newOrderException(HttpStatus.CONFLICT, "DECISION_CLOSED",
                    "Решение по заявке уже нельзя изменить");
        }
        order.recordDecision(decision);
        return RepairOrderDetails.from(order);
    }

    @Transactional
    public RepairOrderDetails cancel(long actorId, int orderId) {
        requireRole(actorId, CLIENT);
        RepairOrder order = orders.findForUpdateByIdAndClient_Id(orderId, actorId)
                .orElseThrow(this::orderNotFound);
        requireOpen(order);
        if (order.getRepairStatus() != DIAGNOSING) {
            throw newOrderException(HttpStatus.CONFLICT, "CANCELLATION_CLOSED",
                    "Отменить заявку можно только до завершения диагностики");
        }
        order.cancel();
        return RepairOrderDetails.from(order);
    }

    @Transactional
    public RepairOrderDetails completeRepair(long actorId, int orderId) {
        requireRole(actorId, ENGINEER);
        RepairOrder order = orders.findByIdForUpdate(orderId).orElseThrow(this::orderNotFound);
        requireOpen(order);
        if (order.getRepairStatus() != RepairStatus.REPAIRING) {
            throw newOrderException(HttpStatus.CONFLICT, "REPAIR_NOT_STARTED", "Ремонт ещё не начат");
        }
        order.completeRepair();
        notifications.save(new OrderNotification(order, NotificationType.REPAIR_COMPLETED));
        return RepairOrderDetails.from(order);
    }

    private void requireOpen(RepairOrder order) {
        RepairStatus status = order.getRepairStatus();
        if (status == RepairStatus.READY || status == RepairStatus.CANCELLED) {
            throw newOrderException(HttpStatus.CONFLICT, "ORDER_CLOSED", "Заявка уже закрыта");
        }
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

    private void requireCatalogAccess(long actorId) {
        Set<UserRole> roles = loadRoles(actorId);
        if (!roles.contains(ENGINEER) && !roles.contains(SUPERUSER)) {
            throw accessDenied();
        }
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
