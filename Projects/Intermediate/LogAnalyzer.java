import java.util.*;
import java.util.regex.*;

/**
 * ============================================================
 * LOG ANALYZER USING HASHMAP
 * ============================================================
 *
 * CONCEPT: Parses and analyzes application log files using
 * HashMap for aggregation, pattern matching with regex, and
 * frequency counting. Common in DevOps/SRE interviews.
 *
 * KEY INTERVIEW TOPICS:
 * - HashMap for frequency counting (most common pattern)
 * - Regex pattern matching for log parsing
 * - Top-K problem using PriorityQueue (min-heap of size K)
 * - Time-window analysis (sliding window on timestamps)
 * - GroupBy operations (like SQL GROUP BY)
 *
 * DATA STRUCTURES:
 * ┌──────────────────┬───────────────────────────────────┐
 * │ Structure        │ Purpose                           │
 * ├──────────────────┼───────────────────────────────────┤
 * │ HashMap          │ Count by status, endpoint, IP     │
 * │ TreeMap          │ Time-series aggregation            │
 * │ PriorityQueue    │ Top-K most frequent items          │
 * │ ArrayList        │ Store parsed log entries            │
 * └──────────────────┴───────────────────────────────────┘
 *
 * INTERVIEW PATTERN: "Analyze X" questions boil down to:
 * 1. Parse: Extract fields from raw data
 * 2. Aggregate: Group + count using HashMap
 * 3. Sort/Rank: Find top-K using heap or sort
 * ============================================================
 */
public class LogAnalyzer {

    /**
     * LOG ENTRY — Parsed representation of one log line
     */
    static class LogEntry {
        String timestamp;
        String level;       // INFO, WARN, ERROR, DEBUG
        String source;      // IP or service name
        String endpoint;    // API endpoint
        int statusCode;
        int responseTimeMs;
        String message;

        LogEntry(String timestamp, String level, String source,
                 String endpoint, int statusCode, int responseTimeMs, String message) {
            this.timestamp = timestamp;
            this.level = level;
            this.source = source;
            this.endpoint = endpoint;
            this.statusCode = statusCode;
            this.responseTimeMs = responseTimeMs;
            this.message = message;
        }

        @Override
        public String toString() {
            return String.format("%s [%s] %s %s %d %dms — %s",
                timestamp, level, source, endpoint, statusCode, responseTimeMs, message);
        }
    }

    private List<LogEntry> logs = new ArrayList<>();

    // ==================== PARSING ====================

    /**
     * PARSE LOG LINE — Extract fields using regex
     * INTERVIEW: Regex groups for structured extraction.
     * Real-world: ELK stack (Elasticsearch + Logstash + Kibana)
     */
    public void addLog(String timestamp, String level, String source,
                       String endpoint, int statusCode, int responseTimeMs, String message) {
        logs.add(new LogEntry(timestamp, level, source, endpoint, statusCode, responseTimeMs, message));
    }

    // ==================== FREQUENCY ANALYSIS ====================

    /**
     * COUNT BY LEVEL — HashMap frequency counting
     * INTERVIEW: This is the #1 HashMap pattern:
     *   map.merge(key, 1, Integer::sum)
     * or:
     *   map.put(key, map.getOrDefault(key, 0) + 1)
     */
    public Map<String, Integer> countByLevel() {
        Map<String, Integer> counts = new HashMap<>();
        for (LogEntry log : logs) {
            counts.merge(log.level, 1, Integer::sum);
        }
        return counts;
    }

    /** COUNT BY STATUS CODE */
    public Map<Integer, Integer> countByStatus() {
        Map<Integer, Integer> counts = new HashMap<>();
        for (LogEntry log : logs) {
            counts.merge(log.statusCode, 1, Integer::sum);
        }
        return counts;
    }

    /** COUNT BY ENDPOINT */
    public Map<String, Integer> countByEndpoint() {
        Map<String, Integer> counts = new HashMap<>();
        for (LogEntry log : logs) {
            counts.merge(log.endpoint, 1, Integer::sum);
        }
        return counts;
    }

    /** COUNT BY SOURCE IP */
    public Map<String, Integer> countBySource() {
        Map<String, Integer> counts = new HashMap<>();
        for (LogEntry log : logs) {
            counts.merge(log.source, 1, Integer::sum);
        }
        return counts;
    }

    // ==================== TOP-K ANALYSIS ====================

