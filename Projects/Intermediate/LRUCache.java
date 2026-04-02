import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * ============================================================
 * LRU CACHE IMPLEMENTATION
 * ============================================================
 *
 * CONCEPT: LRU (Least Recently Used) Cache evicts the least
 * recently accessed item when the cache is full. Used in OS page
 * replacement, database caching, CDN caching, browser cache, etc.
 *
 * DATA STRUCTURES:
 * - HashMap<Key, Node>  → O(1) lookup by key
 * - Doubly Linked List  → O(1) add/remove (maintains access order)
 *
 * WHY DOUBLY LINKED LIST + HASHMAP?
 *   HashMap alone can't track order.
 *   LinkedList alone can't do O(1) lookup.
 *   Combined → O(1) for both get() and put().
 *
 * OPERATIONS:
 *   get(key)       → O(1) — return value, move node to head (most recent)
 *   put(key, val)  → O(1) — add/update, move to head, evict tail if full
 *
 * INTERVIEW: LeetCode #146 — one of the most-asked design problems.
 *
 * EVICTION LOGIC:
 *   Head = most recently used
 *   Tail = least recently used → evict this one
 *
 * SENTINEL NODES (Dummy Head & Tail):
 *   Simplify edge cases — no null checks for head/tail removal.
 *   head.next = actual first node
 *   tail.prev = actual last node
 * ============================================================
 */
public class LRUCache {

    /**
     * DOUBLY LINKED LIST NODE
     * INTERVIEW: Must store both key AND value.
     * Key is needed during eviction to remove from HashMap!
     */
    static class DLLNode {
        int key;
        int value;
        DLLNode prev;
        DLLNode next;

        DLLNode(int key, int value) {
            this.key = key;
            this.value = value;
        }
    }

    // --- Core data structures ---
    private Map<Integer, DLLNode> cache;  // key → node for O(1) lookup
    private int capacity;
    private int size;

    // Sentinel (dummy) nodes — eliminates null checks at boundaries
    // INTERVIEW: This is an important design trick!
    //   dummyHead ↔ [MRU] ↔ ... ↔ [LRU] ↔ dummyTail
    private DLLNode dummyHead;
    private DLLNode dummyTail;

    public LRUCache(int capacity) {
        this.capacity = capacity;
        this.size = 0;
        this.cache = new HashMap<>();

        // Initialize sentinel nodes and link them
        dummyHead = new DLLNode(-1, -1);
        dummyTail = new DLLNode(-1, -1);
        dummyHead.next = dummyTail;
        dummyTail.prev = dummyHead;
    }

    // ==================== CORE API ====================

    /**
     * GET — O(1)
     * INTERVIEW WALKTHROUGH:
     * 1. Check HashMap for key
     * 2. If found → move node to head (mark as most recently used)
     * 3. Return value (or -1 if not found)
     */
    public int get(int key) {
        DLLNode node = cache.get(key);
        if (node == null) {
            return -1; // Cache miss
        }
        // Cache hit — move to head (most recently used position)
        moveToHead(node);
        return node.value;
    }

    /**
     * PUT — O(1)
     * INTERVIEW WALKTHROUGH:
     * 1. If key exists → update value, move to head
     * 2. If key doesn't exist:
     *    a. Create new node, add to head, add to HashMap
     *    b. If over capacity → evict LRU (tail node)
     */
    public void put(int key, int value) {
        DLLNode existing = cache.get(key);

        if (existing != null) {
            // Key exists — update value and move to head
            existing.value = value;
            moveToHead(existing);
        } else {
            // New key — create node
            DLLNode newNode = new DLLNode(key, value);

            // Add to HashMap and linked list
            cache.put(key, newNode);
            addToHead(newNode);
            size++;

            // EVICTION: If over capacity, remove LRU (tail)
            if (size > capacity) {
                DLLNode tailNode = removeTail();
                // INTERVIEW KEY: We need the key stored in the node
                // to remove it from the HashMap!
                cache.remove(tailNode.key);
                size--;
            }
        }
    }

    // ==================== LINKED LIST HELPERS ====================

    /**
     * ADD TO HEAD — Insert node right after dummyHead
     * dummyHead ↔ [NEW] ↔ [old first] ↔ ... ↔ dummyTail
     */
    private void addToHead(DLLNode node) {
        node.prev = dummyHead;
        node.next = dummyHead.next;
        dummyHead.next.prev = node;
        dummyHead.next = node;
    }

    /**
     * REMOVE NODE — Detach a node from its current position
     * INTERVIEW: Because it's doubly linked, we can remove
     * any node in O(1) without traversal!
     */
    private void removeNode(DLLNode node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    /**
     * MOVE TO HEAD — Remove from current position + add to head
     * This marks the node as "most recently used"
     */
    private void moveToHead(DLLNode node) {
        removeNode(node);
        addToHead(node);
    }

    /**
     * REMOVE TAIL — Remove and return the LRU node
     * The node just before dummyTail is the LRU node
     */
    private DLLNode removeTail() {
        DLLNode tailNode = dummyTail.prev;
        removeNode(tailNode);
        return tailNode;
    }

    // ==================== VISUALIZATION ====================

    public void display() {
        System.out.print("  Cache [MRU → LRU]: ");
        DLLNode curr = dummyHead.next;
        while (curr != dummyTail) {
            System.out.print("(" + curr.key + ":" + curr.value + ")");
            if (curr.next != dummyTail) System.out.print(" → ");
            curr = curr.next;
        }
        System.out.println("  [size=" + size + "/" + capacity + "]");
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== LRU Cache Implementation =====\n");

        // Demo with capacity 3
        System.out.println("--- Demo: Capacity = 3 ---");
        LRUCache lru = new LRUCache(3);

        System.out.println("put(1, 100)"); lru.put(1, 100); lru.display();
        System.out.println("put(2, 200)"); lru.put(2, 200); lru.display();
        System.out.println("put(3, 300)"); lru.put(3, 300); lru.display();

        System.out.println("\nget(1) = " + lru.get(1) + "  ← moves key 1 to head");
        lru.display();

        System.out.println("\nput(4, 400)  ← capacity exceeded, evicts LRU (key 2)");
        lru.put(4, 400); lru.display();

        System.out.println("\nget(2) = " + lru.get(2) + "  ← cache miss (was evicted)");
        lru.display();

        System.out.println("\nput(3, 333)  ← update existing key 3");
        lru.put(3, 333); lru.display();

        // Interactive mode
        System.out.println("\n--- Interactive Mode ---");
        Scanner scanner = new Scanner(System.in);
        LRUCache interactive = new LRUCache(3);

        boolean running = true;
        while (running) {
            System.out.println("\n1. put(key, value)  2. get(key)  3. display  4. exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt();
            switch (choice) {
                case 1:
                    System.out.print("Key: "); int k = scanner.nextInt();
                    System.out.print("Value: "); int v = scanner.nextInt();
                    interactive.put(k, v);
                    interactive.display();
                    break;
                case 2:
                    System.out.print("Key: "); int gk = scanner.nextInt();
                    System.out.println("Result: " + interactive.get(gk));
                    interactive.display();
                    break;
                case 3: interactive.display(); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
