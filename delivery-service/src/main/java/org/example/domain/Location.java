package org.example.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;

@Entity
@Getter
@Table(name = "locations")
public class Location {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Double latitude;
    private Double longitude;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "courier_id")
    private Courier courier;
    private Instant observedAt;

    protected Location() {}

    public static Location record(Courier courier, double latitude, double longitude) {
        var result = new Location();
        result.courier = courier;
        result.latitude = latitude;
        result.longitude = longitude;
        result.observedAt = Instant.now();
        return result;
    }
}
