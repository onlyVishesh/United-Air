package com.infy.unitedair.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API-entry-point rate limiter.
 *
 * Important: this limiter applies once per HTTP request, avoiding the previous
 * issue where one request consumed multiple internal permits across agents.
 */
@Component
@Order(1)
public class ApiRateLimitFilter extends OncePerRequestFilter {

    private static final Duration WINDOW = Duration.ofMinutes(1);

    // Generous limits to avoid false 429s during normal testing/use.
    private static final int DEFAULT_LIMIT_PER_MIN = 300;
    private static final int CHAT_LIMIT_PER_MIN = 120;
    private static final int KB_INGEST_LIMIT_PER_MIN = 20;

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String ip = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        String path = request.getRequestURI() == null ? "" : request.getRequestURI();
        int limit = limitFor(path);

        String key = ip + "|" + normalizePath(path);
        long now = System.currentTimeMillis();

        Counter counter = counters.compute(key, (k, current) -> {
            if (current == null || now - current.windowStartMs >= WINDOW.toMillis()) {
                return new Counter(1, now);
            }
            current.count++;
            return current;
        });

        if (counter.count > limit) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Retry-After", "60");

            Map<String, Object> payload = new HashMap<>();
            payload.put("error", "Too many requests");
            payload.put("path", path);
            payload.put("limitPerMinute", limit);
            payload.put("message", "Rate limit exceeded for this endpoint. Please retry after a minute.");
            response.getWriter().write(objectMapper.writeValueAsString(payload));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int limitFor(String path) {
        if (path.startsWith("/api/chat")) {
            return CHAT_LIMIT_PER_MIN;
        }
        if (path.startsWith("/api/kb/ingest")) {
            return KB_INGEST_LIMIT_PER_MIN;
        }
        return DEFAULT_LIMIT_PER_MIN;
    }

    private String normalizePath(String path) {
        // Avoid exploding keys for ids in paths while still preserving endpoint granularity.
        if (path.startsWith("/api/chat/session/")) {
            return "/api/chat/session/{id}";
        }
        if (path.startsWith("/api/kb/documents/")) {
            return "/api/kb/documents/{id}";
        }
        return path;
    }

    private static class Counter {
        private int count;
        private long windowStartMs;

        private Counter(int count, long windowStartMs) {
            this.count = count;
            this.windowStartMs = windowStartMs;
        }
    }
}
