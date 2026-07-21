package com.infy.unitedair.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.springframework.stereotype.Component;

import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Centralised guard for every upstream LLM / embedding call.
 *
 * <p>It solves the repeated HTTP 429 ("Too Many Requests") problem in two ways:
 * <ol>
 *   <li><b>Client-side pacing</b> — calls are spaced by a minimum interval so the
 *       app never bursts past the provider's per-minute quota (a single chat turn
 *       fans out to several model calls).</li>
 *   <li><b>Retry with exponential backoff</b> — if the provider still returns 429,
 *       the call is retried after an increasing delay (honouring any "retry after N
 *       seconds" hint in the error) instead of failing the whole request.</li>
 * </ol>
 */
@Component
public class LlmExecutor {

    private static final Logger log = LoggerFactory.getLogger(LlmExecutor.class);

    /** Minimum spacing between two upstream calls (global pacing). */
    private static final long MIN_INTERVAL_MS = 1200;
    /** Maximum attempts before giving up on a persistently rate-limited call. */
    private static final int MAX_ATTEMPTS = 5;
    /** Base backoff; grows exponentially per retry. */
    private static final long BASE_BACKOFF_MS = 2000;
    /** Upper bound for a single backoff wait. */
    private static final long MAX_BACKOFF_MS = 30_000;

    private static final Pattern RETRY_AFTER_SECONDS =
            Pattern.compile("(?:retry after|wait|try again in)\\D{0,10}(\\d{1,3})\\s*sec", Pattern.CASE_INSENSITIVE);

    private final Semaphore pacer = new Semaphore(1, true);
    private volatile long lastCallAtMs = 0L;

    /**
     * Execute an upstream call with pacing and 429-aware retry.
     *
     * @param operation the model/embedding invocation
     * @return the operation result
     */
    @RateLimiter(name = "llmLimiter")
    public <T> T call(Supplier<T> operation) {
        int attempt = 0;
        while (true) {
            attempt++;
            pace();
            try {
                return operation.get();
            } catch (RuntimeException e) {
                if (isRateLimit(e) && attempt < MAX_ATTEMPTS) {
                    long wait = backoffMs(attempt, e);
                    log.warn("Upstream rate limit (429) on attempt {}/{}. Backing off {} ms.",
                            attempt, MAX_ATTEMPTS, wait);
                    sleep(wait);
                    continue;
                }
                throw e;
            }
        }
    }

    /** Enforce a minimum interval between the start of consecutive upstream calls. */
    private void pace() {
        try {
            pacer.acquire();
            long now = System.currentTimeMillis();
            long since = now - lastCallAtMs;
            long wait = MIN_INTERVAL_MS - since;
            if (wait > 0) {
                sleep(wait);
            }
            lastCallAtMs = System.currentTimeMillis();
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } finally {
            pacer.release();
        }
    }

    private long backoffMs(int attempt, Throwable error) {
        long hinted = retryAfterHintMs(error);
        if (hinted > 0) {
            return Math.min(hinted, MAX_BACKOFF_MS);
        }
        long exp = BASE_BACKOFF_MS * (1L << (attempt - 1));
        long jitter = ThreadLocalRandom.current().nextLong(250, 750);
        return Math.min(exp + jitter, MAX_BACKOFF_MS);
    }

    private long retryAfterHintMs(Throwable error) {
        Throwable c = error;
        while (c != null) {
            if (c.getMessage() != null) {
                Matcher m = RETRY_AFTER_SECONDS.matcher(c.getMessage());
                if (m.find()) {
                    try {
                        return Long.parseLong(m.group(1)) * 1000L;
                    } catch (NumberFormatException ignored) {
                        // fall through
                    }
                }
            }
            c = c.getCause();
        }
        return -1L;
    }

    private boolean isRateLimit(Throwable error) {
        Throwable c = error;
        while (c != null) {
            String name = c.getClass().getName().toLowerCase();
            String msg = c.getMessage() == null ? "" : c.getMessage().toLowerCase();
            if (name.contains("toomanyrequests")
                    || msg.contains("429")
                    || msg.contains("too many requests")
                    || msg.contains("rate limit")
                    || msg.contains("rate-limit")) {
                return true;
            }
            c = c.getCause();
        }
        return false;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
