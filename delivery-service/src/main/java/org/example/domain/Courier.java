package org.example.domain;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
@Table(name = "couriers")
public class Courier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    private String phone;
    private String status;

    protected Courier() {}

    public static Courier register(String name, String phone) {
        var courier = new Courier();
        courier.name = name;
        courier.phone = phone;
        courier.status = "AVAILABLE";
        return courier;
    }

    public void reserve() {
        if (!"AVAILABLE".equals(status)) {
            throw new IllegalStateException("Courier is already reserved");
        }
        status = "BUSY";
    }

    public void release() {
        if (!"BUSY".equals(status)) {
            throw new IllegalStateException("Courier is not reserved");
        }
        status = "AVAILABLE";
    }
}
