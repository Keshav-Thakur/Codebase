import java.util.*;

/**
 * ============================================================
 * GRAPH-BASED DEPENDENCY RESOLVER
 * ============================================================
 *
 * CONCEPT: Resolves dependencies using topological sort (Kahn's +
 * DFS-based), detects circular dependencies, finds build order,
 * supports parallel execution of independent tasks.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Build System / Package Manager":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Applications:                                            │
 * │ 1. Build systems (Maven, Gradle, Make)                  │
 * │ 2. Package managers (npm, pip, apt)                     │
 * │ 3. Task schedulers (Airflow DAGs)                       │
 * │ 4. Database migration ordering                          │
 * │ 5. Microservice startup ordering                        │
 * │ 6. Course prerequisite planning                         │
 * └──────────────────────────────────────────────────────────┘
 *
 * ALGORITHMS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Kahn's (BFS)         │ In-degree based topological sort │
 * │ DFS Topological      │ Post-order DFS with cycle detect│
 * │ Parallel Scheduling   │ Level-by-level independent tasks│
 * │ Tarjan's SCC         │ Find strongly connected components│
 * └──────────────────────┴──────────────────────────────────┘
 *
 * COMPLEXITY:
 * ┌────────────────────┬──────────┐
 * │ Topological Sort   │ O(V + E) │
 * │ Cycle Detection    │ O(V + E) │
 * │ SCC (Tarjan)       │ O(V + E) │
 * │ Parallel Levels    │ O(V + E) │
 * └────────────────────┴──────────┘
 * ============================================================
 */
public class DependencyResolver {

    // ==================== GRAPH MODEL ====================

    static class DependencyNode {
        String name, version, description;
        Set<String> dependencies = new LinkedHashSet<>(); // This depends on...
        Set<String> dependents = new LinkedHashSet<>();   // ...these depend on this
        long buildTime; // Simulated build/install time in ms

        DependencyNode(String name, String version, String description, long buildTime) {
            this.name = name; this.version = version;
            this.description = description; this.buildTime = buildTime;
        }
    }

    /** Adjacency list: node → set of dependencies */
    private Map<String, DependencyNode> graph = new LinkedHashMap<>();

    // ==================== BUILD GRAPH ====================

    public void addNode(String name, String version, String description, long buildTime) {
        graph.put(name, new DependencyNode(name, version, description, buildTime));
    }

    /**
     * ADD DEPENDENCY — "A depends on B" means A → B edge
     * Must build B before A.
     */
    public void addDependency(String node, String dependency) {
        DependencyNode n = graph.get(node);
        DependencyNode dep = graph.get(dependency);
        if (n != null && dep != null) {
            n.dependencies.add(dependency);
            dep.dependents.add(node);
        }
    }

    // ==================== TOPOLOGICAL SORT (KAHN'S BFS) ====================

    /**
     * KAHN'S ALGORITHM — BFS-based topological sort
     *
     * INTERVIEW: Classic algorithm using in-degree counting.
     *
     * Steps:
     * 1. Compute in-degree for each node
     * 2. Enqueue all nodes with in-degree 0
     * 3. While queue not empty:
     *    a. Dequeue node u
     *    b. Add u to result
     *    c. For each neighbor v of u: decrement in-degree
     *       If in-degree becomes 0 → enqueue v
     * 4. If result.size < V → cycle exists!
     *
     * Time: O(V + E), Space: O(V)
     */
    public List<String> topologicalSortKahn() {
        Map<String, Integer> inDegree = new HashMap<>();
        for (String node : graph.keySet()) inDegree.put(node, 0);

        for (DependencyNode node : graph.values()) {
            for (String dep : node.dependencies) {
                // dep → node (node depends on dep, so dep must come first)
                // But we want: in-degree of node (how many things it depends on)
                // Actually for build order: A depends on B → B must come before A
                // Edge: B → A in build graph. So in-degree of A = number of dependencies
            }
        }

        // In-degree = number of unresolved dependencies
        for (DependencyNode node : graph.values()) {
            inDegree.put(node.name, node.dependencies.size());
        }

        Queue<String> queue = new LinkedList<>();
        for (var entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) queue.offer(entry.getKey());
        }

        List<String> order = new ArrayList<>();
        while (!queue.isEmpty()) {
            String current = queue.poll();
            order.add(current);

            // For each node that depends on current
            for (String dependent : graph.get(current).dependents) {
                inDegree.put(dependent, inDegree.get(dependent) - 1);
                if (inDegree.get(dependent) == 0) queue.offer(dependent);
            }
        }

