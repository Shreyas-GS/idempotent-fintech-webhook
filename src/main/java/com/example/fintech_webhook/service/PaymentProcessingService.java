package com.example.fintech_webhook.service;

import com.example.fintech_webhook.entity.PaymentTransaction;
import com.example.fintech_webhook.entity.Wallet;
import com.example.fintech_webhook.repository.PaymentTransactionRepository;
import com.example.fintech_webhook.repository.WalletRepository;
import com.example.fintech_webhook.dto.PaymentWebhookPayload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentProcessingService {

    private final WalletRepository walletRepository;
    private final PaymentTransactionRepository transactionRepository;

    public PaymentProcessingService(WalletRepository walletRepository, PaymentTransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    // @Transactional ensures atomic database operations. All or nothing.
    @Transactional
    public void processPayment(PaymentWebhookPayload payload) {

        // 1. Double-check the DB just in case (Defense in Depth)
        if (transactionRepository.existsByWebhookId(payload.getWebhookId())) {
            throw new IllegalStateException("Transaction already processed");
        }

        // 2. Find the user's wallet, or create a new one if it's their first time
        Wallet wallet = walletRepository.findByUserId(payload.getUserId())
                .orElseGet(() -> {
                    Wallet newWallet = new Wallet();
                    newWallet.setUserId(payload.getUserId());
                    return newWallet;
                });

        // 3. Add the money
        wallet.setBalance(wallet.getBalance().add(payload.getAmount()));
        walletRepository.save(wallet);

        // 4. Save the permanent receipt
        PaymentTransaction receipt = new PaymentTransaction();
        receipt.setWebhookId(payload.getWebhookId());
        receipt.setUserId(payload.getUserId());
        receipt.setAmount(payload.getAmount());
        receipt.setStatus("SUCCESS");
        transactionRepository.save(receipt);
    }
}