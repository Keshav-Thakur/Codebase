# Chapter 6: Collections Framework

> The Collections Framework is the **single most tested topic** in Java interviews. Interviewers use it to gauge your understanding of data structures, concurrency, memory, and API design — all in one chapter.

---

## Part 1: Theory Questions (25)

---

**Q1: Draw the Collection hierarchy. Where does Map fit?**

```
                    Iterable
                       |
                   Collection
                  /    |      \
               List   Set    Queue
              /   \    |  \      \
     ArrayList  LinkedList  HashSet  TreeSet  PriorityQueue
                           |
                      LinkedHashSet

        Map (separate hierarchy — NOT a Collection)
       /    |        \
  HashMap  TreeMap  LinkedHashMap
      |
  ConcurrentHashMap
```

- `Collection` extends `Iterable` — every collection is iterable via for-each.
- `Map` is **not** part of `Collection` hierarchy. It maps keys to values, not a group of elements.
- `List` — ordered, allows duplicates, index-based access.
- `Set` — no duplicates, may or may not be ordered.
- `Queue` — FIFO (usually), supports `offer/poll/peek`.
- `Deque` extends `Queue` — double-ended (ArrayDeque, LinkedList).

⚡ **Follow-up Trap:** *"Does Map extend Collection?"* — No. They share `java.util` but are separate hierarchies. `Map` has `entrySet()`, `keySet()`, `values()` which return `Collection` views.

---

**Q2: ArrayList vs LinkedList — internal structure and when to use which?**

| Aspect | ArrayList | LinkedList |
|--------|-----------|------------|
| Internal structure | Resizable `Object[]` array | Doubly-linked list of `Node` objects |
| Random access `get(i)` | O(1) — direct index | O(n) — traverse from head/tail |
| Add at end | Amortized O(1) | O(1) |
| Add at middle | O(n) — shift elements | O(1) if you have the node, O(n) to find it |
| Memory per element | ~4 bytes (reference) | ~24 bytes (prev + next + item + node overhead) |
| Cache locality | Excellent — contiguous memory | Poor — nodes scattered in heap |
| Iterator removal | O(n) — shifts | O(1) |

**Bottom line:** Use `ArrayList` in 99% of cases. LinkedList's theoretical O(1) insert advantage is destroyed by cache misses and pointer chasing. Even for queue use cases, prefer `ArrayDeque`.

```java
// ArrayList grows by 50% when full
// oldCapacity + (oldCapacity >> 1)
List<String> list = new ArrayList<>(100); // pre-size if you know capacity
```

💡 **Real-world Insight:** LinkedIn's engineering team publicly stated they replaced all LinkedList usage with ArrayList/ArrayDeque and saw measurable performance improvement. Joshua Bloch (LinkedList author) has said he almost never uses it.

---

**Q3: How does HashMap work internally?**

HashMap uses an **array of buckets** (called `table`), where each bucket is a linked list (or a tree after threshold).

**Put operation:**
1. Compute `hash(key)` — spreads high bits into low bits: `(h = key.hashCode()) ^ (h >>> 16)`
2. Find bucket index: `index = hash & (n - 1)` where `n` = table length
3. If bucket is empty → insert new `Node`
4. If bucket has entries → traverse chain:
   - If key matches (`hash == hash && (key == k || key.equals(k))`) → replace value
   - Else → append to chain
5. If chain length ≥ **TREEIFY_THRESHOLD (8)** and table size ≥ 64 → convert to red-black tree
6. If size > capacity × loadFactor → **resize** (double the table)

```java
// Simplified internal Node structure
static class Node<K,V> {
    final int hash;
    final K key;
    V value;
    Node<K,V> next;
}
```

⚡ **Follow-up Trap:** *"Why XOR the high bits with low bits?"* — Because `hash & (n-1)` only uses the low bits. If all keys have the same low bits but different high bits, you get clustering. The XOR spread prevents this.

---

**Q4: Why must HashMap capacity be a power of 2?**

When capacity is a power of 2 (e.g., 16, 32, 64...):
- `n - 1` produces a bitmask of all 1s: `16 - 1 = 0b1111`
- `hash & (n - 1)` is equivalent to `hash % n` but **much faster** (bitwise vs division)
- During resize, each node either stays in the same bucket or moves to `oldIndex + oldCapacity` — no full rehash needed

```java
// If capacity = 16, n-1 = 15 = 0b00001111
// hash = 0b10110101
// index = 0b10110101 & 0b00001111 = 0b0101 = 5

// After resize to 32, n-1 = 31 = 0b00011111
// Same hash checks bit 4: if 0 → stays at 5, if 1 → moves to 5+16=21
```

💡 **Real-world Insight:** If you pass a non-power-of-2 to the constructor (e.g., `new HashMap<>(10)`), it rounds up to 16 internally using `tableSizeFor()`.

---

**Q5: What is the load factor and when does resize happen?**

- **Default load factor:** 0.75 — a balance between space and time efficiency
- **Resize trigger:** when `size > capacity × loadFactor` (e.g., 16 × 0.75 = 12 entries trigger resize)
- **Resize operation:** creates a new table of 2× capacity, redistributes all entries

| Load Factor | Trade-off |
|-------------|-----------|
| Low (0.5) | More memory, fewer collisions, faster lookups |
| High (1.0) | Less memory, more collisions, slower lookups |
| Default (0.75) | Good balance for most use cases |

```java
// Pre-sizing to avoid resizes:
// If you know you'll have 1000 entries:
// capacity needed = 1000 / 0.75 = 1334, rounds to 2048
Map<String, String> map = new HashMap<>(1334); // avoids mid-population resizes
```

⚡ **Follow-up Trap:** *"What's the time complexity of resize?"* — O(n). Every entry must be repositioned. This is why pre-sizing matters for large maps.

---

**Q6: What happens when a HashMap bucket converts to a tree?**

- **TREEIFY_THRESHOLD = 8:** If a bucket's chain length reaches 8 AND table capacity ≥ 64, the linked list converts to a **red-black tree**.
- **UNTREEIFY_THRESHOLD = 6:** If tree size drops to 6 (due to removals), it converts back to a linked list.
- **MIN_TREEIFY_CAPACITY = 64:** If table is smaller than 64, it resizes instead of treeifying.

**Why 8?** Under random hashing, the probability of 8 nodes in one bucket follows a Poisson distribution and is approximately 0.00000006. So treeification is rare and only handles pathological cases (bad hashCode).

