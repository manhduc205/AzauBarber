package com.manhduc205.azaubarber.services;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.manhduc205.azaubarber.exceptions.ApiException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RequestLimiter {
    private final Cache<String, AtomicInteger> attempts = Caffeine.newBuilder()
            .maximumSize(10000).expireAfterWrite(Duration.ofMinutes(10)).build();

    public void check(String key, int max) {
        if (attempts.get(key, k -> new AtomicInteger()).incrementAndGet() > max) throw ApiException.limited();
    }

    public void reset(String key) {
        attempts.invalidate(key);
    }
}
