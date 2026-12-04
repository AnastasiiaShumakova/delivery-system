package org.example.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.application.PaymentService;
import org.example.support.SagaMessage;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentSagaListener {
    private final ObjectMapper json;
    private final PaymentService payments;

    public PaymentSagaListener(ObjectMapper json, PaymentService payments) {
        this.json = json;
        this.payments = payments;
    }

    @KafkaListener(topics = SagaMessage.TOPIC, groupId = "payments-saga-v1")
    public void onMessage(String payload) throws JsonProcessingException {
        var command = json.readValue(payload, SagaMessage.class);
        switch (command.type()) {
            case CHARGE_PAYMENT -> payments.charge(command);
            case REFUND_PAYMENT -> payments.refund(command);
            default -> { }
        }
    }
}
