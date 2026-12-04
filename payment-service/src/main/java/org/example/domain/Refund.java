package org.example.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;

@Entity
@Getter
@Table(name = "refunds")
public class Refund {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private long paymentId;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private Instant createdAt;

    protected Refund() {}

    public Refund(long paymentId, BigDecimal amount) {
        this.paymentId = paymentId;
        this.amount = amount;
        this.createdAt = Instant.now();
    }
}