    /**
     * TOP-K MOST FREQUENT — Using min-heap of size K
     *
     * INTERVIEW: Classic Top-K problem.
     * 1. Count frequencies with HashMap
     * 2. Use min-heap (PriorityQueue) of size K
     * 3. If heap size > K, poll smallest (evict)
     * 4. What remains = top K items
     *
     * Time: O(n + m log K) where n = logs, m = unique items
     * Space: O(m + K)
     *
     * Alternative: Sort all entries O(m log m) — simpler but slower for large m
     */
    public List<Map.Entry<String, Integer>> topK(Map<String, Integer> freqMap, int k) {
        // Min-heap by frequency (smallest on top so we can evict it)
        PriorityQueue<Map.Entry<String, Integer>> minHeap =
            new PriorityQueue<>(Comparator.comparingInt(Map.Entry::getValue));

        for (Map.Entry<String, Integer> entry : freqMap.entrySet()) {
            minHeap.offer(entry);
            if (minHeap.size() > k) {
                minHeap.poll(); // Remove smallest — O(log K)
            }
        }

        // Extract from heap into reverse order
        List<Map.Entry<String, Integer>> result = new ArrayList<>(minHeap);
        result.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return result;
    }

    // ==================== ERROR ANALYSIS ====================

    /**
     * ERROR RATE — Percentage of error responses
     */
    public void errorAnalysis() {
        int total = logs.size();
        int errors = 0, warns = 0;
        Map<String, Integer> errorsByEndpoint = new HashMap<>();

        for (LogEntry log : logs) {
            if (log.statusCode >= 500) {
                errors++;
                errorsByEndpoint.merge(log.endpoint, 1, Integer::sum);
            } else if (log.statusCode >= 400) {
                warns++;
            }
        }

        System.out.println("\n  ═══ Error Analysis ═══");
        System.out.printf("  Total requests:  %d%n", total);
        System.out.printf("  5xx errors:      %d (%.1f%%)%n", errors, 100.0 * errors / total);
        System.out.printf("  4xx client errs: %d (%.1f%%)%n", warns, 100.0 * warns / total);

        if (!errorsByEndpoint.isEmpty()) {
            System.out.println("\n  Errors by endpoint:");
            List<Map.Entry<String, Integer>> sorted = topK(errorsByEndpoint, 5);
            for (var entry : sorted) {
                System.out.printf("    %-25s  %d errors%n", entry.getKey(), entry.getValue());
            }
        }
    }

    // ==================== PERFORMANCE ANALYSIS ====================

    /**
     * RESPONSE TIME ANALYSIS — avg, p50, p95, p99
     * INTERVIEW: Percentile calculation is common in monitoring.
     * Sort response times, then pick value at the percentile index.
     * p95 = value at index (0.95 * n)
     */
    public void performanceAnalysis() {
        if (logs.isEmpty()) return;

        // Group response times by endpoint
        Map<String, List<Integer>> rtByEndpoint = new HashMap<>();
        for (LogEntry log : logs) {
            rtByEndpoint.computeIfAbsent(log.endpoint, k -> new ArrayList<>())
                        .add(log.responseTimeMs);
        }

        System.out.println("\n  ═══ Performance Analysis ═══");
        System.out.printf("  %-20s  %8s  %8s  %8s  %8s%n", "Endpoint", "Avg(ms)", "P50", "P95", "P99");
        System.out.println("  " + "-".repeat(66));

        for (Map.Entry<String, List<Integer>> entry : rtByEndpoint.entrySet()) {
            List<Integer> times = entry.getValue();
            Collections.sort(times); // Sort for percentile calculation

            double avg = times.stream().mapToInt(Integer::intValue).average().orElse(0);
            int p50 = percentile(times, 50);
            int p95 = percentile(times, 95);
            int p99 = percentile(times, 99);

            System.out.printf("  %-20s  %8.1f  %8d  %8d  %8d%n",
                entry.getKey(), avg, p50, p95, p99);
        }
    }

    private int percentile(List<Integer> sorted, int percentile) {
        int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
        return sorted.get(Math.min(index, sorted.size() - 1));
    }

    // ==================== TIME-WINDOW ANALYSIS ====================

    /**
     * REQUESTS PER TIME WINDOW — using TreeMap
     * Groups logs by timestamp prefix (e.g., by hour or minute)
     */
    public void requestsPerHour() {
        TreeMap<String, Integer> hourly = new TreeMap<>();
        for (LogEntry log : logs) {
            // Extract hour prefix "2024-10-15 14"
            String hourKey = log.timestamp.length() >= 13 ?
                log.timestamp.substring(0, 13) + ":00" : log.timestamp;
            hourly.merge(hourKey, 1, Integer::sum);
        }

        System.out.println("\n  ═══ Requests Per Hour ═══");
        int maxCount = hourly.values().stream().mapToInt(Integer::intValue).max().orElse(1);
        for (Map.Entry<String, Integer> entry : hourly.entrySet()) {
            int barLen = (int) (30.0 * entry.getValue() / maxCount);
            System.out.printf("  %s │%s %d%n",
                entry.getKey(), "█".repeat(barLen), entry.getValue());
        }
    }

