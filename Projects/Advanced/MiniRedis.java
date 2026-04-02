import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;
import java.util.function.*;

/**
 * ============================================================
 * DISTRIBUTED KEY-VALUE STORE (Mini Redis)
 * ============================================================
 *
 * CONCEPT: In-memory key-value store inspired by Redis. Supports
 * strings, lists, sets, sorted sets, hashes, TTL expiry, pub/sub,
 * transactions, and persistence snapshots.
 *
 * SYSTEM DESIGN INTERVIEW — "Design Redis":
 * ┌──────────────────────────────────────────────────────────┐
 * │ 1. Data Structures: String, List, Set, SortedSet, Hash  │
 * │ 2. Expiry: Lazy + Active deletion strategies            │
 * │ 3. Persistence: RDB snapshots / AOF append-only file    │
 * │ 4. Replication: Master-Slave for read scaling           │
 * │ 5. Clustering: Consistent hashing across shards         │
 * │ 6. Single-threaded event loop (no locks needed!)        │
 * │ 7. Pub/Sub: In-memory message broker                    │
 * └──────────────────────────────────────────────────────────┘
 *
 * KEY DATA STRUCTURES:
 * - HashMap<String, Object>: main key-value store
 * - ConcurrentHashMap: thread-safe variant
 * - TreeMap: sorted sets (score → member)
 * - LinkedList: Redis Lists (LPUSH/RPOP)
 * - HashSet: Redis Sets (SADD/SMEMBERS)
 *
 * COMPLEXITY (all per-key operations):
 * ┌─────────────┬─────────────────────────────────────┐
 * │ GET/SET     │ O(1)                                │
 * │ LPUSH/RPOP  │ O(1) — LinkedList                   │
 * │ SADD/SISMEMBER│ O(1) — HashSet                    │
 * │ ZADD/ZRANGE │ O(log n) — TreeMap                  │
 * │ HSET/HGET   │ O(1) — nested HashMap               │
 * │ KEYS pattern│ O(n) — full scan                    │
 * │ TTL check   │ O(1) — lazy expiry                  │
 * └─────────────┴─────────────────────────────────────┘
 * ============================================================
 */
public class MiniRedis {

    // ==================== CORE STORAGE ====================

    // Main store: key → value (can be String, List, Set, SortedSet, Hash)
    private final Map<String, Object> store = new ConcurrentHashMap<>();
    // Type registry: tracks what type each key holds
    private final Map<String, DataType> typeMap = new ConcurrentHashMap<>();
    // TTL store: key → expiry timestamp in millis
    private final Map<String, Long> expiryMap = new ConcurrentHashMap<>();
    // Pub/Sub channels: channel → list of subscribers
    private final Map<String, List<Consumer<String>>> subscribers = new ConcurrentHashMap<>();
    // Transaction queue per "client"
    private final Map<String, List<String[]>> txnQueue = new ConcurrentHashMap<>();

    enum DataType { STRING, LIST, SET, SORTED_SET, HASH }

    // ==================== STRING COMMANDS ====================

    /**
     * SET — Store a string value. O(1)
     * INTERVIEW: Redis SET supports options: EX (seconds), PX (millis),
     * NX (only if not exists), XX (only if exists)
     */
    public void set(String key, String value) {
        store.put(key, value);
        typeMap.put(key, DataType.STRING);
    }

    public void setex(String key, String value, int seconds) {
        set(key, value);
        expiryMap.put(key, System.currentTimeMillis() + seconds * 1000L);
    }

    /** SET if Not eXists — used for distributed locks */
    public boolean setnx(String key, String value) {
        if (store.containsKey(key) && !isExpired(key)) return false;
        set(key, value);
        return true;
    }

    /**
     * GET — Retrieve string value. O(1)
     * INTERVIEW: Lazy expiry — check TTL on access
     */
    public String get(String key) {
        if (isExpired(key)) { delete(key); return null; }
        Object val = store.get(key);
        return val instanceof String ? (String) val : null;
    }

    /** INCR — Atomic increment. O(1) */
    public long incr(String key) {
        String val = get(key);
        long num = (val == null) ? 0 : Long.parseLong(val);
        num++;
        set(key, String.valueOf(num));
        return num;
    }

