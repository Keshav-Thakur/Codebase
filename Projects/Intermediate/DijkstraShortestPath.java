import java.util.*;

/**
 * ============================================================
 * SHORTEST PATH FINDER USING DIJKSTRA'S ALGORITHM
 * ============================================================
 *
 * CONCEPT: Dijkstra's algorithm finds the shortest path from a
 * source to all other vertices in a weighted graph (non-negative
 * weights). Uses a greedy approach with a priority queue.
 *
 * KEY INTERVIEW TOPICS:
 * - Greedy algorithm with relaxation
 * - PriorityQueue (min-heap) for efficient next-vertex selection
 * - Adjacency list representation for sparse graphs
 * - Path reconstruction using parent pointers
 * - When NOT to use Dijkstra (negative weights → Bellman-Ford)
 *
 * ALGORITHM STEPS:
 * 1. Set distance to source = 0, all others = ∞
 * 2. Add source to min-heap
 * 3. While heap not empty:
 *    a. Pop vertex with smallest distance
 *    b. For each neighbor, check if path through current is shorter
 *    c. If shorter, update distance and push to heap ("relaxation")
 * 4. When target is popped, we have the shortest path
 *
 * COMPLEXITY:
 * ┌───────────────────────────────────────────────────────┐
 * │ With Binary Heap (PriorityQueue):                    │
 * │   Time:  O((V + E) log V)                            │
 * │   Space: O(V + E)                                    │
 * │                                                      │
 * │ With Fibonacci Heap (theoretical):                   │
 * │   Time:  O(V log V + E)                              │
 * │                                                      │
 * │ Adjacency Matrix (no heap):                          │
 * │   Time:  O(V²)                                       │
 * └───────────────────────────────────────────────────────┘
 *
 * INTERVIEW COMPARISON:
 * ┌─────────────┬───────────────┬─────────────────────────┐
 * │ Algorithm   │ Neg weights?  │ Time                    │
 * ├─────────────┼───────────────┼─────────────────────────┤
 * │ Dijkstra    │ ✗ No          │ O((V+E) log V)          │
 * │ Bellman-Ford│ ✓ Yes         │ O(V × E)                │
 * │ BFS         │ Unweighted    │ O(V + E)                │
 * │ Floyd-Warsh │ ✓ All pairs   │ O(V³)                   │
 * └─────────────┴───────────────┴─────────────────────────┘
 * ============================================================
 */
public class DijkstraShortestPath {

    /**
     * EDGE — Weighted directed edge
     */
    static class Edge {
        String destination;
        int weight;

        Edge(String destination, int weight) {
            this.destination = destination;
            this.weight = weight;
        }
    }

    /**
     * NODE STATE — Used in the priority queue
     * INTERVIEW: Must be comparable by distance for the min-heap
     */
    static class NodeState {
        String node;
        int distance;

        NodeState(String node, int distance) {
            this.node = node;
            this.distance = distance;
        }
    }

    // Adjacency list: node → list of (destination, weight) edges
    private Map<String, List<Edge>> graph = new HashMap<>();

    public void addVertex(String vertex) {
        graph.putIfAbsent(vertex, new ArrayList<>());
    }

    /**
     * ADD EDGE — Directed weighted edge
     * For undirected graph, add both directions
     */
    public void addEdge(String from, String to, int weight) {
        graph.computeIfAbsent(from, k -> new ArrayList<>()).add(new Edge(to, weight));
    }

    public void addUndirectedEdge(String from, String to, int weight) {
        addEdge(from, to, weight);
        addEdge(to, from, weight);
    }

    // ==================== DIJKSTRA'S ALGORITHM ====================

