import java.util.*;

/**
 * ============================================================
 * NETWORK DELAY SIMULATOR — Graph + Priority Queue (Dijkstra)
 * ============================================================
 *
 * CONCEPT: LeetCode 743 — Network Delay Time. Given a network
 * of N nodes and directed weighted edges (signal travel times),
 * find how long it takes for ALL nodes to receive a signal sent
 * from a source node. Answer = max of all shortest paths.
 *
 * This directly models real network latency simulation:
 * packet propagation, broadcast delay, replication lag.
 *
 * APPROACH:
 *   1. Run Dijkstra from source
 *   2. Answer = max(dist[i]) for all reachable nodes
 *   3. If any node unreachable → return -1
 *
 * Time: O((V + E) log V)
 * Space: O(V + E)
 *
 * INTERVIEW VARIATIONS:
 * - Network delay time (this problem)
 * - Cheapest flight within K stops (modified Dijkstra/BFS)
 * - Minimum cost to connect all nodes (MST - Prim/Kruskal)
 * - Critical connections (bridges/articulation points)
 * ============================================================
 */
public class NetworkDelaySimulator {

    static class Network {
        int nodes;
        Map<Integer, List<int[]>> adj = new HashMap<>(); // node → [{to, weight}]
        String[] nodeLabels;

        Network(int n, String[] labels) {
            this.nodes = n;
            this.nodeLabels = labels;
            for (int i = 1; i <= n; i++) adj.put(i, new ArrayList<>());
        }

        void addLink(int from, int to, int latencyMs) {
            adj.get(from).add(new int[]{to, latencyMs});
        }

        void addBidirectional(int from, int to, int latencyMs) {
            addLink(from, to, latencyMs);
            addLink(to, from, latencyMs);
        }
    }

    // ==================== NETWORK DELAY TIME ====================
    /**
     * LeetCode 743: How long until all nodes receive signal?
     *
     * INTERVIEW: Run Dijkstra → max of all shortest distances.
     *
     * Time: O((V + E) log V)
     */
    public static int networkDelayTime(Network net, int source) {
        int[] dist = dijkstra(net, source);

        int maxDelay = 0;
        for (int i = 1; i <= net.nodes; i++) {
            if (dist[i] == Integer.MAX_VALUE) return -1; // Unreachable node
            maxDelay = Math.max(maxDelay, dist[i]);
        }
        return maxDelay;
    }

    /**
     * Dijkstra — returns shortest distance from source to all nodes.
     */
    public static int[] dijkstra(Network net, int source) {
        int[] dist = new int[net.nodes + 1];
        Arrays.fill(dist, Integer.MAX_VALUE);
        dist[source] = 0;

        boolean[] visited = new boolean[net.nodes + 1];
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
        pq.offer(new int[]{source, 0});

        while (!pq.isEmpty()) {
            int[] curr = pq.poll();
            int node = curr[0], d = curr[1];

            if (visited[node]) continue;
            visited[node] = true;

            for (int[] edge : net.adj.getOrDefault(node, Collections.emptyList())) {
                int next = edge[0], weight = edge[1];
                if (d + weight < dist[next]) {
                    dist[next] = d + weight;
                    pq.offer(new int[]{next, dist[next]});
                }
            }
        }
        return dist;
    }

    // ==================== CHEAPEST FLIGHT WITHIN K STOPS ====================
    /**
     * LeetCode 787: Modified Dijkstra/BFS with stop limit.
     *
     * INTERVIEW: Can't use standard Dijkstra (greedy doesn't work
     * when we have constraints on number of edges). Use modified BFS.
     *
     * Time: O(V * K)
     */
    public static int cheapestFlight(Network net, int src, int dst, int maxStops) {
        int[] dist = new int[net.nodes + 1];
        Arrays.fill(dist, Integer.MAX_VALUE);
        dist[src] = 0;

        // BFS level by level (each level = one stop)
        for (int stop = 0; stop <= maxStops; stop++) {
            int[] temp = Arrays.copyOf(dist, dist.length); // Snapshot to avoid using newly updated values
            for (int u = 1; u <= net.nodes; u++) {
                if (dist[u] == Integer.MAX_VALUE) continue;
                for (int[] edge : net.adj.getOrDefault(u, Collections.emptyList())) {
                    int v = edge[0], w = edge[1];
                    temp[v] = Math.min(temp[v], dist[u] + w);
                }
            }
            dist = temp;
        }
        return dist[dst] == Integer.MAX_VALUE ? -1 : dist[dst];
    }

    // ==================== MINIMUM SPANNING TREE (Prim's) ====================
    /**
     * Prim's MST — minimum cost to connect all nodes.
     *
     * INTERVIEW: Greedy algorithm using priority queue.
     * Similar to Dijkstra but tracks edge weight, not path weight.
     *
     * Time: O(E log V)
     */
    public static int primMST(Network net) {
        boolean[] inMST = new boolean[net.nodes + 1];
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
        pq.offer(new int[]{1, 0}); // Start from node 1

        int totalCost = 0, edgesUsed = 0;

        while (!pq.isEmpty() && edgesUsed < net.nodes) {
            int[] curr = pq.poll();
            int node = curr[0], cost = curr[1];

            if (inMST[node]) continue;
            inMST[node] = true;
            totalCost += cost;
            edgesUsed++;

            for (int[] edge : net.adj.getOrDefault(node, Collections.emptyList())) {
                if (!inMST[edge[0]]) {
                    pq.offer(new int[]{edge[0], edge[1]});
                }
            }
        }
        return edgesUsed == net.nodes ? totalCost : -1;
    }