    /** DECR — Atomic decrement. O(1) */
    public long decr(String key) {
        String val = get(key);
        long num = (val == null) ? 0 : Long.parseLong(val);
        num--;
        set(key, String.valueOf(num));
        return num;
    }

    /** MSET — Set multiple keys atomically */
    public void mset(String... keyValues) {
        for (int i = 0; i < keyValues.length - 1; i += 2) {
            set(keyValues[i], keyValues[i + 1]);
        }
    }

    /** MGET — Get multiple keys */
    public List<String> mget(String... keys) {
        List<String> results = new ArrayList<>();
        for (String key : keys) results.add(get(key));
        return results;
    }

    // ==================== LIST COMMANDS ====================

    /**
     * LPUSH — Push to head of list. O(1)
     * INTERVIEW: Redis lists are LinkedLists — O(1) push/pop
     * at both ends. NOT ArrayList (which is O(n) for unshift).
     */
    @SuppressWarnings("unchecked")
    public int lpush(String key, String... values) {
        checkType(key, DataType.LIST);
        LinkedList<String> list = (LinkedList<String>) store.computeIfAbsent(key, k -> new LinkedList<>());
        typeMap.put(key, DataType.LIST);
        for (String v : values) list.addFirst(v);
        return list.size();
    }

    @SuppressWarnings("unchecked")
    public int rpush(String key, String... values) {
        checkType(key, DataType.LIST);
        LinkedList<String> list = (LinkedList<String>) store.computeIfAbsent(key, k -> new LinkedList<>());
        typeMap.put(key, DataType.LIST);
        for (String v : values) list.addLast(v);
        return list.size();
    }

    @SuppressWarnings("unchecked")
    public String lpop(String key) {
        if (isExpired(key)) { delete(key); return null; }
        LinkedList<String> list = (LinkedList<String>) store.get(key);
        if (list == null || list.isEmpty()) return null;
        String val = list.removeFirst();
        if (list.isEmpty()) delete(key);
        return val;
    }

    @SuppressWarnings("unchecked")
    public String rpop(String key) {
        if (isExpired(key)) { delete(key); return null; }
        LinkedList<String> list = (LinkedList<String>) store.get(key);
        if (list == null || list.isEmpty()) return null;
        String val = list.removeLast();
        if (list.isEmpty()) delete(key);
        return val;
    }

    @SuppressWarnings("unchecked")
    public List<String> lrange(String key, int start, int stop) {
        if (isExpired(key)) { delete(key); return Collections.emptyList(); }
        LinkedList<String> list = (LinkedList<String>) store.get(key);
        if (list == null) return Collections.emptyList();
        int size = list.size();
        if (stop < 0) stop = size + stop;
        stop = Math.min(stop, size - 1);
        return new ArrayList<>(list.subList(Math.max(0, start), stop + 1));
    }

    // ==================== SET COMMANDS ====================

    /**
     * SADD — Add members to a set. O(1) per member
     * INTERVIEW: Redis Sets use HashSet internally — O(1) membership test,
     * O(1) add/remove. Supports SINTER, SUNION, SDIFF.
     */
    @SuppressWarnings("unchecked")
    public int sadd(String key, String... members) {
        checkType(key, DataType.SET);
        Set<String> set = (Set<String>) store.computeIfAbsent(key, k -> new HashSet<>());
        typeMap.put(key, DataType.SET);
        int added = 0;
        for (String m : members) if (set.add(m)) added++;
        return added;
    }

    @SuppressWarnings("unchecked")
    public Set<String> smembers(String key) {
        if (isExpired(key)) { delete(key); return Collections.emptySet(); }
        Set<String> set = (Set<String>) store.get(key);
        return set != null ? new HashSet<>(set) : Collections.emptySet();
    }

    @SuppressWarnings("unchecked")
    public boolean sismember(String key, String member) {
        if (isExpired(key)) return false;
        Set<String> set = (Set<String>) store.get(key);
        return set != null && set.contains(member);
    }

    /** SINTER — Set intersection (O(min(|S1|,|S2|))) */
    public Set<String> sinter(String key1, String key2) {
        Set<String> s1 = smembers(key1);
        Set<String> s2 = smembers(key2);
        s1.retainAll(s2);
        return s1;
    }

