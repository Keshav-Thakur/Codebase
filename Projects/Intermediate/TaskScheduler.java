import java.util.*;

/**
 * ============================================================
 * TASK SCHEDULER USING PRIORITY QUEUE
 * ============================================================
 *
 * CONCEPT: Schedule tasks based on priority and deadline.
 * Uses a Min-Heap (PriorityQueue) to always process the
 * highest-priority task next.
 *
 * KEY INTERVIEW TOPICS:
 * - PriorityQueue (Heap): insert O(log n), extract-min O(log n)
 * - Comparator for custom ordering
 * - Scheduling algorithms: Shortest Job First, Priority, EDF
 * - Heap internals: complete binary tree stored in array
 *
 * HEAP PROPERTIES:
 * - Min-Heap: parent ≤ children (smallest at root)
 * - Max-Heap: parent ≥ children (largest at root)
 * - Complete binary tree: levels filled left to right
 * - Array representation: children of i at 2i+1 and 2i+2
 *
 * JAVA PriorityQueue:
 * - Default: Min-Heap (natural ordering)
 * - Max-Heap: new PriorityQueue<>(Comparator.reverseOrder())
 * - offer() / poll() / peek(): O(log n), O(log n), O(1)
 * - No guaranteed order for iteration (only guarantees min at head)
 *
 * SCHEDULING STRATEGIES IMPLEMENTED:
 * 1. Priority-based (highest priority first)
 * 2. Earliest Deadline First (EDF)
 * 3. Shortest Job First (SJF)
 * ============================================================
 */
public class TaskScheduler {

    static class Task implements Comparable<Task> {
        int id;
        String name;
        int priority;       // 1 = highest, 10 = lowest
        int duration;       // In minutes
        long deadline;      // Timestamp
        String status;      // PENDING, RUNNING, COMPLETED

        Task(int id, String name, int priority, int duration) {
            this.id = id;
            this.name = name;
            this.priority = priority;
            this.duration = duration;
            this.deadline = System.currentTimeMillis() + duration * 60000L;
            this.status = "PENDING";
        }

        /**
         * INTERVIEW: compareTo defines the NATURAL ORDERING
         * for PriorityQueue. Here we sort by priority (lower = higher priority).
         */
        @Override
        public int compareTo(Task other) {
            return Integer.compare(this.priority, other.priority);
        }

        @Override
        public String toString() {
            return String.format("[#%d] %s (P%d, %dmin, %s)", id, name, priority, duration, status);
        }
    }

    // ==================== DIFFERENT SCHEDULING STRATEGIES ====================

    // Strategy 1: Priority Queue (lowest priority number = highest priority)
    private PriorityQueue<Task> priorityQueue = new PriorityQueue<>();

    // Strategy 2: Earliest Deadline First
    // INTERVIEW: Custom Comparator with lambda
    private PriorityQueue<Task> deadlineQueue =
        new PriorityQueue<>(Comparator.comparingLong(t -> t.deadline));

    // Strategy 3: Shortest Job First
    private PriorityQueue<Task> sjfQueue =
        new PriorityQueue<>(Comparator.comparingInt(t -> t.duration));

    private List<Task> completedTasks = new ArrayList<>();
    private int taskCounter = 0;

    /**
     * ADD TASK — O(log n) heap insertion
     * INTERVIEW: PriorityQueue.offer() does:
     * 1. Add element at end (last leaf)
     * 2. SIFT UP: swap with parent while smaller than parent
     * This maintains the heap property.
     */
    public Task addTask(String name, int priority, int duration) {
        taskCounter++;
        Task task = new Task(taskCounter, name, priority, duration);

        priorityQueue.offer(task);
        deadlineQueue.offer(task);
        sjfQueue.offer(task);

        return task;
    }

