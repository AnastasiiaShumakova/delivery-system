package org.example.infrastructure;

import java.util.List;
import org.example.domain.SavedAddress;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedAddressRepository extends JpaRepository<SavedAddress, Long> {
    List<SavedAddress> findByUserIdOrderById(long userId);
}