    /** SUNION — Set union */
    public Set<String> sunion(String key1, String key2) {
        Set<String> s1 = smembers(key1);
        s1.addAll(smembers(key2));
        return s1;
    }

    // ==================== SORTED SET COMMANDS ====================

    /**
     * ZADD — Add member with score to sorted set. O(log n)
     * INTERVIEW: Redis sorted sets use a skip list + hash table.
     * Here we simulate with TreeMap<Double, Set<String>> for score order
     * + HashMap<String, Double> for O(1) score lookup.
     */
    @SuppressWarnings("unchecked")
    public void zadd(String key, double score, String member) {
        checkType(key, DataType.SORTED_SET);
        Map<String, Object> zset = (Map<String, Object>) store.computeIfAbsent(key, k -> new HashMap<>());
        typeMap.put(key, DataType.SORTED_SET);

        TreeMap<Double, Set<String>> scoreMap =
            (TreeMap<Double, Set<String>>) zset.computeIfAbsent("scores", k -> new TreeMap<>());
        Map<String, Double> memberScores =
            (Map<String, Double>) zset.computeIfAbsent("members", k -> new HashMap<>());

        // Remove old score if updating
        if (memberScores.containsKey(member)) {
            double oldScore = memberScores.get(member);
            Set<String> oldSet = scoreMap.get(oldScore);
            if (oldSet != null) { oldSet.remove(member); if (oldSet.isEmpty()) scoreMap.remove(oldScore); }
        }

        memberScores.put(member, score);
        scoreMap.computeIfAbsent(score, k -> new LinkedHashSet<>()).add(member);
    }

    @SuppressWarnings("unchecked")
    public List<String> zrange(String key, int start, int stop) {
        if (isExpired(key)) { delete(key); return Collections.emptyList(); }
        Map<String, Object> zset = (Map<String, Object>) store.get(key);
        if (zset == null) return Collections.emptyList();

        TreeMap<Double, Set<String>> scoreMap = (TreeMap<Double, Set<String>>) zset.get("scores");
        List<String> all = new ArrayList<>();
        for (Set<String> members : scoreMap.values()) all.addAll(members);

        if (stop < 0) stop = all.size() + stop;
        stop = Math.min(stop, all.size() - 1);
        return all.subList(Math.max(0, start), stop + 1);
    }

    @SuppressWarnings("unchecked")
    public Double zscore(String key, String member) {
        if (isExpired(key)) return null;
        Map<String, Object> zset = (Map<String, Object>) store.get(key);
        if (zset == null) return null;
        Map<String, Double> memberScores = (Map<String, Double>) zset.get("members");
        return memberScores != null ? memberScores.get(member) : null;
    }

    // ==================== HASH COMMANDS ====================

    /**
     * HSET — Set field in hash. O(1)
     * INTERVIEW: Redis hashes are like nested HashMaps.
     * Great for storing objects (e.g., user:1000 → {name, email, age})
     */
    @SuppressWarnings("unchecked")
    public void hset(String key, String field, String value) {
        checkType(key, DataType.HASH);
        Map<String, String> hash = (Map<String, String>) store.computeIfAbsent(key, k -> new HashMap<>());
        typeMap.put(key, DataType.HASH);
        hash.put(field, value);
    }

