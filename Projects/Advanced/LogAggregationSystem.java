import java.util.*;
import java.util.regex.*;

/**
 * ============================================================
 * DISTRIBUTED LOG AGGREGATION SYSTEM
 * ============================================================
 *
 * CONCEPT: Collects, parses, indexes, and queries logs from multiple
 * services. Supports log levels, structured logging, full-text search,
 * alerting, and metrics aggregation — like ELK/Splunk/Datadog.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Log Aggregation System":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Pipeline (ELK Stack model):                             │
 * │ 1. Collect — Agents on each server (Filebeat/Fluentd)  │
 * │ 2. Buffer  — Kafka for durability + backpressure       │
 * │ 3. Process — Logstash: parse, enrich, transform        │
 * │ 4. Store   — Elasticsearch (inverted index per field)  │
 * │ 5. Query   — Kibana dashboards + alerting              │
 * └──────────────────────────────────────────────────────────┘
 *
 * LOG LEVELS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ TRACE                │ Finest detail, method entry/exit │
 * │ DEBUG                │ Diagnostic info for devs         │
 * │ INFO                 │ Normal operations                │
 * │ WARN                 │ Potential issues                 │
 * │ ERROR                │ Failures, needs attention        │
 * │ FATAL                │ System is going down             │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * SCALE:
 * - 10K+ events/sec per service × 100 services = 1M events/sec
 * - Storage: ~100 bytes/log × 1M/s = ~100MB/s = ~8TB/day
 * - Retention: 7-90 days depending on tier
 * ============================================================
 */
public class LogAggregationSystem {

    // ==================== DATA MODELS ====================

    enum LogLevel { TRACE(0), DEBUG(1), INFO(2), WARN(3), ERROR(4), FATAL(5);
        int severity;
        LogLevel(int s) { this.severity = s; }
    }

    static class LogEntry {
        String id;
        long timestamp;
        LogLevel level;
        String service, host, message;
        Map<String, String> metadata;
        String traceId; // Distributed tracing
        long ingestTime;

        LogEntry(String id, long timestamp, LogLevel level, String service,
                 String host, String message) {
            this.id = id; this.timestamp = timestamp; this.level = level;
            this.service = service; this.host = host; this.message = message;
            this.metadata = new HashMap<>();
            this.ingestTime = System.currentTimeMillis();
        }
    }

    static class AlertRule {
        String id, name;
        LogLevel minLevel;
        String serviceFilter, messagePattern;
        int threshold; // Count in window
        long windowMs;
        boolean enabled;

        AlertRule(String id, String name, LogLevel minLevel, String serviceFilter,
                  String messagePattern, int threshold, long windowMs) {
            this.id = id; this.name = name; this.minLevel = minLevel;
            this.serviceFilter = serviceFilter; this.messagePattern = messagePattern;
            this.threshold = threshold; this.windowMs = windowMs;
            this.enabled = true;
        }
    }

    // ==================== STORAGE & INDEXING ====================

    /** All logs (in production: Elasticsearch or similar) */
    private List<LogEntry> logStore = new ArrayList<>();

    /**
     * INVERTED INDEX — For fast full-text search
     * Maps term → list of log entry IDs
     *
     * INTERVIEW: Elasticsearch uses Lucene inverted indices per shard.
     * Each shard handles a subset of data.
     * Indexing: tokenize message → add term→docId mappings
     */
    private Map<String, Set<String>> textIndex = new HashMap<>();

    /** Index by service */
    private Map<String, List<LogEntry>> serviceIndex = new HashMap<>();

    /** Index by log level */
    private Map<LogLevel, List<LogEntry>> levelIndex = new EnumMap<>(LogLevel.class);

    /** Index by trace ID (distributed tracing) */
    private Map<String, List<LogEntry>> traceIndex = new HashMap<>();

    /** Alert rules */
    private List<AlertRule> alertRules = new ArrayList<>();

    /** Alert history */
    private List<String> alertHistory = new ArrayList<>();

    private int logCounter = 0;
    private int alertCounter = 0;

    // ==================== LOG INGESTION ====================