    // ==================== ANOMALY DETECTION ====================

    /**
     * DETECT SUSPICIOUS IPs — IPs with unusually high error rates
     * INTERVIEW: Real alert systems use thresholds + time windows
     */
    public void detectSuspiciousActivity(double errorThreshold) {
        Map<String, int[]> ipStats = new HashMap<>(); // [total, errors]
        for (LogEntry log : logs) {
            int[] stats = ipStats.computeIfAbsent(log.source, k -> new int[2]);
            stats[0]++;
            if (log.statusCode >= 400) stats[1]++;
        }

        System.out.println("\n  ═══ Suspicious Activity (>" + (errorThreshold * 100) + "% error rate) ═══");
        boolean found = false;
        for (Map.Entry<String, int[]> entry : ipStats.entrySet()) {
            int total = entry.getValue()[0];
            int errors = entry.getValue()[1];
            double rate = (double) errors / total;
            if (rate > errorThreshold && total > 2) {
                System.out.printf("  ⚠ %s — %d requests, %.0f%% error rate%n",
                    entry.getKey(), total, rate * 100);
                found = true;
            }
        }
        if (!found) System.out.println("  No suspicious activity detected.");
    }

    // ==================== REPORT ====================

    public void fullReport() {
        System.out.println("\n╔══════════════════════════════════════════════╗");
        System.out.println("║           LOG ANALYSIS REPORT                ║");
        System.out.println("╚══════════════════════════════════════════════╝");
        System.out.println("  Total log entries: " + logs.size());

        // By level
        System.out.println("\n  ═══ By Log Level ═══");
        Map<String, Integer> levels = countByLevel();
        for (var e : levels.entrySet()) {
            System.out.printf("  %-8s  %d%n", e.getKey(), e.getValue());
        }

        // Top endpoints
        System.out.println("\n  ═══ Top 5 Endpoints ═══");
        for (var e : topK(countByEndpoint(), 5)) {
            System.out.printf("  %-25s  %d requests%n", e.getKey(), e.getValue());
        }

        // Top source IPs
        System.out.println("\n  ═══ Top 5 Source IPs ═══");
        for (var e : topK(countBySource(), 5)) {
            System.out.printf("  %-18s  %d requests%n", e.getKey(), e.getValue());
        }

        errorAnalysis();
        performanceAnalysis();
        requestsPerHour();
        detectSuspiciousActivity(0.5);
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Log Analyzer =====\n");

        LogAnalyzer analyzer = new LogAnalyzer();
        Random rand = new Random(42);

        // Generate sample logs
        String[] endpoints = {"/api/users", "/api/login", "/api/products",
                              "/api/orders", "/api/search", "/api/checkout"};
        String[] ips = {"192.168.1.10", "192.168.1.20", "10.0.0.5",
                        "172.16.0.1", "10.0.0.99"};
        String[] levels = {"INFO", "WARN", "ERROR", "DEBUG"};
        int[] statusCodes = {200, 200, 200, 200, 201, 301, 400, 401, 403, 404, 500, 502, 503};

        for (int i = 0; i < 100; i++) {
            int hour = 9 + rand.nextInt(9);  // 9am-5pm
            int min = rand.nextInt(60);
            String timestamp = String.format("2024-10-15 %02d:%02d:%02d", hour, min, rand.nextInt(60));
            String endpoint = endpoints[rand.nextInt(endpoints.length)];
            String ip = ips[rand.nextInt(ips.length)];
            int status = statusCodes[rand.nextInt(statusCodes.length)];
            int responseTime = 10 + rand.nextInt(500);

            // Suspicious IP: 10.0.0.99 gets more errors
            if (ip.equals("10.0.0.99") && rand.nextDouble() < 0.7) {
                status = 400 + rand.nextInt(5) * 100; // 400 or 500
            }

            String level;
            if (status >= 500) level = "ERROR";
            else if (status >= 400) level = "WARN";
            else level = rand.nextDouble() < 0.1 ? "DEBUG" : "INFO";

            String message = status >= 500 ? "Internal server error" :
                             status >= 400 ? "Client error" : "Request processed";

            analyzer.addLog(timestamp, level, ip, endpoint, status, responseTime, message);
        }

        // Run full report
        analyzer.fullReport();

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Full report  2. Error analysis  3. Performance  4. Suspicious IPs  5. Hourly  6. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1: analyzer.fullReport(); break;
                case 2: analyzer.errorAnalysis(); break;
                case 3: analyzer.performanceAnalysis(); break;
                case 4:
                    System.out.print("Error threshold (0.0-1.0): ");
                    analyzer.detectSuspiciousActivity(scanner.nextDouble()); break;
                case 5: analyzer.requestsPerHour(); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
