package org.example.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.example.domain.Courier;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface CourierRepository extends JpaRepository<Courier, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Courier c where c.id = :id")
    Optional<Courier> lockById(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Courier> findFirstByStatusOrderById(String status);
}
