package org.example.presentation;

import java.math.BigDecimal;
import java.util.Optional;
import org.example.application.PaymentService;
import org.example.domain.*;
import org.example.support.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.example.support.SagaMessage.Type.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentControllerTest {
    private final PaymentService.Ledger ledger = mock(PaymentService.Ledger.class);
    private final SagaMessages messages = mock(SagaMessages.class);
    private final PaymentService service = new PaymentService(ledger, messages, new BigDecimal("1000"));

    @Test
    void chargesWithinDemoLimitAndRecordsTransaction() {
        var request = request("580.00");
        when(messages.accept(request)).thenReturn(true);
        when(ledger.save(any())).thenAnswer(invocation -> withId(invocation.getArgument(0)));
        service.charge(request);
        verify(ledger).record(argThat((Transaction transaction) -> "SUCCESS".equals(transaction.getStatus())));
        verify(messages).enqueue(argThat(event -> event.type() == PAYMENT_CHARGED));
    }

    @Test
    void declinesAboveDemoLimit() {
        var request = request("1000.01");
        when(messages.accept(request)).thenReturn(true);
        when(ledger.save(any())).thenAnswer(invocation -> withId(invocation.getArgument(0)));
        service.charge(request);
        verify(messages).enqueue(argThat(event -> event.type() == PAYMENT_DECLINED
            && "PAYMENT_LIMIT_EXCEEDED".equals(event.reason())));
    }

    @Test
    void refundRecordsFullAmountAndPublishesConfirmation() {
        var request = request("580.00").next(REFUND_PAYMENT, "COURIER_UNAVAILABLE");
        var payment = withId(Payment.process(100, 7, new BigDecimal("580.00"), true));
        when(messages.accept(request)).thenReturn(true);
        when(ledger.lockByOrder(100)).thenReturn(Optional.of(payment));
        service.refund(request);
        assertEquals("REFUNDED", payment.getStatus());
        verify(ledger).record(argThat((Refund refund) -> refund.getAmount().equals(new BigDecimal("580.00"))));
        verify(messages).enqueue(argThat(event -> event.type() == PAYMENT_REFUNDED));
    }

    @Test
    void duplicateCommandNeverChargesAgain() {
        service.charge(request("580.00"));
        verifyNoInteractions(ledger);
    }

    private SagaMessage request(String amount) {
        return SagaMessage.charge(100, 7, null, new BigDecimal(amount), "Street");
    }

    private Payment withId(Payment payment) {
        ReflectionTestUtils.setField(payment, "id", 9L);
        return payment;
    }
}
