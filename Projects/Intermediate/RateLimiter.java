import java.util.*;

/**
 * ============================================================
 * RATE LIMITER (TOKEN BUCKET ALGORITHM)
 * ============================================================
 *
 * CONCEPT: Controls the rate of requests a user/client can make.
 * The Token Bucket algorithm refills tokens at a fixed rate;
 * each request consumes one token. No tokens = request denied.
 *
 * ALGORITHMS (Interview must-know):
 *
 * 1. TOKEN BUCKET (implemented here):
 *    - Bucket holds up to N tokens
 *    - Tokens refill at rate R per second
 *    - Each request takes 1 token
 *    - Allows bursts up to bucket size
 *
 * 2. SLIDING WINDOW LOG:
 *    - Store timestamp of each request
 *    - Count requests in last N seconds
 *    - More accurate but more memory
 *
 * 3. SLIDING WINDOW COUNTER:
 *    - Divide time into fixed windows
 *    - Weighted average of current and previous window
 *    - Good balance of accuracy and memory
 *
 * 4. LEAKY BUCKET:
 *    - Requests enter a queue (bucket)
 *    - Processed at fixed rate (leak)
 *    - Smooths out bursts (unlike token bucket)
 *
 * INTERVIEW: "Design a rate limiter" is a top system design question.
 *
 * WHERE USED:
 * - API gateways (prevent abuse)
 * - DDoS protection
 * - Database connection limiting
 * - Message queue throttling
 * ============================================================
 */
public class RateLimiter {

    // ==================== TOKEN BUCKET ====================

    static class TokenBucket {
        private final int maxTokens;       // Bucket capacity
        private final double refillRate;   // Tokens added per second
        private double currentTokens;
        private long lastRefillTime;

        /**
         * INTERVIEW: Constructor takes capacity and refill rate.
         * Example: maxTokens=10, refillRate=2.0 means
         * bucket holds 10 tokens, refills 2 per second.
         */
        TokenBucket(int maxTokens, double refillRate) {
            this.maxTokens = maxTokens;
            this.refillRate = refillRate;
            this.currentTokens = maxTokens; // Start full
            this.lastRefillTime = System.nanoTime();
        }

        /**
         * TRY CONSUME — Attempt to consume a token
         *
         * INTERVIEW WALKTHROUGH:
         * 1. Calculate time elapsed since last refill
         * 2. Add (elapsed × rate) tokens, capped at max
         * 3. If tokens ≥ 1 → consume, return true
         * 4. Else → deny, return false
         *
         * KEY INSIGHT: We don't actually refill periodically.
         * We compute the refill LAZILY when a request arrives.
         * This is much more efficient than a background thread!
         */
        synchronized boolean tryConsume() {
            refill();

            if (currentTokens >= 1.0) {
                currentTokens -= 1.0;
                return true;  // Request allowed
            }
            return false;  // Rate limited
        }

        /**
         * REFILL — Lazy token refill based on elapsed time
         * INTERVIEW: This lazy approach is O(1) per call.
         * No background timer needed!
         */
        private void refill() {
            long now = System.nanoTime();
            double elapsedSeconds = (now - lastRefillTime) / 1_000_000_000.0;

            // Add tokens based on elapsed time
            double tokensToAdd = elapsedSeconds * refillRate;
            currentTokens = Math.min(maxTokens, currentTokens + tokensToAdd);

            lastRefillTime = now;
        }

        double getTokenCount() {
            refill();
            return currentTokens;
        }
    }

    // ==================== SLIDING WINDOW LOG ====================

    /**
     * SLIDING WINDOW LOG — More accurate but memory-intensive
     * INTERVIEW: Stores exact timestamp of every request.
     * Counts requests in the last 'windowSeconds'.
     */
    static class SlidingWindowLog {
        private final int maxRequests;
        private final long windowMillis;
        private final LinkedList<Long> requestLog; // Timestamps

        SlidingWindowLog(int maxRequests, int windowSeconds) {
            this.maxRequests = maxRequests;
            this.windowMillis = windowSeconds * 1000L;
            this.requestLog = new LinkedList<>();
        }

        synchronized boolean tryConsume() {
            long now = System.currentTimeMillis();

            // Remove timestamps outside the window
            // INTERVIEW: LinkedList.removeFirst() is O(1)
            while (!requestLog.isEmpty() && requestLog.peekFirst() <= now - windowMillis) {
                requestLog.removeFirst();
            }

            if (requestLog.size() < maxRequests) {
                requestLog.addLast(now);
                return true;
            }
            return false;
        }