    /**
     * INGEST LOG — Parse and index
     *
     * INTERVIEW: Pipeline:
     * 1. Parse structured log (JSON, key=value, etc.)
     * 2. Enrich with metadata (host, region, etc.)
     * 3. Index: add to inverted index + field indices
     * 4. Check alert rules
     * 5. Persist to storage tier
     */
    public LogEntry ingest(LogLevel level, String service, String host, String message) {
        return ingest(level, service, host, message, null, new HashMap<>());
    }

    public LogEntry ingest(LogLevel level, String service, String host, String message,
                           String traceId, Map<String, String> metadata) {
        String id = "log-" + (++logCounter);
        LogEntry entry = new LogEntry(id, System.currentTimeMillis(), level, service, host, message);
        entry.traceId = traceId;
        entry.metadata.putAll(metadata);

        // Store
        logStore.add(entry);

        // Index by service
        serviceIndex.computeIfAbsent(service, k -> new ArrayList<>()).add(entry);

        // Index by level
        levelIndex.computeIfAbsent(level, k -> new ArrayList<>()).add(entry);

        // Index by trace ID
        if (traceId != null) {
            traceIndex.computeIfAbsent(traceId, k -> new ArrayList<>()).add(entry);
        }

        // Full-text index
        indexText(id, message);

        // Check alerts
        checkAlerts(entry);

        return entry;
    }

    /** Tokenize and index message text */
    private void indexText(String logId, String text) {
        String[] words = text.toLowerCase().replaceAll("[^a-z0-9\\s]", "").split("\\s+");
        for (String word : words) {
            if (!word.isEmpty()) {
                textIndex.computeIfAbsent(word, k -> new HashSet<>()).add(logId);
            }
        }
    }

    // ==================== QUERYING ====================

    /**
     * SEARCH LOGS — Full-text + filters
     *
     * INTERVIEW: Query DSL like Elasticsearch:
     * - Free text: "connection timeout"
     * - Field filter: service:auth-service level:ERROR
     * - Time range: last 1 hour
     *
     * Execution: intersect posting lists for AND queries
     */
    public List<LogEntry> search(String query, LogLevel minLevel, String service,
                                  Long fromTime, Long toTime, int limit) {
        List<LogEntry> results = new ArrayList<>(logStore);

        // Filter by level
        if (minLevel != null) {
            results.removeIf(e -> e.level.severity < minLevel.severity);
        }

        // Filter by service
        if (service != null && !service.isEmpty()) {
            results.removeIf(e -> !e.service.equals(service));
        }

        // Filter by time range
        if (fromTime != null) results.removeIf(e -> e.timestamp < fromTime);
        if (toTime != null) results.removeIf(e -> e.timestamp > toTime);

        // Full-text search
        if (query != null && !query.isEmpty()) {
            Set<String> matchingIds = fullTextSearch(query);
            results.removeIf(e -> !matchingIds.contains(e.id));
        }

        // Sort by timestamp (newest first)
        results.sort((a, b) -> Long.compare(b.timestamp, a.timestamp));
        return results.subList(0, Math.min(limit, results.size()));
    }

    /** Full-text search using inverted index */
    private Set<String> fullTextSearch(String query) {
        String[] terms = query.toLowerCase().split("\\s+");
        Set<String> result = null;

        for (String term : terms) {
            Set<String> matches = textIndex.getOrDefault(term, Collections.emptySet());
            if (result == null) result = new HashSet<>(matches);
            else result.retainAll(matches); // AND semantics
        }
        return result != null ? result : Collections.emptySet();
    }

    /**
     * TRACE VIEW — Show all logs for a distributed trace
     *
     * INTERVIEW: Distributed tracing (Jaeger, Zipkin):
     * Each request gets a unique traceId that propagates
     * across all services. Collect logs by traceId to
     * reconstruct the full request journey.
     */
    public List<LogEntry> getTrace(String traceId) {
        List<LogEntry> trace = traceIndex.getOrDefault(traceId, Collections.emptyList());
        trace.sort(Comparator.comparingLong(e -> e.timestamp));
        return trace;
    }

    // ==================== AGGREGATION ====================

    /** Count logs by service in time window */
    public Map<String, Integer> countByService(long windowMs) {
        long cutoff = System.currentTimeMillis() - windowMs;
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (LogEntry e : logStore) {
            if (e.timestamp > cutoff) counts.merge(e.service, 1, Integer::sum);
        }
        return counts;
    }

