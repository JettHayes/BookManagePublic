// Backend source file for AiChatRateLimiter.
package org.example.bookmanage.service;

import org.example.bookmanage.exception.ServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AiChatRateLimiter {

    private static final long WINDOW_MS = 60_000;

    private final int maxRequestsPerMinute;
    private final ConcurrentHashMap<Long, Deque<Long>> timestampsByUser = new ConcurrentHashMap<>();

    public AiChatRateLimiter(
            @Value("${ai.rate-limit.max-requests-per-minute:20}") int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = Math.max(1, maxRequestsPerMinute);
    }

    

    public void checkAndRecord(Long userId) {
        if (userId == null) {
            return;
        }
        long now = System.currentTimeMillis();
        synchronized (this) {
            Deque<Long> dq = timestampsByUser.computeIfAbsent(userId, k -> new ArrayDeque<>());
            while (!dq.isEmpty() && now - dq.peekFirst() >= WINDOW_MS) {
                dq.pollFirst();
            }
            if (dq.size() >= maxRequestsPerMinute) {
                throw new ServiceException("AI 使用过于频繁，请稍后再试");
            }
            dq.addLast(now);
        }
    }
}
