package com.example.dedus.order;

import com.example.dedus.order.response.CatalogItemResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final RepairOrderService service;

    public CatalogController(RepairOrderService service) {
        this.service = service;
    }

    @GetMapping("/works")
    public List<CatalogItemResponse> listWorks(@AuthenticationPrincipal Jwt jwt) {
        return service.listWorks(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/components")
    public List<CatalogItemResponse> listComponents(@AuthenticationPrincipal Jwt jwt) {
        return service.listComponents(Long.parseLong(jwt.getSubject()));
    }
}
