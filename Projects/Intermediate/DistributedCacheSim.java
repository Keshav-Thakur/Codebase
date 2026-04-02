import java.util.*;

/**
 * ============================================================
 * DISTRIBUTED CACHE SIMULATION
 * ============================================================
 *
 * CONCEPT: Simulates a distributed caching system with multiple
 * cache nodes, consistent hashing for key distribution, and
 * replication. Core concept in system design interviews.
 *
 * KEY INTERVIEW TOPICS:
 * - Consistent Hashing: distribute keys across nodes evenly
 * - Virtual nodes: solve hotspot/imbalance problem
 * - Replication: data redundancy across nodes
 * - Cache-aside pattern: check cache → miss → load from DB
 * - Write-through vs Write-behind caching strategies
 *
 * WHY CONSISTENT HASHING?
 * ┌───────────────────────────────────────────────────────┐
 * │ Problem with modular hashing (key % N):              │
 * │ If you add/remove a server, MOST keys get remapped!  │
 * │                                                      │
 * │ Consistent hashing: only K/N keys move when a node   │
 * │ is added or removed (K = keys, N = nodes).           │
 * │                                                      │
 * │ Ring topology: hash both keys and nodes onto a ring.  │
 * │ A key maps to the first node clockwise from it.      │
 * └───────────────────────────────────────────────────────┘
 *
 * COMPLEXITY:
 * ┌──────────────────────┬──────────────────────┐
 * │ Operation            │ Time                 │
 * ├──────────────────────┼──────────────────────┤
 * │ Get/Put              │ O(log N) per node    │
 * │ Find node (hash ring)│ O(log V) V=vnodes   │
 * │ Add/Remove node      │ O(K/N) key migration │
 * │ Replication          │ O(R) R=replica count │
 * └──────────────────────┴──────────────────────┘
 * ============================================================
 */
public class DistributedCacheSim {

    // ==================== CACHE NODE ====================

    /**
     * CACHE NODE — Single cache server with LRU eviction
     * Each node is essentially a mini LRU cache.
     */
    static class CacheNode {
        String nodeId;
        int capacity;
        Map<String, String> data;    // key → value
        Map<String, Long> accessTime; // key → last access time
        int hits = 0, misses = 0;

        CacheNode(String nodeId, int capacity) {
            this.nodeId = nodeId;
            this.capacity = capacity;
            this.data = new LinkedHashMap<>(capacity, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    // INTERVIEW: LinkedHashMap with accessOrder=true
                    // auto-evicts LRU entry when over capacity
                    return size() > capacity;
                }
            };
            this.accessTime = new HashMap<>();
        }

        String get(String key) {
            if (data.containsKey(key)) {
                hits++;
                accessTime.put(key, System.nanoTime());
                return data.get(key);
            }
            misses++;
            return null;
        }

        void put(String key, String value) {
            data.put(key, value);
            accessTime.put(key, System.nanoTime());
        }

        void remove(String key) {
            data.remove(key);
            accessTime.remove(key);
        }

        double hitRate() {
            int total = hits + misses;
            return total == 0 ? 0 : (double) hits / total * 100;
        }

