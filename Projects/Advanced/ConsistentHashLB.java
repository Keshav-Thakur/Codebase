import java.util.*;
import java.security.*;

/**
 * ============================================================
 * CONSISTENT HASHING LOAD BALANCER
 * ============================================================
 *
 * CONCEPT: Distributes requests across servers using consistent
 * hashing, minimizing redistribution when servers join/leave.
 * Supports virtual nodes, weighted distribution, and health checks.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Load Balancer":
 * ┌──────────────────────────────────────────────────────────┐
 * │ LB Strategies:                                           │
 * │ 1. Round Robin — simple rotation                        │
 * │ 2. Weighted Round Robin — capacity-based                │
 * │ 3. Least Connections — send to least busy               │
 * │ 4. IP Hash — sticky sessions                           │
 * │ 5. Consistent Hashing — minimize redistribution         │
 * │ 6. Random — simple, surprisingly effective              │
 * └──────────────────────────────────────────────────────────┘
 *
 * WHY CONSISTENT HASHING?
 * ┌──────────────────────────────────────────────────────────┐
 * │ Regular hash: key % N servers. Add/remove server →      │
 * │ almost ALL keys remap. Devastating for caches.           │
 * │                                                          │
 * │ Consistent hash: Only K/N keys remap on server change.  │
 * │ K = total keys, N = total servers.                      │
 * │                                                          │
 * │ Hash Ring:    S1                                         │
 * │             /    \       Keys map to the NEXT server     │
 * │           S4      S2    clockwise on the ring.           │
 * │             \    /                                       │
 * │               S3                                         │
 * │                                                          │
 * │ Virtual Nodes: Each server gets multiple positions on    │
 * │ the ring → more even distribution.                      │
 * └──────────────────────────────────────────────────────────┘
 *
 * COMPLEXITY:
 * ┌────────────────────────┬──────────────────────────────┐
 * │ Add server             │ O(V × log(N×V)) V=vnodes    │
 * │ Remove server          │ O(V × log(N×V))             │
 * │ Route request          │ O(log(N×V)) binary search   │
 * │ Space                  │ O(N × V)                     │
 * └────────────────────────┴──────────────────────────────┘
 * ============================================================
 */
public class ConsistentHashLB {

    // ==================== SERVER MODEL ====================

    static class Server {
        String id, address;
        int port, weight;
        boolean healthy;
        int activeConnections;
        long totalRequests;
        long totalResponseTime;
        int virtualNodes;

        Server(String id, String address, int port, int weight) {
            this.id = id; this.address = address; this.port = port;
            this.weight = weight; this.healthy = true;
            this.virtualNodes = weight * 100; // More weight = more virtual nodes
        }

        double avgResponseTime() {
            return totalRequests > 0 ? (double) totalResponseTime / totalRequests : 0;
        }
    }

    // ==================== CONSISTENT HASH RING ====================

    /**
     * HASH RING — TreeMap<hash, serverId>
     *
     * INTERVIEW: TreeMap provides O(log n) ceiling/floor operations.
     * Each server is placed at multiple points (virtual nodes).
     *
     * TreeMap.ceilingEntry(hash) → finds the next server clockwise.
     * If null (past the largest hash), wrap to first entry.
     */
    private TreeMap<Long, String> hashRing = new TreeMap<>();
    private Map<String, Server> servers = new LinkedHashMap<>();

    /** Request tracking for analytics */
    private Map<String, List<String>> requestLog = new LinkedHashMap<>();
    private int totalRequests = 0;

    // ==================== HASHING ====================

