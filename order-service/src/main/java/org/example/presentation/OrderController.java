package org.example.presentation;

import java.net.URI;
import org.example.application.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;
    private final OrderWorkflow workflow;

    public OrderController(OrderService orders, OrderWorkflow workflow) {
        this.orders = orders;
        this.workflow = workflow;
    }

    @GetMapping("/hello")
    public String hello() { return "Order Service is working!"; }

    @PostMapping
    public ResponseEntity<OrderView> create(@AuthenticationPrincipal Jwt jwt, @RequestBody OrderRequest request) {
        var order = orders.create(Long.parseLong(jwt.getSubject()), request.restaurantId(), request.menuItemId(),
            request.quantity(), request.courierId(), request.deliveryAddress());
        return ResponseEntity.accepted().location(URI.create("/api/orders/" + order.id())).body(order);
    }

    @GetMapping("/{id}")
    public OrderView get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return workflow.get(id, Long.parseLong(jwt.getSubject()), "ADMIN".equals(jwt.getClaimAsString("role")));
    }
}
