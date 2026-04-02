import java.util.*;

/**
 * ============================================================
 * SLIDING WINDOW LOG ANALYZER — Sliding Window + Hashing
 * ============================================================
 *
 * CONCEPT: Analyze log entries within sliding time windows.
 * Count events, detect spikes, compute rates per second.
 * Uses sliding window technique + HashMap for aggregation.
 *
 * SLIDING WINDOW PATTERNS:
 * ┌── Fixed window ──┐  ┌── Sliding window ──────────────┐
 * │ [0, W)            │  │ Window slides: [i, i+W)        │
 * │ [W, 2W)           │  │ Add right, remove left          │
 * │ [2W, 3W)          │  │ O(N) total instead of O(N*W)    │
 * └───────────────────┘  └─────────────────────────────────┘
 *
 * INTERVIEW PATTERNS:
 * ┌────────────────────────────┬───────────────────────────┐
 * │ Fixed-size window          │ Max sum of K elements     │
 * │ Variable-size window       │ Smallest subarray with sum│
 * │ Window with HashMap        │ Longest substring, K dist.│
 * │ Time-based window          │ Rate limiting, log analysis│
 * └────────────────────────────┴───────────────────────────┘
 *
 * Time: O(N) for scanning all logs
 * Space: O(W) where W = window elements
 * ============================================================
 */
public class SlidingWindowLogAnalyzer {

    // ==================== LOG ENTRY ====================
    enum Severity { INFO, WARN, ERROR, FATAL }

    static class LogEntry {
        long timestamp;   // epoch seconds
        Severity severity;
        String source;
        String message;

        LogEntry(long timestamp, Severity severity, String source, String message) {
            this.timestamp = timestamp; this.severity = severity;
            this.source = source; this.message = message;
        }

        @Override
        public String toString() {
            return String.format("[%d] %s %s: %s", timestamp, severity, source, message);
        }
    }

    private List<LogEntry> logs = new ArrayList<>();

    public void addLog(long timestamp, Severity severity, String source, String message) {
        logs.add(new LogEntry(timestamp, severity, source, message));
    }

    // ==================== FIXED SLIDING WINDOW ====================
    /**
     * Count events per fixed time window.
     *
     * INTERVIEW: Classic sliding window. Two pointers:
     * - right pointer expands window
     * - left pointer shrinks when window exceeds size
     *
     * Time: O(N), Space: O(1)
     */
    public List<int[]> countEventsPerWindow(int windowSizeSec) {
        if (logs.isEmpty()) return Collections.emptyList();

        // Sort by timestamp
        logs.sort(Comparator.comparingLong(a -> a.timestamp));
        List<int[]> windowCounts = new ArrayList<>();

        long windowStart = logs.get(0).timestamp;
        int count = 0;

        for (LogEntry log : logs) {
            // If log falls outside current window, close window and start new ones
            while (log.timestamp >= windowStart + windowSizeSec) {
                windowCounts.add(new int[]{(int) windowStart, count});
                windowStart += windowSizeSec;
                count = 0;
            }
            count++;
        }
        windowCounts.add(new int[]{(int) windowStart, count}); // Last window
        return windowCounts;
    }

    // ==================== SLIDING WINDOW: ERROR RATE ====================
    /**
     * Calculate error rate in a sliding window of size W seconds.
     *
     * INTERVIEW: Uses two pointers to maintain a window.
     * Counts errors in window / total in window = error rate.
     *
     * Time: O(N), Space: O(1) — classic two-pointer sliding window
     */
    public List<double[]> errorRateSlidingWindow(int windowSizeSec) {
        logs.sort(Comparator.comparingLong(a -> a.timestamp));
        List<double[]> rates = new ArrayList<>();

        int left = 0;
        int totalInWindow = 0, errorsInWindow = 0;

        for (int right = 0; right < logs.size(); right++) {
            totalInWindow++;
            if (logs.get(right).severity == Severity.ERROR ||
                logs.get(right).severity == Severity.FATAL) {
                errorsInWindow++;
            }

            // Shrink window from left if it exceeds windowSize
            while (logs.get(right).timestamp - logs.get(left).timestamp >= windowSizeSec) {
                totalInWindow--;
                if (logs.get(left).severity == Severity.ERROR ||
                    logs.get(left).severity == Severity.FATAL) {
                    errorsInWindow--;
                }
                left++;
            }

            // Record rate at each step
            double rate = totalInWindow > 0 ? (double) errorsInWindow / totalInWindow : 0;
            rates.add(new double[]{logs.get(right).timestamp, rate, totalInWindow, errorsInWindow});
        }
        return rates;
    }

