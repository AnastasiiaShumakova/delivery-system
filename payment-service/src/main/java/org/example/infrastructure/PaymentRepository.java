package org.example.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.example.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findFirstByOrderIdOrderByIdDesc(long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findFirstByOrderIdOrderByIdAsc(long orderId);
}
