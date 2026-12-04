package org.example.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.example.domain.Delivery;
import org.springframework.data.jpa.repository.*;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    Optional<Delivery> findFirstByOrderIdOrderByIdDesc(long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Delivery> findFirstByOrderIdOrderByIdAsc(long orderId);
}