**Why red-black tree?** Guarantees O(log n) worst-case lookup in a degenerate bucket, vs O(n) for a linked list.

```java
// Tree node extends LinkedHashMap.Entry which extends Node
static final class TreeNode<K,V> extends LinkedHashMap.Entry<K,V> {
    TreeNode<K,V> parent;
    TreeNode<K,V> left;
    TreeNode<K,V> right;
    TreeNode<K,V> prev;
    boolean red;
}
```

---

**Q7: ConcurrentHashMap — Java 7 vs Java 8 approach?**

| Aspect | Java 7 (Segment locking) | Java 8 (CAS + synchronized) |
|--------|--------------------------|------------------------------|
| Structure | Array of 16 Segments, each a mini-HashMap | Single `Node[]` table (like HashMap) |
| Locking | `ReentrantLock` per Segment | `synchronized` on first node of each bucket |
| Concurrency level | Fixed at creation (default 16) | Scales with table size (one lock per bucket) |
| Null keys/values | Not allowed | Not allowed |
| Read operations | Lock-free (volatile reads) | Lock-free (volatile reads + CAS) |
| Tree support | No | Yes (same treeification as HashMap) |

```java
// Java 8 ConcurrentHashMap put (simplified):
// 1. If bucket empty → CAS to insert (no lock)
// 2. If bucket has nodes → synchronized(firstNode) { insert/update }
// 3. If tree → synchronized(treeRoot) { insert/update }
```

💡 **Real-world Insight:** Java 8 ConcurrentHashMap also provides `computeIfAbsent()`, `merge()`, `forEach()` with parallelism threshold — making it a concurrent computation engine, not just a thread-safe map.

---

**Q8: How does HashSet work internally?**

HashSet is backed by a **HashMap** where:
- The element you add becomes the **key**
- The value is a **dummy constant object** called `PRESENT`

```java
// Actual OpenJDK source:
public class HashSet<E> extends AbstractSet<E> {
    private transient HashMap<E, Object> map;
    private static final Object PRESENT = new Object();

    public boolean add(E e) {
        return map.put(e, PRESENT) == null;
    }

    public boolean contains(Object o) {
        return map.containsKey(o);
    }

    public boolean remove(Object o) {
        return map.remove(o) == PRESENT;
    }
}
```

This means HashSet inherits all HashMap characteristics: O(1) average lookup, same hashing, same load factor, same treeification.

⚡ **Follow-up Trap:** *"Does each HashSet element waste memory for the PRESENT value?"* — Yes, slightly. Each entry has a 4-byte reference to the shared `PRESENT` object. For memory-critical scenarios with huge sets, consider specialized libraries (Eclipse Collections, HPPC).

---

**Q9: TreeMap vs LinkedHashMap — when to use each?**

