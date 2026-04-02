import java.util.*;

/**
 * ============================================================
 * GRAPH CYCLE DETECTION TOOL — Graph + DFS
 * ============================================================
 *
 * CONCEPT: Detect cycles in both directed and undirected graphs.
 * Fundamental for dependency resolution, deadlock detection,
 * topological sorting validation.
 *
 * DIRECTED GRAPH — 3-color DFS:
 * ┌─────────┬─────────────────────────────────────────────────┐
 * │ WHITE   │ Not visited                                     │
 * │ GRAY    │ In current DFS path (being processed)           │
 * │ BLACK   │ Fully processed (all descendants explored)      │
 * └─────────┴─────────────────────────────────────────────────┘
 * CYCLE exists iff we reach a GRAY node from GRAY node.
 *
 * UNDIRECTED GRAPH:
 * Cycle exists iff we visit an already-visited node that is
 * NOT the parent of the current node.
 *
 * ALTERNATIVE METHODS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ DFS (3-color)        │ O(V+E), works for directed      │
 * │ DFS (parent track)   │ O(V+E), works for undirected    │
 * │ Union-Find           │ O(V*α(V)), undirected only      │
 * │ Kahn's (BFS topo)    │ O(V+E), directed: cycle if leftover│
 * └──────────────────────┴──────────────────────────────────┘
 *
 * INTERVIEW APPLICATIONS:
 * - Deadlock detection in OS (resource allocation graph)
 * - Detecting circular dependencies (build systems)
 * - Validating DAGs for topological sort
 * ============================================================
 */
public class GraphCycleDetection {

    // ==================== GRAPH REPRESENTATION ====================
    static class Graph {
        int vertices;
        Map<Integer, List<Integer>> adjacency = new HashMap<>();
        boolean directed;

        Graph(int v, boolean directed) {
            this.vertices = v;
            this.directed = directed;
            for (int i = 0; i < v; i++) adjacency.put(i, new ArrayList<>());
        }

        void addEdge(int from, int to) {
            adjacency.get(from).add(to);
            if (!directed) adjacency.get(to).add(from);
        }
    }

