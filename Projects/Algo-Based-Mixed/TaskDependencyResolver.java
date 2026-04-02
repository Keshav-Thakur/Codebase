import java.util.*;

/**
 * ============================================================
 * TASK DEPENDENCY RESOLVER — Graph + Topological Sort
 * ============================================================
 *
 * CONCEPT: Given tasks with dependencies, find a valid execution
 * order. Classic topological sort problem — used in build systems
 * (Make, Maven), task schedulers, spreadsheet recalculation.
 *
 * TOPOLOGICAL SORT: Linear ordering of vertices in a DAG
 * such that for every edge u→v, u comes before v.
 *
 * TWO IMPLEMENTATIONS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Kahn's (BFS)         │ In-degree based, iterative       │
 * │ DFS-based            │ Post-order DFS, reverse result   │
 * └──────────────────────┴──────────────────────────────────┘
 * Both: O(V + E) time, O(V) space
 *
 * INTERVIEW KEY POINTS:
 * - Only works on DAGs (directed acyclic graphs)
 * - If cycle exists → no valid order → detect and report
 * - Multiple valid orderings may exist
 * - Kahn's can detect cycles (if processed < V → cycle)
 * ============================================================
 */
public class TaskDependencyResolver {

    static class Task {
        String id, name;
        int duration; // minutes
        List<String> dependencies = new ArrayList<>();

        Task(String id, String name, int duration) {
            this.id = id; this.name = name; this.duration = duration;
        }
    }

    private Map<String, Task> tasks = new LinkedHashMap<>();
    private Map<String, List<String>> adjacency = new HashMap<>(); // dependency → dependents
    private Map<String, Integer> inDegree = new HashMap<>();

    public void addTask(String id, String name, int duration, String... deps) {
        Task task = new Task(id, name, duration);
        task.dependencies.addAll(Arrays.asList(deps));
        tasks.put(id, task);
        adjacency.putIfAbsent(id, new ArrayList<>());
        inDegree.putIfAbsent(id, 0);

        for (String dep : deps) {
            adjacency.computeIfAbsent(dep, k -> new ArrayList<>()).add(id);
            inDegree.merge(id, 1, Integer::sum);
        }
    }

    // ==================== KAHN'S BFS TOPOLOGICAL SORT ====================
    /**
     * Kahn's algorithm: BFS-based topological sort.
     *
     * INTERVIEW STEPS:
     * 1. Compute in-degree for all vertices
     * 2. Add vertices with in-degree 0 to queue
     * 3. Process queue: for each vertex, reduce neighbors' in-degree
     * 4. If neighbor's in-degree becomes 0, add to queue
     * 5. If processed ≠ V → cycle detected!
     *
     * Time: O(V + E), Space: O(V)
     */
    public List<String> topologicalSortKahns() {
        Map<String, Integer> deg = new HashMap<>(inDegree);
        Queue<String> queue = new LinkedList<>();

        // Step 1: Find all tasks with no dependencies
        for (String id : tasks.keySet()) {
            if (deg.getOrDefault(id, 0) == 0) queue.add(id);
        }

        List<String> order = new ArrayList<>();

        while (!queue.isEmpty()) {
            String current = queue.poll();
            order.add(current);

            // Reduce in-degree for dependents
            for (String dependent : adjacency.getOrDefault(current, Collections.emptyList())) {
                deg.merge(dependent, -1, Integer::sum);
                if (deg.get(dependent) == 0) queue.add(dependent);
            }
        }

        // Cycle detection
        if (order.size() != tasks.size()) {
            System.out.println("  ⚠ CYCLE DETECTED! Cannot resolve all dependencies.");
            return null;
        }
        return order;
    }

    // ==================== DFS TOPOLOGICAL SORT ====================
    /**
     * DFS-based topological sort.
     *
     * INTERVIEW: Post-order DFS → reverse = topological order.
     * A node is added to result AFTER all its dependencies are processed.
     *
     * Use visited set + recursion stack for cycle detection.
     */
    public List<String> topologicalSortDFS() {
        Set<String> visited = new HashSet<>();
        Set<String> inStack = new HashSet<>(); // For cycle detection
        Deque<String> stack = new ArrayDeque<>();
        boolean[] hasCycle = {false};

        for (String id : tasks.keySet()) {
            if (!visited.contains(id)) {
                dfsTopo(id, visited, inStack, stack, hasCycle);
                if (hasCycle[0]) {
                    System.out.println("  ⚠ CYCLE DETECTED in DFS!");
                    return null;
                }
            }
        }

        List<String> order = new ArrayList<>();
        while (!stack.isEmpty()) order.add(stack.pop());
        return order;
    }

    private void dfsTopo(String node, Set<String> visited, Set<String> inStack,
                          Deque<String> stack, boolean[] hasCycle) {
        if (hasCycle[0]) return;
        if (inStack.contains(node)) { hasCycle[0] = true; return; } // Cycle!
        if (visited.contains(node)) return;

        visited.add(node);
        inStack.add(node); // Mark as in current DFS path

        for (String dependent : adjacency.getOrDefault(node, Collections.emptyList())) {
            dfsTopo(dependent, visited, inStack, stack, hasCycle);
        }

        inStack.remove(node);
        stack.push(node); // Post-order: add after all dependents processed
    }

