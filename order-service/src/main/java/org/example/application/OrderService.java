package org.example.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.support.UseCaseException;
import org.springframework.stereotype.Service;

import static org.example.support.UseCaseException.Kind.INVALID;

@Service
public class OrderService {
    private final OrderPorts.Catalog catalog;
    private final OrderWorkflow workflow;

    public OrderService(OrderPorts.Catalog catalog, OrderWorkflow workflow) {
        this.catalog = catalog;
        this.workflow = workflow;
    }

    public OrderView create(long userId, Long restaurantId, Long itemId, Integer quantity, Long courierId, String address) {
        if (restaurantId == null || restaurantId <= 0 || itemId == null || itemId <= 0 || quantity == null
                || quantity < 1 || quantity > 99 || (courierId != null && courierId <= 0)
                || address == null || address.isBlank() || address.length() > 500) {
            throw new UseCaseException(INVALID, "Valid restaurant, menu item, quantity (1–99) and delivery address are required");
        }
        if (!catalog.restaurantActive(restaurantId)) {
            throw new UseCaseException(INVALID, "Restaurant is closed");
        }
        var menuItem = catalog.getItem(itemId);
        if (menuItem.restaurantId() != restaurantId) {
            throw new UseCaseException(INVALID, "The menu item belongs to a different restaurant");
        }
        if (!Double.isFinite(menuItem.price()) || menuItem.price() <= 0) {
            throw new UseCaseException(INVALID, "The menu item has an invalid price");
        }
        var unitPrice = BigDecimal.valueOf(menuItem.price()).setScale(2, RoundingMode.HALF_UP);
        var order = Order.start(userId, restaurantId, courierId, address.strip(),
            OrderItem.snapshot(menuItem.id(), menuItem.name(), quantity, unitPrice.doubleValue()));
        return workflow.start(order, unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }
}
