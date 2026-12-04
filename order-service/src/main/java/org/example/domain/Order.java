package org.example.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

@Entity
@Table(name = "orders")
@Getter
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long restaurantId;
    private LocalDateTime createdAt = LocalDateTime.now();
    private String status;
    private String failureReason;
    private Long courierId;
    @Column(length = 500)
    private String deliveryAddress;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "order_id")
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {}

    public static Order start(long userId, long restaurantId, Long courierId, String address, OrderItem item) {
        var order = new Order();
        order.userId = userId;
        order.restaurantId = restaurantId;
        order.courierId = courierId;
        order.deliveryAddress = address;
        order.status = "PAYMENT_PENDING";
        order.items.add(item);
        return order;
    }

    public boolean apply(String event, String reason) {
        return switch (event) {
            case "PAYMENT_CHARGED" -> move("PAYMENT_PENDING", "DELIVERY_PENDING", null);
            case "PAYMENT_DECLINED" -> move("PAYMENT_PENDING", "CANCELLED", reason);
            case "DELIVERY_ASSIGNED" -> move("DELIVERY_PENDING", "CONFIRMED", null);
            case "DELIVERY_REJECTED" -> move("DELIVERY_PENDING", "REFUND_PENDING", reason);
            case "PAYMENT_REFUNDED" -> move("REFUND_PENDING", "CANCELLED", failureReason);
            case "DELIVERY_COMPLETED" -> move("CONFIRMED", "DELIVERED", null);
            default -> false;
        };
    }

    private boolean move(String expected, String next, String reason) {
        if (!expected.equals(status)) {
            return false;
        }
        status = next;
        failureReason = reason;
        return true;
    }
}