    @SuppressWarnings("unchecked")
    public String hget(String key, String field) {
        if (isExpired(key)) { delete(key); return null; }
        Map<String, String> hash = (Map<String, String>) store.get(key);
        return hash != null ? hash.get(field) : null;
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> hgetall(String key) {
        if (isExpired(key)) { delete(key); return Collections.emptyMap(); }
        Map<String, String> hash = (Map<String, String>) store.get(key);
        return hash != null ? new HashMap<>(hash) : Collections.emptyMap();
    }

    // ==================== KEY COMMANDS ====================

    public boolean exists(String key) { return store.containsKey(key) && !isExpired(key); }

    public boolean delete(String key) {
        typeMap.remove(key);
        expiryMap.remove(key);
        return store.remove(key) != null;
    }

    public void expire(String key, int seconds) {
        if (store.containsKey(key)) {
            expiryMap.put(key, System.currentTimeMillis() + seconds * 1000L);
        }
    }

    public long ttl(String key) {
        Long exp = expiryMap.get(key);
        if (exp == null) return -1; // No expiry
        long remaining = (exp - System.currentTimeMillis()) / 1000;
        return remaining > 0 ? remaining : -2; // -2 = expired
    }

    /** KEYS pattern — O(n) scan, Redis warns against use in production */
    public List<String> keys(String pattern) {
        String regex = pattern.replace("*", ".*").replace("?", ".");
        List<String> result = new ArrayList<>();
        for (String key : store.keySet()) {
            if (!isExpired(key) && key.matches(regex)) result.add(key);
        }
        return result;
    }

    public String type(String key) {
        DataType t = typeMap.get(key);
        return t != null ? t.name().toLowerCase() : "none";
    }

    public int dbsize() {
        cleanExpired();
        return store.size();
    }

    // ==================== TTL / EXPIRY ====================

    /**
     * LAZY EXPIRY — Check on access (Redis strategy #1)
     * INTERVIEW: Redis uses two strategies:
     * 1. Lazy: Check TTL when key is accessed. If expired, delete.
     * 2. Active: Background thread randomly samples keys, deletes expired.
     * This avoids full scans while keeping memory clean.
     */
    private boolean isExpired(String key) {
        Long exp = expiryMap.get(key);
        return exp != null && System.currentTimeMillis() > exp;
    }

    /** ACTIVE EXPIRY — Periodic cleanup (call periodically) */
    public int cleanExpired() {
        int cleaned = 0;
        Iterator<Map.Entry<String, Long>> it = expiryMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> entry = it.next();
            if (System.currentTimeMillis() > entry.getValue()) {
                store.remove(entry.getKey());
                typeMap.remove(entry.getKey());
                it.remove();
                cleaned++;
            }
        }
        return cleaned;
    }

    // ==================== PUB/SUB ====================

    /**
     * SUBSCRIBE — Register a callback for a channel
     * INTERVIEW: Redis Pub/Sub is fire-and-forget. No persistence.
     * If subscriber is offline, message is lost. For durability → Streams.
     */
    public void subscribe(String channel, Consumer<String> callback) {
        subscribers.computeIfAbsent(channel, k -> new CopyOnWriteArrayList<>()).add(callback);
    }

    /** PUBLISH — Send message to all subscribers of a channel */
    public int publish(String channel, String message) {
        List<Consumer<String>> subs = subscribers.get(channel);
        if (subs == null) return 0;
        for (Consumer<String> sub : subs) sub.accept(message);
        return subs.size();
    }

    // ==================== TRANSACTIONS (MULTI/EXEC) ====================

    /**
     * MULTI/EXEC — Redis transactions (not true ACID)
     * INTERVIEW: Redis transactions are just batched commands.
     * They're atomic (all or nothing) but NOT isolated
     * (other clients can interleave between MULTI and EXEC).
     * For true CAS, use WATCH.
     */
    public void multi(String clientId) {
        txnQueue.put(clientId, new ArrayList<>());
        System.out.println("OK (transaction started)");
    }

    public void queueCommand(String clientId, String[] cmd) {
        List<String[]> queue = txnQueue.get(clientId);
        if (queue != null) queue.add(cmd);
    }

    public void exec(String clientId) {
        List<String[]> queue = txnQueue.remove(clientId);
        if (queue == null) { System.out.println("ERR no transaction"); return; }
        System.out.println("Executing " + queue.size() + " queued commands:");
        for (String[] cmd : queue) executeCommand(cmd);
    }

    // ==================== INFO / STATS ====================

    public void info() {
        cleanExpired();
        System.out.println("\n  ╔══════════════════════════════════════════════╗");
        System.out.println("  ║           MINI REDIS — Server Info           ║");
        System.out.println("  ╠══════════════════════════════════════════════╣");
        System.out.printf("  ║  Keys:          %-28d ║%n", store.size());
        System.out.printf("  ║  With TTL:      %-28d ║%n", expiryMap.size());
        System.out.printf("  ║  Pub/Sub chans: %-28d ║%n", subscribers.size());

        Map<String, Integer> typeCounts = new HashMap<>();
        for (DataType t : typeMap.values()) typeCounts.merge(t.name(), 1, Integer::sum);
        for (var e : typeCounts.entrySet())
            System.out.printf("  ║  %-14s  %-28d ║%n", e.getKey() + ":", e.getValue());
        System.out.println("  ╚══════════════════════════════════════════════╝");
    }

