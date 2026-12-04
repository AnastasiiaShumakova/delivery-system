package org.example.support;

import java.math.BigDecimal;
import java.util.UUID;

public record SagaMessage(UUID id, Type type, long orderId, long userId, Long courierId,
                          BigDecimal amount, String reason, String address) {
    public static final String TOPIC = "delivery-saga-v1";

    public enum Type {
        CHARGE_PAYMENT, PAYMENT_CHARGED, PAYMENT_DECLINED,
        ASSIGN_DELIVERY, DELIVERY_ASSIGNED, DELIVERY_REJECTED,
        REFUND_PAYMENT, PAYMENT_REFUNDED, DELIVERY_COMPLETED
    }

    public static SagaMessage charge(long orderId, long userId, Long courierId, BigDecimal amount, String address) {
        return new SagaMessage(UUID.randomUUID(), Type.CHARGE_PAYMENT, orderId, userId, courierId, amount, null, address);
    }

    public SagaMessage next(Type nextType, String detail) {
        return new SagaMessage(UUID.randomUUID(), nextType, orderId, userId, courierId, amount, detail, address);
    }

    public static SagaMessage completed(long orderId, long userId) {
        return new SagaMessage(UUID.randomUUID(), Type.DELIVERY_COMPLETED, orderId, userId, null, null, null, null);
    }
}
