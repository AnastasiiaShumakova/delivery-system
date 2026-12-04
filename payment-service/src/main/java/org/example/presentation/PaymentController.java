package org.example.presentation;

import java.math.BigDecimal;
import org.example.application.PaymentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) { this.payments = payments; }

    @GetMapping("/hello")
    public String hello() { return "Payment Service is working!"; }

    @GetMapping("/orders/{orderId}")
    public PaymentView get(@PathVariable long orderId, @AuthenticationPrincipal Jwt jwt) {
        var payment = payments.get(orderId, Long.parseLong(jwt.getSubject()), "ADMIN".equals(jwt.getClaimAsString("role")));
        return new PaymentView(payment.getId(), payment.getOrderId(), payment.getAmount(), payment.getStatus());
    }

    public record PaymentView(long id, long orderId, BigDecimal amount, String status) {}
}
