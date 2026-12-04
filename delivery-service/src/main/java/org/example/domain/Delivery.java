package org.example.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;

@Entity
@Getter
@Table(name = "deliveries")
public class Delivery {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private Long userId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "courier_id")
    private Courier courier;
    private String status;
    @Column(length = 500)
    private String address;
    private LocalDateTime assignedAt;
    private LocalDateTime deliveredAt;

    protected Delivery() {}

    public static Delivery assign(long orderId, long userId, String address, Courier courier) {
        var delivery = new Delivery();
        delivery.orderId = orderId;
        delivery.userId = userId;
        delivery.address = address;
        delivery.courier = courier;
        delivery.status = "ASSIGNED";
        delivery.assignedAt = LocalDateTime.now();
        return delivery;
    }

    public void complete() {
        if (!"ASSIGNED".equals(status)) {
            throw new IllegalStateException("Only an assigned delivery can be completed");
        }
        status = "DELIVERED";
        deliveredAt = LocalDateTime.now();
    }
}