        @Override
        public String toString() {
            return String.format("Node[%s] %d/%d keys, %.1f%% hit rate",
                nodeId, data.size(), capacity, hitRate());
        }
    }

    // ==================== CONSISTENT HASH RING ====================

    /**
     * CONSISTENT HASH RING
     * INTERVIEW: This is THE data structure for distributed caching.
     *
     * How it works:
     * 1. Hash ring = TreeMap<hashValue, nodeId>
     * 2. Each physical node gets V virtual nodes on the ring
     * 3. To find which node owns a key:
     *    - Hash the key
     *    - Find the next clockwise node: ceilingKey(hash)
     *    - If no ceiling, wrap around to first node
     *
     * Virtual nodes solve the imbalance problem: without them,
     * nodes might own unequal portions of the ring.
     */
    private TreeMap<Integer, String> hashRing = new TreeMap<>();
    private Map<String, CacheNode> nodes = new HashMap<>();
    private int virtualNodeCount = 150; // Virtual nodes per physical node
    private int replicaCount = 2;       // How many nodes store each key

    // Simulated "database" for cache misses
    private Map<String, String> database = new HashMap<>();

    /**
     * HASH FUNCTION — Simple but deterministic
     * INTERVIEW: Real systems use MurmurHash, xxHash, or MD5.
     * Must be deterministic and uniformly distributed.
     */
    private int hash(String key) {
        int h = key.hashCode();
        // Spread bits to reduce clustering
        h ^= (h >>> 16);
        return h & 0x7FFFFFFF; // Ensure positive
    }

    // ==================== NODE MANAGEMENT ====================

    /**
     * ADD NODE — Place virtual nodes on the hash ring
     * INTERVIEW: When adding a node, only keys in the new node's
     * range need to be migrated (from the next clockwise node).
     */
    public void addNode(String nodeId, int capacity) {
        CacheNode node = new CacheNode(nodeId, capacity);
        nodes.put(nodeId, node);

        // Add virtual nodes to the ring
        for (int i = 0; i < virtualNodeCount; i++) {
            int hashVal = hash(nodeId + "#VN" + i);
            hashRing.put(hashVal, nodeId);
        }
        System.out.println("Added node: " + nodeId + " (" + virtualNodeCount + " virtual nodes on ring)");

        // Migrate keys from other nodes if data already exists
        if (nodes.size() > 1) {
            migrateKeysToNewNode(nodeId);
        }
    }

    /**
     * REMOVE NODE — Remove from ring and redistribute keys
     * INTERVIEW: Keys from removed node go to next clockwise node
     */
    public void removeNode(String nodeId) {
        CacheNode node = nodes.remove(nodeId);
        if (node == null) { System.out.println("Node not found!"); return; }

        // Remove virtual nodes from ring
        hashRing.entrySet().removeIf(e -> e.getValue().equals(nodeId));

        // Redistribute data to other nodes
        for (Map.Entry<String, String> entry : node.data.entrySet()) {
            String targetNode = getNodeForKey(entry.getKey());
            if (targetNode != null) {
                nodes.get(targetNode).put(entry.getKey(), entry.getValue());
            }
        }
        System.out.println("Removed node: " + nodeId + ", redistributed " + node.data.size() + " keys");
    }

    /**
     * GET NODE FOR KEY — Find responsible node on hash ring
     * INTERVIEW: ceilingEntry gives the next clockwise node.
     * If null, wrap around to firstEntry (circular ring).
     */
    private String getNodeForKey(String key) {
        if (hashRing.isEmpty()) return null;
        int hashVal = hash(key);

        // Find next node clockwise on the ring
        Map.Entry<Integer, String> entry = hashRing.ceilingEntry(hashVal);
        if (entry == null) {
            entry = hashRing.firstEntry(); // Wrap around
        }
        return entry.getValue();
    }

    /**
     * GET REPLICA NODES — Find N distinct nodes for replication
     * Walk clockwise on the ring, skipping duplicate physical nodes
     */
    private List<String> getReplicaNodes(String key, int count) {
        if (hashRing.isEmpty()) return Collections.emptyList();

        Set<String> seen = new LinkedHashSet<>();
        int hashVal = hash(key);

        // Walk clockwise from hash position
        for (Map.Entry<Integer, String> entry : hashRing.tailMap(hashVal).entrySet()) {
            seen.add(entry.getValue());
            if (seen.size() >= count) break;
        }
        // Wrap around if needed
        if (seen.size() < count) {
            for (Map.Entry<Integer, String> entry : hashRing.entrySet()) {
                seen.add(entry.getValue());
                if (seen.size() >= count) break;
            }
        }
        return new ArrayList<>(seen);
    }

    private void migrateKeysToNewNode(String newNodeId) {
        int migrated = 0;
        for (Map.Entry<String, CacheNode> entry : nodes.entrySet()) {
            if (entry.getKey().equals(newNodeId)) continue;
            CacheNode sourceNode = entry.getValue();
            List<String> keysToMigrate = new ArrayList<>();

            for (String key : sourceNode.data.keySet()) {
                if (getNodeForKey(key).equals(newNodeId)) {
                    keysToMigrate.add(key);
                }
            }
            for (String key : keysToMigrate) {
                nodes.get(newNodeId).put(key, sourceNode.data.get(key));
                sourceNode.remove(key);
                migrated++;
            }
        }
        if (migrated > 0) System.out.println("  Migrated " + migrated + " keys to " + newNodeId);
    }

    // ==================== CACHE OPERATIONS ====================

    /**
     * GET — Cache-aside pattern with replication
     * 1. Hash key → find primary node
     * 2. If hit → return (fast path)
     * 3. If miss → check replica nodes
     * 4. If all miss → load from "database"
     * 5. Store in primary + replicas
     */
    public String get(String key) {
        List<String> replicaNodes = getReplicaNodes(key, replicaCount);

        // Try each replica
        for (String nodeId : replicaNodes) {
            CacheNode node = nodes.get(nodeId);
            String value = node.get(key);
            if (value != null) return value;
        }

        // Cache miss — load from database
        String dbValue = database.get(key);
        if (dbValue != null) {
            // Populate cache (write to all replicas)
            for (String nodeId : replicaNodes) {
                nodes.get(nodeId).put(key, dbValue);
            }
        }
        return dbValue;
    }

    /**
     * PUT — Write-through to cache and database
     */
    public void put(String key, String value) {
        // Write to database first (write-through)
        database.put(key, value);

        // Write to all replica nodes
        List<String> replicaNodes = getReplicaNodes(key, replicaCount);
        for (String nodeId : replicaNodes) {
            nodes.get(nodeId).put(key, value);
        }
    }

    // ==================== MONITORING ====================

    public void showClusterStatus() {
        System.out.println("\n  ╔══════════════════════════════════════════════╗");
        System.out.println("  ║         DISTRIBUTED CACHE STATUS             ║");
        System.out.println("  ╚══════════════════════════════════════════════╝");
        System.out.println("  Nodes: " + nodes.size() +
                         " | Virtual nodes: " + hashRing.size() +
                         " | Replicas: " + replicaCount);
        System.out.println();

        for (CacheNode node : nodes.values()) {
            int barLen = node.data.size();
            System.out.printf("  %-10s │%s│ %d/%d keys, hits=%d, miss=%d (%.1f%%)%n",
                node.nodeId, "█".repeat(Math.min(barLen, 30)), node.data.size(),
                node.capacity, node.hits, node.misses, node.hitRate());
        }

        System.out.println("\n  Database size: " + database.size() + " entries");
    }

    /** SHOW KEY DISTRIBUTION — Which node owns each key */
    public void showKeyDistribution() {
        Map<String, Integer> distribution = new HashMap<>();
        for (String nodeId : nodes.keySet()) distribution.put(nodeId, 0);

        for (String key : database.keySet()) {
            String nodeId = getNodeForKey(key);
            distribution.merge(nodeId, 1, Integer::sum);
        }

        System.out.println("\n  Key distribution across nodes:");
        int total = database.size();
        for (var entry : distribution.entrySet()) {
            double pct = total > 0 ? 100.0 * entry.getValue() / total : 0;
            int barLen = (int) (pct / 2);
            System.out.printf("  %-10s │%s│ %d keys (%.1f%%)%n",
                entry.getKey(), "█".repeat(barLen), entry.getValue(), pct);
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Distributed Cache Simulation =====\n");

        DistributedCacheSim cache = new DistributedCacheSim();

        // Create cluster with 3 nodes
        cache.addNode("node-A", 50);
        cache.addNode("node-B", 50);
        cache.addNode("node-C", 50);

        // Populate data
        System.out.println("\n--- Populating cache with 30 entries ---");
        for (int i = 1; i <= 30; i++) {
            cache.put("user:" + i, "User_" + i + "_data");
        }
        for (int i = 1; i <= 20; i++) {
            cache.put("product:" + i, "Product_" + i + "_info");
        }

        cache.showClusterStatus();
        cache.showKeyDistribution();

        // Simulate reads (some hits, some misses)
        System.out.println("\n--- Simulating 50 reads ---");
        Random rand = new Random(42);
        for (int i = 0; i < 50; i++) {
            String key = rand.nextBoolean() ?
                "user:" + (1 + rand.nextInt(30)) :
                "product:" + (1 + rand.nextInt(20));
            cache.get(key);
        }

        cache.showClusterStatus();

        // Add a new node — watch keys rebalance
        System.out.println("\n--- Adding node-D ---");
        cache.addNode("node-D", 50);
        cache.showKeyDistribution();

        // Remove a node — watch keys redistribute
        System.out.println("\n--- Removing node-B ---");
        cache.removeNode("node-B");
        cache.showKeyDistribution();

        cache.showClusterStatus();

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Get  2. Put  3. Add node  4. Remove node  5. Status  6. Distribution  7. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Key: "); String k = scanner.nextLine();
                    String v = cache.get(k);
                    System.out.println(v != null ? "Value: " + v : "Key not found"); break;
                case 2:
                    System.out.print("Key: "); String pk = scanner.nextLine();
                    System.out.print("Value: "); cache.put(pk, scanner.nextLine()); break;
                case 3:
                    System.out.print("Node ID: "); String nid = scanner.nextLine();
                    System.out.print("Capacity: "); cache.addNode(nid, scanner.nextInt()); scanner.nextLine(); break;
                case 4:
                    System.out.print("Node ID: "); cache.removeNode(scanner.nextLine()); break;
                case 5: cache.showClusterStatus(); break;
                case 6: cache.showKeyDistribution(); break;
                case 7: running = false; break;
            }
        }
        scanner.close();
    }
}
