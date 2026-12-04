package org.example.domain;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long paymentId;
    private String transactionId; // Внешний ID от платежной системы (имитация)
    private String status; // SUCCESS, FAILED
    private LocalDateTime processedAt = LocalDateTime.now();
}