    /**
     * DIJKSTRA — Find shortest paths from source to all vertices
     *
     * INTERVIEW WALKTHROUGH:
     * 1. dist[] = {source: 0, all others: ∞}
     * 2. Min-heap ordered by distance
     * 3. Pop minimum, relax all neighbors
     * 4. "Relaxation": if dist[u] + weight(u,v) < dist[v]
     *    then update dist[v] and push to heap
     *
     * Key insight: Once a vertex is popped from the heap,
     * its shortest distance is FINALIZED (greedy property).
     */
    public Map<String, Integer> dijkstra(String source) {
        // Distance map: node → shortest distance from source
        Map<String, Integer> dist = new HashMap<>();
        // Parent map: for path reconstruction
        Map<String, String> parent = new HashMap<>();
        // Visited set: already finalized nodes
        Set<String> visited = new HashSet<>();

        // Initialize all distances to infinity
        for (String vertex : graph.keySet()) {
            dist.put(vertex, Integer.MAX_VALUE);
        }
        dist.put(source, 0);

        // Min-heap: poll gives vertex with smallest distance
        // INTERVIEW: PriorityQueue comparison by distance
        PriorityQueue<NodeState> minHeap = new PriorityQueue<>(
            Comparator.comparingInt(ns -> ns.distance)
        );
        minHeap.offer(new NodeState(source, 0));

        System.out.println("\n  Dijkstra from '" + source + "':");
        System.out.println("  " + "-".repeat(50));

        while (!minHeap.isEmpty()) {
            NodeState current = minHeap.poll();

            // IMPORTANT: Skip if already visited
            // INTERVIEW: This handles duplicate entries in the heap.
            // We might push a vertex multiple times with different distances.
            // The first time we pop it, it has the optimal distance.
            if (visited.contains(current.node)) continue;
            visited.add(current.node);

            System.out.printf("  Visit: %-8s  dist=%d%n", current.node, current.distance);

            // Relax all neighbors
            List<Edge> edges = graph.getOrDefault(current.node, Collections.emptyList());
            for (Edge edge : edges) {
                if (visited.contains(edge.destination)) continue;

                int newDist = current.distance + edge.weight;

                // RELAXATION: Is this path shorter?
                if (newDist < dist.getOrDefault(edge.destination, Integer.MAX_VALUE)) {
                    dist.put(edge.destination, newDist);
                    parent.put(edge.destination, current.node);
                    minHeap.offer(new NodeState(edge.destination, newDist));
                    System.out.printf("    Relax: %s → %s  (dist %d → %d via %s)%n",
                        current.node, edge.destination,
                        dist.getOrDefault(edge.destination, Integer.MAX_VALUE),
                        newDist, current.node);
                }
            }
        }

        // Store parent map for path reconstruction
        lastParentMap = parent;
        return dist;
    }

    private Map<String, String> lastParentMap = new HashMap<>();

    /**
     * RECONSTRUCT PATH — Walk parent pointers from target to source
     * INTERVIEW: Same technique used in BFS path reconstruction
     */
    public List<String> getPath(String source, String target) {
        List<String> path = new ArrayList<>();
        String current = target;
        while (current != null && !current.equals(source)) {
            path.add(current);
            current = lastParentMap.get(current);
        }
        if (current == null) return Collections.emptyList(); // Unreachable
        path.add(source);
        Collections.reverse(path);
        return path;
    }

    /**
     * FIND SHORTEST PATH — Dijkstra + path reconstruction
     * Returns both the distance and the path
     */
    public void findShortestPath(String source, String target) {
        Map<String, Integer> distances = dijkstra(source);
        int dist = distances.getOrDefault(target, Integer.MAX_VALUE);

        System.out.println("\n  ═══ Shortest Path Result ═══");
        if (dist == Integer.MAX_VALUE) {
            System.out.println("  No path from " + source + " to " + target);
        } else {
            List<String> path = getPath(source, target);
            System.out.println("  From: " + source);
            System.out.println("  To:   " + target);
            System.out.println("  Distance: " + dist);
            System.out.println("  Path: " + String.join(" → ", path));

            // Show path with edge weights
            System.out.print("  Breakdown: ");
            for (int i = 0; i < path.size() - 1; i++) {
                String from = path.get(i);
                String to = path.get(i + 1);
                int weight = getEdgeWeight(from, to);
                System.out.print(from + " —(" + weight + ")→ ");
            }
            System.out.println(path.get(path.size() - 1));
        }
    }

    private int getEdgeWeight(String from, String to) {
        for (Edge e : graph.getOrDefault(from, Collections.emptyList())) {
            if (e.destination.equals(to)) return e.weight;
        }
        return -1;
    }

