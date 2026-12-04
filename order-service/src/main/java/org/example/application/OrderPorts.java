package org.example.application;

import java.util.Optional;
import org.example.domain.Order;

public final class OrderPorts {
    private OrderPorts() {}

    public interface Orders {
        Order save(Order order);
        Optional<Order> lock(long orderId);
        Optional<Order> find(long id);
    }

    public interface Catalog {
        boolean restaurantActive(long id);
        MenuItem getItem(long id);
    }

    public record MenuItem(long id, long restaurantId, String name, double price) {}
}
