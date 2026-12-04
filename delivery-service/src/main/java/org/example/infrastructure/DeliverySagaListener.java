package org.example.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.application.DeliveryService;
import org.example.support.SagaMessage;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DeliverySagaListener {
    private final ObjectMapper json;
    private final DeliveryService delivery;

    public DeliverySagaListener(ObjectMapper json, DeliveryService delivery) {
        this.json = json;
        this.delivery = delivery;
    }

    @KafkaListener(topics = SagaMessage.TOPIC, groupId = "deliveries-saga-v1")
    public void onMessage(String payload) throws JsonProcessingException {
        var event = json.readValue(payload, SagaMessage.class);
        if (event.type() == SagaMessage.Type.ASSIGN_DELIVERY) {
            delivery.assign(event);
        }
    }
}
