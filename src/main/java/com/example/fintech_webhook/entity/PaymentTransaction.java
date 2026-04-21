package com.example.fintech_webhook.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_transactions")
@Data
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // THIS IS THE MOST IMPORTANT FIELD IN THE PROJECT
    @Column(nullable = false, unique = true)
    private String webhookId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private String status; // e.g., "SUCCESS", "DUPLICATE_REJECTED"

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}