    // ==================== SPIKE DETECTION ====================
    /**
     * Detect event spikes: windows with count > threshold.
     *
     * INTERVIEW: Real-world use case for anomaly detection.
     * Combine sliding window + threshold alerting.
     */
    public List<String> detectSpikes(int windowSizeSec, int threshold) {
        logs.sort(Comparator.comparingLong(a -> a.timestamp));
        List<String> alerts = new ArrayList<>();

        int left = 0;
        for (int right = 0; right < logs.size(); right++) {
            while (logs.get(right).timestamp - logs.get(left).timestamp >= windowSizeSec) {
                left++;
            }
            int windowCount = right - left + 1;
            if (windowCount >= threshold) {
                alerts.add(String.format("SPIKE at t=%d: %d events in %ds window",
                    logs.get(right).timestamp, windowCount, windowSizeSec));
            }
        }
        return alerts;
    }

    // ==================== FREQUENCY BY SOURCE (HashMap) ====================
    /**
     * Count logs per source within a time window.
     *
     * INTERVIEW: Sliding window + HashMap combination.
     * HashMap tracks per-source counts inside the window.
     *
     * Time: O(N), Space: O(S) where S = unique sources
     */
    public Map<String, Integer> frequencyBySource(long startTime, long endTime) {
        Map<String, Integer> freq = new HashMap<>();
        for (LogEntry log : logs) {
            if (log.timestamp >= startTime && log.timestamp < endTime) {
                freq.merge(log.source, 1, Integer::sum);
            }
        }
        return freq;
    }

    // ==================== TOP ERRORS IN WINDOW ====================
    /**
     * Find top K most frequent error messages in a time window.
     * Combines sliding window + HashMap + Heap.
     */
    public List<Map.Entry<String, Integer>> topErrors(long start, long end, int k) {
        Map<String, Integer> errorFreq = new HashMap<>();
        for (LogEntry log : logs) {
            if (log.timestamp >= start && log.timestamp < end &&
                (log.severity == Severity.ERROR || log.severity == Severity.FATAL)) {
                errorFreq.merge(log.message, 1, Integer::sum);
            }
        }

        PriorityQueue<Map.Entry<String, Integer>> heap = new PriorityQueue<>(
            Comparator.comparingInt(Map.Entry::getValue));
        for (Map.Entry<String, Integer> e : errorFreq.entrySet()) {
            heap.offer(e);
            if (heap.size() > k) heap.poll();
        }

        List<Map.Entry<String, Integer>> result = new ArrayList<>();
        while (!heap.isEmpty()) result.add(heap.poll());
        Collections.reverse(result);
        return result;
    }