    // ==================== HELPER ====================

    private void checkType(String key, DataType expected) {
        DataType actual = typeMap.get(key);
        if (actual != null && actual != expected) {
            throw new IllegalArgumentException("WRONGTYPE: Key '" + key + "' is " + actual + ", expected " + expected);
        }
    }

    private void executeCommand(String[] parts) {
        String cmd = parts[0].toUpperCase();
        switch (cmd) {
            case "SET": if (parts.length >= 3) set(parts[1], parts[2]); break;
            case "GET": System.out.println(get(parts[1])); break;
            case "DEL": delete(parts[1]); break;
            case "INCR": System.out.println(incr(parts[1])); break;
            case "LPUSH": if (parts.length >= 3) lpush(parts[1], Arrays.copyOfRange(parts, 2, parts.length)); break;
            case "RPUSH": if (parts.length >= 3) rpush(parts[1], Arrays.copyOfRange(parts, 2, parts.length)); break;
            case "LPOP": System.out.println(lpop(parts[1])); break;
            case "RPOP": System.out.println(rpop(parts[1])); break;
            case "SADD": if (parts.length >= 3) sadd(parts[1], Arrays.copyOfRange(parts, 2, parts.length)); break;
            default: System.out.println("Unknown command: " + cmd); break;
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Mini Redis — Distributed Key-Value Store =====\n");

        MiniRedis redis = new MiniRedis();

        // --- STRING operations ---
        System.out.println("--- STRING commands ---");
        redis.set("name", "Alice");
        redis.set("age", "30");
        System.out.println("GET name: " + redis.get("name"));
        System.out.println("INCR age: " + redis.incr("age"));
        System.out.println("INCR age: " + redis.incr("age"));

        redis.setex("session:123", "token_abc", 5);
        System.out.println("GET session: " + redis.get("session:123") + " (TTL=" + redis.ttl("session:123") + "s)");

        redis.mset("city", "NYC", "country", "US", "lang", "Java");
        System.out.println("MGET: " + redis.mget("city", "country", "lang"));

        // --- LIST operations ---
        System.out.println("\n--- LIST commands ---");
        redis.rpush("tasks", "email", "code", "review", "deploy");
        System.out.println("LRANGE tasks 0 -1: " + redis.lrange("tasks", 0, -1));
        System.out.println("LPOP: " + redis.lpop("tasks"));
        System.out.println("RPOP: " + redis.rpop("tasks"));
        System.out.println("LRANGE tasks 0 -1: " + redis.lrange("tasks", 0, -1));

        // --- SET operations ---
        System.out.println("\n--- SET commands ---");
        redis.sadd("skills:alice", "java", "python", "sql", "redis");
        redis.sadd("skills:bob", "java", "go", "redis", "docker");
        System.out.println("SMEMBERS alice: " + redis.smembers("skills:alice"));
        System.out.println("SISMEMBER alice java: " + redis.sismember("skills:alice", "java"));
        System.out.println("SINTER alice bob: " + redis.sinter("skills:alice", "skills:bob"));
        System.out.println("SUNION alice bob: " + redis.sunion("skills:alice", "skills:bob"));

        // --- SORTED SET operations ---
        System.out.println("\n--- SORTED SET commands ---");
        redis.zadd("leaderboard", 100, "Alice");
        redis.zadd("leaderboard", 85, "Bob");
        redis.zadd("leaderboard", 92, "Charlie");
        redis.zadd("leaderboard", 110, "Diana");
        System.out.println("ZRANGE 0 -1: " + redis.zrange("leaderboard", 0, -1));
        System.out.println("ZSCORE Alice: " + redis.zscore("leaderboard", "Alice"));

        // --- HASH operations ---
        System.out.println("\n--- HASH commands ---");
        redis.hset("user:1000", "name", "Alice");
        redis.hset("user:1000", "email", "alice@example.com");
        redis.hset("user:1000", "age", "30");
        System.out.println("HGET user:1000 name: " + redis.hget("user:1000", "name"));
        System.out.println("HGETALL: " + redis.hgetall("user:1000"));

        // --- Pub/Sub ---
        System.out.println("\n--- PUB/SUB ---");
        redis.subscribe("news", msg -> System.out.println("  [Subscriber 1] Received: " + msg));
        redis.subscribe("news", msg -> System.out.println("  [Subscriber 2] Received: " + msg));
        redis.publish("news", "Breaking: Redis 8.0 released!");

        // --- KEYS / TYPE ---
        System.out.println("\n--- KEY commands ---");
        System.out.println("KEYS user*: " + redis.keys("user*"));
        System.out.println("TYPE name: " + redis.type("name"));
        System.out.println("TYPE tasks: " + redis.type("tasks"));
        System.out.println("EXISTS name: " + redis.exists("name"));

        // --- Distributed Lock pattern ---
        System.out.println("\n--- Distributed Lock (SETNX) ---");
        boolean locked = redis.setnx("lock:resource1", "owner:thread1");
        System.out.println("SETNX lock: " + (locked ? "ACQUIRED" : "FAILED"));
        boolean locked2 = redis.setnx("lock:resource1", "owner:thread2");
        System.out.println("SETNX lock again: " + (locked2 ? "ACQUIRED" : "FAILED — already held"));
        redis.delete("lock:resource1");
        System.out.println("DEL lock → released");

        redis.info();

        // --- Interactive REPL ---
        Scanner scanner = new Scanner(System.in);
        System.out.println("\n=== Mini Redis REPL (type 'quit' to exit) ===");
        while (true) {
            System.out.print("\nredis> ");
            String line = scanner.nextLine().trim();
            if (line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("exit")) break;
            if (line.isEmpty()) continue;

            String[] parts = line.split("\\s+");
            String cmd = parts[0].toUpperCase();
            try {
                switch (cmd) {
                    case "SET": redis.set(parts[1], parts[2]); System.out.println("OK"); break;
                    case "GET": System.out.println(redis.get(parts[1])); break;
                    case "DEL": System.out.println(redis.delete(parts[1]) ? "(integer) 1" : "(integer) 0"); break;
                    case "INCR": System.out.println("(integer) " + redis.incr(parts[1])); break;
                    case "DECR": System.out.println("(integer) " + redis.decr(parts[1])); break;
                    case "EXISTS": System.out.println(redis.exists(parts[1]) ? "(integer) 1" : "(integer) 0"); break;
                    case "TTL": System.out.println("(integer) " + redis.ttl(parts[1])); break;
                    case "EXPIRE": redis.expire(parts[1], Integer.parseInt(parts[2])); System.out.println("OK"); break;
                    case "TYPE": System.out.println(redis.type(parts[1])); break;
                    case "KEYS": System.out.println(redis.keys(parts[1])); break;
                    case "DBSIZE": System.out.println("(integer) " + redis.dbsize()); break;
                    case "INFO": redis.info(); break;
                    case "LPUSH": redis.lpush(parts[1], Arrays.copyOfRange(parts, 2, parts.length)); System.out.println("OK"); break;
                    case "RPUSH": redis.rpush(parts[1], Arrays.copyOfRange(parts, 2, parts.length)); System.out.println("OK"); break;
                    case "LPOP": System.out.println(redis.lpop(parts[1])); break;
                    case "RPOP": System.out.println(redis.rpop(parts[1])); break;
                    case "LRANGE": System.out.println(redis.lrange(parts[1], Integer.parseInt(parts[2]), Integer.parseInt(parts[3]))); break;
                    case "SADD": redis.sadd(parts[1], Arrays.copyOfRange(parts, 2, parts.length)); System.out.println("OK"); break;
                    case "SMEMBERS": System.out.println(redis.smembers(parts[1])); break;
                    case "HSET": redis.hset(parts[1], parts[2], parts[3]); System.out.println("OK"); break;
                    case "HGET": System.out.println(redis.hget(parts[1], parts[2])); break;
                    case "HGETALL": System.out.println(redis.hgetall(parts[1])); break;
                    case "PUBLISH": redis.publish(parts[1], String.join(" ", Arrays.copyOfRange(parts, 2, parts.length))); break;
                    default: System.out.println("ERR unknown command '" + cmd + "'"); break;
                }
            } catch (Exception e) {
                System.out.println("ERR " + e.getMessage());
            }
        }
        scanner.close();
    }
}
