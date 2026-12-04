package org.example.domain;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
@Table(name = "saved_addresses")
public class SavedAddress {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private long userId;
    @Column(nullable = false, length = 80)
    private String label;
    @Column(nullable = false, length = 500)
    private String address;

    protected SavedAddress() {}

    public SavedAddress(long userId, String label, String address) {
        this.userId = userId;
        this.label = label;
        this.address = address;
    }
}
