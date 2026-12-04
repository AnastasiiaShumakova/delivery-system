package org.example.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.example.domain.*;
import org.example.support.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static org.example.support.SagaMessage.Type.*;
import static org.example.support.UseCaseException.Kind.NOT_FOUND;

@Service
public class PaymentService {
    public interface Ledger {
        Optional<Payment> byOrder(long orderId);
        Optional<Payment> lockByOrder(long orderId);
        Payment save(Payment payment);
        void record(Transaction transaction);
        void record(Refund refund);
    }

    private final Ledger ledger;
    private final SagaMessages messages;
    private final BigDecimal demoLimit;

    public PaymentService(Ledger ledger, SagaMessages messages,
                          @Value("${delivery.payment.demo-limit:100000}") BigDecimal demoLimit) {
        this.ledger = ledger;
        this.messages = messages;
        this.demoLimit = demoLimit;
    }

    @Transactional
    public void charge(SagaMessage request) {
        if (!messages.accept(request) || ledger.lockByOrder(request.orderId()).isPresent()) {
            return;
        }
        var amount = request.amount();
        if (amount == null || amount.signum() <= 0 || amount.precision() > 19 || amount.scale() > 2) {
            messages.enqueue(request.next(PAYMENT_DECLINED, "INVALID_AMOUNT"));
            return;
        }
        boolean approved = amount.compareTo(demoLimit) <= 0;
        var payment = ledger.save(Payment.process(request.orderId(), request.userId(), amount, approved));
        record(payment, approved ? "SUCCESS" : "FAILED");
        messages.enqueue(request.next(approved ? PAYMENT_CHARGED : PAYMENT_DECLINED,
            approved ? null : "PAYMENT_LIMIT_EXCEEDED"));
    }

    @Transactional
    public void refund(SagaMessage request) {
        if (!messages.accept(request)) {
            return;
        }
        var payment = ledger.lockByOrder(request.orderId()).orElseThrow(() -> new IllegalStateException("Payment is missing"));
        if (!Objects.equals(payment.getUserId(), request.userId()) || !payment.refundable()) {
            return;
        }
        payment.refund();
        ledger.save(payment);
        ledger.record(new Refund(payment.getId(), payment.getAmount()));
        record(payment, "REFUNDED");
        messages.enqueue(request.next(PAYMENT_REFUNDED, request.reason()));
    }

    @Transactional(readOnly = true)
    public Payment get(long orderId, long userId, boolean admin) {
        return ledger.byOrder(orderId).filter(payment -> admin || Objects.equals(payment.getUserId(), userId))
            .orElseThrow(() -> new UseCaseException(NOT_FOUND, "Payment not found"));
    }

    private void record(Payment payment, String status) {
        var transaction = new Transaction();
        transaction.setPaymentId(payment.getId());
        transaction.setTransactionId(UUID.randomUUID().toString());
        transaction.setStatus(status);
        ledger.record(transaction);
    }
}
