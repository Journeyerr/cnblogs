package com.example.stocknote.security;

import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class LoginRateLimiter {

    private static final int MAX_FAILURES = 5;
    private static final long WINDOW_MS = TimeUnit.MINUTES.toMillis(15);

    private static class Window {
        int failures;
        long firstFailureMillis;
    }

    private final Cache<String, Window> cache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .build();

    public void check(String key) {
        long now = System.currentTimeMillis();
        Window w = cache.getIfPresent(key);
        if (w != null && now - w.firstFailureMillis > WINDOW_MS) {
            cache.invalidate(key);
            w = null;
        }
        if (w != null && w.failures >= MAX_FAILURES) {
            BusinessException e = new BusinessException(
                    ResultCode.TOO_MANY_REQUESTS, "登录失败次数过多，请 15 分钟后重试");
            int retry = (int) Math.ceil((WINDOW_MS - (now - w.firstFailureMillis)) / 1000.0);
            e.setRetryAfterSeconds(Math.max(retry, 1));
            throw e;
        }
    }

    public void recordFailure(String key) {
        long now = System.currentTimeMillis();
        cache.asMap().compute(key, (k, w) -> {
            if (w == null || now - w.firstFailureMillis > WINDOW_MS) {
                w = new Window();
                w.firstFailureMillis = now;
            }
            w.failures++;
            return w;
        });
    }

    public void clear(String key) {
        cache.invalidate(key);
    }
}
