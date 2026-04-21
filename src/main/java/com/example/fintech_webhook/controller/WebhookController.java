package com.example.fintech_webhook.controller;

import com.example.fintech_webhook.dto.PaymentWebhookPayload;
import com.example.fintech_webhook.service.PaymentProcessingService;
import com.example.fintech_webhook.service.RedisLockService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final RedisLockService redisLockService;
    private final PaymentProcessingService paymentProcessingService;

    public WebhookController(RedisLockService redisLockService, PaymentProcessingService paymentProcessingService) {
        this.redisLockService = redisLockService;
        this.paymentProcessingService = paymentProcessingService;
    }

    @PostMapping("/payments")
    public ResponseEntity<String> handlePaymentWebhook(@RequestBody PaymentWebhookPayload payload) {
        log.info("Received webhook: {}", payload.getWebhookId());

        // 1. Try to acquire the Redis Lock FIRST
        boolean isFirstRequest = redisLockService.acquireLock(payload.getWebhookId());

        if (!isFirstRequest) {
            log.warn("Duplicate webhook detected and blocked! ID: {}", payload.getWebhookId());
            // We return 200 OK so Stripe stops retrying, but we DO NOT process the money again.
            return ResponseEntity.ok("Duplicate acknowledged");
        }

        // 2. If we got the lock, we are safe to move the money
        try {
            paymentProcessingService.processPayment(payload);
            log.info("Successfully processed payment for webhook: {}", payload.getWebhookId());
            return ResponseEntity.ok("Payment processed successfully");

        } catch (Exception e) {
            log.error("Failed to process payment: {}", e.getMessage());
            // If our DB crashes, we return a 500 so Stripe knows to retry later.
            return ResponseEntity.internalServerError().body("Processing failed");
        }
    }
}