    /**
     * HASH FUNCTION — MD5 → long
     *
     * INTERVIEW: Need a uniform distribution hash function.
     * MD5/SHA are better than hashCode() for ring distribution.
     * FNV or MurmurHash used in production for speed.
     */
    private long hash(String key) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(key.getBytes());
            // Use first 8 bytes as long (unsigned via Math.abs)
            long h = 0;
            for (int i = 0; i < 8; i++) {
                h = (h << 8) | (digest[i] & 0xFF);
            }
            return Math.abs(h);
        } catch (NoSuchAlgorithmException e) {
            return Math.abs(key.hashCode());
        }
    }

    // ==================== SERVER MANAGEMENT ====================

    /**
     * ADD SERVER — Place virtual nodes on ring
     *
     * INTERVIEW: Virtual nodes solve two problems:
     * 1. Uneven distribution with few servers
     * 2. Weighted routing (heavier servers get more vnodes)
     *
     * When adding a server, only keys between the new node
     * and its predecessor are remapped → minimal disruption.
     */
    public void addServer(String id, String address, int port, int weight) {
        Server server = new Server(id, address, port, weight);
        servers.put(id, server);

        for (int i = 0; i < server.virtualNodes; i++) {
            long hashVal = hash(id + "-vnode-" + i);
            hashRing.put(hashVal, id);
        }

        System.out.printf("  [ADD] Server %s (%s:%d) weight=%d vnodes=%d%n",
            id, address, port, weight, server.virtualNodes);
    }

    /**
     * REMOVE SERVER — Remove all virtual nodes from ring
     *
     * INTERVIEW: Only keys mapped to this server are remapped
     * to the next server clockwise → K/N keys move.
     */
    public void removeServer(String id) {
        Server server = servers.remove(id);
        if (server == null) return;

        // Remove all virtual nodes
        hashRing.entrySet().removeIf(entry -> entry.getValue().equals(id));
        System.out.printf("  [REMOVE] Server %s removed. %d virtual nodes cleared.%n",
            id, server.virtualNodes);
    }

    /**
     * HEALTH CHECK — Mark server as unhealthy
     * Unhealthy servers are skipped during routing.
     */
    public void setHealth(String serverId, boolean healthy) {
        Server server = servers.get(serverId);
        if (server != null) {
            server.healthy = healthy;
            System.out.printf("  [HEALTH] Server %s is now %s%n",
                serverId, healthy ? "HEALTHY" : "UNHEALTHY");
        }
    }

    // ==================== REQUEST ROUTING ====================

    /**
     * ROUTE REQUEST — Find server on hash ring
     *
     * INTERVIEW: Algorithm:
     * 1. Hash the request key (user ID, session ID, URL, etc.)
     * 2. Find the first ring position ≥ hash (clockwise lookup)
     * 3. If key goes past the max ring position, wrap to first
     * 4. Skip unhealthy servers
     *
     * This ensures the same key always maps to the same server
     * (sticky sessions / cache consistency).
     */
    public String routeRequest(String key) {
        if (hashRing.isEmpty()) return null;
        totalRequests++;

        long hashVal = hash(key);

        // Find the next server clockwise
        Map.Entry<Long, String> entry = hashRing.ceilingEntry(hashVal);
        if (entry == null) entry = hashRing.firstEntry(); // Wrap around

        String serverId = entry.getValue();
        Server server = servers.get(serverId);

        // Skip unhealthy servers
        int attempts = 0;
        while (server != null && !server.healthy && attempts < hashRing.size()) {
            entry = hashRing.higherEntry(entry.getKey());
            if (entry == null) entry = hashRing.firstEntry();
            serverId = entry.getValue();
            server = servers.get(serverId);
            attempts++;
        }

        if (server == null || !server.healthy) return null;

        // Update stats
        server.activeConnections++;
        server.totalRequests++;
        long responseTime = 10 + new Random(key.hashCode()).nextInt(90);
        server.totalResponseTime += responseTime;

        requestLog.computeIfAbsent(serverId, k -> new ArrayList<>()).add(key);

        return serverId;
    }

    /** Complete request (reduce active connections) */
    public void completeRequest(String serverId) {
        Server server = servers.get(serverId);
        if (server != null && server.activeConnections > 0) server.activeConnections--;
    }

    // ==================== KEY MIGRATION ====================

    /**
     * CALCULATE KEY MIGRATION — What moves when server is added/removed
     *
     * INTERVIEW: This demonstrates the key advantage of consistent hashing.
     * When adding a server, only ~K/N keys need to move.
     * Compare to modular hash: almost ALL keys would move.
     */
    public Map<String, String> simulateKeyMigration(String[] keys, String newServerId) {
        Map<String, String> before = new LinkedHashMap<>();
        for (String key : keys) before.put(key, routeRequest(key));

        // Temporarily add server
        addServer(newServerId, "new-host", 8080, 1);

        Map<String, String> migrations = new LinkedHashMap<>();
        for (String key : keys) {
            String newServer = getServerForKey(key);
            if (!before.get(key).equals(newServer)) {
                migrations.put(key, before.get(key) + " → " + newServer);
            }
        }

        removeServer(newServerId); // Undo
        return migrations;
    }

    /** Get server for key without updating stats */
    private String getServerForKey(String key) {
        long hashVal = hash(key);
        Map.Entry<Long, String> entry = hashRing.ceilingEntry(hashVal);
        if (entry == null) entry = hashRing.firstEntry();
        return entry.getValue();
    }

    // ==================== OTHER LB STRATEGIES ====================

    private int roundRobinIndex = 0;

    /** ROUND ROBIN — Simple rotation */
    public String routeRoundRobin() {
        List<Server> healthy = new ArrayList<>();
        for (Server s : servers.values()) if (s.healthy) healthy.add(s);
        if (healthy.isEmpty()) return null;

        Server s = healthy.get(roundRobinIndex % healthy.size());
        roundRobinIndex++;
        s.totalRequests++;
        return s.id;
    }

    /** LEAST CONNECTIONS — Route to least loaded */
    public String routeLeastConnections() {
        Server best = null;
        for (Server s : servers.values()) {
            if (s.healthy && (best == null || s.activeConnections < best.activeConnections)) {
                best = s;
            }
        }
        if (best != null) best.totalRequests++;
        return best != null ? best.id : null;
    }

    // ==================== DISPLAY ====================

    public void showRingDistribution() {
        System.out.println("\n  Hash Ring Distribution:");
        Map<String, Integer> vnodeCounts = new LinkedHashMap<>();
        for (String serverId : hashRing.values()) {
            vnodeCounts.merge(serverId, 1, Integer::sum);
        }
        int totalVnodes = hashRing.size();
        for (var entry : vnodeCounts.entrySet()) {
            int count = entry.getValue();
            double pct = (double) count / totalVnodes * 100;
            int barLen = (int) (pct / 2);
            System.out.printf("  %-10s: %s %-4d vnodes (%.1f%%)%n",
                entry.getKey(), "█".repeat(barLen), count, pct);
        }
    }

    public void showRequestDistribution() {
        System.out.println("\n  Request Distribution:");
        for (Server s : servers.values()) {
            double pct = totalRequests > 0 ? (double) s.totalRequests / totalRequests * 100 : 0;
            int barLen = (int) (pct / 2);
            System.out.printf("  %-10s %s %s %-6d (%.1f%%) avg=%.1fms %s%n",
                s.id, s.healthy ? "●" : "○",
                "█".repeat(Math.max(1, barLen)), s.totalRequests, pct,
                s.avgResponseTime(), s.healthy ? "" : "[UNHEALTHY]");
        }
    }

    public void showStats() {
        System.out.println("\n  ╔═══════════════════════════════════════╗");
        System.out.println("  ║    Load Balancer Dashboard            ║");
        System.out.println("  ╠═══════════════════════════════════════╣");
        System.out.printf("  ║  Servers:          %-18d ║%n", servers.size());
        System.out.printf("  ║  Healthy:          %-18d ║%n", servers.values().stream().filter(s -> s.healthy).count());
        System.out.printf("  ║  Ring nodes:       %-18d ║%n", hashRing.size());
        System.out.printf("  ║  Total requests:   %-18d ║%n", totalRequests);
        System.out.println("  ╚═══════════════════════════════════════╝");
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Consistent Hashing Load Balancer =====\n");

        ConsistentHashLB lb = new ConsistentHashLB();

        // Add servers with different weights
        lb.addServer("web-1", "192.168.1.1", 8080, 3); // High capacity
        lb.addServer("web-2", "192.168.1.2", 8080, 2); // Medium
        lb.addServer("web-3", "192.168.1.3", 8080, 2); // Medium
        lb.addServer("web-4", "192.168.1.4", 8080, 1); // Low

        lb.showRingDistribution();

        // Route requests
        System.out.println("\n--- Routing 100 requests ---");
        Random rand = new Random(42);
        for (int i = 0; i < 100; i++) {
            String key = "user-" + rand.nextInt(50);
            String server = lb.routeRequest(key);
            lb.completeRequest(server);
        }
        lb.showRequestDistribution();

        // Test sticky sessions
        System.out.println("\n--- Sticky Session Test ---");
        String testKey = "session-abc-123";
        String server1 = lb.routeRequest(testKey);
        String server2 = lb.routeRequest(testKey);
        String server3 = lb.routeRequest(testKey);
        System.out.printf("  Key '%s' → always routes to: %s, %s, %s (consistent!)%n",
            testKey, server1, server2, server3);

        // Server failure
        System.out.println("\n--- Server Failure ---");
        lb.setHealth("web-2", false);
        for (int i = 0; i < 20; i++) {
            lb.routeRequest("failover-test-" + i);
        }
        lb.showRequestDistribution();

        // Add new server — show minimal redistribution
        System.out.println("\n--- Adding Server (Minimal Redistribution) ---");
        String[] testKeys = new String[20];
        for (int i = 0; i < 20; i++) testKeys[i] = "key-" + i;

        System.out.println("  Before adding web-5:");
        for (String k : testKeys) System.out.printf("    %s → %s%n", k, lb.getServerForKey(k));

        lb.addServer("web-5", "192.168.1.5", 8080, 2);
        System.out.println("  After adding web-5:");
        int changed = 0;
        for (String k : testKeys) {
            String s = lb.getServerForKey(k);
            System.out.printf("    %s → %s%n", k, s);
        }

        lb.showStats();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Route request  2. Add server  3. Remove  4. Health  5. Stats  6. Ring  7. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Key: "); String k = scanner.nextLine();
                    System.out.println("  → " + lb.routeRequest(k)); break;
                case 2:
                    System.out.print("Server ID: "); String sid = scanner.nextLine();
                    System.out.print("Weight (1-5): "); int w = scanner.nextInt(); scanner.nextLine();
                    lb.addServer(sid, "host", 8080, w); break;
                case 3: System.out.print("Server ID: "); lb.removeServer(scanner.nextLine()); break;
                case 4: System.out.print("Server ID: "); String hid = scanner.nextLine();
                    System.out.print("Healthy (true/false): ");
                    lb.setHealth(hid, scanner.nextBoolean()); scanner.nextLine(); break;
                case 5: lb.showStats(); lb.showRequestDistribution(); break;
                case 6: lb.showRingDistribution(); break;
                case 7: running = false; break;
            }
        }
        scanner.close();
    }
}
