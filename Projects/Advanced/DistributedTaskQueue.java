import java.util.*;
import java.util.concurrent.*;

/**
 * ============================================================
 * DISTRIBUTED TASK QUEUE SYSTEM
 * ============================================================
 *
 * CONCEPT: A multi-priority task queue with worker pool, retry logic,
 * dead-letter queue (DLQ), and task scheduling — simulating systems
 * like Celery, Bull, Sidekiq, or AWS SQS.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Distributed Task Queue":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Components:                                              │
 * │ 1. Task Producers — submit tasks with priority & delay   │
 * │ 2. Task Queue — PriorityBlockingQueue (thread-safe)      │
 * │ 3. Workers — thread pool consuming tasks                 │
 * │ 4. Retry Manager — exponential backoff on failure        │
 * │ 5. Dead-Letter Queue — tasks that exceed max retries     │
 * │ 6. Scheduler — delayed tasks via DelayQueue              │
 * └──────────────────────────────────────────────────────────┘
 *
 * KEY PATTERNS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ At-least-once        │ Retry + ack. May duplicate.      │
 * │ At-most-once         │ No retry. May lose tasks.        │
 * │ Exactly-once         │ Idempotency key + dedup.         │
 * │ Backpressure         │ Bounded queue rejects overflow.  │
 * │ Exponential backoff  │ delay = base × 2^attempt         │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * COMPLEXITY:
 * ┌──────────────┬──────────┬──────────────────────────────┐
 * │ Operation    │ Time     │ Notes                        │
 * │ Enqueue      │ O(log n) │ PriorityQueue offer          │
 * │ Dequeue      │ O(log n) │ PriorityQueue poll           │
 * │ Schedule     │ O(log n) │ DelayQueue insertion          │
 * │ Lookup       │ O(1)     │ HashMap by task ID           │
 * └──────────────┴──────────┴──────────────────────────────┘
 * ============================================================
 */
public class DistributedTaskQueue {

    // ==================== TASK MODEL ====================

    enum TaskPriority { CRITICAL(0), HIGH(1), NORMAL(2), LOW(3);
        int level;
        TaskPriority(int l) { this.level = l; }
    }

    enum TaskStatus { PENDING, RUNNING, COMPLETED, FAILED, RETRYING, DEAD }

    static class Task implements Comparable<Task>, Delayed {
        String id, type, payload;
        TaskPriority priority;
        TaskStatus status;
        int maxRetries, attempts;
        long createdAt, scheduledAt, completedAt;
        String result, error;
        String idempotencyKey; // Exactly-once support

        Task(String id, String type, String payload, TaskPriority priority, int maxRetries) {
            this.id = id; this.type = type; this.payload = payload;
            this.priority = priority; this.maxRetries = maxRetries;
            this.status = TaskStatus.PENDING; this.attempts = 0;
            this.createdAt = System.currentTimeMillis();
            this.scheduledAt = this.createdAt;
        }

        @Override
        public int compareTo(Task o) {
            if (this.priority.level != o.priority.level)
                return Integer.compare(this.priority.level, o.priority.level);
            return Long.compare(this.createdAt, o.createdAt); // FIFO within priority
        }

        /**
         * INTERVIEW: Delayed interface for scheduled tasks.
         * getDelay() returns remaining delay. When <= 0, task is ready.
         */
        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(scheduledAt - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
        }
    }

    // ==================== QUEUE INFRASTRUCTURE ====================

    /**
     * PRIORITY QUEUE — Higher priority tasks dequeued first.
     * INTERVIEW: PriorityBlockingQueue is thread-safe, unbounded.
     * For bounded queue (backpressure), use a capacity check.
     */
    private PriorityBlockingQueue<Task> taskQueue = new PriorityBlockingQueue<>();

    /** DEAD-LETTER QUEUE — Failed tasks after max retries */
    private Queue<Task> deadLetterQueue = new ConcurrentLinkedQueue<>();

    /** DELAY QUEUE — Scheduled tasks released after delay */
    private DelayQueue<Task> delayQueue = new DelayQueue<>();

    /** Task registry — lookup by ID */
    private Map<String, Task> taskRegistry = new ConcurrentHashMap<>();

    /** Idempotency dedup — prevents duplicate processing */
    private Set<String> processedKeys = ConcurrentHashMap.newKeySet();

    /** Stats tracking */
    private Map<String, Integer> stats = new ConcurrentHashMap<>();
    private int taskCounter = 0;
    private int workerCount;
    private boolean running = false;

    public DistributedTaskQueue(int workers) {
        this.workerCount = workers;
        stats.put("submitted", 0);
        stats.put("completed", 0);
        stats.put("failed", 0);
        stats.put("retried", 0);
        stats.put("dead", 0);
    }

    // ==================== PRODUCER API ====================