    /** Count logs by level */
    public Map<LogLevel, Integer> countByLevel() {
        Map<LogLevel, Integer> counts = new EnumMap<>(LogLevel.class);
        for (LogLevel l : LogLevel.values()) {
            counts.put(l, levelIndex.getOrDefault(l, Collections.emptyList()).size());
        }
        return counts;
    }

    /** Error rate per service */
    public Map<String, Double> errorRateByService() {
        Map<String, int[]> stats = new HashMap<>();
        for (LogEntry e : logStore) {
            int[] s = stats.computeIfAbsent(e.service, k -> new int[2]);
            s[0]++; // total
            if (e.level.severity >= LogLevel.ERROR.severity) s[1]++; // errors
        }
        Map<String, Double> rates = new LinkedHashMap<>();
        for (var entry : stats.entrySet()) {
            rates.put(entry.getKey(), (double) entry.getValue()[1] / entry.getValue()[0] * 100);
        }
        return rates;
    }

    // ==================== ALERTING ====================

    public void addAlertRule(String name, LogLevel minLevel, String serviceFilter,
                             String messagePattern, int threshold, long windowMs) {
        String id = "alert-" + (++alertCounter);
        alertRules.add(new AlertRule(id, name, minLevel, serviceFilter, messagePattern, threshold, windowMs));
        System.out.printf("  [ALERT RULE] %s: %s service=%s level>=%s threshold=%d/%ds%n",
            id, name, serviceFilter != null ? serviceFilter : "*",
            minLevel, threshold, windowMs / 1000);
    }

    private void checkAlerts(LogEntry entry) {
        for (AlertRule rule : alertRules) {
            if (!rule.enabled) continue;
            if (entry.level.severity < rule.minLevel.severity) continue;
            if (rule.serviceFilter != null && !rule.serviceFilter.equals(entry.service)) continue;
            if (rule.messagePattern != null && !entry.message.toLowerCase().contains(rule.messagePattern.toLowerCase())) continue;

            // Count matching entries in window
            long cutoff = System.currentTimeMillis() - rule.windowMs;
            long count = logStore.stream()
                .filter(e -> e.timestamp > cutoff)
                .filter(e -> e.level.severity >= rule.minLevel.severity)
                .filter(e -> rule.serviceFilter == null || rule.serviceFilter.equals(e.service))
                .count();

            if (count >= rule.threshold) {
                String alert = String.format("🚨 ALERT [%s]: %s (count=%d in %ds)",
                    rule.id, rule.name, count, rule.windowMs / 1000);
                if (!alertHistory.contains(alert)) {
                    alertHistory.add(alert);
                    System.out.println("  " + alert);
                }
            }
        }
    }

    // ==================== DISPLAY ====================

    public void showLogs(List<LogEntry> logs) {
        for (LogEntry e : logs) {
            String levelIcon = e.level == LogLevel.ERROR || e.level == LogLevel.FATAL ? "!" :
                              e.level == LogLevel.WARN ? "⚠" : " ";
            System.out.printf("  [%s] %s %-5s %-15s %s: %s%n",
                new java.text.SimpleDateFormat("HH:mm:ss.SSS").format(new Date(e.timestamp)),
                levelIcon, e.level, e.service, e.host, e.message);
        }
    }

