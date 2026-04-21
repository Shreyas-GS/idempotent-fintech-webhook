package com.example.fintech_webhook.repository;

import com.example.fintech_webhook.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    boolean existsByWebhookId(String webhookId);
}