    /**
     * SUBMIT TASK — Enqueue with priority
     * Returns task ID for tracking.
     */
    public String submitTask(String type, String payload, TaskPriority priority, int maxRetries) {
        String id = "task-" + (++taskCounter);
        Task task = new Task(id, type, payload, priority, maxRetries);
        taskRegistry.put(id, task);
        taskQueue.offer(task);
        stats.merge("submitted", 1, Integer::sum);
        System.out.printf("  [SUBMIT] %s (%s) priority=%s payload='%s'%n",
            id, type, priority, payload);
        return id;
    }

    /**
     * SUBMIT WITH IDEMPOTENCY — Exactly-once semantics
     *
     * INTERVIEW: Idempotency key prevents duplicate processing.
     * Pattern: Client generates unique key. Server checks before processing.
     * If key already processed → return cached result, skip re-execution.
     */
    public String submitIdempotent(String type, String payload, TaskPriority priority,
                                    int maxRetries, String idempotencyKey) {
        if (processedKeys.contains(idempotencyKey)) {
            System.out.printf("  [DEDUP] Skipping duplicate: key=%s%n", idempotencyKey);
            return null;
        }
        String id = submitTask(type, payload, priority, maxRetries);
        taskRegistry.get(id).idempotencyKey = idempotencyKey;
        return id;
    }

    /**
     * SCHEDULE TASK — Execute after delay
     *
     * INTERVIEW: DelayQueue keeps elements until their delay expires.
     * A scheduler thread polls expired tasks into the main queue.
     * Use case: "Send reminder email in 24 hours", "Retry in 5 seconds"
     */
    public String scheduleTask(String type, String payload, TaskPriority priority,
                                int maxRetries, long delayMs) {
        String id = "task-" + (++taskCounter);
        Task task = new Task(id, type, payload, priority, maxRetries);
        task.scheduledAt = System.currentTimeMillis() + delayMs;
        task.status = TaskStatus.PENDING;
        taskRegistry.put(id, task);
        delayQueue.offer(task);
        System.out.printf("  [SCHEDULE] %s scheduled for +%dms%n", id, delayMs);
        return id;
    }

    // ==================== WORKER / CONSUMER ====================

    /**
     * PROCESS TASK — Simulates task execution with random success/failure
     *
     * INTERVIEW: Worker pulls from queue, acknowledges on completion.
     * If processing fails → retry with exponential backoff.
     */
    private void processTask(Task task, String workerId) {
        task.status = TaskStatus.RUNNING;
        task.attempts++;
        System.out.printf("  [WORKER-%s] Processing %s (type=%s, attempt=%d/%d)%n",
            workerId, task.id, task.type, task.attempts, task.maxRetries + 1);

        // Simulate work
        Random rand = new Random();
        boolean success = rand.nextDouble() > 0.3; // 70% success rate

        if (success) {
            task.status = TaskStatus.COMPLETED;
            task.completedAt = System.currentTimeMillis();
            task.result = "Processed: " + task.payload;
            if (task.idempotencyKey != null) processedKeys.add(task.idempotencyKey);
            stats.merge("completed", 1, Integer::sum);
            System.out.printf("  [WORKER-%s] ✓ %s COMPLETED in %dms%n",
                workerId, task.id, task.completedAt - task.createdAt);
        } else {
            handleFailure(task, workerId);
        }
    }

    /**
     * RETRY with EXPONENTIAL BACKOFF
     *
     * INTERVIEW: Backoff formula: delay = baseDelay × 2^attempt
     * With jitter: delay = baseDelay × 2^attempt + random(0, baseDelay)
     * Prevents thundering herd when many tasks retry simultaneously.
     *
     * ┌─────────┬──────────┬──────────────────────┐
     * │ Attempt │ Delay    │ With Jitter           │
     * │ 1       │ 1s       │ 1s + rand(0,1s)      │
     * │ 2       │ 2s       │ 2s + rand(0,1s)      │
     * │ 3       │ 4s       │ 4s + rand(0,1s)      │
     * │ 4       │ 8s       │ 8s + rand(0,1s)      │
     * └─────────┴──────────┴──────────────────────┘
     */
    private void handleFailure(Task task, String workerId) {
        task.error = "Simulated failure";
        stats.merge("failed", 1, Integer::sum);

        if (task.attempts <= task.maxRetries) {
            task.status = TaskStatus.RETRYING;
            long backoffMs = (long) (1000 * Math.pow(2, task.attempts - 1));
            task.scheduledAt = System.currentTimeMillis() + backoffMs;
            delayQueue.offer(task);
            stats.merge("retried", 1, Integer::sum);
            System.out.printf("  [WORKER-%s] ✗ %s FAILED. Retry #%d in %dms%n",
                workerId, task.id, task.attempts, backoffMs);
        } else {
            // Max retries exceeded → Dead-Letter Queue
            task.status = TaskStatus.DEAD;
            deadLetterQueue.offer(task);
            stats.merge("dead", 1, Integer::sum);
            System.out.printf("  [WORKER-%s] ☠ %s → DEAD LETTER QUEUE (max retries exceeded)%n",
                workerId, task.id);
        }
    }