    // ==================== PARALLEL EXECUTION LEVELS ====================
    /**
     * Group tasks into parallel execution levels.
     *
     * INTERVIEW FOLLOW-UP: "What's the minimum time if we can parallelize?"
     * Tasks with in-degree 0 at the same time can run in parallel.
     * This gives us the CRITICAL PATH length.
     */
    public List<List<String>> parallelLevels() {
        Map<String, Integer> deg = new HashMap<>(inDegree);
        Queue<String> queue = new LinkedList<>();

        for (String id : tasks.keySet())
            if (deg.getOrDefault(id, 0) == 0) queue.add(id);

        List<List<String>> levels = new ArrayList<>();

        while (!queue.isEmpty()) {
            List<String> level = new ArrayList<>();
            int size = queue.size(); // Process all at current level

            for (int i = 0; i < size; i++) {
                String current = queue.poll();
                level.add(current);
                for (String dep : adjacency.getOrDefault(current, Collections.emptyList())) {
                    deg.merge(dep, -1, Integer::sum);
                    if (deg.get(dep) == 0) queue.add(dep);
                }
            }
            levels.add(level);
        }
        return levels;
    }

    // ==================== CRITICAL PATH ====================
    /**
     * Find critical path — longest path through the DAG.
     * This determines minimum total execution time.
     */
    public int criticalPathTime() {
        List<String> order = topologicalSortKahns();
        if (order == null) return -1;

        Map<String, Integer> earliest = new HashMap<>();
        for (String id : tasks.keySet()) earliest.put(id, 0);

        for (String id : order) {
            Task task = tasks.get(id);
            int finishTime = earliest.get(id) + task.duration;
            for (String dep : adjacency.getOrDefault(id, Collections.emptyList())) {
                earliest.merge(dep, finishTime, Math::max);
            }
        }

        int maxTime = 0;
        for (String id : tasks.keySet())
            maxTime = Math.max(maxTime, earliest.get(id) + tasks.get(id).duration);
        return maxTime;
    }

    // ==================== DISPLAY ====================
    public void showTasks() {
        System.out.println("\n  Tasks:");
        for (Task task : tasks.values()) {
            System.out.printf("  [%s] %-25s %3d min  deps: %s%n",
                task.id, task.name, task.duration,
                task.dependencies.isEmpty() ? "none" : task.dependencies);
        }
    }

    public void showExecutionPlan() {
        System.out.println("\n  ═══ Execution Plan ═══");
        List<String> order = topologicalSortKahns();
        if (order == null) return;

        System.out.println("\n  Sequential Order:");
        int totalTime = 0;
        for (int i = 0; i < order.size(); i++) {
            Task t = tasks.get(order.get(i));
            totalTime += t.duration;
            System.out.printf("  %2d. [%s] %-25s %3d min%n", i + 1, t.id, t.name, t.duration);
        }
        System.out.printf("  Sequential total: %d min%n", totalTime);

        System.out.println("\n  Parallel Levels (tasks in same level can run simultaneously):");
        List<List<String>> levels = parallelLevels();
        for (int i = 0; i < levels.size(); i++) {
            int levelTime = 0;
            System.out.printf("  Level %d: ", i + 1);
            for (String id : levels.get(i)) {
                Task t = tasks.get(id);
                System.out.printf("[%s]%s ", t.id, t.name);
                levelTime = Math.max(levelTime, t.duration);
            }
            System.out.printf("  (max %d min)%n", levelTime);
        }
        System.out.printf("  Critical path time: %d min%n", criticalPathTime());
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Task Dependency Resolver (Graph + Topological Sort) =====\n");

        TaskDependencyResolver resolver = new TaskDependencyResolver();

        // Software build pipeline
        resolver.addTask("A", "Parse source files", 5);
        resolver.addTask("B", "Resolve imports", 3, "A");
        resolver.addTask("C", "Type checking", 8, "B");
        resolver.addTask("D", "Compile to bytecode", 10, "C");
        resolver.addTask("E", "Run unit tests", 15, "D");
        resolver.addTask("F", "Code coverage", 5, "E");
        resolver.addTask("G", "Lint check", 4, "A");
        resolver.addTask("H", "Security scan", 6, "D");
        resolver.addTask("I", "Build Docker image", 12, "D", "G");
        resolver.addTask("J", "Integration tests", 20, "I");
        resolver.addTask("K", "Deploy to staging", 8, "E", "H", "J");

        resolver.showTasks();

        System.out.println("\n--- Kahn's BFS Order ---");
        List<String> kahns = resolver.topologicalSortKahns();
        if (kahns != null) System.out.println("  " + kahns);

        System.out.println("\n--- DFS Order ---");
        List<String> dfs = resolver.topologicalSortDFS();
        if (dfs != null) System.out.println("  " + dfs);

        resolver.showExecutionPlan();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Add task  2. Show plan  3. Check order  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  ID: "); String id = scanner.nextLine();
                    System.out.print("  Name: "); String name = scanner.nextLine();
                    System.out.print("  Duration (min): "); int dur = Integer.parseInt(scanner.nextLine());
                    System.out.print("  Dependencies (comma-separated, or empty): "); String depStr = scanner.nextLine();
                    String[] deps = depStr.isEmpty() ? new String[]{} : depStr.split(",");
                    resolver.addTask(id, name, dur, deps);
                    System.out.println("  Added!"); break;
                case 2: resolver.showExecutionPlan(); break;
                case 3:
                    List<String> order = resolver.topologicalSortKahns();
                    System.out.println("  Order: " + order); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