        if (order.size() != graph.size()) {
            System.out.println("  ⚠ CIRCULAR DEPENDENCY DETECTED! Cannot resolve all.");
        }
        return order;
    }

    // ==================== TOPOLOGICAL SORT (DFS) ====================

    /**
     * DFS-BASED TOPOLOGICAL SORT
     *
     * INTERVIEW: Post-order DFS. After visiting all dependencies,
     * add current node to stack. Stack gives reverse topological order.
     *
     * Cycle detection: Track 3 states per node:
     * - WHITE: not visited
     * - GRAY: in current DFS path (visiting)
     * - BLACK: fully processed
     * If we visit a GRAY node → back edge → CYCLE!
     */
    public List<String> topologicalSortDFS() {
        Set<String> visited = new HashSet<>();
        Set<String> inPath = new HashSet<>(); // Gray nodes
        Deque<String> stack = new ArrayDeque<>();
        boolean[] hasCycle = {false};

        for (String node : graph.keySet()) {
            if (!visited.contains(node)) {
                dfsVisit(node, visited, inPath, stack, hasCycle);
            }
        }

        if (hasCycle[0]) System.out.println("  ⚠ CYCLE DETECTED during DFS!");

        List<String> order = new ArrayList<>();
        while (!stack.isEmpty()) order.add(stack.pop());
        return order;
    }

    private void dfsVisit(String node, Set<String> visited, Set<String> inPath,
                          Deque<String> stack, boolean[] hasCycle) {
        visited.add(node);
        inPath.add(node);

        for (String dep : graph.get(node).dependencies) {
            if (inPath.contains(dep)) {
                System.out.printf("  ⚠ Cycle: %s → %s%n", node, dep);
                hasCycle[0] = true;
                return;
            }
            if (!visited.contains(dep)) {
                dfsVisit(dep, visited, inPath, stack, hasCycle);
            }
        }

        inPath.remove(node);
        stack.push(node);
    }

    // ==================== PARALLEL EXECUTION LEVELS ====================

    /**
     * PARALLEL LEVELS — Group independent tasks for parallel execution
     *
     * INTERVIEW: Modified Kahn's that groups by levels.
     * Level 0: nodes with no dependencies (can run in parallel)
     * Level 1: nodes whose dependencies are all in level 0
     * ...and so on.
     *
     * This is the "critical path" concept in build systems.
     * Total time = max(sum of times along any path)
     */
    public List<List<String>> getParallelLevels() {
        Map<String, Integer> inDegree = new HashMap<>();
        for (DependencyNode node : graph.values()) {
            inDegree.put(node.name, node.dependencies.size());
        }

        List<List<String>> levels = new ArrayList<>();
        Queue<String> current = new LinkedList<>();
        for (var entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) current.offer(entry.getKey());
        }

        while (!current.isEmpty()) {
            List<String> level = new ArrayList<>();
            Queue<String> next = new LinkedList<>();

            while (!current.isEmpty()) {
                String node = current.poll();
                level.add(node);

                for (String dependent : graph.get(node).dependents) {
                    inDegree.put(dependent, inDegree.get(dependent) - 1);
                    if (inDegree.get(dependent) == 0) next.offer(dependent);
                }
            }

            levels.add(level);
            current = next;
        }

        return levels;
    }

    // ==================== CYCLE DETECTION ====================

    /**
     * DETECT ALL CYCLES — Find circular dependencies
     *
     * INTERVIEW: Uses DFS with path tracking.
     * When a back edge is found (node in current path),
     * trace the cycle from that node back through the path.
     */
    public List<List<String>> findCycles() {
        List<List<String>> cycles = new ArrayList<>();
        Set<String> visited = new HashSet<>();

        for (String node : graph.keySet()) {
            if (!visited.contains(node)) {
                List<String> path = new ArrayList<>();
                findCyclesDFS(node, visited, new HashSet<>(), path, cycles);
            }
        }
        return cycles;
    }

    private void findCyclesDFS(String node, Set<String> visited, Set<String> inPath,
                                List<String> path, List<List<String>> cycles) {
        visited.add(node);
        inPath.add(node);
        path.add(node);

        for (String dep : graph.get(node).dependencies) {
            if (inPath.contains(dep)) {
                // Found cycle — extract it
                List<String> cycle = new ArrayList<>();
                int start = path.indexOf(dep);
                for (int i = start; i < path.size(); i++) cycle.add(path.get(i));
                cycle.add(dep); // Close the cycle
                cycles.add(cycle);
            } else if (!visited.contains(dep)) {
                findCyclesDFS(dep, visited, inPath, path, cycles);
            }
        }

        path.remove(path.size() - 1);
        inPath.remove(node);
    }

    // ==================== IMPACT ANALYSIS ====================

    /** What needs to rebuild if this node changes? (all dependents recursively) */
    public Set<String> getImpactedNodes(String nodeName) {
        Set<String> impacted = new LinkedHashSet<>();
        Queue<String> queue = new LinkedList<>();
        queue.offer(nodeName);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String dependent : graph.get(current).dependents) {
                if (impacted.add(dependent)) queue.offer(dependent);
            }
        }
        return impacted;
    }

    /** All transitive dependencies of a node */
    public Set<String> getTransitiveDependencies(String nodeName) {
        Set<String> deps = new LinkedHashSet<>();
        Queue<String> queue = new LinkedList<>();
        queue.offer(nodeName);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String dep : graph.get(current).dependencies) {
                if (deps.add(dep)) queue.offer(dep);
            }
        }
        return deps;
    }

    // ==================== DISPLAY ====================

    public void showGraph() {
        System.out.println("\n  Dependency Graph:");
        for (DependencyNode node : graph.values()) {
            System.out.printf("  %-20s v%-6s deps=[%s]%n", node.name, node.version,
                String.join(", ", node.dependencies));
        }
    }

    public void showBuildOrder(List<String> order) {
        System.out.println("\n  Build Order (Sequential):");
        long totalTime = 0;
        for (int i = 0; i < order.size(); i++) {
            DependencyNode node = graph.get(order.get(i));
            totalTime += node.buildTime;
            System.out.printf("  %2d. %-20s (%dms)%n", i + 1, node.name, node.buildTime);
        }
        System.out.printf("  Total sequential time: %dms%n", totalTime);
    }

    public void showParallelPlan(List<List<String>> levels) {
        System.out.println("\n  Parallel Execution Plan:");
        long totalTime = 0;
        for (int i = 0; i < levels.size(); i++) {
            List<String> level = levels.get(i);
            long maxTime = level.stream().mapToLong(n -> graph.get(n).buildTime).max().orElse(0);
            totalTime += maxTime;
            System.out.printf("  Level %d (parallel): ", i);
            for (String n : level) System.out.printf("[%s %dms] ", n, graph.get(n).buildTime);
            System.out.printf("→ %dms%n", maxTime);
        }
        System.out.printf("  Total parallel time: %dms%n", totalTime);
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Graph-Based Dependency Resolver =====\n");

        DependencyResolver resolver = new DependencyResolver();

        // Simulate a Java project dependency graph (like Maven)
        resolver.addNode("junit", "5.9", "Testing framework", 200);
        resolver.addNode("slf4j", "2.0", "Logging facade", 100);
        resolver.addNode("logback", "1.4", "Logging implementation", 150);
        resolver.addNode("jackson", "2.15", "JSON processing", 300);
        resolver.addNode("spring-core", "6.0", "Spring framework core", 500);
        resolver.addNode("spring-web", "6.0", "Spring web module", 400);
        resolver.addNode("spring-boot", "3.1", "Spring Boot auto-config", 600);
        resolver.addNode("hibernate", "6.2", "ORM framework", 450);
        resolver.addNode("h2", "2.1", "In-memory database", 100);
        resolver.addNode("my-app", "1.0", "Main application", 300);

        // Dependencies
        resolver.addDependency("logback", "slf4j");
        resolver.addDependency("spring-core", "slf4j");
        resolver.addDependency("spring-core", "jackson");
        resolver.addDependency("spring-web", "spring-core");
        resolver.addDependency("spring-web", "jackson");
        resolver.addDependency("spring-boot", "spring-web");
        resolver.addDependency("spring-boot", "logback");
        resolver.addDependency("hibernate", "slf4j");
        resolver.addDependency("hibernate", "jackson");
        resolver.addDependency("my-app", "spring-boot");
        resolver.addDependency("my-app", "hibernate");
        resolver.addDependency("my-app", "h2");
        resolver.addDependency("my-app", "junit");

        resolver.showGraph();

        // Topological sort (both algorithms)
        System.out.println("\n--- Kahn's Algorithm (BFS) ---");
        List<String> kahnOrder = resolver.topologicalSortKahn();
        resolver.showBuildOrder(kahnOrder);

        System.out.println("\n--- DFS Topological Sort ---");
        List<String> dfsOrder = resolver.topologicalSortDFS();
        resolver.showBuildOrder(dfsOrder);

        // Parallel execution
        System.out.println("\n--- Parallel Build Plan ---");
        List<List<String>> levels = resolver.getParallelLevels();
        resolver.showParallelPlan(levels);

        // Impact analysis
        System.out.println("\n--- Impact Analysis ---");
        String target = "jackson";
        Set<String> impacted = resolver.getImpactedNodes(target);
        System.out.printf("  If '%s' changes, must rebuild: %s%n", target, impacted);

        Set<String> transitive = resolver.getTransitiveDependencies("my-app");
        System.out.printf("  Transitive deps of 'my-app': %s%n", transitive);

        // Test cycle detection
        System.out.println("\n--- Cycle Detection Demo ---");
        DependencyResolver cycleDemo = new DependencyResolver();
        cycleDemo.addNode("A", "1.0", "", 100);
        cycleDemo.addNode("B", "1.0", "", 100);
        cycleDemo.addNode("C", "1.0", "", 100);
        cycleDemo.addDependency("A", "B");
        cycleDemo.addDependency("B", "C");
        cycleDemo.addDependency("C", "A"); // Creates cycle!

        List<List<String>> cycles = cycleDemo.findCycles();
        for (List<String> cycle : cycles) {
            System.out.printf("  Cycle found: %s%n", String.join(" → ", cycle));
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Build order  2. Parallel plan  3. Impact analysis  4. Dependencies  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1: resolver.showBuildOrder(resolver.topologicalSortKahn()); break;
                case 2: resolver.showParallelPlan(resolver.getParallelLevels()); break;
                case 3: System.out.print("Node: "); String n = scanner.nextLine();
                    System.out.println("  Impacted: " + resolver.getImpactedNodes(n)); break;
                case 4: System.out.print("Node: ");
                    System.out.println("  Deps: " + resolver.getTransitiveDependencies(scanner.nextLine())); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