    // ==================== DISPLAY ====================
    public void showStats() {
        Map<Severity, Integer> counts = new HashMap<>();
        for (LogEntry log : logs) counts.merge(log.severity, 1, Integer::sum);

        System.out.println("\n  ╔════════════════════════════════════╗");
        System.out.println("  ║     Log Analyzer Dashboard         ║");
        System.out.println("  ╠════════════════════════════════════╣");
        System.out.printf("  ║  Total logs:  %-20d ║%n", logs.size());
        for (Severity s : Severity.values())
            System.out.printf("  ║  %-8s     %-20d ║%n", s, counts.getOrDefault(s, 0));
        System.out.println("  ╚════════════════════════════════════╝");
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Sliding Window Log Analyzer =====\n");

        SlidingWindowLogAnalyzer analyzer = new SlidingWindowLogAnalyzer();
        Random rand = new Random(42);

        String[] sources = {"WebServer", "Database", "AuthService", "APIGateway", "Cache"};
        String[] infoMsgs = {"Request processed", "Connection established", "Cache hit", "Health check OK"};
        String[] warnMsgs = {"Slow query detected", "High memory usage", "Connection pool low"};
        String[] errorMsgs = {"Connection timeout", "Query failed", "Auth error", "Null pointer", "OOM"};

        // Generate 100 logs over 60 seconds
        long baseTime = 1000;
        for (int i = 0; i < 100; i++) {
            long ts = baseTime + rand.nextInt(60);
            String src = sources[rand.nextInt(sources.length)];
            int r = rand.nextInt(100);
            if (r < 60) analyzer.addLog(ts, Severity.INFO, src, infoMsgs[rand.nextInt(infoMsgs.length)]);
            else if (r < 80) analyzer.addLog(ts, Severity.WARN, src, warnMsgs[rand.nextInt(warnMsgs.length)]);
            else if (r < 95) analyzer.addLog(ts, Severity.ERROR, src, errorMsgs[rand.nextInt(errorMsgs.length)]);
            else analyzer.addLog(ts, Severity.FATAL, src, errorMsgs[rand.nextInt(errorMsgs.length)]);

            // Inject spike at t=1020-1025
            if (i >= 70 && i < 85) analyzer.addLog(1020 + rand.nextInt(5), Severity.ERROR, "WebServer", "Connection timeout");
        }

        analyzer.showStats();

        // Events per 10-second window
        System.out.println("\n--- Events per 10s Window ---");
        List<int[]> windows = analyzer.countEventsPerWindow(10);
        for (int[] w : windows)
            System.out.printf("  [t=%d] %d events%n", w[0], w[1]);

        // Error rate
        System.out.println("\n--- Error Rate (10s sliding window, sampled) ---");
        List<double[]> rates = analyzer.errorRateSlidingWindow(10);
        for (int i = 0; i < rates.size(); i += 10) {
            double[] r = rates.get(i);
            System.out.printf("  t=%4.0f  rate=%.1f%%  (%d errors / %d total)%n",
                r[0], r[1] * 100, (int) r[3], (int) r[2]);
        }

        // Spike detection
        System.out.println("\n--- Spike Detection (>8 events in 5s window) ---");
        List<String> spikes = analyzer.detectSpikes(5, 8);
        spikes.forEach(s -> System.out.println("  " + s));

        // Frequency by source
        System.out.println("\n--- Logs by Source (t=1010 to t=1030) ---");
        Map<String, Integer> bySource = analyzer.frequencyBySource(1010, 1030);
        bySource.forEach((k, v) -> System.out.printf("  %-15s %d logs%n", k, v));

        // Top errors
        System.out.println("\n--- Top 3 Errors ---");
        analyzer.topErrors(baseTime, baseTime + 60, 3).forEach(e ->
            System.out.printf("  %-25s ×%d%n", e.getKey(), e.getValue()));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Count by window  2. Error rate  3. Detect spikes  4. Stats  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Window size (sec): ");
                    int ws = scanner.nextInt();
                    analyzer.countEventsPerWindow(ws).forEach(w ->
                        System.out.printf("  [t=%d] %d events%n", w[0], w[1])); break;
                case 2:
                    System.out.print("  Window size (sec): ");
                    int ws2 = scanner.nextInt();
                    List<double[]> r2 = analyzer.errorRateSlidingWindow(ws2);
                    if (!r2.isEmpty()) {
                        double[] last = r2.get(r2.size() - 1);
                        System.out.printf("  Final: rate=%.1f%%%n", last[1] * 100);
                    } break;
                case 3:
                    System.out.print("  Window (sec): "); int w3 = scanner.nextInt();
                    System.out.print("  Threshold: "); int t3 = scanner.nextInt();
                    analyzer.detectSpikes(w3, t3).forEach(s -> System.out.println("  " + s)); break;
                case 4: analyzer.showStats(); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
