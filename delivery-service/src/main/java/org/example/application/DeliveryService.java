package org.example.application;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import org.example.domain.*;
import org.example.support.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static org.example.support.SagaMessage.Type.*;
import static org.example.support.UseCaseException.Kind.*;

@Service
public class DeliveryService {
    public interface Dispatch {
        Optional<Courier> lockAvailableCourier(Long requestedCourier);
        Optional<Courier> lockCourier(long id);
        Courier save(Courier courier);
        Optional<Delivery> find(long orderId);
        Optional<Delivery> lock(long orderId);
        Delivery save(Delivery delivery);
        Location save(Location location);
    }

    private final Dispatch dispatch;
    private final SagaMessages messages;

    public DeliveryService(Dispatch dispatch, SagaMessages messages) {
        this.dispatch = dispatch;
        this.messages = messages;
    }

    @Transactional
    public void assign(SagaMessage request) {
        if (!messages.accept(request) || dispatch.lock(request.orderId()).isPresent()) {
            return;
        }
        var courier = dispatch.lockAvailableCourier(request.courierId()).orElse(null);
        if (courier == null) {
            messages.enqueue(request.next(DELIVERY_REJECTED, "COURIER_UNAVAILABLE"));
            return;
        }
        courier.reserve();
        dispatch.save(courier);
        dispatch.save(Delivery.assign(request.orderId(), request.userId(), request.address(), courier));
        messages.enqueue(request.next(DELIVERY_ASSIGNED, null));
    }

    @Transactional
    public Courier registerCourier(String name, String phone) {
        if (name == null || name.isBlank() || name.length() > 100 || (phone != null && phone.length() > 32)) {
            throw new UseCaseException(INVALID, "Courier name is required and must be at most 100 characters");
        }
        return dispatch.save(Courier.register(name.strip(), phone));
    }

    @Transactional(readOnly = true)
    public DeliveryView get(long orderId, long callerId, boolean admin) {
        return dispatch.find(orderId).filter(delivery -> admin || Objects.equals(delivery.getUserId(), callerId))
            .map(DeliveryView::from).orElseThrow(() -> new UseCaseException(NOT_FOUND, "Delivery not found"));
    }

    @Transactional
    public DeliveryView complete(long orderId) {
        var delivery = dispatch.lock(orderId).orElseThrow(() -> new UseCaseException(NOT_FOUND, "Delivery not found"));
        if (!"DELIVERED".equals(delivery.getStatus())) {
            if (!"ASSIGNED".equals(delivery.getStatus()) || delivery.getUserId() == null) {
                throw new UseCaseException(CONFLICT, "Delivery is not assigned by the order workflow");
            }
            var courier = dispatch.lockCourier(delivery.getCourier().getId()).orElseThrow();
            delivery.complete();
            courier.release();
            dispatch.save(courier);
            dispatch.save(delivery);
            messages.enqueue(SagaMessage.completed(orderId, delivery.getUserId()));
        }
        return DeliveryView.from(delivery);
    }

    @Transactional
    public Location recordLocation(long courierId, double latitude, double longitude) {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude) || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
            throw new UseCaseException(INVALID, "Invalid geographic coordinates");
        }
        var courier = dispatch.lockCourier(courierId).orElseThrow(() -> new UseCaseException(NOT_FOUND, "Courier not found"));
        return dispatch.save(Location.record(courier, latitude, longitude));
    }

    public record DeliveryView(long id, long orderId, long courierId, String status, String address,
                               LocalDateTime assignedAt, LocalDateTime deliveredAt) {
        static DeliveryView from(Delivery delivery) {
            return new DeliveryView(delivery.getId(), delivery.getOrderId(), delivery.getCourier().getId(),
                delivery.getStatus(), delivery.getAddress(), delivery.getAssignedAt(), delivery.getDeliveredAt());
        }
    }
}
