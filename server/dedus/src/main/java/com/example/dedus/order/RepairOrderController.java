package com.example.dedus.order;

import com.example.dedus.order.request.ChangeClientRequest;
import com.example.dedus.order.request.CreateOrderRequest;
import com.example.dedus.order.request.DecisionRequest;
import com.example.dedus.order.request.RepairInfoRequest;
import com.example.dedus.order.request.UpdateIntakeRequest;
import com.example.dedus.order.response.RepairClientResponse;
import com.example.dedus.order.response.RepairOrderDetails;
import com.example.dedus.order.response.RepairOrderResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class RepairOrderController {
    private static final int MAX_PAGE = Integer.MAX_VALUE / RepairOrderService.PAGE_SIZE;

    private final RepairOrderService service;

    public RepairOrderController(RepairOrderService service) {
        this.service = service;
    }

    @GetMapping("/clients")
    public List<RepairClientResponse> listClients(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @Email @Size(min = 1, max = 320) String email,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page) {
        return service.listClients(actorId(jwt), email, page);
    }

    @PostMapping
    public ResponseEntity<RepairOrderResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                       @Valid @RequestBody CreateOrderRequest request) {
        var order = service.create(actorId(jwt), request.clientId(), request.model(), request.description());
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }

    @GetMapping
    public List<RepairOrderResponse> listOwnOrders(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page) {
        return service.listOwnOrders(actorId(jwt), page);
    }

    @GetMapping("/diagnostics")
    public List<RepairOrderResponse> listDiagnostics(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page) {
        return service.listDiagnostics(actorId(jwt), page);
    }

    @GetMapping("/intake")
    public List<RepairOrderResponse> listIntake(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page) {
        return service.listIntake(actorId(jwt), page);
    }

    @GetMapping("/waiting")
    public List<RepairOrderResponse> listWaiting(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page) {
        return service.listWaiting(actorId(jwt), page);
    }

    @GetMapping("/repairs")
    public List<RepairOrderResponse> listRepairs(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page) {
        return service.listRepairs(actorId(jwt), page);
    }

    @GetMapping("/{orderId}")
    public RepairOrderDetails getOrder(@AuthenticationPrincipal Jwt jwt,
                                        @PathVariable @Positive int orderId) {
        return service.getOrder(actorId(jwt), orderId);
    }

    @PutMapping("/{orderId}/intake")
    public RepairOrderResponse updateIntake(@AuthenticationPrincipal Jwt jwt,
                                            @PathVariable @Positive int orderId,
                                            @Valid @RequestBody UpdateIntakeRequest request) {
        return service.updateIntake(actorId(jwt), orderId, request.model(), request.description());
    }

    @PutMapping("/{orderId}/client")
    public RepairOrderResponse updateClient(@AuthenticationPrincipal Jwt jwt,
                                            @PathVariable @Positive int orderId,
                                            @Valid @RequestBody ChangeClientRequest request) {
        return service.updateClient(actorId(jwt), orderId, request.clientId());
    }

    @PutMapping("/{orderId}/proposal")
    public void finishDiagnosis(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable int orderId,
            @Valid @RequestBody RepairInfoRequest request
    ) {
        service.publishProposal(actorId(jwt), orderId, request);
    }

    @PostMapping("/{orderId}/decision")
    public RepairOrderDetails decide(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable @Positive int orderId,
                                     @Valid @RequestBody DecisionRequest request) {
        return service.decide(actorId(jwt), orderId, request.decision(), request.proposalVersion());
    }

    @PostMapping("/{orderId}/cancel")
    public RepairOrderDetails cancel(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable @Positive int orderId) {
        return service.cancel(actorId(jwt), orderId);
    }

    @PostMapping("/{orderId}/complete")
    public RepairOrderDetails completeRepair(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable @Positive int orderId) {
        return service.completeRepair(actorId(jwt), orderId);
    }

    private long actorId(Jwt jwt) {
        try {
            return Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            var error = new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Войдите в аккаунт заново");
            error.getBody().setProperty("code", "INVALID_TOKEN_SUBJECT");
            throw error;
        }
    }
}
