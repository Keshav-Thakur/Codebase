import java.util.*;
import java.util.concurrent.*;

/**
 * ============================================================
 * DISTRIBUTED API RATE LIMITER
 * ============================================================
 *
 * CONCEPT: Multiple rate limiting algorithms used in production APIs:
 * Token Bucket, Leaky Bucket, Fixed Window, Sliding Window Log,
 * Sliding Window Counter. Simulates distributed state with shared maps.
 *
 * SYSTEM DESIGN INTERVIEW — "Design an API Rate Limiter":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Where to place:                                          │
 * │ - API Gateway (centralized, e.g., Kong, NGINX)          │
 * │ - Application middleware (per-service)                  │
 * │ - Client-side (cooperative, less reliable)              │
 * │                                                          │
 * │ State storage:                                           │
 * │ - Redis (distributed, atomic INCR + EXPIRE)             │
 * │ - In-memory (single instance, fastest)                  │
 * │ - Database (persistent, slowest)                        │
 * └──────────────────────────────────────────────────────────┘
 *
 * ALGORITHM COMPARISON:
 * ┌─────────────────────┬────────┬─────────┬────────────────┐
 * │ Algorithm           │ Memory │ Accuracy│ Burst Handling │
 * │ Token Bucket        │ O(1)   │ Good    │ Allows bursts  │
 * │ Leaky Bucket        │ O(1)   │ Good    │ Smooths traffic│
 * │ Fixed Window        │ O(1)   │ Low     │ Edge problem   │
 * │ Sliding Window Log  │ O(n)   │ High    │ No edge issue  │
 * │ Sliding Window Cnt  │ O(1)   │ Medium  │ Approximation  │
 * └─────────────────────┴────────┴─────────┴────────────────┘
 * ============================================================
 */
public class DistributedRateLimiter {

    // ==================== 1. TOKEN BUCKET ====================
    /**
     * TOKEN BUCKET ALGORITHM
     *
     * INTERVIEW: Most widely used (AWS, Stripe, Google).
     * - Bucket holds tokens up to a maximum (burst capacity)
     * - Tokens added at a fixed rate (refill rate)
     * - Each request consumes 1 token
     * - If no tokens → reject request
     *
     * Pro: Allows bursts up to bucket size
     * Con: Tokens with time tracking
     *
     * Used by: AWS API Gateway, Stripe
     */
    static class TokenBucket {
        private final int maxTokens;
        private final double refillRate; // tokens per second
        private double tokens;
        private long lastRefillTime;

        TokenBucket(int maxTokens, double refillRate) {
            this.maxTokens = maxTokens;
            this.refillRate = refillRate;
            this.tokens = maxTokens;
            this.lastRefillTime = System.nanoTime();
        }

        synchronized boolean tryConsume() {
            refill();
            if (tokens >= 1) {
                tokens -= 1;
                return true;
            }
            return false;
        }

        private void refill() {
            long now = System.nanoTime();
            double elapsed = (now - lastRefillTime) / 1_000_000_000.0;
            tokens = Math.min(maxTokens, tokens + elapsed * refillRate);
            lastRefillTime = now;
        }

        double getTokens() { refill(); return tokens; }
    }

    // ==================== 2. LEAKY BUCKET ====================
    /**
     * LEAKY BUCKET ALGORITHM
     *
     * INTERVIEW: Processes requests at a constant rate (like water
     * leaking from a bucket). Excess requests are queued or rejected.
     *
     * - Queue holds incoming requests
     * - Processor drains queue at fixed rate
     * - If queue full → reject
     *
     * Pro: Perfectly smooth output rate
     * Con: Bursts are delayed, not served instantly
     *
     * Used by: NGINX, network traffic shaping
     */
    static class LeakyBucket {
        private final int capacity;
        private final double leakRate; // requests per second
        private int queueSize;
        private long lastLeakTime;

        LeakyBucket(int capacity, double leakRate) {
            this.capacity = capacity;
            this.leakRate = leakRate;
            this.queueSize = 0;
            this.lastLeakTime = System.nanoTime();
        }

