import java.util.*;

/**
 * ============================================================
 * SHORTEST PATH FINDER APP — Graph + Dijkstra
 * ============================================================
 *
 * CONCEPT: Find shortest paths in weighted graphs using
 * Dijkstra's algorithm. The gold standard for non-negative
 * weighted shortest path problems.
 *
 * DIJKSTRA'S ALGORITHM:
 * 1. Initialize all distances to ∞, source to 0
 * 2. Use priority queue (min-heap) ordered by distance
 * 3. Process closest unvisited node
 * 4. Relax all edges from that node
 * 5. Repeat until destination reached or queue empty
 *
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Algorithm            │ Use Case                         │
 * ├──────────────────────┼──────────────────────────────────┤
 * │ BFS                  │ Unweighted graphs                │
 * │ Dijkstra             │ Non-negative weights             │
 * │ Bellman-Ford         │ Negative weights, detect neg cycle│
 * │ Floyd-Warshall       │ All-pairs shortest paths         │
 * │ A*                   │ Heuristic-guided (maps)          │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * Time: O((V + E) log V) with binary heap
 * Space: O(V + E)
 *
 * INTERVIEW: Dijkstra FAILS with negative edges because
 * once a node is "finalized," a negative edge could later
 * provide a shorter path — violating the greedy assumption.
 * ============================================================
 */
public class ShortestPathFinder {

    static class Edge {
        int to, weight;
        String label;
        Edge(int to, int weight, String label) {
            this.to = to; this.weight = weight; this.label = label;
        }
    }

    private int vertices;
    private Map<Integer, List<Edge>> graph = new HashMap<>();
    private String[] labels;

    public ShortestPathFinder(int v, String[] labels) {
        this.vertices = v;
        this.labels = labels;
        for (int i = 0; i < v; i++) graph.put(i, new ArrayList<>());
    }

    public void addEdge(int from, int to, int weight, String label, boolean bidir) {
        graph.get(from).add(new Edge(to, weight, label));
        if (bidir) graph.get(to).add(new Edge(from, weight, label));
    }

    // ==================== DIJKSTRA ====================
    /**
     * Dijkstra's Algorithm — single-source shortest paths.
     *
     * INTERVIEW CORE CODE:
     * - Priority queue stores {node, distance}
     * - Skip stale entries (dist > known shortest)
     * - Relax neighbors: if newDist < dist[neighbor], update
     *
     * Time: O((V + E) log V)
     * Space: O(V) for dist/parent arrays
     */
    public int[] dijkstra(int source) {
        int[] dist = new int[vertices];
        int[] parent = new int[vertices];
        boolean[] visited = new boolean[vertices];

        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);
        dist[source] = 0;

        // Min-heap: {distance, node}
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
        pq.offer(new int[]{0, source});