| Aspect | TreeMap | LinkedHashMap |
|--------|---------|---------------|
| Ordering | **Sorted** by key (natural or Comparator) | **Insertion order** (or access order) |
| Internal structure | Red-black tree | HashMap + doubly-linked list |
| get/put/remove | O(log n) | O(1) amortized |
| Null keys | Not allowed (can't compare null) | Allowed (one null key) |
| Use case | Range queries, sorted iteration | LRU cache, predictable iteration |

```java
// TreeMap — sorted by key
TreeMap<String, Integer> sorted = new TreeMap<>();
sorted.put("banana", 2);
sorted.put("apple", 1);
sorted.put("cherry", 3);
// Iteration: apple, banana, cherry

// LinkedHashMap — insertion order
LinkedHashMap<String, Integer> ordered = new LinkedHashMap<>();
ordered.put("banana", 2);
ordered.put("apple", 1);
// Iteration: banana, apple

// LinkedHashMap as LRU cache (access-order mode):
LinkedHashMap<K, V> lru = new LinkedHashMap<>(16, 0.75f, true) {
    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > MAX_CACHE_SIZE;
    }
};
```

---

**Q10: Comparable vs Comparator — what's the difference?**

| Aspect | Comparable | Comparator |
|--------|-----------|------------|
| Package | `java.lang` | `java.util` |
| Method | `compareTo(T o)` | `compare(T o1, T o2)` |
| Modifies class? | Yes — class implements it | No — external strategy |
| Number of orderings | One (natural order) | Unlimited |
| Null handling | Must handle yourself | `Comparator.nullsFirst/Last()` |

```java
// Comparable — natural ordering baked into the class
public class Employee implements Comparable<Employee> {
    private String name;
    private int salary;

    @Override
    public int compareTo(Employee other) {
        return Integer.compare(this.salary, other.salary);
    }
}

// Comparator — flexible, external, composable
Comparator<Employee> bySalaryDesc = Comparator.comparingInt(Employee::getSalary).reversed();
Comparator<Employee> byNameThenSalary = Comparator.comparing(Employee::getName)
                                                   .thenComparingInt(Employee::getSalary);
```

⚡ **Follow-up Trap:** *"What if compareTo is inconsistent with equals?"* — TreeSet/TreeMap use `compareTo` for equality, not `equals()`. If `a.compareTo(b) == 0` but `!a.equals(b)`, TreeSet treats them as duplicates but HashSet doesn't. This breaks the `Set` contract.

---

**Q11: Fail-fast vs Fail-safe iterators — how does fail-fast work?**

**Fail-fast** (ArrayList, HashMap, HashSet):
- Collection maintains a `modCount` field
- Iterator snapshots `expectedModCount = modCount` at creation
- On every `next()` call, checks `modCount != expectedModCount` → throws `ConcurrentModificationException`
- Detects structural modifications (add/remove) but NOT value updates

**Fail-safe** (ConcurrentHashMap, CopyOnWriteArrayList):
- Iterate over a snapshot or tolerate concurrent modifications
- Never throw `ConcurrentModificationException`
- May not reflect latest changes

```java
// FAIL-FAST — throws ConcurrentModificationException
List<String> list = new ArrayList<>(Arrays.asList("a", "b", "c"));
for (String s : list) {
    if (s.equals("b")) list.remove(s); // BOOM!
}

// FAIL-SAFE — works fine
List<String> cowList = new CopyOnWriteArrayList<>(Arrays.asList("a", "b", "c"));
for (String s : cowList) {
    if (s.equals("b")) cowList.remove(s); // OK, iterates over snapshot
}
```

💡 **Real-world Insight:** Fail-fast is a **best-effort** mechanism, not guaranteed. In multi-threaded code, it might miss concurrent modifications. Don't rely on it for correctness — use proper synchronization.

---

**Q12: Collections.unmodifiableList vs List.of() vs List.copyOf()?**

| Aspect | `Collections.unmodifiableList()` | `List.of()` (Java 9+) | `List.copyOf()` (Java 10+) |
|--------|----------------------------------|------------------------|----------------------------|
| Creates copy? | No — wraps original | Creates new list | Creates new list |
| Null elements? | Whatever original has | **No** — throws NPE | **No** — throws NPE |
| Reflects changes to original? | **Yes** | N/A | **No** |
| Serializable? | Yes | Yes | Yes |
| Truly immutable? | No — original can change | **Yes** | **Yes** |

```java
List<String> original = new ArrayList<>(Arrays.asList("a", "b"));

// Wraps — original changes are visible!
List<String> unmod = Collections.unmodifiableList(original);
original.add("c");
System.out.println(unmod); // [a, b, c] — SURPRISE!

// Truly immutable — independent copy
List<String> immutable = List.copyOf(original);
original.add("d");
System.out.println(immutable); // [a, b, c] — unaffected
```

⚡ **Follow-up Trap:** *"Are List.of() lists backed by arrays?"* — Internally, Java uses specialized classes: `List12` for 0–2 elements (fields, no array), `ListN` for 3+ (array). This minimizes overhead for small lists.

---

**Q13: PriorityQueue — how does it work?**

PriorityQueue is a **min-heap** backed by a resizable array. It guarantees the **smallest element** (by natural order or Comparator) is always at the head.

**Key properties:**
- `peek()` / `poll()` → O(1) to access min, O(log n) to remove
- `offer()` → O(log n) — sift-up
- `remove(Object)` → O(n) — linear search + O(log n) sift
- **NOT thread-safe** — use `PriorityBlockingQueue` for concurrency
- **NOT fully sorted** — only guarantees heap property, not sorted iteration

```java
// Min-heap (default)
PriorityQueue<Integer> minHeap = new PriorityQueue<>();
minHeap.offer(5);
minHeap.offer(1);
minHeap.offer(3);
minHeap.poll(); // 1

// Max-heap
PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Comparator.reverseOrder());

// Top-K pattern: keep a min-heap of size K
// After processing all elements, the heap contains the K largest elements
```

💡 **Real-world Insight:** PriorityQueue is the go-to for Dijkstra's algorithm, task scheduling, merge-K-sorted-lists, and median-finding (two heaps).

---

**Q14: EnumSet and EnumMap — why are they faster?**

**EnumSet:**
- Internally uses a **bitmask** (`long` for ≤64 enum values, `long[]` for more)
- Each enum constant maps to a bit position (its ordinal)
- `add/remove/contains` → single bitwise operation → **O(1)** with tiny constant
- Uses `RegularEnumSet` (single `long`) or `JumboEnumSet` (`long[]`)

**EnumMap:**
- Backed by a plain `Object[]` array indexed by `ordinal()`
- No hashing, no collision handling, no boxing
- Extremely cache-friendly — contiguous array access

```java
// EnumSet — use instead of bit flags
enum Permission { READ, WRITE, EXECUTE, DELETE }
EnumSet<Permission> perms = EnumSet.of(Permission.READ, Permission.WRITE);
perms.contains(Permission.READ); // bit check: O(1)

// EnumMap — use instead of HashMap<EnumType, V>
EnumMap<Permission, String> descriptions = new EnumMap<>(Permission.class);
descriptions.put(Permission.READ, "Can read files");
```

⚡ **Follow-up Trap:** *"Can you use EnumSet with enums that have more than 64 constants?"* — Yes. It switches to `JumboEnumSet` internally (uses `long[]`). But enums with 64+ constants usually signal a design problem.

---

**Q15: WeakHashMap — how does it work and when to use it?**

WeakHashMap stores keys as **WeakReferences**. When no strong reference to a key exists outside the map, the GC can collect the key, and the entry is automatically removed.

```java
WeakHashMap<Object, String> cache = new WeakHashMap<>();
Object key = new Object();
cache.put(key, "value");

System.out.println(cache.size()); // 1
key = null;                       // remove strong reference
System.gc();                      // hint to GC
// After GC, the entry may be removed
System.out.println(cache.size()); // likely 0
```

**Use cases:**
- Metadata/auxiliary data attached to objects you don't own
- Canonicalization maps
- Listener registries (avoid memory leaks)

**WARNING:** String literals and small Integer values are interned/cached by JVM → they'll never be GC'd → entries will never expire. This is a common pitfall.

💡 **Real-world Insight:** `ThreadLocal` cleanup uses a similar weak-reference mechanism. Frameworks like Hibernate use WeakHashMap-like structures for entity metadata caching.

---

**Q16: IdentityHashMap — when would you use it?**

IdentityHashMap uses `==` (reference equality) instead of `equals()` for key comparison, and `System.identityHashCode()` instead of `hashCode()`.

```java
IdentityHashMap<String, Integer> map = new IdentityHashMap<>();
String s1 = new String("hello");
String s2 = new String("hello");

map.put(s1, 1);
map.put(s2, 2);
System.out.println(map.size()); // 2 — different objects, even though equals() is true

// Regular HashMap would give size 1
```

**Use cases:**
- Serialization frameworks — track object identity to handle circular references
- Object graph traversal — "have I visited this exact object?"
- Proxy/wrapper tracking — map original to proxy by identity

⚡ **Follow-up Trap:** *"Does IdentityHashMap use the same bucket structure as HashMap?"* — No. It uses **open addressing with linear probing** (alternating key, value in a flat `Object[]` array), not separate chaining.

---

**Q17: What is the difference between Iterator and ListIterator?**

| Aspect | Iterator | ListIterator |
|--------|----------|--------------|
| Direction | Forward only | Forward and backward |
| Available on | All Collections | Only `List` |
| Add elements | No | `add()` — insert at cursor |
| Set elements | No | `set()` — replace last returned |
| Get index | No | `nextIndex()`, `previousIndex()` |

```java
List<String> list = new ArrayList<>(Arrays.asList("a", "b", "c"));
ListIterator<String> it = list.listIterator(list.size()); // start at end
while (it.hasPrevious()) {
    System.out.println(it.previous()); // c, b, a
}
```

---

**Q18: What is ArrayDeque and why prefer it over Stack and LinkedList?**

- `Stack` extends `Vector` → synchronized (unnecessary overhead), uses `Enumeration` (legacy)
- `LinkedList` as Deque → poor cache locality, node overhead
- `ArrayDeque` → resizable circular array, **no synchronization**, excellent cache locality

```java
// Use as Stack (LIFO)
Deque<Integer> stack = new ArrayDeque<>();
stack.push(1);
stack.push(2);
stack.pop(); // 2

// Use as Queue (FIFO)
Deque<Integer> queue = new ArrayDeque<>();
queue.offer(1);
queue.offer(2);
queue.poll(); // 1
```

**ArrayDeque** is faster than both Stack and LinkedList for both stack and queue operations. It's the recommended default for both use cases.

⚡ **Follow-up Trap:** *"Does ArrayDeque allow null elements?"* — No! Unlike LinkedList, ArrayDeque prohibits nulls because null is used internally as a sentinel to detect empty slots.

---

**Q19: How does Collections.sort() work internally?**

- Java uses **TimSort** (since Java 7) — a hybrid merge sort + insertion sort
- Stable sort — equal elements maintain relative order
- Time: O(n log n) worst case, O(n) best case (nearly sorted data)
- Space: O(n) for merge operations
- Exploits existing runs (sorted subsequences) in the data
- For primitive arrays (`Arrays.sort(int[])`), Java uses **Dual-Pivot Quicksort** — faster in practice, but unstable

```java
// Sorting with Comparator
List<String> names = Arrays.asList("Charlie", "Alice", "Bob");
names.sort(Comparator.naturalOrder());               // [Alice, Bob, Charlie]
names.sort(Comparator.comparing(String::length));      // [Bob, Alice, Charlie]
```

---

**Q20: What are the thread-safe collection options in Java?**

| Collection | Mechanism | Performance | Use Case |
|------------|-----------|-------------|----------|
| `Vector` / `Hashtable` | Synchronized on every method | Poor — coarse lock | Legacy, avoid |
| `Collections.synchronizedMap()` | Wraps with synchronized block | Poor — entire collection locked | Simple thread safety |
| `ConcurrentHashMap` | CAS + per-bucket synchronized | Excellent — fine-grained | High-concurrency maps |
| `CopyOnWriteArrayList` | Copies entire array on write | Good reads, terrible writes | Read-heavy, small lists (listeners) |
| `ConcurrentSkipListMap` | Lock-free skip list | Good — sorted + concurrent | Sorted concurrent map |
| `BlockingQueue` variants | Locks with conditions | Good | Producer-consumer |

💡 **Real-world Insight:** Spring Framework uses `ConcurrentHashMap` extensively for bean caches. Event listener lists often use `CopyOnWriteArrayList` because listeners are read far more than they are added/removed.

---

**Q21: What is the diamond problem with Collections and Generics?**

Not the inheritance diamond — the **type inference diamond** (`<>` operator, Java 7+):

```java
// Before Java 7
Map<String, List<Integer>> map = new HashMap<String, List<Integer>>();

// Java 7+ — compiler infers type arguments
Map<String, List<Integer>> map = new HashMap<>();
```

But the real interview angle: **bounded wildcards** and PECS:
- `? extends T` → **Producer** — read from it (upper bound)
- `? super T` → **Consumer** — write to it (lower bound)

```java
// PECS: Producer Extends, Consumer Super
public static <T> void copy(List<? super T> dest, List<? extends T> src) {
    for (T item : src) {    // src produces T
        dest.add(item);      // dest consumes T
    }
}
```

---

**Q22: How does HashMap handle null keys?**

- HashMap allows **exactly one null key** and multiple null values
- Null key always maps to **bucket 0** (hash of null is 0)
- ConcurrentHashMap does **NOT** allow null keys or values (ambiguity: does `get()` return null because key is absent or value is null?)
- TreeMap does **NOT** allow null keys (can't call `compareTo()` on null)
- Hashtable does **NOT** allow null keys or values (legacy design)

```java
HashMap<String, String> map = new HashMap<>();
map.put(null, "value for null key");    // OK
map.put("key", null);                    // OK
map.get(null);                           // "value for null key"
```

---

**Q23: What is the Collections.singletonList() and when to use it?**

Returns an **immutable list containing exactly one element**. No array allocation — just stores the single object reference.

```java
List<String> single = Collections.singletonList("only");
// single.add("another"); // throws UnsupportedOperationException
```

Use it when an API requires a `List` but you have exactly one element. More memory-efficient than `Arrays.asList("only")` or `List.of("only")` (pre-Java 9).

**Java 9+:** Prefer `List.of("only")` — same effect, more readable, consistent with `List.of(a, b, c)`.

---

**Q24: How does ConcurrentHashMap.computeIfAbsent() differ from putIfAbsent()?**

```java
ConcurrentHashMap<String, List<String>> map = new ConcurrentHashMap<>();

// putIfAbsent — you must create the value even if key exists
List<String> existing = map.putIfAbsent("key", new ArrayList<>()); // always creates list
if (existing != null) {
    existing.add("item");
} else {
    map.get("key").add("item");
}

// computeIfAbsent — lambda only called if key is absent (lazy)
map.computeIfAbsent("key", k -> new ArrayList<>()).add("item"); // one-liner, atomic
```

`computeIfAbsent` is:
- **Lazy** — avoids creating the value if key exists
- **Atomic** — the mapping function runs while the bucket is locked
- **Cleaner** — returns the existing or newly computed value

⚡ **Follow-up Trap:** *"Can the mapping function in computeIfAbsent call computeIfAbsent on the same map?"* — In ConcurrentHashMap, this can cause **deadlock** if it maps to the same bucket. The bucket is locked during computation.

---

**Q25: What are NavigableMap and NavigableSet?**

`NavigableMap` (implemented by `TreeMap`) and `NavigableSet` (implemented by `TreeSet`) provide navigation methods for sorted collections:

```java
TreeMap<Integer, String> map = new TreeMap<>();
map.put(1, "one"); map.put(3, "three"); map.put(5, "five"); map.put(7, "seven");

map.floorKey(4);      // 3 — greatest key ≤ 4
map.ceilingKey(4);     // 5 — smallest key ≥ 4
map.lowerKey(5);       // 3 — greatest key < 5
map.higherKey(5);      // 7 — smallest key > 5
map.subMap(2, 6);      // {3=three, 5=five} — range view
map.headMap(5);        // {1=one, 3=three}
map.tailMap(5);        // {5=five, 7=seven}
map.descendingMap();   // {7=seven, 5=five, 3=three, 1=one}
```

💡 **Real-world Insight:** NavigableMap is essential for time-series data, scheduling systems, and range-based lookups (e.g., "find the closest timestamp before X").

---

## Part 2: Scenario Questions (20)

---

**Q26: You modify a HashMap key after inserting it. What happens on get()?**

**Disaster.** The `get()` call recomputes the hash of the modified key, which likely maps to a **different bucket**. The entry is still in the old bucket, but the lookup goes to the new bucket → **returns null**.

```java
List<String> key = new ArrayList<>(Arrays.asList("a", "b"));
Map<List<String>, String> map = new HashMap<>();
map.put(key, "value");

key.add("c"); // MUTATE the key — hashCode changes!

map.get(key);          // null — looks in wrong bucket
map.containsKey(key);  // false
map.size();            // 1 — entry is still there, orphaned!
```

**The entry becomes a zombie** — unreachable by key, but still consuming memory. The only way to find it is iterating `entrySet()`.

**Rule:** Always use **immutable objects** as HashMap keys (String, Integer, or your own immutable class with properly overridden `hashCode()` and `equals()`).

---

**Q27: You have 10 million entries in a HashMap. Estimate memory usage. When would you switch?**

**Memory estimation:**

Each HashMap entry costs approximately:
- `Node` object: 32 bytes (object header 16 + hash 4 + key ref 4 + value ref 4 + next ref 4)
- Key object: varies (String average ~80 bytes for 20-char string)
- Value object: varies

For 10M entries with String keys (~20 chars) and Integer values:
```
Entries:    10M × 32 bytes          = ~320 MB (Node objects)
Keys:       10M × ~80 bytes         = ~800 MB (String objects)
Values:     10M × 16 bytes          = ~160 MB (Integer objects)
Table:      16M slots × 4 bytes     = ~64 MB  (internal array, next power of 2)
Total:      ~1.34 GB
```

**When to switch:**
- **Off-heap storage:** Chronicle Map, MapDB — avoids GC pressure
- **Compressed/specialized maps:** Eclipse Collections `IntObjectHashMap` — no boxing
- **Database:** Redis, RocksDB — when data exceeds heap
- **Bloom filter + disk:** when you only need membership testing

💡 **Real-world Insight:** At 10M+ entries, GC pause times become a concern. Large HashMaps create long-lived objects that survive in Old Gen and trigger expensive Full GCs.

---

**Q28: ConcurrentModificationException while iterating and removing. Give 3 fixes.**

**Problem:**
```java
List<String> list = new ArrayList<>(Arrays.asList("a", "b", "c", "d"));
for (String s : list) {
    if (s.equals("b")) list.remove(s); // ConcurrentModificationException!
}
```

**Fix 1: Use Iterator.remove()**
```java
Iterator<String> it = list.iterator();
while (it.hasNext()) {
    if (it.next().equals("b")) it.remove(); // safe — iterator updates modCount
}
```

**Fix 2: Use removeIf() (Java 8+)**
```java
list.removeIf(s -> s.equals("b")); // cleanest, internally uses iterator
```

**Fix 3: Collect-then-remove pattern**
```java
List<String> toRemove = list.stream()
    .filter(s -> s.equals("b"))
    .collect(Collectors.toList());
list.removeAll(toRemove);
```

**Bonus Fix 4: Iterate backwards by index** (for indexed lists)
```java
for (int i = list.size() - 1; i >= 0; i--) {
    if (list.get(i).equals("b")) list.remove(i); // no shifting issues when going backwards
}
```

---

**Q29: You need a cache that auto-evicts entries when memory is low. Which collection?**

Use `WeakHashMap` or a `Map` with `SoftReference` values:

```java
// Option 1: WeakHashMap — keys evicted when no strong reference exists
Map<Key, Value> cache = new WeakHashMap<>();

// Option 2: SoftReference values — evicted only under memory pressure
Map<String, SoftReference<ExpensiveObject>> cache = new ConcurrentHashMap<>();
cache.put("key", new SoftReference<>(computeExpensiveResult()));

SoftReference<ExpensiveObject> ref = cache.get("key");
ExpensiveObject obj = (ref != null) ? ref.get() : null;
if (obj == null) {
    obj = computeExpensiveResult(); // recompute
    cache.put("key", new SoftReference<>(obj));
}
```

**Comparison:**
| Approach | Eviction trigger | Best for |
|----------|-----------------|----------|
| `WeakHashMap` | Key has no strong references | Metadata/aux data |
| `SoftReference` values | JVM under memory pressure | Expensive computations |
| `LinkedHashMap` (LRU mode) | Size exceeds threshold | Bounded caches |
| Caffeine / Guava Cache | Time-based, size-based, weight | Production caches |

💡 **Real-world Insight:** In production, prefer Caffeine over manual SoftReference caches. Caffeine offers eviction policies, statistics, async loading, and is used by Spring's `@Cacheable`.

---

**Q30: TreeMap vs HashMap for storing sorted user records — trade-offs?**

| Aspect | HashMap | TreeMap |
|--------|---------|--------|
| Insertion | O(1) amortized | O(log n) |
| Lookup by key | O(1) amortized | O(log n) |
| Sorted iteration | Must copy + sort: O(n log n) | Natural: O(n) |
| Range queries | Not supported | `subMap()`, `headMap()`, `tailMap()` |
| Memory | Less (array + linked nodes) | More (tree nodes with parent/left/right) |

**Choose HashMap** when:
- You mostly do lookups by exact key
- Sorting is rare or done once at display time
- Dataset is large and performance-critical

**Choose TreeMap** when:
- You frequently need sorted iteration or range queries
- You need `floorKey()`, `ceilingKey()` type operations
- Data is naturally ordered (timestamps, scores, rankings)

```java
// TreeMap wins here — get all users with score between 80-90
TreeMap<Integer, List<User>> byScore = new TreeMap<>();
SortedMap<Integer, List<User>> honorRoll = byScore.subMap(80, 91); // inclusive range
```

---

**Q31: How would you implement an LRU cache using Java collections?**

**LinkedHashMap with access-order mode:**

```java
public class LRUCache<K, V> extends LinkedHashMap<K, V> {
    private final int maxSize;

    public LRUCache(int maxSize) {
        super(maxSize, 0.75f, true); // true = access-order
        this.maxSize = maxSize;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > maxSize;
    }
}

LRUCache<String, String> cache = new LRUCache<>(3);
cache.put("a", "1");
cache.put("b", "2");
cache.put("c", "3");
cache.get("a");       // "a" moves to end (most recently used)
cache.put("d", "4");  // "b" evicted (least recently used)
// Cache: {c=3, a=1, d=4}
```

For thread-safe LRU, wrap with `Collections.synchronizedMap()` or use `ConcurrentLinkedHashMap` / Caffeine.

---

**Q32: You're iterating a ConcurrentHashMap and another thread adds entries. What happens?**

**No exception.** ConcurrentHashMap iterators are **weakly consistent**:
- They reflect the state of the map at some point at or since the creation of the iterator
- They may or may not reflect concurrent modifications
- They never throw `ConcurrentModificationException`
- Each element is returned **at most once** (no duplicates)

```java
ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
map.put("a", 1); map.put("b", 2);

// Thread 1: iterating
for (Map.Entry<String, Integer> e : map.entrySet()) {
    System.out.println(e); // might or might not see entries added by Thread 2
}

// Thread 2: adding
map.put("c", 3);
```

⚡ **Follow-up Trap:** *"Is the size() method accurate during concurrent modifications?"* — No! `size()` is an **estimate** in ConcurrentHashMap. Use `mappingCount()` for a long-valued count, but it's still an estimate.

---

**Q33: You have a List of 1 million elements and need frequent contains() checks. What do you do?**

`List.contains()` is O(n) linear scan. For frequent existence checks:

**Option 1: Convert to HashSet** — O(1) contains
```java
Set<String> lookupSet = new HashSet<>(originalList);
if (lookupSet.contains("target")) { /* O(1) */ }
```

**Option 2: Sort + binary search** — O(log n), no extra memory for primitives
```java
Collections.sort(list);
int idx = Collections.binarySearch(list, "target"); // O(log n)
```

**Decision matrix:**

| Approach | Time | Extra Space | Best when |
|----------|------|------------|-----------|
| HashSet conversion | O(1) per check | O(n) | Many lookups, memory available |
| Sorted + binary search | O(log n) per check | O(1) if sorted in-place | Memory constrained |
| Bloom filter | O(1), probabilistic | O(m) bits | Read-heavy, false positives OK |

---

**Q34: Two objects have the same hashCode() but are not equal. What happens in HashMap?**

This is a **hash collision** — perfectly normal and expected.

1. Both keys map to the **same bucket** (same `hash & (n-1)`)
2. HashMap stores both in the bucket's linked list (or tree if ≥8)
3. On `get()`, HashMap:
   - Goes to the correct bucket
   - Walks the chain, checking **both** `hash == hash` AND `key.equals(k)` for each node
   - Returns the matching value

```java
class BadHash {
    int id;
    @Override public int hashCode() { return 42; } // all same hash!
    @Override public boolean equals(Object o) {
        return o instanceof BadHash && ((BadHash) o).id == this.id;
    }
}
// All entries go to bucket 42 & (n-1)
// Degrades to O(n) linked list, or O(log n) tree after treeification
```

⚡ **Follow-up Trap:** *"What if equals() returns true but hashCode() differs?"* — This **violates the contract**. The objects end up in different buckets, so `get()` will never find the match. The map appears broken.

---

**Q35: How would you make a collection read-only and ensure no one can modify it — even via the original reference?**

```java
// WRONG — wrapping allows original to modify
List<String> original = new ArrayList<>(Arrays.asList("a", "b"));
List<String> unmod = Collections.unmodifiableList(original);
original.add("c"); // unmod now shows [a, b, c]!

// RIGHT — create a truly independent immutable copy
List<String> immutable = List.copyOf(original);         // Java 10+
List<String> immutable2 = List.of("a", "b");            // Java 9+
List<String> immutable3 = Collections.unmodifiableList(
    new ArrayList<>(original)                            // defensive copy
);
```

**For maps:**
```java
Map<String, String> safe = Map.copyOf(mutableMap);       // Java 10+
Map<String, String> safe2 = Map.ofEntries(
    Map.entry("k1", "v1"), Map.entry("k2", "v2")
);
```

---

**Q36: Your application creates thousands of small HashMaps (1-3 entries each). Performance concern?**

Yes — significant overhead:
- Each HashMap allocates an internal `Node[]` of minimum 16 slots
- Object header overhead per Node, per HashMap
- 16-slot table for 2 entries = ~87% wasted space

**Solutions:**
1. **Use `Map.of()` / `Map.entry()`** — Java 9+ creates compact immutable maps
2. **Flatten to arrays** — `Object[]` with alternating key/value
3. **Use specialized libraries** — Eclipse Collections `UnifiedMap` has lower overhead
4. **Reconsider design** — can you use a single larger map with composite keys?

```java
// Map.of() uses compact internal representations
Map<String, Integer> tiny1 = Map.of("a", 1);              // Map1 — 1 field
Map<String, Integer> tiny2 = Map.of("a", 1, "b", 2);      // Map2 — 2 fields
// No Node[], no table, no load factor — minimal memory
```

---

**Q37: You need to count word frequencies in a large text. What's the most efficient approach?**

```java
// Approach 1: merge() — cleanest (Java 8+)
Map<String, Integer> freq = new HashMap<>();
for (String word : words) {
    freq.merge(word, 1, Integer::sum);
}

// Approach 2: compute() — slightly more control
for (String word : words) {
    freq.compute(word, (k, v) -> v == null ? 1 : v + 1);
}

// Approach 3: getOrDefault — classic
for (String word : words) {
    freq.put(word, freq.getOrDefault(word, 0) + 1);
}

// Parallel approach for massive texts:
ConcurrentHashMap<String, LongAdder> concFreq = new ConcurrentHashMap<>();
words.parallelStream().forEach(w ->
    concFreq.computeIfAbsent(w, k -> new LongAdder()).increment()
);
```

💡 **Real-world Insight:** For massive-scale word counting, use `LongAdder` instead of `AtomicLong` — it reduces contention by spreading updates across cells.

---

**Q38: What happens if you use a float/double as a HashMap key?**

**Dangerous.** Floating-point equality is unreliable:

```java
Map<Double, String> map = new HashMap<>();
map.put(0.1 + 0.2, "sum");
map.get(0.3); // null! Because 0.1 + 0.2 = 0.30000000000000004

// Also dangerous:
Double.NaN == Double.NaN           // false
Double.valueOf(Double.NaN).equals(Double.valueOf(Double.NaN)) // true!
// ^^ Because Double.equals() has special NaN handling
```

**Solutions:**
- Use `BigDecimal` as key (with proper rounding)
- Use `long` (e.g., cents instead of dollars)
- Quantize to integer (multiply by scale factor)

---

**Q39: How do you efficiently find the intersection of two large Sets?**

```java
Set<String> setA = new HashSet<>(listA); // 1M elements
Set<String> setB = new HashSet<>(listB); // 1M elements

// Option 1: retainAll — modifies setA in place
Set<String> intersection = new HashSet<>(setA);
intersection.retainAll(setB); // O(min(|A|, |B|))

// Option 2: Stream — creates new set
Set<String> intersection = setA.stream()
    .filter(setB::contains)
    .collect(Collectors.toSet());
```

**Performance tip:** Always iterate the **smaller** set and check `contains()` on the **larger** set.

```java
// Efficient — iterate smaller
Set<String> smaller = setA.size() < setB.size() ? setA : setB;
Set<String> larger = (smaller == setA) ? setB : setA;
Set<String> result = new HashSet<>();
for (String s : smaller) {
    if (larger.contains(s)) result.add(s);
}
```

---

**Q40: You need a Map where entries expire after 30 minutes. What do you use?**

Java's standard library doesn't have a built-in expiring map. Options:

**Option 1: Caffeine (recommended for production)**
```java
Cache<String, String> cache = Caffeine.newBuilder()
    .expireAfterWrite(30, TimeUnit.MINUTES)
    .maximumSize(10_000)
    .build();
cache.put("key", "value");
String val = cache.getIfPresent("key"); // null after 30 min
```

**Option 2: Guava Cache**
```java
Cache<String, String> cache = CacheBuilder.newBuilder()
    .expireAfterWrite(30, TimeUnit.MINUTES)
    .build();
```

**Option 3: DIY with ConcurrentHashMap** (not recommended for production)
```java
ConcurrentHashMap<String, TimestampedValue<V>> map = new ConcurrentHashMap<>();
// Requires manual cleanup thread or lazy eviction on access
```

**Option 4: `DelayQueue` + `ConcurrentHashMap`**
- Store entries in both structures
- Background thread polls `DelayQueue` and removes expired entries from map

---

**Q41: Explain the output: why does this Set have 2 elements?**

```java
Set<int[]> set = new HashSet<>();
set.add(new int[]{1, 2, 3});
set.add(new int[]{1, 2, 3});
System.out.println(set.size()); // 2
```

**Because arrays don't override `equals()` or `hashCode()`** — they inherit from `Object`, which uses reference equality and identity hash.

```java
int[] a = {1, 2, 3};
int[] b = {1, 2, 3};
a.equals(b);                     // false — Object.equals, reference check
a.hashCode() == b.hashCode();    // false — identity hash

// Fix: Wrap in List
Set<List<Integer>> set = new HashSet<>();
set.add(List.of(1, 2, 3));
set.add(List.of(1, 2, 3));
set.size(); // 1 — List overrides equals/hashCode
```

---

**Q42: Your service receives events out of order. You need to process them in order. Which collection?**

**PriorityQueue** (single-threaded) or **PriorityBlockingQueue** (multi-threaded):

```java
// Single-threaded
PriorityQueue<Event> buffer = new PriorityQueue<>(
    Comparator.comparingLong(Event::getSequenceNumber)
);

// Buffer events, process when next expected sequence arrives
buffer.offer(incomingEvent);
while (!buffer.isEmpty() && buffer.peek().getSequenceNumber() == expectedSeq) {
    process(buffer.poll());
    expectedSeq++;
}

// Multi-threaded — producer-consumer pattern
PriorityBlockingQueue<Event> queue = new PriorityBlockingQueue<>(
    100, Comparator.comparingLong(Event::getSequenceNumber)
);
```

For time-windowed reordering (wait up to N seconds for out-of-order events), combine with a `ScheduledExecutorService` to flush periodically.

---

**Q43: You're storing millions of boolean flags indexed by integer IDs. Which collection?**

**`BitSet`** — not technically in Collections Framework but the right answer:

```java
BitSet flags = new BitSet(10_000_000);
flags.set(42);               // set bit 42
flags.get(42);                // true
flags.set(100, 200);          // set range [100, 200)
flags.cardinality();          // count of set bits

// Memory: 10M bits = ~1.2 MB
// vs Boolean[]: 10M × 16 bytes = ~160 MB
// vs HashSet<Integer>: 10M × ~48 bytes = ~480 MB
```

For sparse data (few flags set among millions), a `HashSet<Integer>` may use less memory. But for dense data, `BitSet` wins by two orders of magnitude.

---

**Q44: You have a HashMap<String, List<String>>. How to add to the list without checking if key exists?**

```java
// Java 8+ — computeIfAbsent
Map<String, List<String>> multimap = new HashMap<>();
multimap.computeIfAbsent("key", k -> new ArrayList<>()).add("value");

// Pre-Java 8 — verbose
List<String> list = multimap.get("key");
if (list == null) {
    list = new ArrayList<>();
    multimap.put("key", list);
}
list.add("value");
```

For production multimap needs, consider `Guava's Multimap`:
```java
ListMultimap<String, String> multimap = ArrayListMultimap.create();
multimap.put("key", "value1");
multimap.put("key", "value2");
multimap.get("key"); // [value1, value2]
```

---

**Q45: CopyOnWriteArrayList — when is it better than synchronizedList()?**

| Aspect | CopyOnWriteArrayList | synchronizedList |
|--------|---------------------|------------------|
| Read performance | Excellent — no locking | Requires lock per read |
| Write performance | Terrible — copies entire array | Moderate — just grabs lock |
| Iterator behavior | Snapshot — no CME | Must manually synchronize |
| Memory on write | O(n) copy | O(1) |
| Best for | Read-heavy, small lists | Write-heavy or large lists |

```java
// Perfect use case: listener list (read 1000x, modify 1x)
List<EventListener> listeners = new CopyOnWriteArrayList<>();

// Fire events — no lock needed
for (EventListener listener : listeners) {
    listener.onEvent(event); // iterates over snapshot
}

// Rare add — copies entire array
listeners.add(newListener);
```

⚡ **Follow-up Trap:** *"How big before CopyOnWriteArrayList becomes impractical?"* — Even 1000 elements makes writes expensive (copy 1000 refs + GC pressure). Keep it small — listener lists, small config lists.

---

**Q46: Scenario — You need a bounded, thread-safe queue for a producer-consumer pipeline. Which BlockingQueue?**

| Implementation | Backing | Bounded? | Use Case |
|----------------|---------|----------|----------|
| `ArrayBlockingQueue` | Array | Yes (fixed) | Bounded buffer, backpressure |
| `LinkedBlockingQueue` | Linked nodes | Optional (default unbounded) | High-throughput producer-consumer |
| `SynchronousQueue` | None (handoff) | Zero capacity | Direct handoff between threads |
| `PriorityBlockingQueue` | Heap | No | Priority-based processing |
| `DelayQueue` | Heap | No | Scheduled/delayed tasks |

```java
// Bounded queue — producers block when full, consumers block when empty
BlockingQueue<Task> queue = new ArrayBlockingQueue<>(100);

// Producer
queue.put(task);    // blocks if full (backpressure!)

// Consumer
Task task = queue.take(); // blocks if empty
```

💡 **Real-world Insight:** `ThreadPoolExecutor` uses a `BlockingQueue` internally. The `newFixedThreadPool()` uses `LinkedBlockingQueue` (unbounded — can cause OOM!). For production, always use bounded queues.

---

**Q47: How would you design a system to track the top 100 most visited URLs in real time?**

**Min-heap (PriorityQueue) + HashMap:**

```java
Map<String, Integer> urlCounts = new ConcurrentHashMap<>();
PriorityQueue<Map.Entry<String, Integer>> topK = new PriorityQueue<>(
    Comparator.comparingInt(Map.Entry::getValue)
);

// On each visit:
urlCounts.merge(url, 1, Integer::sum);

// Periodically rebuild top-100:
topK.clear();
for (Map.Entry<String, Integer> entry : urlCounts.entrySet()) {
    if (topK.size() < 100) {
        topK.offer(entry);
    } else if (entry.getValue() > topK.peek().getValue()) {
        topK.poll();
        topK.offer(entry);
    }
}
// topK now contains the 100 most visited URLs
```

For truly real-time at scale: use **Count-Min Sketch** (probabilistic, fixed memory) + **min-heap**.

---

**Q48: Your equals() and hashCode() use different fields. Describe the exact bug.**

```java
class User {
    String name;
    int age;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        User u = (User) o;
        return name.equals(u.name) && age == u.age; // uses name + age
    }

    @Override
    public int hashCode() {
        return Objects.hash(name); // ONLY uses name — BUG!
    }
}
```

**Bug scenario:**
- `User("Alice", 25)` and `User("Alice", 30)` have the **same hashCode** (same name)
- They land in the **same bucket**
- But `equals()` says they're different (different age)
- Both exist in the map — **technically correct but violates intent**

**Reverse bug (worse):**
- If `hashCode()` uses `name + age` but `equals()` only uses `name`
- Two users with same name but different age get different hashes → different buckets
- `get()` can't find them even though they're "equal"
- The `equals/hashCode` contract is **violated** → map is broken

**Rule:** Fields used in `equals()` must be a **subset** of fields used in `hashCode()`. Safest: use the **same fields** for both.

---

**Q49: How would you flatten a Map<String, List<String>> into a single List preserving key information?**

```java
Map<String, List<String>> grouped = Map.of(
    "fruits", List.of("apple", "banana"),
    "vegs", List.of("carrot", "pea")
);

// Option 1: Stream flatMap
List<String> flat = grouped.entrySet().stream()
    .flatMap(e -> e.getValue().stream()
        .map(v -> e.getKey() + ":" + v))
    .collect(Collectors.toList());
// [fruits:apple, fruits:banana, vegs:carrot, vegs:pea]

// Option 2: To pairs
record Pair(String category, String item) {}
List<Pair> pairs = grouped.entrySet().stream()
    .flatMap(e -> e.getValue().stream()
        .map(v -> new Pair(e.getKey(), v)))
    .collect(Collectors.toList());
```

---

**Q50: You discover that your HashMap performance has degraded to O(n) for lookups. Diagnose and fix.**

**Diagnosis checklist:**

1. **Bad hashCode() implementation:**
```java
// All objects return same hash → single bucket → linked list
@Override public int hashCode() { return 1; } // TERRIBLE
```

2. **Key class doesn't override hashCode():**
```java
// Uses Object.identityHashCode — distribution is fine,
// but equals-equivalent keys won't hash the same → "lost" entries
class Key {
    String value;
    @Override public boolean equals(Object o) { ... }
    // Missing hashCode() override!
}
```

3. **Excessive collisions from data pattern:**
   - All keys hash to the same residue after `& (n-1)`
   - Fix: improve hash function or increase initial capacity

**Fixes:**
- Override `hashCode()` using `Objects.hash(field1, field2, ...)`
- Pre-size map: `new HashMap<>(expectedSize * 4 / 3 + 1)`
- Use treeification benefit (Java 8+): O(log n) worst case per bucket
- Profile with JVisualVM/async-profiler to confirm hot bucket

💡 **Real-world Insight:** Java's `String.hashCode()` caches the hash value in a field — calling `hashCode()` on the same string is O(1) after the first call. This is why String is the ideal HashMap key.

---

> **Key Takeaways for Interviews:**
> - HashMap internals (hashing, buckets, treeification, resize) — know this cold.
> - Always pre-size collections when you know the expected size.
> - Immutable keys for maps. Always.
> - `ConcurrentHashMap` over `synchronizedMap()` for concurrent access.
> - `ArrayList` over `LinkedList`. Almost always.
> - `ArrayDeque` over `Stack`. Always.
> - Collections.unmodifiable wraps — List.of/copyOf are truly immutable.
> - `equals/hashCode` contract — interviewers will test broken implementations.

Created file.