    // ==================== RUN SIMULATION ====================

    /**
     * Process all pending tasks synchronously (for demo).
     * In production, workers run as threads polling the queue.
     */
    public void processAllTasks() {
        System.out.println("\n  --- Processing Tasks ---");
        int round = 0;
        while (!taskQueue.isEmpty() || !delayQueue.isEmpty()) {
            round++;
            // Move expired delayed tasks to main queue
            Task delayed;
            while ((delayed = delayQueue.poll()) != null) {
                // For demo, skip actual delay
                taskQueue.offer(delayed);
            }

            // Process up to workerCount tasks in parallel (simulated)
            int processed = 0;
            while (!taskQueue.isEmpty() && processed < workerCount) {
                Task task = taskQueue.poll();
                if (task != null) {
                    processTask(task, String.valueOf(processed + 1));
                    processed++;
                }
            }

            if (round > 20) break; // Safety limit
        }
    }

    // ==================== MONITORING ====================

    public void showStats() {
        System.out.println("\n  ╔════════════════════════════════╗");
        System.out.println("  ║     Task Queue Dashboard       ║");
        System.out.println("  ╠════════════════════════════════╣");
        System.out.printf("  ║  Submitted:   %-16d ║%n", stats.getOrDefault("submitted", 0));
        System.out.printf("  ║  Completed:   %-16d ║%n", stats.getOrDefault("completed", 0));
        System.out.printf("  ║  Failed:      %-16d ║%n", stats.getOrDefault("failed", 0));
        System.out.printf("  ║  Retried:     %-16d ║%n", stats.getOrDefault("retried", 0));
        System.out.printf("  ║  Dead Letter: %-16d ║%n", stats.getOrDefault("dead", 0));
        System.out.printf("  ║  Queue Size:  %-16d ║%n", taskQueue.size());
        System.out.printf("  ║  Delay Queue: %-16d ║%n", delayQueue.size());
        System.out.printf("  ║  Workers:     %-16d ║%n", workerCount);
        System.out.println("  ╚════════════════════════════════╝");
    }

    public void showDeadLetterQueue() {
        System.out.println("\n  Dead-Letter Queue:");
        if (deadLetterQueue.isEmpty()) { System.out.println("  (empty)"); return; }
        for (Task t : deadLetterQueue) {
            System.out.printf("  [DLQ] %s type=%s payload='%s' attempts=%d error='%s'%n",
                t.id, t.type, t.payload, t.attempts, t.error);
        }
    }

    public void showTaskStatus(String taskId) {
        Task t = taskRegistry.get(taskId);
        if (t == null) { System.out.println("Task not found!"); return; }
        System.out.printf("  Task %s: type=%s status=%s attempts=%d/%d%n",
            t.id, t.type, t.status, t.attempts, t.maxRetries + 1);
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Distributed Task Queue System =====\n");

        DistributedTaskQueue queue = new DistributedTaskQueue(3);

        // Submit tasks with varying priorities
        queue.submitTask("email", "Welcome email to user@test.com", TaskPriority.NORMAL, 3);
        queue.submitTask("payment", "Process $99.99 payment", TaskPriority.CRITICAL, 5);
        queue.submitTask("resize", "Resize image profile_123.jpg", TaskPriority.LOW, 2);
        queue.submitTask("notify", "Push notification to device_xyz", TaskPriority.HIGH, 3);
        queue.submitTask("report", "Generate monthly analytics report", TaskPriority.LOW, 1);
        queue.submitTask("index", "Re-index search for product_456", TaskPriority.NORMAL, 3);

        // Idempotent task (submit twice — second should dedup)
        queue.submitIdempotent("charge", "Charge $50 order_789", TaskPriority.CRITICAL, 3, "order-789-charge");
        queue.submitIdempotent("charge", "Charge $50 order_789", TaskPriority.CRITICAL, 3, "order-789-charge");

        // Process all
        queue.processAllTasks();

        // Stats
        queue.showStats();
        queue.showDeadLetterQueue();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Submit task  2. Process  3. Stats  4. DLQ  5. Task status  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Type: "); String type = scanner.nextLine();
                    System.out.print("Payload: "); String payload = scanner.nextLine();
                    System.out.print("Priority (CRITICAL/HIGH/NORMAL/LOW): ");
                    TaskPriority p = TaskPriority.valueOf(scanner.nextLine().toUpperCase());
                    queue.submitTask(type, payload, p, 3); break;
                case 2: queue.processAllTasks(); break;
                case 3: queue.showStats(); break;
                case 4: queue.showDeadLetterQueue(); break;
                case 5: System.out.print("Task ID: "); queue.showTaskStatus(scanner.nextLine()); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
