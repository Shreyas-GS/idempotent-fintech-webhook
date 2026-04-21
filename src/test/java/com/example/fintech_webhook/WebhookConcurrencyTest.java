package com.example.fintech_webhook;

import com.example.fintech_webhook.entity.Wallet;
import com.example.fintech_webhook.repository.PaymentTransactionRepository;
import com.example.fintech_webhook.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

// RANDOM_PORT boots up a real Tomcat server so we can test actual HTTP concurrency
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class WebhookConcurrencyTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private PaymentTransactionRepository transactionRepository;

    @BeforeEach
    void cleanDatabase() {
        // Start with a clean slate before the test
        transactionRepository.deleteAll();
        walletRepository.deleteAll();
    }

    @Test
    public void testIdempotentWebhookUnderHighConcurrency() throws InterruptedException {
        int numberOfConcurrentRequests = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfConcurrentRequests);

        // A CountDownLatch acts like a starting pistol in a race.
        // It holds all threads at the starting line until we say "GO!"
        CountDownLatch startingPistol = new CountDownLatch(1);
        CountDownLatch finishLine = new CountDownLatch(numberOfConcurrentRequests);

        // The exact same payload sent 10 times
        String webhookId = "evt_stripe_duplicate_999";
        String payload = """
                {
                    "webhookId": "%s",
                    "userId": "user_apple_123",
                    "amount": 50.00,
                    "status": "SUCCESS"
                }
                """.formatted(webhookId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> request = new HttpEntity<>(payload, headers);

        // Queue up the 10 runners (threads)
        for (int i = 0; i < numberOfConcurrentRequests; i++) {
            executorService.execute(() -> {
                try {
                    startingPistol.await(); // Wait for the "GO" signal

                    // FIRE! Hit the API
                    restTemplate.postForEntity("/api/v1/webhooks/payments", request, String.class);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    finishLine.countDown(); // Report that this thread finished
                }
            });
        }

        // FIRE THE STARTING PISTOL! All 10 requests hit the API at the exact same millisecond
        startingPistol.countDown();

        // Wait for all 10 requests to finish processing
        finishLine.await();
        executorService.shutdown();

        // --- THE MOMENT OF TRUTH ---

        // 1. Did we only save ONE transaction receipt?
        long transactionCount = transactionRepository.count();
        assertEquals(1, transactionCount, "Failed! Duplicate transactions were saved.");

        // 2. Did the user only get exactly $50.00?
        Wallet wallet = walletRepository.findByUserId("user_apple_123").orElseThrow();
        assertEquals(0, new BigDecimal("50.00").compareTo(wallet.getBalance()),
                "Failed! Wallet balance was updated multiple times.");

        System.out.println("SUCCESS! 10 concurrent requests fired. 9 were blocked. Data is perfectly consistent.");
    }
}