    // ==================== DIRECTED GRAPH: 3-COLOR DFS ====================
    /**
     * Detect cycle in DIRECTED graph using 3-color (WHITE/GRAY/BLACK) DFS.
     *
     * INTERVIEW KEY INSIGHT:
     * - WHITE (0) = unvisited
     * - GRAY (1) = in current DFS stack (ancestor in current path)
     * - BLACK (2) = fully explored
     *
     * If DFS encounters a GRAY node → back edge → CYCLE!
     *
     * Time: O(V + E)
     * Space: O(V) for color array + recursion stack
     */
    public static boolean hasCycleDirected(Graph g) {
        int[] color = new int[g.vertices]; // 0=WHITE, 1=GRAY, 2=BLACK
        List<int[]> cycleEdge = new ArrayList<>(); // Store cycle back-edge

        for (int v = 0; v < g.vertices; v++) {
            if (color[v] == 0) { // WHITE
                if (dfsDirected(g, v, color, cycleEdge)) {
                    System.out.printf("  Cycle detected! Back edge: %d → %d%n",
                        cycleEdge.get(0)[0], cycleEdge.get(0)[1]);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean dfsDirected(Graph g, int u, int[] color, List<int[]> cycleEdge) {
        color[u] = 1; // Mark GRAY (entering DFS)

        for (int v : g.adjacency.get(u)) {
            if (color[v] == 1) {
                // GRAY → GRAY: Back edge found → CYCLE!
                cycleEdge.add(new int[]{u, v});
                return true;
            }
            if (color[v] == 0) { // WHITE: not visited
                if (dfsDirected(g, v, color, cycleEdge)) return true;
            }
            // BLACK: already fully explored, skip (no cycle through this)
        }

        color[u] = 2; // Mark BLACK (fully explored)
        return false;
    }

    // ==================== DIRECTED: FIND THE CYCLE PATH ====================
    /**
     * Not just detect, but RETURN the actual cycle path.
     * Very useful for debugging circular dependencies.
     */
    public static List<Integer> findCycleDirected(Graph g) {
        int[] color = new int[g.vertices];
        int[] parent = new int[g.vertices];
        Arrays.fill(parent, -1);

        for (int v = 0; v < g.vertices; v++) {
            if (color[v] == 0) {
                List<Integer> cycle = new ArrayList<>();
                if (dfsWithPath(g, v, color, parent, cycle)) return cycle;
            }
        }
        return Collections.emptyList();
    }

    private static boolean dfsWithPath(Graph g, int u, int[] color, int[] parent, List<Integer> cycle) {
        color[u] = 1;
        for (int v : g.adjacency.get(u)) {
            if (color[v] == 1) {
                // Trace back the cycle
                cycle.add(v);
                int cur = u;
                while (cur != v) { cycle.add(cur); cur = parent[cur]; }
                cycle.add(v);
                Collections.reverse(cycle);
                return true;
            }
            if (color[v] == 0) {
                parent[v] = u;
                if (dfsWithPath(g, v, color, parent, cycle)) return true;
            }
        }
        color[u] = 2;
        return false;
    }

    // ==================== UNDIRECTED GRAPH: DFS ====================
    /**
     * Detect cycle in UNDIRECTED graph.
     *
     * INTERVIEW TRICK: Track parent to avoid false positives.
     * In undirected graph, edge u-v creates both u→v and v→u.
     * If we visit node v from u, seeing u again from v is NOT a cycle.
     * Cycle = visiting already-visited node that is NOT parent.
     *
     * Time: O(V + E)
     */
    public static boolean hasCycleUndirected(Graph g) {
        boolean[] visited = new boolean[g.vertices];

        for (int v = 0; v < g.vertices; v++) {
            if (!visited[v]) {
                if (dfsUndirected(g, v, -1, visited)) return true;
            }
        }
        return false;
    }

    private static boolean dfsUndirected(Graph g, int u, int parent, boolean[] visited) {
        visited[u] = true;

        for (int v : g.adjacency.get(u)) {
            if (!visited[v]) {
                if (dfsUndirected(g, v, u, visited)) return true;
            } else if (v != parent) {
                // Visited node that's not our parent → CYCLE!
                System.out.printf("  Cycle detected! Edge %d - %d (node %d already visited)%n", u, v, v);
                return true;
            }
        }
        return false;
    }

    // ==================== UNION-FIND (Undirected) ====================
    /**
     * Union-Find cycle detection for undirected graphs.
     *
     * INTERVIEW: If two vertices of an edge are already in the
     * same set → adding this edge creates a cycle.
     *
     * Time: O(E * α(V)) ≈ O(E) with path compression + union by rank
     */
    static int[] parentUF, rankUF;

    public static boolean hasCycleUnionFind(int vertices, int[][] edges) {
        parentUF = new int[vertices];
        rankUF = new int[vertices];
        for (int i = 0; i < vertices; i++) parentUF[i] = i;

        for (int[] edge : edges) {
            int rootA = find(edge[0]);
            int rootB = find(edge[1]);
            if (rootA == rootB) {
                System.out.printf("  Cycle detected by Union-Find! Edge %d - %d%n", edge[0], edge[1]);
                return true;
            }
            union(rootA, rootB);
        }
        return false;
    }

    private static int find(int x) {
        if (parentUF[x] != x) parentUF[x] = find(parentUF[x]); // Path compression
        return parentUF[x];
    }

    private static void union(int a, int b) {
        if (rankUF[a] < rankUF[b]) { int t = a; a = b; b = t; }
        parentUF[b] = a;
        if (rankUF[a] == rankUF[b]) rankUF[a]++;
    }

    // ==================== KAHN'S BFS (Directed) ====================
    /**
     * Kahn's algorithm: If topological sort doesn't include all vertices → CYCLE.
     *
     * INTERVIEW: Alternative to DFS. Based on in-degree counting.
     * Process nodes with in-degree 0. If processed < total → cycle.
     */
    public static boolean hasCycleKahns(Graph g) {
        int[] inDegree = new int[g.vertices];
        for (int u = 0; u < g.vertices; u++)
            for (int v : g.adjacency.get(u)) inDegree[v]++;

        Queue<Integer> queue = new LinkedList<>();
        for (int v = 0; v < g.vertices; v++)
            if (inDegree[v] == 0) queue.add(v);

        int processed = 0;
        while (!queue.isEmpty()) {
            int u = queue.poll();
            processed++;
            for (int v : g.adjacency.get(u)) {
                if (--inDegree[v] == 0) queue.add(v);
            }
        }

        boolean hasCycle = processed < g.vertices;
        if (hasCycle) System.out.printf("  Kahn's: Processed %d/%d vertices → CYCLE%n", processed, g.vertices);
        return hasCycle;
    }

    // ==================== DISPLAY ====================
    public static void printGraph(Graph g) {
        System.out.printf("\n  %s Graph (%d vertices):%n",
            g.directed ? "Directed" : "Undirected", g.vertices);
        for (int u = 0; u < g.vertices; u++) {
            System.out.printf("  %d → %s%n", u, g.adjacency.get(u));
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Graph Cycle Detection Tool (DFS) =====\n");

        // --- Directed graph WITH cycle ---
        System.out.println("--- Directed Graph (with cycle) ---");
        Graph dg1 = new Graph(4, true);
        dg1.addEdge(0, 1); dg1.addEdge(1, 2); dg1.addEdge(2, 3); dg1.addEdge(3, 1); // 1→2→3→1
        printGraph(dg1);
        System.out.println("  Has cycle (3-color DFS)? " + hasCycleDirected(dg1));
        System.out.println("  Cycle path: " + findCycleDirected(dg1));
        System.out.println("  Has cycle (Kahn's)? " + hasCycleKahns(dg1));

        // --- Directed graph WITHOUT cycle (DAG) ---
        System.out.println("\n--- Directed Graph (DAG, no cycle) ---");
        Graph dg2 = new Graph(4, true);
        dg2.addEdge(0, 1); dg2.addEdge(0, 2); dg2.addEdge(1, 3); dg2.addEdge(2, 3);
        printGraph(dg2);
        System.out.println("  Has cycle (3-color DFS)? " + hasCycleDirected(dg2));
        System.out.println("  Has cycle (Kahn's)? " + hasCycleKahns(dg2));

        // --- Undirected graph WITH cycle ---
        System.out.println("\n--- Undirected Graph (with cycle) ---");
        Graph ug1 = new Graph(5, false);
        ug1.addEdge(0, 1); ug1.addEdge(1, 2); ug1.addEdge(2, 0); ug1.addEdge(2, 3); ug1.addEdge(3, 4);
        printGraph(ug1);
        System.out.println("  Has cycle (DFS)? " + hasCycleUndirected(ug1));
        System.out.println("  Has cycle (Union-Find)? " +
            hasCycleUnionFind(5, new int[][]{{0,1},{1,2},{2,0},{2,3},{3,4}}));

        // --- Undirected graph WITHOUT cycle (Tree) ---
        System.out.println("\n--- Undirected Graph (Tree, no cycle) ---");
        Graph ug2 = new Graph(4, false);
        ug2.addEdge(0, 1); ug2.addEdge(1, 2); ug2.addEdge(1, 3);
        printGraph(ug2);
        System.out.println("  Has cycle (DFS)? " + hasCycleUndirected(ug2));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Build directed graph  2. Build undirected graph  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            if (c == 3) { running = false; continue; }
            boolean directed = (c == 1);
            System.out.print("  Vertices: "); int v = scanner.nextInt();
            System.out.print("  Edges: "); int e = scanner.nextInt();
            Graph g = new Graph(v, directed);
            System.out.println("  Enter edges (from to):");
            for (int i = 0; i < e; i++) { g.addEdge(scanner.nextInt(), scanner.nextInt()); }
            printGraph(g);
            if (directed) {
                System.out.println("  Has cycle? " + hasCycleDirected(g));
                System.out.println("  Cycle: " + findCycleDirected(g));
            } else {
                System.out.println("  Has cycle? " + hasCycleUndirected(g));
            }
        }
        scanner.close();
    }
}