        synchronized boolean tryConsume() {
            leak();
            if (queueSize < capacity) {
                queueSize++;
                return true;
            }
            return false;
        }

        private void leak() {
            long now = System.nanoTime();
            double elapsed = (now - lastLeakTime) / 1_000_000_000.0;
            int leaked = (int) (elapsed * leakRate);
            if (leaked > 0) {
                queueSize = Math.max(0, queueSize - leaked);
                lastLeakTime = now;
            }
        }

        int getQueueSize() { leak(); return queueSize; }
    }

    // ==================== 3. FIXED WINDOW COUNTER ====================
    /**
     * FIXED WINDOW COUNTER
     *
     * INTERVIEW: Simplest approach. Divide time into fixed windows
     * (e.g., 1 minute). Count requests in current window.
     *
     * Problem: "Boundary burst" — if limit is 100/min:
     * - 100 requests at 0:59 + 100 at 1:00 = 200 in 2 seconds
     *
     *  0:00                0:59  1:00                1:59
     *  |-------- 100 req ----||-------- 100 req --------|
     *                    ↑  Burst of 200 in 2 sec!
     *
     * Pro: Simple, O(1) memory per key
     * Con: Edge burst problem
     */
    static class FixedWindowCounter {
        private final int limit;
        private final long windowSizeMs;
        private long windowStart;
        private int count;

        FixedWindowCounter(int limit, long windowSizeMs) {
            this.limit = limit; this.windowSizeMs = windowSizeMs;
            this.windowStart = System.currentTimeMillis();
            this.count = 0;
        }

        synchronized boolean tryConsume() {
            long now = System.currentTimeMillis();
            if (now - windowStart >= windowSizeMs) {
                windowStart = now;
                count = 0;
            }
            if (count < limit) {
                count++;
                return true;
            }
            return false;
        }

        int getCount() { return count; }
        int getRemaining() { return Math.max(0, limit - count); }
    }

    // ==================== 4. SLIDING WINDOW LOG ====================
    /**
     * SLIDING WINDOW LOG
     *
     * INTERVIEW: Stores timestamp of each request. On new request,
     * remove timestamps older than window, then check count.
     *
     * Pro: Most accurate — no boundary problems
     * Con: O(n) memory where n = request count in window
     *
     * Redis implementation: ZADD + ZREMRANGEBYSCORE + ZCARD
     *
     * Used by: Systems needing exact rate limiting
     */
    static class SlidingWindowLog {
        private final int limit;
        private final long windowSizeMs;
        private final Deque<Long> timestamps = new ArrayDeque<>();

        SlidingWindowLog(int limit, long windowSizeMs) {
            this.limit = limit; this.windowSizeMs = windowSizeMs;
        }

        synchronized boolean tryConsume() {
            long now = System.currentTimeMillis();
            // Remove expired timestamps
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() > windowSizeMs) {
                timestamps.pollFirst();
            }
            if (timestamps.size() < limit) {
                timestamps.addLast(now);
                return true;
            }
            return false;
        }

