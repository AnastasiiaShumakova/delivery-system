package org.example.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "delivery.saga.enabled", havingValue = "true")
public class PostgresSagaMessages implements SagaMessages {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public PostgresSagaMessages(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(SagaMessage message) {
        try {
            jdbc.update("insert into saga_outbox (id, order_id, payload) values (?, ?, ?)",
                message.id(), message.orderId(), json.writeValueAsString(message));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize saga message", e);
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean accept(SagaMessage message) {
        return jdbc.update("insert into saga_inbox (id) values (?) on conflict do nothing", message.id()) == 1;
    }
}