    public void showDashboard() {
        System.out.println("\n  ╔══════════════════════════════════════════╗");
        System.out.println("  ║       Log Aggregation Dashboard          ║");
        System.out.println("  ╠══════════════════════════════════════════╣");
        System.out.printf("  ║  Total logs:    %-24d ║%n", logStore.size());
        System.out.printf("  ║  Services:      %-24d ║%n", serviceIndex.size());
        System.out.printf("  ║  Alert rules:   %-24d ║%n", alertRules.size());
        System.out.printf("  ║  Alerts fired:  %-24d ║%n", alertHistory.size());
        System.out.println("  ╠══════════════════════════════════════════╣");

        System.out.println("  ║  Logs by Level:                          ║");
        for (var entry : countByLevel().entrySet()) {
            int barLen = Math.min(20, entry.getValue() / 2);
            System.out.printf("  ║  %-6s: %s %-4d          ║%n",
                entry.getKey(), "█".repeat(barLen), entry.getValue());
        }

        System.out.println("  ╠══════════════════════════════════════════╣");
        System.out.println("  ║  Error Rate by Service:                  ║");
        for (var entry : errorRateByService().entrySet()) {
            System.out.printf("  ║  %-18s %5.1f%%                ║%n",
                entry.getKey(), entry.getValue());
        }
        System.out.println("  ╚══════════════════════════════════════════╝");
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Distributed Log Aggregation System =====\n");

        LogAggregationSystem system = new LogAggregationSystem();

        // Setup alert rules
        system.addAlertRule("High Error Rate", LogLevel.ERROR, null, null, 5, 60000);
        system.addAlertRule("Auth Failures", LogLevel.WARN, "auth-service", "failed", 3, 30000);
        System.out.println();

        // Simulate log ingestion from multiple services
        String traceId = "trace-abc-123";

        // Normal operation logs
        system.ingest(LogLevel.INFO, "api-gateway", "host-1", "Request received: GET /api/users", traceId, Map.of("method", "GET", "path", "/api/users"));
        system.ingest(LogLevel.DEBUG, "auth-service", "host-2", "Validating JWT token", traceId, Map.of());
        system.ingest(LogLevel.INFO, "auth-service", "host-2", "Token validated for user_456", traceId, Map.of("userId", "456"));
        system.ingest(LogLevel.INFO, "user-service", "host-3", "Fetching user profile from database", traceId, Map.of());
        system.ingest(LogLevel.DEBUG, "user-service", "host-3", "Cache miss, querying PostgreSQL", traceId, Map.of());
        system.ingest(LogLevel.INFO, "api-gateway", "host-1", "Response sent: 200 OK in 145ms", traceId, Map.of("status", "200", "latency", "145"));

        // Error logs
        system.ingest(LogLevel.ERROR, "payment-service", "host-4", "Payment processing failed: connection timeout to Stripe API");
        system.ingest(LogLevel.WARN, "auth-service", "host-2", "Login attempt failed for user admin from IP 10.0.0.5");
        system.ingest(LogLevel.WARN, "auth-service", "host-2", "Login attempt failed for user admin from IP 10.0.0.6");
        system.ingest(LogLevel.WARN, "auth-service", "host-2", "Login attempt failed - brute force detected");
        system.ingest(LogLevel.ERROR, "user-service", "host-3", "Database connection pool exhausted");
        system.ingest(LogLevel.ERROR, "payment-service", "host-4", "Payment retry failed: timeout");
        system.ingest(LogLevel.FATAL, "payment-service", "host-4", "Payment service shutting down - circuit breaker open");

        // More normal logs
        for (String svc : new String[]{"api-gateway", "user-service", "order-service", "notification-service"}) {
            for (int i = 0; i < 5; i++) {
                system.ingest(LogLevel.INFO, svc, "host-" + (i % 3 + 1), "Processing request #" + (i + 100));
            }
        }

        // Search demos
        System.out.println("\n--- Search: 'timeout' ---");
        system.showLogs(system.search("timeout", null, null, null, null, 10));

        System.out.println("\n--- Search: ERROR+ in payment-service ---");
        system.showLogs(system.search(null, LogLevel.ERROR, "payment-service", null, null, 10));

        System.out.println("\n--- Trace View: " + traceId + " ---");
        system.showLogs(system.getTrace(traceId));

        // Dashboard
        system.showDashboard();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Search  2. All errors  3. Dashboard  4. Trace  5. Tail  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Query: "); String q = scanner.nextLine();
                    System.out.print("Service (or empty): "); String svc = scanner.nextLine();
                    system.showLogs(system.search(q, null, svc.isEmpty() ? null : svc, null, null, 20));
                    break;
                case 2: system.showLogs(system.search(null, LogLevel.ERROR, null, null, null, 20)); break;
                case 3: system.showDashboard(); break;
                case 4: System.out.print("Trace ID: "); system.showLogs(system.getTrace(scanner.nextLine())); break;
                case 5: system.showLogs(system.search(null, null, null, null, null, 20)); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
