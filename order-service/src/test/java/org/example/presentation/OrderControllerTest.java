package org.example.presentation;

import java.math.BigDecimal;
import java.util.Optional;
import org.example.application.*;
import org.example.domain.*;
import org.example.support.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.example.support.SagaMessage.Type.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderControllerTest {
    private final OrderPorts.Orders orders = mock(OrderPorts.Orders.class);
    private final OrderPorts.Catalog catalog = mock(OrderPorts.Catalog.class);
    private final SagaMessages messages = mock(SagaMessages.class);
    private final OrderWorkflow workflow = new OrderWorkflow(orders, messages);
    private final OrderService service = new OrderService(catalog, workflow);

    @Test
    void orderStoresCatalogSnapshotAndQueuesChargeForAuthenticatedUser() {
        when(catalog.restaurantActive(1)).thenReturn(true);
        when(catalog.getItem(2)).thenReturn(new OrderPorts.MenuItem(2, 1, "Pizza", 499.99));
        when(orders.save(any())).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            ReflectionTestUtils.setField(order, "id", 100L);
            return order;
        });
        var result = service.create(7, 1L, 2L, 2, null, "Street 1");
        assertEquals("PAYMENT_PENDING", result.status());
        assertEquals("Pizza", result.items().getFirst().name());
        verify(messages).enqueue(argThat(message -> message.orderId() == 100 && message.userId() == 7
            && message.type() == CHARGE_PAYMENT && message.amount().equals(new BigDecimal("999.98"))));
    }

    @Test
    void itemFromAnotherRestaurantNeverContactsPayment() {
        when(catalog.restaurantActive(1)).thenReturn(true);
        when(catalog.getItem(2)).thenReturn(new OrderPorts.MenuItem(2, 3, "Pizza", 500));
        assertThrows(UseCaseException.class, () -> service.create(7, 1L, 2L, 1, null, "Street 1"));
        verifyNoInteractions(orders, messages);
    }

    @Test
    void failedDeliveryIsCompensatedBeforeCancellation() {
        var order = Order.start(7, 1, null, "Street", OrderItem.snapshot(2, "Pizza", 1, 500));
        when(orders.lock(100)).thenReturn(Optional.of(order));
        when(messages.accept(any())).thenReturn(true);
        var charge = SagaMessage.charge(100, 7, null, new BigDecimal("500.00"), "Street");
        workflow.advance(charge.next(PAYMENT_CHARGED, null));
        assertEquals("DELIVERY_PENDING", order.getStatus());
        workflow.advance(charge.next(DELIVERY_REJECTED, "COURIER_UNAVAILABLE"));
        assertEquals("REFUND_PENDING", order.getStatus());
        verify(messages).enqueue(argThat(message -> message.type() == REFUND_PAYMENT));
        workflow.advance(charge.next(PAYMENT_REFUNDED, "COURIER_UNAVAILABLE"));
        assertEquals("CANCELLED", order.getStatus());
        assertEquals("COURIER_UNAVAILABLE", order.getFailureReason());
    }

    @Test
    void duplicateKafkaEventDoesNotChangeOrder() {
        var charged = SagaMessage.charge(100, 7, null, new BigDecimal("500.00"), "Street").next(PAYMENT_CHARGED, null);
        when(messages.accept(charged)).thenReturn(false);
        workflow.advance(charged);
        verifyNoInteractions(orders);
        verify(messages, never()).enqueue(any());
    }

    @Test
    void orderBelongsToCustomer() {
        when(orders.find(100)).thenReturn(Optional.of(Order.start(7, 1, null, "Street", OrderItem.snapshot(2, "Pizza", 1, 500))));
        assertThrows(UseCaseException.class, () -> workflow.get(100, 8, false));
    }
}
