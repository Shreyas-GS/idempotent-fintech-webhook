package com.example.fintech_webhook.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PaymentWebhookPayload {
    private String webhookId;   // e.g., "evt_123456"
    private String userId;      // e.g., "user_999"
    private BigDecimal amount;  // e.g., 50.00
    private String status;      // e.g., "SUCCESS"
}