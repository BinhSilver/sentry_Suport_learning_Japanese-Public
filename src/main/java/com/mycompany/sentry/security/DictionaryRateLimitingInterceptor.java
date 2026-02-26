package com.mycompany.sentry.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rate Limiting Interceptor riêng cho Dictionary API
 * Giới hạn chặt chẽ hơn để tránh spam và abuse
 */
@Component
public class DictionaryRateLimitingInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(DictionaryRateLimitingInterceptor.class);
    
    private final ConcurrentHashMap<String, RequestCounter> requestCounters = new ConcurrentHashMap<>();
    
    @Value("${dictionary.rate-limit.max-requests:30}")
    private int maxRequests;
    
    @Value("${dictionary.rate-limit.time-window-seconds:60}")
    private int timeWindowSeconds;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) throws Exception {
        String clientIp = getClientIp(request);
        String requestPath = request.getRequestURI();
        
        // Chỉ áp dụng cho dictionary search endpoint
        if (!requestPath.startsWith("/api/dictionary/search")) {
            return true; // Cho phép các endpoint khác
        }

        RequestCounter counter = requestCounters.computeIfAbsent(clientIp, k -> new RequestCounter(timeWindowSeconds * 1000L));

        // Kiểm tra và reset nếu đã hết thời gian
        if (counter.isExpired()) {
            counter.reset();
        }

        int currentCount = counter.incrementAndGet();
        
        // Thêm headers để client biết giới hạn
        response.setHeader("X-RateLimit-Limit", String.valueOf(maxRequests));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, maxRequests - currentCount)));
        response.setHeader("X-RateLimit-Reset", String.valueOf(counter.getResetTime() / 1000));

        if (currentCount > maxRequests) {
            log.warn("Rate limit exceeded cho IP: {} - {} requests trong {} giây", 
                    clientIp, currentCount, timeWindowSeconds);
            
            response.setStatus(429); // Too Many Requests
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(
                String.format(
                    "{\"error\":\"Rate limit exceeded. Maximum %d requests per %d seconds. Please try again later.\",\"retryAfter\":%d}",
                    maxRequests, timeWindowSeconds, timeWindowSeconds
                )
            );
            return false;
        }

        return true;
    }

    private String getClientIp(HttpServletRequest request) {
        String clientIp = request.getHeader("X-Forwarded-For");
        if (clientIp != null && !clientIp.isEmpty()) {
            // X-Forwarded-For có thể chứa nhiều IP, lấy IP đầu tiên
            int commaIndex = clientIp.indexOf(',');
            if (commaIndex > 0) {
                clientIp = clientIp.substring(0, commaIndex).trim();
            }
            return clientIp;
        }
        
        clientIp = request.getHeader("X-Real-IP");
        if (clientIp != null && !clientIp.isEmpty()) {
            return clientIp;
        }
        
        return request.getRemoteAddr();
    }

    /**
     * Request counter với time window
     */
    private static class RequestCounter {
        private final AtomicInteger count = new AtomicInteger(0);
        private long startTime = System.currentTimeMillis();
        private final long timeWindowMs;

        public RequestCounter(long timeWindowMs) {
            this.timeWindowMs = timeWindowMs;
        }

        public int incrementAndGet() {
            return count.incrementAndGet();
        }

        public boolean isExpired() {
            return System.currentTimeMillis() - startTime > timeWindowMs;
        }

        public void reset() {
            count.set(0);
            startTime = System.currentTimeMillis();
        }
        
        public long getResetTime() {
            return startTime + timeWindowMs;
        }
    }
    
    /**
     * Cleanup old entries để tránh memory leak
     * Chạy mỗi 5 phút để xóa các entries đã expired
     */
    @Scheduled(fixedRate = 300000) // 5 phút = 300000 milliseconds
    public void cleanupExpiredEntries() {
        int sizeBefore = requestCounters.size();
        requestCounters.entrySet().removeIf(entry -> {
            RequestCounter counter = entry.getValue();
            return counter.isExpired();
        });
        int sizeAfter = requestCounters.size();
        if (sizeBefore > sizeAfter) {
            log.debug("Đã cleanup {} expired rate limit entries (từ {} xuống {})", 
                    sizeBefore - sizeAfter, sizeBefore, sizeAfter);
        }
    }
}

