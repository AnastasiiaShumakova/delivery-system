package org.example.application;

import java.math.BigDecimal;
import org.example.domain.Order;
import org.example.support.SagaMessage;
import org.example.support.SagaMessages;
import org.example.support.UseCaseException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static org.example.support.SagaMessage.Type.*;
import static org.example.support.UseCaseException.Kind.NOT_FOUND;

@Service
public class OrderWorkflow {
    private final OrderPorts.Orders orders;
    private final SagaMessages messages;

    public OrderWorkflow(OrderPorts.Orders orders, SagaMessages messages) {
        this.orders = orders;
        this.messages = messages;
    }

    @Transactional
    public OrderView start(Order order, BigDecimal amount) {
        var saved = orders.save(order);
        messages.enqueue(SagaMessage.charge(saved.getId(), saved.getUserId(), saved.getCourierId(), amount, saved.getDeliveryAddress()));
        return OrderView.from(saved);
    }

    @Transactional(readOnly = true)
    public OrderView get(long orderId, long callerId, boolean admin) {
        return orders.find(orderId).filter(order -> admin || order.getUserId().equals(callerId))
            .map(OrderView::from).orElseThrow(() -> new UseCaseException(NOT_FOUND, "Order not found"));
    }

    @Transactional
    public void advance(SagaMessage event) {
        if (!messages.accept(event)) {
            return;
        }
        var order = orders.lock(event.orderId()).orElse(null);
        if (order == null || !order.getUserId().equals(event.userId()) || !order.apply(event.type().name(), event.reason())) {
            return;
        }
        orders.save(order);
        switch (event.type()) {
            case PAYMENT_CHARGED -> messages.enqueue(event.next(ASSIGN_DELIVERY, null));
            case DELIVERY_REJECTED -> messages.enqueue(event.next(REFUND_PAYMENT, event.reason()));
            default -> { }
        }
    }
}
