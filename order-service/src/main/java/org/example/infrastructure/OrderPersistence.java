package org.example.infrastructure;

import java.util.Optional;
import org.example.application.OrderPorts.Orders;
import org.example.domain.Order;
import org.springframework.stereotype.Repository;

@Repository
public class OrderPersistence implements Orders {
    private final OrderRepository repository;

    public OrderPersistence(OrderRepository repository) { this.repository = repository; }
    public Order save(Order order) { return repository.save(order); }
    public Optional<Order> lock(long id) { return repository.lockById(id); }
    public Optional<Order> find(long id) { return repository.findById(id); }
}
