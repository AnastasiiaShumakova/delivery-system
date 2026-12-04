package org.example.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.example.support.PostgresSagaMessages;
import org.example.support.SagaMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.*;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class OutboxIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
    private JdbcTemplate jdbc;
    private TransactionTemplate transactions;
    private PostgresSagaMessages messages;

    @BeforeEach
    void schema() {
        var source = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        jdbc = new JdbcTemplate(source);
        new ResourceDatabasePopulator(new ClassPathResource("saga-schema.sql")).execute(source);
        jdbc.execute("create table if not exists test_orders (id bigint primary key)");
        jdbc.execute("truncate test_orders, saga_outbox, saga_inbox");
        transactions = new TransactionTemplate(new DataSourceTransactionManager(source));
        messages = new PostgresSagaMessages(jdbc, new ObjectMapper());
    }

    @Test
    void businessWriteAndMessageRollBackTogether() {
        var message = message();
        assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(status -> {
            jdbc.update("insert into test_orders (id) values (?)", message.orderId());
            messages.enqueue(message);
            throw new IllegalStateException("simulated failure before commit");
        }));
        assertEquals(0, jdbc.queryForObject("select count(*) from test_orders", Integer.class));
        assertEquals(0, jdbc.queryForObject("select count(*) from saga_outbox", Integer.class));
    }

    @Test
    void inboxDeduplicatesAcrossTransactionsButAllowsRetryAfterRollback() {
        var message = message();
        assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(status -> {
            assertTrue(messages.accept(message));
            throw new IllegalStateException("simulated consumer crash");
        }));
        assertEquals(Boolean.TRUE, transactions.execute(status -> messages.accept(message)));
        assertEquals(Boolean.FALSE, transactions.execute(status -> messages.accept(message)));
    }

    private SagaMessage message() {
        return SagaMessage.charge(42, 7, null, new BigDecimal("500.00"), "Street");
    }
}
