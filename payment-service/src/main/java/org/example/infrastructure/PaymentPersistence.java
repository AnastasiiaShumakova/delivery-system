package org.example.infrastructure;

import java.util.Optional;
import org.example.application.PaymentService.Ledger;
import org.example.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentPersistence implements Ledger {
    private final PaymentRepository payments;
    private final TransactionRepository transactions;
    private final RefundRepository refunds;
    private final JdbcTemplate jdbc;

    public PaymentPersistence(PaymentRepository payments, TransactionRepository transactions, RefundRepository refunds,
                              JdbcTemplate jdbc) {
        this.payments = payments;
        this.transactions = transactions;
        this.refunds = refunds;
        this.jdbc = jdbc;
    }

    public Optional<Payment> byOrder(long id) { return payments.findFirstByOrderIdOrderByIdDesc(id); }

    public Optional<Payment> lockByOrder(long id) {
        jdbc.query("select pg_advisory_xact_lock(?)", result -> null, id);
        return payments.findFirstByOrderIdOrderByIdAsc(id);
    }

    public Payment save(Payment payment) { return payments.save(payment); }
    public void record(Transaction transaction) { transactions.save(transaction); }
    public void record(Refund refund) { refunds.save(refund); }
}
