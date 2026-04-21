package com.example.fintech_webhook.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "wallets")
@Data
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String userId;

    // Use BigDecimal for money! Never use Double or Float due to rounding errors.
    @Column(nullable = false)
    private BigDecimal balance = BigDecimal.ZERO;
}