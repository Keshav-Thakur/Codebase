import java.util.*;

/**
 * ============================================================
 * MULTI-LEVEL CACHE SYSTEM (L1/L2/L3)
 * ============================================================
 *
 * CONCEPT: A hierarchical cache with multiple levels (CPU cache-inspired).
 * L1 = fastest, smallest (LRU). L2 = medium. L3 = largest, slowest.
 * Supports write-through, write-back, and write-around policies.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Multi-Level Cache":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Cache Hierarchy (like CPU L1/L2/L3):                    │
 * │                                                          │
 * │   L1 (Fastest, Smallest)                                │
 * │    ↓ MISS                                               │
 * │   L2 (Medium speed/size)                                │
 * │    ↓ MISS                                               │
 * │   L3 (Slowest, Largest)                                 │
 * │    ↓ MISS                                               │
 * │   Database / Origin                                      │
 * └──────────────────────────────────────────────────────────┘
 *
 * WRITE POLICIES:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Write-Through        │ Write to cache AND DB together   │
 * │ Write-Back           │ Write to cache, lazy sync to DB  │
 * │ Write-Around         │ Write to DB only, cache on read  │
 * │ Cache-Aside          │ App manages cache + DB separately│
 * └──────────────────────┴──────────────────────────────────┘
 *
 * EVICTION POLICIES:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ LRU                  │ Least Recently Used (most common)│
 * │ LFU                  │ Least Frequently Used            │
 * │ FIFO                 │ First In First Out               │
 * │ TTL                  │ Time To Live expiration          │
 * └──────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class MultiLevelCache {

    // ==================== CACHE ENTRY ====================

    static class CacheEntry {
        String key, value;
        long createdAt, lastAccessed, ttlMs;
        int accessCount;
        boolean dirty; // For write-back: modified but not synced

        CacheEntry(String key, String value, long ttlMs) {
            this.key = key; this.value = value;
            this.ttlMs = ttlMs;
            this.createdAt = System.currentTimeMillis();
            this.lastAccessed = this.createdAt;
            this.accessCount = 1;
            this.dirty = false;
        }

        boolean isExpired() {
            return ttlMs > 0 && System.currentTimeMillis() - createdAt > ttlMs;
        }

        void touch() {
            lastAccessed = System.currentTimeMillis();
            accessCount++;
        }
    }

    // ==================== SINGLE CACHE LEVEL (LRU) ====================

    /**
     * LRU CACHE — Uses LinkedHashMap with access-order.
     *
     * INTERVIEW: LinkedHashMap(capacity, loadFactor, accessOrder=true)
     * automatically reorders on access. Override removeEldestEntry()
     * to evict when capacity exceeded.
     *
     * Time: Get O(1), Put O(1)
     * Space: O(capacity)
     */
    static class CacheLevel {
        String name;
        int capacity;
        long defaultTtlMs;
        int accessTimeMs; // Simulated access latency
        LinkedHashMap<String, CacheEntry> store;

        // Stats
        int hits, misses, evictions, writes;

        CacheLevel(String name, int capacity, long defaultTtlMs, int accessTimeMs) {
            this.name = name; this.capacity = capacity;
            this.defaultTtlMs = defaultTtlMs; this.accessTimeMs = accessTimeMs;
            this.store = new LinkedHashMap<>(capacity, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
                    if (size() > CacheLevel.this.capacity) {
                        evictions++;
                        return true;
                    }
                    return false;
                }
            };
        }

        CacheEntry get(String key) {
            CacheEntry entry = store.get(key);
            if (entry == null) { misses++; return null; }
            if (entry.isExpired()) {
                store.remove(key);
                misses++;
                return null;
            }
            entry.touch();
            hits++;
            return entry;
        }

        void put(String key, String value) {
            store.put(key, new CacheEntry(key, value, defaultTtlMs));
            writes++;
        }

        void remove(String key) { store.remove(key); }
        boolean contains(String key) {
            CacheEntry e = store.get(key);
            return e != null && !e.isExpired();
        }
        int size() { return store.size(); }
        double hitRate() { return (hits + misses) == 0 ? 0 : (double) hits / (hits + misses) * 100; }
    }

    // ==================== MULTI-LEVEL CACHE ====================

    enum WritePolicy { WRITE_THROUGH, WRITE_BACK, WRITE_AROUND }

    private CacheLevel l1, l2, l3;
    private Map<String, String> database; // Simulated origin
    private WritePolicy writePolicy;

    // Stats
    private int totalReads, totalWrites, dbReads, dbWrites;

    public MultiLevelCache(WritePolicy policy) {
        this.writePolicy = policy;
        // L1: 5 items, 10s TTL, 1ms access
        l1 = new CacheLevel("L1", 5, 10000, 1);
        // L2: 15 items, 30s TTL, 5ms access
        l2 = new CacheLevel("L2", 15, 30000, 5);
        // L3: 50 items, 60s TTL, 20ms access
        l3 = new CacheLevel("L3", 50, 60000, 20);

        database = new LinkedHashMap<>(); // Origin
    }

    /**
     * READ — Cascade through cache levels
     *
     * INTERVIEW: Cache-Aside pattern (most common):
     * 1. Check L1 → hit? Return.
     * 2. Check L2 → hit? Promote to L1, return.
     * 3. Check L3 → hit? Promote to L1+L2, return.
     * 4. Miss all → Read from DB, populate all levels.
     *
     * "Promotion" = copy entry to higher (faster) cache level.
     */
    public String get(String key) {
        totalReads++;

        // L1 check
        CacheEntry entry = l1.get(key);
        if (entry != null) {
            System.out.printf("  [GET] '%s' → L1 HIT (%dms)%n", key, l1.accessTimeMs);
            return entry.value;
        }

        // L2 check
        entry = l2.get(key);
        if (entry != null) {
            l1.put(key, entry.value); // Promote to L1
            System.out.printf("  [GET] '%s' → L2 HIT (%dms) → promoted to L1%n", key, l1.accessTimeMs + l2.accessTimeMs);
            return entry.value;
        }

        // L3 check
        entry = l3.get(key);
        if (entry != null) {
            l1.put(key, entry.value); // Promote
            l2.put(key, entry.value);
            System.out.printf("  [GET] '%s' → L3 HIT (%dms) → promoted to L1+L2%n",
                key, l1.accessTimeMs + l2.accessTimeMs + l3.accessTimeMs);
            return entry.value;
        }

        // Cache miss → Database
        String value = database.get(key);
        dbReads++;
        if (value != null) {
            l1.put(key, value);
            l2.put(key, value);
            l3.put(key, value);
            System.out.printf("  [GET] '%s' → MISS → DB read (~100ms) → cached in all levels%n", key);
        } else {
            System.out.printf("  [GET] '%s' → NOT FOUND%n", key);
        }
        return value;
    }

    /**
     * WRITE — Depends on write policy
     *
     * INTERVIEW: Trade-offs:
     * - Write-Through: Consistent but slower (write to cache + DB)
     * - Write-Back: Faster writes but risk data loss if cache crashes
     * - Write-Around: DB always fresh, but first read is slow (cache miss)
     */
    public void put(String key, String value) {
        totalWrites++;

        switch (writePolicy) {
            case WRITE_THROUGH:
                l1.put(key, value);
                l2.put(key, value);
                l3.put(key, value);
                database.put(key, value); // Sync to DB
                dbWrites++;
                System.out.printf("  [PUT] '%s' → Write-Through → all levels + DB%n", key);
                break;

            case WRITE_BACK:
                l1.put(key, value);
                CacheEntry entry = l1.store.get(key);
                if (entry != null) entry.dirty = true; // Mark dirty
                System.out.printf("  [PUT] '%s' → Write-Back → L1 only (dirty, lazy sync)%n", key);
                break;

            case WRITE_AROUND:
                database.put(key, value); // DB only
                dbWrites++;
                // Invalidate stale cache entries
                l1.remove(key);
                l2.remove(key);
                l3.remove(key);
                System.out.printf("  [PUT] '%s' → Write-Around → DB only (cache invalidated)%n", key);
                break;
        }
    }

    /** FLUSH dirty entries (Write-Back) */
    public void flush() {
        int flushed = 0;
        for (var entry : l1.store.values()) {
            if (entry.dirty) {
                database.put(entry.key, entry.value);
                entry.dirty = false;
                dbWrites++;
                flushed++;
            }
        }
        System.out.printf("  [FLUSH] %d dirty entries synced to DB%n", flushed);
    }

    /** INVALIDATE key from all levels */
    public void invalidate(String key) {
        l1.remove(key);
        l2.remove(key);
        l3.remove(key);
        System.out.printf("  [INVALIDATE] '%s' removed from all cache levels%n", key);
    }

    // ==================== MONITORING ====================

    public void showStats() {
        System.out.println("\n  ╔════════════════════════════════════════════════════╗");
        System.out.println("  ║           Multi-Level Cache Dashboard              ║");
        System.out.println("  ╠════════════════════════════════════════════════════╣");
        System.out.printf("  ║  Write Policy: %-35s ║%n", writePolicy);
        System.out.printf("  ║  Total Reads: %-8d  Total Writes: %-10d  ║%n", totalReads, totalWrites);
        System.out.printf("  ║  DB Reads:    %-8d  DB Writes:    %-10d  ║%n", dbReads, dbWrites);
        System.out.println("  ╠════════════════════════════════════════════════════╣");
        System.out.printf("  ║  Level │ Size │ Cap │ Hits │ Miss │ Evict │ Hit%%  ║%n");
        System.out.println("  ╠════════════════════════════════════════════════════╣");
        for (CacheLevel level : new CacheLevel[]{l1, l2, l3}) {
            System.out.printf("  ║  %-5s │ %4d │ %3d │ %4d │ %4d │ %5d │ %5.1f%% ║%n",
                level.name, level.size(), level.capacity,
                level.hits, level.misses, level.evictions, level.hitRate());
        }
        System.out.println("  ╚════════════════════════════════════════════════════╝");
    }

    public void showContents() {
        System.out.println("\n  Cache Contents:");
        for (CacheLevel level : new CacheLevel[]{l1, l2, l3}) {
            System.out.printf("  [%s] ", level.name);
            level.store.forEach((k, v) -> System.out.printf("%s=%s ", k, v.value));
            System.out.println();
        }
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Multi-Level Cache System =====\n");

        // Demo with Write-Through policy
        MultiLevelCache cache = new MultiLevelCache(WritePolicy.WRITE_THROUGH);

        // Pre-load database
        cache.database.put("user:1", "Alice");
        cache.database.put("user:2", "Bob");
        cache.database.put("user:3", "Charlie");
        cache.database.put("user:4", "Diana");
        cache.database.put("user:5", "Eve");
        cache.database.put("config:theme", "dark");
        cache.database.put("config:lang", "en");

        System.out.println("--- Read Operations ---");
        cache.get("user:1"); // Miss → from DB
        cache.get("user:1"); // L1 hit
        cache.get("user:2"); // Miss → from DB
        cache.get("user:3"); // Miss → from DB
        cache.get("user:1"); // L1 hit

        System.out.println("\n--- Write Operations ---");
        cache.put("user:1", "Alice Updated");
        cache.get("user:1"); // Should get updated value from L1

        System.out.println("\n--- Invalidation ---");
        cache.invalidate("user:2");
        cache.get("user:2"); // Miss → from DB again

        System.out.println("\n--- Filling cache to trigger eviction (L1 cap=5) ---");
        for (int i = 1; i <= 8; i++) {
            cache.get("user:" + i);
        }

        cache.showContents();
        cache.showStats();

        // Compare write policies
        System.out.println("\n--- Write-Back Demo ---");
        MultiLevelCache wbCache = new MultiLevelCache(WritePolicy.WRITE_BACK);
        wbCache.put("key1", "val1"); // Only in L1, marked dirty
        wbCache.put("key2", "val2");
        wbCache.flush(); // Sync to DB
        wbCache.showStats();

        System.out.println("\n--- Write-Around Demo ---");
        MultiLevelCache waCache = new MultiLevelCache(WritePolicy.WRITE_AROUND);
        waCache.database.put("x", "old");
        waCache.get("x"); // Loads into cache
        waCache.put("x", "new"); // Only DB, cache invalidated
        waCache.get("x"); // Cache miss → DB (gets "new")
        waCache.showStats();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Get  2. Put  3. Invalidate  4. Stats  5. Contents  6. Flush  7. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1: System.out.print("Key: "); String v = cache.get(scanner.nextLine());
                    System.out.println("  Value: " + v); break;
                case 2: System.out.print("Key: "); String k = scanner.nextLine();
                    System.out.print("Value: "); cache.put(k, scanner.nextLine()); break;
                case 3: System.out.print("Key: "); cache.invalidate(scanner.nextLine()); break;
                case 4: cache.showStats(); break;
                case 5: cache.showContents(); break;
                case 6: cache.flush(); break;
                case 7: running = false; break;
            }
        }
        scanner.close();
    }
}
