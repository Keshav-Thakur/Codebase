import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Scanner;

/**
 * ============================================================
 * LFU CACHE SYSTEM (Least Frequently Used)
 * ============================================================
 *
 * CONCEPT: Evicts the item with the LOWEST access frequency.
 * If tie → evict the LEAST RECENTLY used among them (LRU tiebreaker).
 *
 * LRU vs LFU (Interview Comparison):
 * | Feature        | LRU                  | LFU                    |
 * |---------------|----------------------|------------------------|
 * | Evicts         | Least recently used  | Least frequently used  |
 * | Tracks         | Access recency       | Access count           |
 * | Good for       | Temporal locality    | Popularity-based cache |
 * | Complexity     | O(1) get/put         | O(1) get/put (this impl)|
 *
 * DATA STRUCTURES (O(1) design):
 * 1. keyToValue: HashMap<key, value>
 * 2. keyToFreq: HashMap<key, frequency>
 * 3. freqToKeys: HashMap<freq, LinkedHashSet<key>>
 *    - LinkedHashSet maintains INSERTION ORDER → LRU tiebreaker
 * 4. minFreq: tracks the current minimum frequency
 *
 * INTERVIEW: LeetCode #460 — Hard-level but very commonly asked.
 *
 * WHY LinkedHashSet?
 * - Set → no duplicates
 * - Linked → maintains insertion order (oldest = first = LRU)
 * - O(1) add, remove, iterator().next()
 * ============================================================
 */
public class LFUCache {

    private int capacity;
    private int size;
    private int minFreq; // Current minimum frequency across all keys

    // key → value
    private Map<Integer, Integer> keyToValue;

    // key → access frequency
    private Map<Integer, Integer> keyToFreq;

    // frequency → set of keys with that frequency (insertion-ordered)
    // INTERVIEW: LinkedHashSet preserves insertion order,
    // so the first element is the LEAST RECENTLY used among same-frequency keys
    private Map<Integer, LinkedHashSet<Integer>> freqToKeys;

    public LFUCache(int capacity) {
        this.capacity = capacity;
        this.size = 0;
        this.minFreq = 0;
        this.keyToValue = new HashMap<>();
        this.keyToFreq = new HashMap<>();
        this.freqToKeys = new HashMap<>();
    }

    /**
     * GET — O(1) average
     * INTERVIEW WALKTHROUGH:
     * 1. If key doesn't exist → return -1
     * 2. If key exists:
     *    a. Increment its frequency
     *    b. Move it from old freq bucket to new freq bucket
     *    c. Update minFreq if needed
     *    d. Return value
     */
    public int get(int key) {
        if (!keyToValue.containsKey(key)) {
            return -1; // Cache miss
        }

        // Update frequency
        incrementFrequency(key);
        return keyToValue.get(key);
    }

    /**
     * PUT — O(1) average
     * INTERVIEW WALKTHROUGH:
     * 1. If key exists → update value + increment frequency
     * 2. If key doesn't exist:
     *    a. If at capacity → evict LFU key (with LRU tiebreaker)
     *    b. Add new key with frequency 1
     *    c. Set minFreq = 1 (new key always has freq 1)
     */
    public void put(int key, int value) {
        if (capacity <= 0) return;

        if (keyToValue.containsKey(key)) {
            // Update existing key
            keyToValue.put(key, value);
            incrementFrequency(key);
            return;
        }

        // New key — check capacity
        if (size >= capacity) {
            evict();
        }

        // Add new key with frequency 1
        keyToValue.put(key, value);
        keyToFreq.put(key, 1);
        freqToKeys.computeIfAbsent(1, k -> new LinkedHashSet<>()).add(key);

        // New key always has freq 1, so minFreq = 1
        minFreq = 1;
        size++;
    }

    /**
     * INCREMENT FREQUENCY — Move key from freq bucket to freq+1 bucket
     * INTERVIEW KEY LOGIC:
     * - Remove key from current frequency's set
     * - If that set becomes empty AND it was the minFreq → increment minFreq
     * - Add key to (freq+1) set
     */
    private void incrementFrequency(int key) {
        int freq = keyToFreq.get(key);
        keyToFreq.put(key, freq + 1);

        // Remove from current frequency bucket
        LinkedHashSet<Integer> freqSet = freqToKeys.get(freq);
        freqSet.remove(key);

        // INTERVIEW: If current freq bucket is now empty
        // AND it was the minFreq → bump minFreq up
        if (freqSet.isEmpty()) {
            freqToKeys.remove(freq);
            if (minFreq == freq) {
                minFreq++;
            }
        }

        // Add to new frequency bucket
        freqToKeys.computeIfAbsent(freq + 1, k -> new LinkedHashSet<>()).add(key);
    }

    /**
     * EVICT — Remove the LFU (with LRU tiebreaker) key
     * INTERVIEW WALKTHROUGH:
     * 1. Get the set of keys with minFreq
     * 2. The FIRST element in LinkedHashSet is the LRU among them
     * 3. Remove it from all maps
     */
    private void evict() {
        LinkedHashSet<Integer> minFreqSet = freqToKeys.get(minFreq);

        // First element = oldest inserted = LRU tiebreaker
        // INTERVIEW: iterator().next() on LinkedHashSet gives the first (oldest) element
        int evictKey = minFreqSet.iterator().next();

        // Remove from all maps
        minFreqSet.remove(evictKey);
        if (minFreqSet.isEmpty()) {
            freqToKeys.remove(minFreq);
        }
        keyToValue.remove(evictKey);
        keyToFreq.remove(evictKey);
        size--;

        System.out.println("  [Evicted key " + evictKey + " (freq=" + minFreq + ")]");
    }

    // ==================== VISUALIZATION ====================

    public void display() {
        System.out.println("  Cache state (size=" + size + "/" + capacity + ", minFreq=" + minFreq + "):");
        for (Map.Entry<Integer, Integer> e : keyToValue.entrySet()) {
            int freq = keyToFreq.get(e.getKey());
            System.out.println("    key=" + e.getKey() + " val=" + e.getValue() + " freq=" + freq);
        }
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== LFU Cache System =====\n");

        LFUCache lfu = new LFUCache(3);

        System.out.println("put(1,10)"); lfu.put(1, 10); lfu.display();
        System.out.println("\nput(2,20)"); lfu.put(2, 20); lfu.display();
        System.out.println("\nput(3,30)"); lfu.put(3, 30); lfu.display();

        // Access key 1 twice and key 2 once
        System.out.println("\nget(1) = " + lfu.get(1) + "  ← freq of 1 becomes 2");
        System.out.println("get(1) = " + lfu.get(1) + "  ← freq of 1 becomes 3");
        System.out.println("get(2) = " + lfu.get(2) + "  ← freq of 2 becomes 2");
        lfu.display();

        // Add key 4 → should evict key 3 (lowest freq = 1)
        System.out.println("\nput(4,40)  ← evicts key 3 (freq=1, the least frequent)");
        lfu.put(4, 40); lfu.display();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        LFUCache interactive = new LFUCache(3);
        boolean running = true;
        while (running) {
            System.out.println("\n1. put  2. get  3. display  4. exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt();
            switch (choice) {
                case 1:
                    System.out.print("Key: "); int k = scanner.nextInt();
                    System.out.print("Value: "); int v = scanner.nextInt();
                    interactive.put(k, v); interactive.display(); break;
                case 2:
                    System.out.print("Key: "); int gk = scanner.nextInt();
                    System.out.println("Result: " + interactive.get(gk));
                    interactive.display(); break;
                case 3: interactive.display(); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