        int getCount() { return timestamps.size(); }
    }

    // ==================== 5. SLIDING WINDOW COUNTER ====================
    /**
     * SLIDING WINDOW COUNTER (Hybrid)
     *
     * INTERVIEW: Combines fixed window and sliding log benefits.
     * Weighted count = prev_window_count × overlap% + curr_count
     *
     * Example: Window = 1min, limit = 10
     * Previous window (0:00-1:00): 8 requests
     * Current window (1:00-2:00): 3 requests, 15 sec in
     * Overlap = (60-15)/60 = 75%
     * Weighted = 8 × 0.75 + 3 = 9 → allowed (< 10)
     *
     * Pro: O(1) memory, better accuracy than fixed window
     * Con: Approximation (not exact)
     *
     * Used by: Cloudflare, most production rate limiters
     */
    static class SlidingWindowCounter {
        private final int limit;
        private final long windowSizeMs;
        private int prevCount, currCount;
        private long currWindowStart;

        SlidingWindowCounter(int limit, long windowSizeMs) {
            this.limit = limit; this.windowSizeMs = windowSizeMs;
            this.currWindowStart = System.currentTimeMillis();
        }

        synchronized boolean tryConsume() {
            long now = System.currentTimeMillis();
            advanceWindow(now);

            double elapsed = (now - currWindowStart);
            double overlapRatio = Math.max(0, (windowSizeMs - elapsed)) / windowSizeMs;
            double weighted = prevCount * overlapRatio + currCount;

            if (weighted < limit) {
                currCount++;
                return true;
            }
            return false;
        }

        private void advanceWindow(long now) {
            long windowsPassed = (now - currWindowStart) / windowSizeMs;
            if (windowsPassed >= 1) {
                prevCount = (windowsPassed == 1) ? currCount : 0;
                currCount = 0;
                currWindowStart += windowsPassed * windowSizeMs;
            }
        }
    }

    // ==================== PER-USER RATE LIMITER ====================

    /**
     * MULTI-USER RATE LIMITER — Maps user/IP to individual limiters
     *
     * INTERVIEW: In production, this state lives in Redis:
     * Key: "ratelimit:{user_id}:{endpoint}"
     * Value: depends on algorithm (counter, sorted set, etc.)
     *
     * Distributed challenges:
     * 1. Race conditions → Redis MULTI/EXEC or Lua scripts
     * 2. Clock skew → Use Redis server time, not client time
     * 3. Memory → TTL on keys, periodic cleanup
     */
    static class MultiUserRateLimiter {
        private final int limit;
        private final long windowMs;
        private final String algorithm;
        private final Map<String, Object> limiters = new ConcurrentHashMap<>();

        // Rate limit response headers
        private final Map<String, int[]> headers = new ConcurrentHashMap<>();

        MultiUserRateLimiter(int limit, long windowMs, String algorithm) {
            this.limit = limit; this.windowMs = windowMs; this.algorithm = algorithm;
        }

        boolean tryConsume(String userId) {
            Object limiter = limiters.computeIfAbsent(userId, k -> createLimiter());
            boolean allowed;

            switch (algorithm) {
                case "token_bucket":
                    allowed = ((TokenBucket) limiter).tryConsume(); break;
                case "fixed_window":
                    allowed = ((FixedWindowCounter) limiter).tryConsume(); break;
                case "sliding_log":
                    allowed = ((SlidingWindowLog) limiter).tryConsume(); break;
                case "sliding_counter":
                    allowed = ((SlidingWindowCounter) limiter).tryConsume(); break;
                default:
                    allowed = ((TokenBucket) limiter).tryConsume();
            }

            return allowed;
        }

        private Object createLimiter() {
            switch (algorithm) {
                case "token_bucket": return new TokenBucket(limit, (double) limit / (windowMs / 1000));
                case "fixed_window": return new FixedWindowCounter(limit, windowMs);
                case "sliding_log": return new SlidingWindowLog(limit, windowMs);
                case "sliding_counter": return new SlidingWindowCounter(limit, windowMs);
                default: return new TokenBucket(limit, (double) limit / (windowMs / 1000));
            }
        }
    }

    // ==================== SIMULATION ====================

    static void simulateTraffic(String name, Object limiter, int requests) {
        int allowed = 0, rejected = 0;
        for (int i = 0; i < requests; i++) {
            boolean result;
            if (limiter instanceof TokenBucket) result = ((TokenBucket) limiter).tryConsume();
            else if (limiter instanceof LeakyBucket) result = ((LeakyBucket) limiter).tryConsume();
            else if (limiter instanceof FixedWindowCounter) result = ((FixedWindowCounter) limiter).tryConsume();
            else if (limiter instanceof SlidingWindowLog) result = ((SlidingWindowLog) limiter).tryConsume();
            else result = ((SlidingWindowCounter) limiter).tryConsume();

            if (result) allowed++; else rejected++;
        }
        System.out.printf("  %-22s: %d/%d allowed, %d rejected%n", name, allowed, requests, rejected);
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Distributed Rate Limiter =====\n");
        int limit = 10;
        long windowMs = 1000; // 1 second

        System.out.println("  Config: " + limit + " requests per " + (windowMs / 1000.0) + "s\n");

        // Test each algorithm with 20 rapid requests
        System.out.println("  --- Rapid Burst Test (20 requests, limit 10) ---");
        simulateTraffic("Token Bucket", new TokenBucket(limit, limit), 20);
        simulateTraffic("Leaky Bucket", new LeakyBucket(limit, limit), 20);
        simulateTraffic("Fixed Window", new FixedWindowCounter(limit, windowMs), 20);
        simulateTraffic("Sliding Window Log", new SlidingWindowLog(limit, windowMs), 20);
        simulateTraffic("Sliding Window Counter", new SlidingWindowCounter(limit, windowMs), 20);

        // Multi-user simulation
        System.out.println("\n  --- Multi-User Rate Limiting ---");
        MultiUserRateLimiter multiLimiter = new MultiUserRateLimiter(5, 1000, "token_bucket");
        String[] users = {"alice", "bob", "charlie"};
        for (String user : users) {
            int allowed = 0;
            for (int i = 0; i < 8; i++) {
                if (multiLimiter.tryConsume(user)) allowed++;
            }
            System.out.printf("  User %-10s: %d/8 requests allowed (limit: 5)%n", user, allowed);
        }

        // HTTP Response Headers simulation
        System.out.println("\n  --- Rate Limit HTTP Headers (Standard) ---");
        System.out.println("  X-RateLimit-Limit: 10");
        System.out.println("  X-RateLimit-Remaining: 7");
        System.out.println("  X-RateLimit-Reset: 1623456789");
        System.out.println("  Retry-After: 30");
        System.out.println("  HTTP 429 Too Many Requests");

        // Algorithm comparison
        System.out.println("\n  ╔══════════════════════════════════════════════════════════════╗");
        System.out.println("  ║  Algorithm Comparison for System Design Interview           ║");
        System.out.println("  ╠══════════════════════════════════════════════════════════════╣");
        System.out.println("  ║  Token Bucket      │ Best for: APIs with burst tolerance    ║");
        System.out.println("  ║  Leaky Bucket       │ Best for: Smooth, constant output     ║");
        System.out.println("  ║  Fixed Window        │ Best for: Simple, low-memory          ║");
        System.out.println("  ║  Sliding Window Log  │ Best for: Exact accuracy needed       ║");
        System.out.println("  ║  Sliding Window Cnt  │ Best for: Production (balanced)       ║");
        System.out.println("  ╚══════════════════════════════════════════════════════════════╝");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        MultiUserRateLimiter interactiveLimiter = new MultiUserRateLimiter(5, 5000, "sliding_counter");

        while (running) {
            System.out.println("\n1. Send request  2. Burst test  3. Change algorithm  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("User ID: "); String uid = scanner.nextLine();
                    boolean allowed = interactiveLimiter.tryConsume(uid);
                    System.out.println(allowed ? "  ✓ Request ALLOWED" : "  ✗ Request REJECTED (rate limited)");
                    break;
                case 2:
                    System.out.print("User ID: "); String buid = scanner.nextLine();
                    System.out.print("Number of requests: "); int n = scanner.nextInt(); scanner.nextLine();
                    int a = 0;
                    for (int i = 0; i < n; i++) if (interactiveLimiter.tryConsume(buid)) a++;
                    System.out.printf("  %d/%d allowed%n", a, n);
                    break;
                case 3:
                    System.out.print("Algorithm (token_bucket/fixed_window/sliding_log/sliding_counter): ");
                    String algo = scanner.nextLine();
                    interactiveLimiter = new MultiUserRateLimiter(5, 5000, algo);
                    System.out.println("  Switched to " + algo);
                    break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
