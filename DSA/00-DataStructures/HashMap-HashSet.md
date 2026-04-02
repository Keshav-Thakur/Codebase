# 🗂️ HashMap & HashSet — Quick Reference

## What Is It?
- **HashMap**: Stores **key-value pairs** with O(1) average lookup
- **HashSet**: Stores **unique elements** with O(1) membership test

Internally both use **hashing** — keys are converted to array indices via a hash function.

## Operations & Complexity

| Operation | HashMap | HashSet |
|-----------|---------|---------|
| put/add | **O(1)** avg | **O(1)** avg |
| get/contains | **O(1)** avg | **O(1)** avg |
| remove | **O(1)** avg | **O(1)** avg |
| containsKey/Value | **O(1)** / O(N) | **O(1)** |
| Worst case (all) | O(N) | O(N) |

> Worst case O(N) happens when all keys hash to same bucket (rare with good hash function).  
> Java 8+: buckets convert to red-black trees at 8 elements → worst case O(log N).

## Java Implementation
```java
// HashMap
Map<String, Integer> map = new HashMap<>();
map.put("key", 1);                      // insert/update → O(1)
map.get("key");                          // get value → O(1)
map.getOrDefault("key", 0);             // get with default → O(1)
map.containsKey("key");                  // check key exists → O(1)
map.containsValue(1);                    // check value exists → O(N)!
map.remove("key");                       // remove → O(1)
map.size();                              // count → O(1)
map.isEmpty();                           // check empty → O(1)
map.keySet();                            // all keys → Set view
map.values();                            // all values → Collection view
map.entrySet();                          // all entries → Set<Map.Entry>

// Useful methods
map.putIfAbsent("key", 0);              // only if key missing
map.merge("key", 1, Integer::sum);      // merge with function
map.compute("key", (k, v) -> v == null ? 1 : v + 1); // compute

// HashSet
Set<Integer> set = new HashSet<>();
set.add(1);                              // add → O(1)
set.contains(1);                         // membership → O(1)
set.remove(1);                           // remove → O(1)
set.size();                              // count → O(1)
```

## Iteration
```java
// HashMap iteration
for (Map.Entry<String, Integer> entry : map.entrySet()) {
    String key = entry.getKey();
    int value = entry.getValue();
}
// Or
map.forEach((key, value) -> System.out.println(key + ": " + value));

// HashSet iteration
for (int val : set) { System.out.println(val); }
```

## Related Map Types

| Type | Ordering | Use Case |
|------|----------|----------|
| `HashMap` | No order | General purpose |
| `LinkedHashMap` | **Insertion order** | LRU Cache, ordered iteration |
| `TreeMap` | **Sorted by key** | Range queries, floor/ceiling |
| `ConcurrentHashMap` | No order | Thread-safe |

## Common Patterns

### Frequency Count
```java
Map<Character, Integer> freq = new HashMap<>();
for (char c : s.toCharArray())
    freq.merge(c, 1, Integer::sum);
// Or: freq.put(c, freq.getOrDefault(c, 0) + 1);
```

### Two Sum with HashMap
```java
Map<Integer, Integer> map = new HashMap<>(); // value → index
for (int i = 0; i < nums.length; i++) {
    int complement = target - nums[i];
    if (map.containsKey(complement))
        return new int[]{map.get(complement), i};
    map.put(nums[i], i);
}
```

### Group by Key (Anagrams)
```java
Map<String, List<String>> groups = new HashMap<>();
for (String s : strs) {
    char[] key = s.toCharArray();
    Arrays.sort(key);
    groups.computeIfAbsent(String.valueOf(key), k -> new ArrayList<>()).add(s);
}
```

### Set Operations
```java
Set<Integer> a = new HashSet<>(Arrays.asList(1, 2, 3));
Set<Integer> b = new HashSet<>(Arrays.asList(2, 3, 4));

// Intersection
Set<Integer> intersection = new HashSet<>(a);
intersection.retainAll(b); // {2, 3}

// Union
Set<Integer> union = new HashSet<>(a);
union.addAll(b); // {1, 2, 3, 4}

// Difference
Set<Integer> diff = new HashSet<>(a);
diff.removeAll(b); // {1}
```

## When to Use
✅ **O(1) lookup** by key — frequency counting, duplicate detection  
✅ **Two Sum pattern** — complement lookup  
✅ **Grouping** — group anagrams, categorize by key  
✅ **Caching** — memoization in DP  
✅ **Visited tracking** — graph/tree traversal  

## Interview Gotchas
- **Mutable keys** — NEVER use mutable objects as HashMap keys
- **equals() + hashCode()** — must override both for custom key objects
- **containsValue() is O(N)** — not O(1) like containsKey()
- **Null keys** — HashMap allows 1 null key, TreeMap does NOT
- **Hash collisions** — know that chaining + tree conversion handles them
- **Load factor** — default 0.75, rehash doubles capacity when exceeded