        int getCurrentCount() {
            long now = System.currentTimeMillis();
            while (!requestLog.isEmpty() && requestLog.peekFirst() <= now - windowMillis) {
                requestLog.removeFirst();
            }
            return requestLog.size();
        }
    }

    // ==================== PER-USER RATE LIMITING ====================

    /**
     * MULTI-USER Rate Limiter using HashMap<userId, TokenBucket>
     * INTERVIEW: In distributed systems, this would use Redis
     * or a shared cache with atomic operations.
     */
    static class UserRateLimiter {
        private final Map<String, TokenBucket> userBuckets = new HashMap<>();
        private final int maxTokens;
        private final double refillRate;

        UserRateLimiter(int maxTokens, double refillRate) {
            this.maxTokens = maxTokens;
            this.refillRate = refillRate;
        }

        boolean allowRequest(String userId) {
            // Create bucket for new users on first request
            // INTERVIEW: computeIfAbsent is cleaner than get+put
            TokenBucket bucket = userBuckets.computeIfAbsent(
                userId, k -> new TokenBucket(maxTokens, refillRate));
            return bucket.tryConsume();
        }

        double getUserTokens(String userId) {
            TokenBucket bucket = userBuckets.get(userId);
            return bucket != null ? bucket.getTokenCount() : maxTokens;
        }
    }

    // ==================== DEMO ====================

    public static void main(String[] args) throws InterruptedException {
        System.out.println("===== Rate Limiter =====\n");

        // --- Demo 1: Token Bucket ---
        System.out.println("--- Token Bucket (5 tokens, refill 2/sec) ---");
        TokenBucket bucket = new TokenBucket(5, 2.0);

        // Rapid burst — should allow 5, then deny
        for (int i = 1; i <= 8; i++) {
            boolean allowed = bucket.tryConsume();
            System.out.printf("Request %d: %s (tokens: %.1f)%n",
                i, allowed ? "ALLOWED ✓" : "DENIED ✗", bucket.getTokenCount());
        }

        // Wait for refill
        System.out.println("\nWaiting 2 seconds for refill...");
        Thread.sleep(2000);

        for (int i = 9; i <= 12; i++) {
            boolean allowed = bucket.tryConsume();
            System.out.printf("Request %d: %s (tokens: %.1f)%n",
                i, allowed ? "ALLOWED ✓" : "DENIED ✗", bucket.getTokenCount());
        }

        // --- Demo 2: Sliding Window ---
        System.out.println("\n--- Sliding Window (3 requests per 2 seconds) ---");
        SlidingWindowLog window = new SlidingWindowLog(3, 2);

        for (int i = 1; i <= 5; i++) {
            boolean allowed = window.tryConsume();
            System.out.printf("Request %d: %s (count: %d/3)%n",
                i, allowed ? "ALLOWED ✓" : "DENIED ✗", window.getCurrentCount());
        }

        Thread.sleep(2100); // Wait for window to expire
        System.out.println("\nAfter 2 seconds...");
        System.out.printf("Request 6: %s%n", window.tryConsume() ? "ALLOWED ✓" : "DENIED ✗");

        // --- Demo 3: Per-User ---
        System.out.println("\n--- Per-User Rate Limiter ---");
        UserRateLimiter userLimiter = new UserRateLimiter(3, 1.0);

        String[] users = {"alice", "bob", "alice", "alice", "alice", "bob"};
        for (String user : users) {
            boolean allowed = userLimiter.allowRequest(user);
            System.out.printf("%s → %s (tokens: %.1f)%n",
                user, allowed ? "ALLOWED ✓" : "DENIED ✗",
                userLimiter.getUserTokens(user));
        }

        // Interactive
        System.out.println("\n--- Interactive Mode ---");
        Scanner scanner = new Scanner(System.in);
        UserRateLimiter interactive = new UserRateLimiter(5, 1.0);

        boolean running = true;
        while (running) {
            System.out.println("\n1. Make request  2. Check tokens  3. Wait (refill)  4. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("User ID: "); String id = scanner.nextLine();
                    boolean ok = interactive.allowRequest(id);
                    System.out.println(ok ? "Request ALLOWED ✓" : "RATE LIMITED ✗");
                    System.out.printf("Remaining tokens: %.1f%n", interactive.getUserTokens(id));
                    break;
                case 2:
                    System.out.print("User ID: "); String uid = scanner.nextLine();
                    System.out.printf("Tokens: %.1f/5%n", interactive.getUserTokens(uid)); break;
                case 3:
                    System.out.print("Seconds to wait: "); int secs = scanner.nextInt();
                    Thread.sleep(secs * 1000L);
                    System.out.println("Waited " + secs + " seconds. Tokens refilled."); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