    /**
     * EXECUTE NEXT — Process highest-priority task: O(log n)
     * INTERVIEW: PriorityQueue.poll() does:
     * 1. Remove root (min element)
     * 2. Move last element to root
     * 3. SIFT DOWN: swap with smallest child while larger than children
     */
    public Task executeNext(String strategy) {
        Task task;

        switch (strategy) {
            case "priority":
                task = priorityQueue.poll();
                if (task != null) { deadlineQueue.remove(task); sjfQueue.remove(task); }
                break;
            case "deadline":
                task = deadlineQueue.poll();
                if (task != null) { priorityQueue.remove(task); sjfQueue.remove(task); }
                break;
            case "sjf":
                task = sjfQueue.poll();
                if (task != null) { priorityQueue.remove(task); deadlineQueue.remove(task); }
                break;
            default:
                task = priorityQueue.poll();
                if (task != null) { deadlineQueue.remove(task); sjfQueue.remove(task); }
        }

        if (task == null) {
            System.out.println("No tasks to execute!");
            return null;
        }

        task.status = "COMPLETED";
        completedTasks.add(task);
        return task;
    }

    /**
     * PEEK — View next task without removing: O(1)
     */
    public Task peekNext(String strategy) {
        switch (strategy) {
            case "deadline": return deadlineQueue.peek();
            case "sjf": return sjfQueue.peek();
            default: return priorityQueue.peek();
        }
    }

    public void displayQueue(String strategy) {
        PriorityQueue<Task> queue;
        String label;

        switch (strategy) {
            case "deadline": queue = new PriorityQueue<>(deadlineQueue); label = "Earliest Deadline"; break;
            case "sjf": queue = new PriorityQueue<>(sjfQueue); label = "Shortest Job"; break;
            default: queue = new PriorityQueue<>(priorityQueue); label = "Priority"; break;
        }

        System.out.println("\n--- " + label + " Order ---");
        if (queue.isEmpty()) { System.out.println("  (empty)"); return; }

        int pos = 1;
        while (!queue.isEmpty()) {
            System.out.println("  " + pos + ". " + queue.poll());
            pos++;
        }
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Task Scheduler (Priority Queue) =====\n");

        TaskScheduler scheduler = new TaskScheduler();

        // Add tasks with different priorities and durations
        scheduler.addTask("Fix critical bug",     1, 30);
        scheduler.addTask("Write unit tests",     3, 60);
        scheduler.addTask("Code review",          2, 45);
        scheduler.addTask("Update documentation", 5, 20);
        scheduler.addTask("Deploy to production", 1, 15);
        scheduler.addTask("Database migration",   2, 90);
        scheduler.addTask("Email notification",   4, 10);

        System.out.println("Added 7 tasks.\n");

        // Show different orderings
        scheduler.displayQueue("priority");
        scheduler.displayQueue("sjf");
        scheduler.displayQueue("deadline");

        // Execute tasks in priority order
        System.out.println("\n--- Executing by Priority ---");
        for (int i = 0; i < 3; i++) {
            Task t = scheduler.executeNext("priority");
            if (t != null) System.out.println("Executed: " + t);
        }
        scheduler.displayQueue("priority");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Add task  2. Execute next  3. View queue  4. Peek  5. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Name: "); String name = scanner.nextLine();
                    System.out.print("Priority (1=highest): "); int p = scanner.nextInt();
                    System.out.print("Duration (min): "); int d = scanner.nextInt(); scanner.nextLine();
                    Task t = scheduler.addTask(name, p, d);
                    System.out.println("Added: " + t); break;
                case 2:
                    System.out.print("Strategy (priority/deadline/sjf): "); String s = scanner.nextLine();
                    Task ex = scheduler.executeNext(s);
                    if (ex != null) System.out.println("Executed: " + ex); break;
                case 3:
                    System.out.print("Strategy: "); scheduler.displayQueue(scanner.nextLine()); break;
                case 4:
                    System.out.print("Strategy: "); Task pk = scheduler.peekNext(scanner.nextLine());
                    System.out.println("Next: " + (pk != null ? pk : "none")); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
