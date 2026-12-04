package org.example.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.application.OrderWorkflow;
import org.example.support.SagaMessage;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderSagaListener {
    private final ObjectMapper json;
    private final OrderWorkflow workflow;

    public OrderSagaListener(ObjectMapper json, OrderWorkflow workflow) {
        this.json = json;
        this.workflow = workflow;
    }

    @KafkaListener(topics = SagaMessage.TOPIC, groupId = "orders-saga-v1")
    public void onMessage(String payload) throws JsonProcessingException {
        var event = json.readValue(payload, SagaMessage.class);
        switch (event.type()) {
            case PAYMENT_CHARGED, PAYMENT_DECLINED, DELIVERY_ASSIGNED, DELIVERY_REJECTED,
                 PAYMENT_REFUNDED, DELIVERY_COMPLETED -> workflow.advance(event);
            default -> { }
        }
    }
}