    // ==================== SIGNAL PROPAGATION VISUALIZATION ====================
    /**
     * Simulate signal propagation step by step.
     */
    public static void simulateSignal(Network net, int source) {
        int[] dist = dijkstra(net, source);

        // Group by distance for level-by-level propagation
        TreeMap<Integer, List<Integer>> byTime = new TreeMap<>();
        for (int i = 1; i <= net.nodes; i++) {
            if (dist[i] < Integer.MAX_VALUE) {
                byTime.computeIfAbsent(dist[i], k -> new ArrayList<>()).add(i);
            }
        }

        System.out.printf("  Signal from %s (node %d):%n", net.nodeLabels[source - 1], source);
        for (Map.Entry<Integer, List<Integer>> entry : byTime.entrySet()) {
            System.out.printf("  t=%3dms: ", entry.getKey());
            for (int node : entry.getValue()) {
                System.out.printf("%s ", net.nodeLabels[node - 1]);
            }
            System.out.println();
        }

        int total = networkDelayTime(net, source);
        System.out.printf("  All nodes reached in: %dms%n", total);
    }

    // ==================== DISPLAY ====================
    public static void printNetwork(Network net) {
        System.out.println("\n  Network Topology:");
        for (int u = 1; u <= net.nodes; u++) {
            System.out.printf("  %s →", net.nodeLabels[u - 1]);
            for (int[] edge : net.adj.get(u))
                System.out.printf(" %s(%dms)", net.nodeLabels[edge[0] - 1], edge[1]);
            System.out.println();
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Network Delay Simulator (Dijkstra + PQ) =====\n");

        String[] servers = {"WebServer", "AppServer", "Database", "Cache", "MessageQ", "CDN", "AuthService"};
        Network net = new Network(7, servers);

        // Network links with latencies (ms)
        net.addLink(1, 2, 10);  // Web → App
        net.addLink(1, 6, 5);   // Web → CDN
        net.addLink(2, 3, 20);  // App → DB
        net.addLink(2, 4, 3);   // App → Cache
        net.addLink(2, 5, 15);  // App → MQ
        net.addLink(2, 7, 8);   // App → Auth
        net.addLink(3, 4, 12);  // DB → Cache (replication)
        net.addLink(5, 3, 10);  // MQ → DB (async writes)
        net.addLink(6, 2, 7);   // CDN → App
        net.addLink(7, 3, 18);  // Auth → DB

        printNetwork(net);

        // Network delay from WebServer
        System.out.println("\n--- Signal Propagation from WebServer ---");
        simulateSignal(net, 1);

        // All shortest distances
        System.out.println("\n--- Latency Table (from WebServer) ---");
        int[] dist = dijkstra(net, 1);
        for (int i = 1; i <= 7; i++) {
            String d = dist[i] == Integer.MAX_VALUE ? "unreachable" : dist[i] + "ms";
            System.out.printf("  %-15s %s%n", servers[i - 1], d);
        }

        // MST (need bidirectional for MST)
        System.out.println("\n--- MST (Bidirectional Network) ---");
        Network mstNet = new Network(7, servers);
        mstNet.addBidirectional(1, 2, 10);
        mstNet.addBidirectional(1, 6, 5);
        mstNet.addBidirectional(2, 3, 20);
        mstNet.addBidirectional(2, 4, 3);
        mstNet.addBidirectional(2, 5, 15);
        mstNet.addBidirectional(2, 7, 8);
        mstNet.addBidirectional(3, 4, 12);
        int mstCost = primMST(mstNet);
        System.out.printf("  Minimum cost to connect all: %dms total latency%n", mstCost);

        // Cheapest flight variant
        System.out.println("\n--- Cheapest Path with K Stops ---");
        System.out.printf("  WebServer → Database (max 1 stop): %dms%n", cheapestFlight(net, 1, 3, 1));
        System.out.printf("  WebServer → Database (max 2 stops): %dms%n", cheapestFlight(net, 1, 3, 2));
        System.out.printf("  WebServer → Database (unlimited): %dms%n", cheapestFlight(net, 1, 3, 7));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Propagation from node  2. Latency between nodes  3. Show network  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Source (1-7): "); int s = Integer.parseInt(scanner.nextLine());
                    simulateSignal(net, s); break;
                case 2:
                    System.out.print("  From (1-7): "); int f = Integer.parseInt(scanner.nextLine());
                    System.out.print("  To (1-7): "); int t = Integer.parseInt(scanner.nextLine());
                    int d2 = dijkstra(net, f)[t];
                    System.out.printf("  %s → %s: %s%n", servers[f-1], servers[t-1],
                        d2 == Integer.MAX_VALUE ? "unreachable" : d2 + "ms"); break;
                case 3: printNetwork(net); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
