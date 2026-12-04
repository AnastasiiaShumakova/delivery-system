package org.example.support;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "delivery.saga.enabled", havingValue = "true")
public class KafkaOutboxRelay {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;

    public KafkaOutboxRelay(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    @Bean
    NewTopic sagaTopic() {
        return TopicBuilder.name(SagaMessage.TOPIC).partitions(3).replicas(1).build();
    }

    @Scheduled(fixedDelayString = "${delivery.saga.relay-delay:500}")
    @Transactional
    public void publish() {
        var batch = jdbc.query("""
            select event.id, event.order_id, event.payload from saga_outbox event
            where event.sent_at is null
              and not exists (
                select 1 from saga_outbox earlier
                where earlier.order_id = event.order_id and earlier.seq < event.seq and earlier.sent_at is null
              )
            order by event.seq limit 20 for update of event skip locked
            """, (row, index) -> new Pending(row.getObject("id", UUID.class),
                row.getString("order_id"), row.getString("payload")));
        for (var event : batch) {
            try {
                kafka.send(SagaMessage.TOPIC, event.orderId(), event.payload()).get(8, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Outbox publication interrupted", e);
            } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
                throw new IllegalStateException("Kafka did not acknowledge the outbox message", e);
            }
            jdbc.update("update saga_outbox set sent_at = now() where id = ?", event.id());
        }
    }

    private record Pending(UUID id, String orderId, String payload) {}
}