    /** SHOW ALL DISTANCES — Results of last Dijkstra run */
    public void showAllDistances(String source, Map<String, Integer> distances) {
        System.out.println("\n  All distances from '" + source + "':");
        System.out.printf("  %-10s  %-10s  %s%n", "Vertex", "Distance", "Path");
        System.out.println("  " + "-".repeat(50));

        // Sort by distance
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(distances.entrySet());
        sorted.sort(Comparator.comparingInt(Map.Entry::getValue));

        for (var entry : sorted) {
            String vertex = entry.getKey();
            int dist = entry.getValue();
            List<String> path = getPath(source, vertex);
            System.out.printf("  %-10s  %-10s  %s%n",
                vertex,
                dist == Integer.MAX_VALUE ? "∞" : String.valueOf(dist),
                path.isEmpty() ? "(unreachable)" : String.join("→", path));
        }
    }

    /** SHOW GRAPH */
    public void showGraph() {
        System.out.println("\n  Graph (Adjacency List):");
        for (var entry : graph.entrySet()) {
            System.out.print("  " + entry.getKey() + " → ");
            for (Edge e : entry.getValue()) {
                System.out.print(e.destination + "(" + e.weight + ") ");
            }
            System.out.println();
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Shortest Path Finder (Dijkstra) =====\n");

        DijkstraShortestPath graph = new DijkstraShortestPath();

        // Build a city road network
        //
        //        (2)       (3)
        //   A ———————→ B ———————→ C
        //   |           |         ↑ |
        //   |(4)        |(1)  (2)| |(5)
        //   ↓           ↓       |  ↓
        //   D ———————→ E ———————  F
        //       (3)        (1)     |
        //                          |(2)
        //                          ↓
        //                          G
        //
        graph.addEdge("A", "B", 2);
        graph.addEdge("A", "D", 4);
        graph.addEdge("B", "C", 3);
        graph.addEdge("B", "E", 1);
        graph.addEdge("C", "F", 5);
        graph.addEdge("D", "E", 3);
        graph.addEdge("E", "C", 2);
        graph.addEdge("F", "G", 2);
        graph.addEdge("E", "F", 1);

        graph.showGraph();

        // Find shortest path A → G
        graph.findShortestPath("A", "G");

        // Find shortest path A → C
        graph.findShortestPath("A", "C");

        // Show all distances from A
        Map<String, Integer> distances = graph.dijkstra("A");
        graph.showAllDistances("A", distances);

        // Second example: US city distances (undirected)
        System.out.println("\n\n===== US Cities Road Network =====");
        DijkstraShortestPath cities = new DijkstraShortestPath();

        cities.addUndirectedEdge("NYC", "Boston", 215);
        cities.addUndirectedEdge("NYC", "Philadelphia", 97);
        cities.addUndirectedEdge("Philadelphia", "Washington", 140);
        cities.addUndirectedEdge("Boston", "Albany", 170);
        cities.addUndirectedEdge("Albany", "Buffalo", 290);
        cities.addUndirectedEdge("NYC", "Albany", 160);
        cities.addUndirectedEdge("Washington", "Pittsburgh", 245);
        cities.addUndirectedEdge("Pittsburgh", "Buffalo", 190);
        cities.addUndirectedEdge("Philadelphia", "Pittsburgh", 305);

        cities.showGraph();
        cities.findShortestPath("NYC", "Buffalo");
        cities.findShortestPath("Boston", "Washington");

        Map<String, Integer> cityDist = cities.dijkstra("NYC");
        cities.showAllDistances("NYC", cityDist);

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Find shortest path  2. All distances  3. Show graph  4. Add edge  5. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Source: "); String s = scanner.nextLine();
                    System.out.print("Target: "); String t = scanner.nextLine();
                    cities.findShortestPath(s, t); break;
                case 2:
                    System.out.print("Source: "); String src = scanner.nextLine();
                    Map<String, Integer> d = cities.dijkstra(src);
                    cities.showAllDistances(src, d); break;
                case 3: cities.showGraph(); break;
                case 4:
                    System.out.print("From: "); String f = scanner.nextLine();
                    System.out.print("To: "); String to = scanner.nextLine();
                    System.out.print("Weight: "); int w = scanner.nextInt(); scanner.nextLine();
                    System.out.print("Undirected? (y/n): ");
                    if (scanner.nextLine().equalsIgnoreCase("y"))
                        cities.addUndirectedEdge(f, to, w);
                    else cities.addEdge(f, to, w);
                    break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
