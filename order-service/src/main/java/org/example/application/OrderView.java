package org.example.application;

import java.time.LocalDateTime;
import java.util.List;
import org.example.domain.Order;

public record OrderView(long id, long restaurantId, String status, String reason, String deliveryAddress,
                        LocalDateTime createdAt, List<Item> items) {
    public static OrderView from(Order order) {
        return new OrderView(order.getId(), order.getRestaurantId(), order.getStatus(), order.getFailureReason(),
            order.getDeliveryAddress(), order.getCreatedAt(),
            order.getItems().stream().map(item -> new Item(item.getMenuItemId(), item.getName(),
                item.getQuantity(), item.getPrice())).toList());
    }

    public record Item(long menuItemId, String name, int quantity, double unitPrice) {}
}
