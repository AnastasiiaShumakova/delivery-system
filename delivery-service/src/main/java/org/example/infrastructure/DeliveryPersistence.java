package org.example.infrastructure;

import java.util.Optional;
import org.example.application.DeliveryService.Dispatch;
import org.example.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DeliveryPersistence implements Dispatch {
    private final CourierRepository couriers;
    private final DeliveryRepository deliveries;
    private final LocationRepository locations;
    private final JdbcTemplate jdbc;

    public DeliveryPersistence(CourierRepository couriers, DeliveryRepository deliveries,
                               LocationRepository locations, JdbcTemplate jdbc) {
        this.couriers = couriers;
        this.deliveries = deliveries;
        this.locations = locations;
        this.jdbc = jdbc;
    }

    public Optional<Courier> lockAvailableCourier(Long id) {
        return id == null ? couriers.findFirstByStatusOrderById("AVAILABLE")
            : couriers.lockById(id).filter(courier -> "AVAILABLE".equals(courier.getStatus()));
    }

    public Optional<Courier> lockCourier(long id) { return couriers.lockById(id); }
    public Courier save(Courier courier) { return couriers.save(courier); }
    public Optional<Delivery> find(long id) { return deliveries.findFirstByOrderIdOrderByIdDesc(id); }

    public Optional<Delivery> lock(long id) {
        jdbc.query("select pg_advisory_xact_lock(?)", result -> null, id);
        return deliveries.findFirstByOrderIdOrderByIdAsc(id);
    }

    public Delivery save(Delivery delivery) { return deliveries.save(delivery); }
    public Location save(Location location) { return locations.save(location); }
}