        while (!pq.isEmpty()) {
            int[] curr = pq.poll();
            int d = curr[0], u = curr[1];

            if (visited[u]) continue;  // INTERVIEW: Skip stale entries
            visited[u] = true;

            for (Edge edge : graph.get(u)) {
                int newDist = d + edge.weight;
                if (newDist < dist[edge.to]) {   // RELAX
                    dist[edge.to] = newDist;
                    parent[edge.to] = u;
                    pq.offer(new int[]{newDist, edge.to});
                }
            }
        }
        return dist;
    }

    /**
     * Dijkstra with path reconstruction.
     */
    public List<Integer> shortestPath(int source, int dest) {
        int[] dist = new int[vertices];
        int[] parent = new int[vertices];

        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);
        dist[source] = 0;

        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
        pq.offer(new int[]{0, source});
        boolean[] visited = new boolean[vertices];

        while (!pq.isEmpty()) {
            int[] curr = pq.poll();
            int d = curr[0], u = curr[1];

            if (visited[u]) continue;
            visited[u] = true;
            if (u == dest) break; // Early termination

            for (Edge edge : graph.get(u)) {
                int newDist = d + edge.weight;
                if (newDist < dist[edge.to]) {
                    dist[edge.to] = newDist;
                    parent[edge.to] = u;
                    pq.offer(new int[]{newDist, edge.to});
                }
            }
        }

        // Reconstruct path
        if (dist[dest] == Integer.MAX_VALUE) return Collections.emptyList();

        List<Integer> path = new ArrayList<>();
        for (int v = dest; v != -1; v = parent[v]) path.add(v);
        Collections.reverse(path);
        return path;
    }

    // ==================== BELLMAN-FORD ====================
    /**
     * Bellman-Ford — handles negative weights.
     *
     * INTERVIEW: Relax ALL edges V-1 times.
     * If V-th relaxation finds shorter path → negative cycle!
     *
     * Time: O(V * E), Space: O(V)
     */
    public int[] bellmanFord(int source) {
        int[] dist = new int[vertices];
        Arrays.fill(dist, Integer.MAX_VALUE);
        dist[source] = 0;

        // Relax all edges V-1 times
        for (int i = 0; i < vertices - 1; i++) {
            for (int u = 0; u < vertices; u++) {
                if (dist[u] == Integer.MAX_VALUE) continue;
                for (Edge edge : graph.get(u)) {
                    if (dist[u] + edge.weight < dist[edge.to]) {
                        dist[edge.to] = dist[u] + edge.weight;
                    }
                }
            }
        }

        // Check for negative cycles (V-th relaxation)
        for (int u = 0; u < vertices; u++) {
            if (dist[u] == Integer.MAX_VALUE) continue;
            for (Edge edge : graph.get(u)) {
                if (dist[u] + edge.weight < dist[edge.to]) {
                    System.out.println("  ⚠ Negative cycle detected!");
                    return null;
                }
            }
        }
        return dist;
    }

    // ==================== FLOYD-WARSHALL ====================
    /**
     * Floyd-Warshall — all-pairs shortest paths.
     *
     * INTERVIEW: DP approach. Try every vertex as intermediate.
     * dist[i][j] = min(dist[i][j], dist[i][k] + dist[k][j])
     *
     * Time: O(V³), Space: O(V²)
     */
    public int[][] floydWarshall() {
        int[][] dist = new int[vertices][vertices];
        for (int[] row : dist) Arrays.fill(row, Integer.MAX_VALUE / 2);
        for (int i = 0; i < vertices; i++) dist[i][i] = 0;

        for (int u = 0; u < vertices; u++)
            for (Edge e : graph.get(u))
                dist[u][e.to] = Math.min(dist[u][e.to], e.weight);

        // DP: try each vertex k as intermediate
        for (int k = 0; k < vertices; k++)
            for (int i = 0; i < vertices; i++)
                for (int j = 0; j < vertices; j++)
                    dist[i][j] = Math.min(dist[i][j], dist[i][k] + dist[k][j]);

        return dist;
    }

    // ==================== DISPLAY ====================
    public void printGraph() {
        System.out.println("\n  Graph:");
        for (int u = 0; u < vertices; u++) {
            System.out.printf("  %s →", labels[u]);
            for (Edge e : graph.get(u))
                System.out.printf(" %s(%d)", labels[e.to], e.weight);
            System.out.println();
        }
    }

    public void printDistances(int source, int[] dist) {
        System.out.printf("\n  Shortest distances from %s:%n", labels[source]);
        for (int i = 0; i < vertices; i++) {
            System.out.printf("  → %-15s %s%n", labels[i],
                dist[i] == Integer.MAX_VALUE ? "∞" : String.valueOf(dist[i]));
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Shortest Path Finder App (Dijkstra) =====\n");

        String[] cities = {"NYC", "Boston", "DC", "Miami", "Chicago", "Denver", "LA", "Seattle"};
        ShortestPathFinder spf = new ShortestPathFinder(8, cities);

        // Road distances (simplified)
        spf.addEdge(0, 1, 215, "I-95N", true);       // NYC-Boston
        spf.addEdge(0, 2, 225, "I-95S", true);       // NYC-DC
        spf.addEdge(1, 4, 980, "I-90W", true);       // Boston-Chicago
        spf.addEdge(2, 3, 1080, "I-95S", true);      // DC-Miami
        spf.addEdge(2, 4, 700, "I-70W", true);       // DC-Chicago
        spf.addEdge(4, 5, 1000, "I-76W", true);      // Chicago-Denver
        spf.addEdge(5, 6, 1020, "I-70W", true);      // Denver-LA
        spf.addEdge(5, 7, 1320, "I-25N", true);      // Denver-Seattle
        spf.addEdge(6, 7, 1135, "I-5N", true);       // LA-Seattle

        spf.printGraph();

        // Dijkstra from NYC
        System.out.println("\n--- Dijkstra from NYC ---");
        int[] dijkDist = spf.dijkstra(0);
        spf.printDistances(0, dijkDist);

        // Shortest path NYC → LA
        System.out.println("\n--- Shortest Path: NYC → LA ---");
        List<Integer> path = spf.shortestPath(0, 6);
        System.out.print("  Path: ");
        for (int i = 0; i < path.size(); i++) {
            System.out.print(cities[path.get(i)]);
            if (i < path.size() - 1) System.out.print(" → ");
        }
        System.out.printf("%n  Distance: %d miles%n", dijkDist[6]);

        // Bellman-Ford
        System.out.println("\n--- Bellman-Ford from NYC ---");
        int[] bf = spf.bellmanFord(0);
        if (bf != null) spf.printDistances(0, bf);

        // Floyd-Warshall
        System.out.println("\n--- Floyd-Warshall (All Pairs) ---");
        int[][] fw = spf.floydWarshall();
        System.out.printf("  %-10s", "");
        for (String c : cities) System.out.printf("%8s", c);
        System.out.println();
        for (int i = 0; i < 8; i++) {
            System.out.printf("  %-10s", cities[i]);
            for (int j = 0; j < 8; j++) {
                String val = fw[i][j] >= Integer.MAX_VALUE / 2 ? "∞" : String.valueOf(fw[i][j]);
                System.out.printf("%8s", val);
            }
            System.out.println();
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Shortest path  2. All distances from city  3. Show graph  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.println("  Cities: "); for (int i = 0; i < 8; i++) System.out.printf("    %d=%s%n", i, cities[i]);
                    System.out.print("  From (0-7): "); int f = Integer.parseInt(scanner.nextLine());
                    System.out.print("  To (0-7): "); int t = Integer.parseInt(scanner.nextLine());
                    List<Integer> p = spf.shortestPath(f, t);
                    System.out.print("  Path: ");
                    for (int i = 0; i < p.size(); i++) { System.out.print(cities[p.get(i)]); if (i<p.size()-1) System.out.print(" → "); }
                    System.out.printf("%n  Distance: %d%n", spf.dijkstra(f)[t]); break;
                case 2:
                    System.out.print("  Source city (0-7): "); int s = Integer.parseInt(scanner.nextLine());
                    spf.printDistances(s, spf.dijkstra(s)); break;
                case 3: spf.printGraph(); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
