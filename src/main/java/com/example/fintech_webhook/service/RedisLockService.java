package com.example.fintech_webhook.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RedisLockService {

    private final StringRedisTemplate redisTemplate;

    // Spring Boot automatically injects the Redis connection here
    public RedisLockService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Attempts to acquire a lock for a specific webhook ID.
     * @param webhookId The unique ID from the payment gateway
     * @return true if the lock was acquired (first time seeing this ID), false if it's a duplicate
     */
    public boolean acquireLock(String webhookId) {
        String lockKey = "webhook:lock:" + webhookId;

        // setIfAbsent is the Spring Boot equivalent of Redis SETNX.
        // It is an ATOMIC operation, meaning even if 10 requests hit this exact line
        // at the exact same millisecond, Redis guarantees only ONE will return true.
        Boolean isFirstToArrive = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "LOCKED", Duration.ofHours(24));

        // Return true only if Redis successfully created the key
        return Boolean.TRUE.equals(isFirstToArrive);
    }
}