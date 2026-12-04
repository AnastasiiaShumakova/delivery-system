package org.example.presentation;

import java.math.BigDecimal;
import java.util.Optional;
import org.example.application.DeliveryService;
import org.example.domain.*;
import org.example.support.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.example.support.SagaMessage.Type.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeliveryControllerTest {
    private final DeliveryService.Dispatch dispatch = mock(DeliveryService.Dispatch.class);
    private final SagaMessages messages = mock(SagaMessages.class);
    private final DeliveryService service = new DeliveryService(dispatch, messages);
    private final SagaMessage request = SagaMessage.charge(100, 7, 32L, new BigDecimal("500.00"), "Street")
        .next(ASSIGN_DELIVERY, null);

    @Test
    void reservesCourierAndCreatesDelivery() {
        var courier = Courier.register("Alex", null);
        when(messages.accept(request)).thenReturn(true);
        when(dispatch.lockAvailableCourier(32L)).thenReturn(Optional.of(courier));
        service.assign(request);
        assertEquals("BUSY", courier.getStatus());
        verify(dispatch).save(argThat((Delivery delivery) -> delivery.getOrderId() == 100
            && "ASSIGNED".equals(delivery.getStatus()) && "Street".equals(delivery.getAddress())));
        verify(messages).enqueue(argThat(event -> event.type() == DELIVERY_ASSIGNED));
    }

    @Test
    void missingCourierRejectsDelivery() {
        when(messages.accept(request)).thenReturn(true);
        service.assign(request);
        verify(dispatch, never()).save(any(Delivery.class));
        verify(messages).enqueue(argThat(event -> event.type() == DELIVERY_REJECTED));
    }

    @Test
    void completingDeliveryReleasesCourierAndNotifiesOrder() {
        var courier = Courier.register("Alex", null);
        ReflectionTestUtils.setField(courier, "id", 32L);
        courier.reserve();
        var delivery = Delivery.assign(100, 7, "Street", courier);
        ReflectionTestUtils.setField(delivery, "id", 22L);
        when(dispatch.lock(100)).thenReturn(Optional.of(delivery));
        when(dispatch.lockCourier(32)).thenReturn(Optional.of(courier));
        assertEquals("DELIVERED", service.complete(100).status());
        assertEquals("AVAILABLE", courier.getStatus());
        verify(messages).enqueue(argThat(event -> event.type() == DELIVERY_COMPLETED));
    }

    @Test
    void rejectsInvalidCoordinates() {
        assertThrows(UseCaseException.class, () -> service.recordLocation(32, 90.1, 29));
        verifyNoInteractions(dispatch);
    }
}
