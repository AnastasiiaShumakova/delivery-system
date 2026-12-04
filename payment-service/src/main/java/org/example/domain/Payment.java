package org.example.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;

@Getter
@Entity
@Table(name = "payments")
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private Long userId;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Payment() {}

    public static Payment process(long orderId, long userId, BigDecimal amount, boolean approved) {
        var payment = new Payment();
        payment.orderId = orderId;
        payment.userId = userId;
        payment.amount = amount;
        payment.status = approved ? "SUCCESS" : "FAILED";
        return payment;
    }

    public boolean refundable() {
        return "SUCCESS".equals(status);
    }

    public void refund() {
        if (!refundable()) {
            throw new IllegalStateException("Only a successful payment can be refunded");
        }
        status = "REFUNDED";
    }
}
