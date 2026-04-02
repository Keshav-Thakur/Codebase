# 📂 Intermediate — System Design Patterns & Advanced Data Structures

> **20 Self-Contained Java Projects** bridging foundational concepts to real-world system design and complex data structure usage.

---

## 🎯 What This Folder Covers

This folder tackles **system design building blocks** and **advanced data structures** through projects modeled after real interview questions. You'll implement caches, search engines, rate limiters, and more — the exact components asked about in mid-to-senior level interviews.

**Core Topics:** Trie, Graph (BFS/DFS), TreeMap, LRU/LFU Cache, Priority Queue, Inverted Index, Interval Trees, System Design Patterns

---

## 🗂️ File Index

| # | File | Topic | Data Structures | LeetCode | Difficulty |
|---|------|-------|----------------|----------|------------|
| 1 | `AutocompleteSystem.java` | Prefix search | Trie | — | ⭐⭐ Medium |
| 2 | `CalendarBooking.java` | Interval conflict detection | TreeMap | #729, #731, #732 | ⭐⭐ Medium |
| 3 | `ChatAppBackend.java` | Multi-DS system design | HashMap, LinkedList, HashSet | — | ⭐⭐⭐ Hard |
| 4 | `DijkstraShortestPath.java` | Weighted shortest path | Min-Heap, PriorityQueue | — | ⭐⭐ Medium |
| 5 | `DistributedCacheSim.java` | Consistent hashing | HashMap, TreeMap | — | ⭐⭐⭐ Hard |
| 6 | `EventBookingSystem.java` | Range queries | TreeMap | — | ⭐⭐ Medium |
| 7 | `ExpressionEvaluator.java` | Infix → Postfix | Stack, Queue | — | ⭐⭐ Medium |
| 8 | `FileSystemSimulator.java` | N-ary tree filesystem | Tree, HashMap | #588 | ⭐⭐ Medium |
| 9 | `FriendRecommendation.java` | Social graph analysis | Graph (Adj. List), BFS | — | ⭐⭐ Medium |
| 10 | `LFUCache.java` | Frequency-based eviction | HashMap, LinkedHashSet | #460 | ⭐⭐⭐ Hard |
| 11 | `LRUCache.java` | Recency-based eviction | HashMap, Doubly Linked List | #146 | ⭐⭐⭐ Hard |
| 12 | `LogAnalyzer.java` | Frequency aggregation | HashMap, TreeMap, PriorityQueue | — | ⭐⭐ Medium |
| 13 | `NewsFeedSystem.java` | K-way merge feeds | HashMap, LinkedList, Min-Heap | #355 | ⭐⭐⭐ Hard |
| 14 | `RateLimiter.java` | Token bucket algorithm | Queue, HashMap | — | ⭐⭐ Medium |
| 15 | `SearchEngineIndexing.java` | Full-text search | HashMap, TreeMap, HashSet | — | ⭐⭐ Medium |
| 16 | `SpellCheckerTrie.java` | Edit distance suggestions | Trie, HashMap | — | ⭐⭐ Medium |
| 17 | `StockPriceTracker.java` | Multi-query timeseries | HashMap, TreeMap, Deque | #2034 | ⭐⭐ Medium |
| 18 | `TaskScheduler.java` | Priority-based execution | Min-Heap (PriorityQueue) | — | ⭐⭐ Medium |
| 19 | `URLShortener.java` | Base62 encoding | HashMap (2 maps) | — | ⭐⭐ Medium |
| 20 | `WordLadder.java` | BFS word transformation | BFS, HashSet | #127, #126 | ⭐⭐ Medium |

---

## 📖 Recommended Study Order

### Phase 1: Trie — The Prefix Tree
Essential for autocomplete, spell check, and dictionary problems.

1. **AutocompleteSystem** — Trie basics, DFS for completions, `O(L)` search
2. **SpellCheckerTrie** — Edit distance 1 suggestions, candidate generation

### Phase 2: Graph Algorithms
Build on BFS/DFS from Beginner folder; apply to real-world problems.

3. **DijkstraShortestPath** — Priority queue shortest path, greedy relaxation
4. **FriendRecommendation** — Social graph BFS, mutual friends, centrality
5. **WordLadder** — Implicit graph BFS, wildcard patterns (LeetCode #127)

### Phase 3: Caching — Most-Asked System Design Topic
Caching is asked in almost every system design interview.

6. **LRUCache** — HashMap + Doubly Linked List for `O(1)` get/put (LeetCode #146)
7. **LFUCache** — Frequency tracking, tiebreaker with LRU (LeetCode #460)
8. **DistributedCacheSim** — Consistent hashing, virtual nodes, replication

### Phase 4: TreeMap & Interval Problems
Master sorted map operations for range and interval queries.

9. **CalendarBooking** — Interval overlap detection, sweep line technique
10. **EventBookingSystem** — `floorKey` / `ceilingKey`, `O(log n)` range queries
11. **StockPriceTracker** — Multiple DS for different query types

### Phase 5: Stack & Expression Processing
12. **ExpressionEvaluator** — Shunting Yard algorithm, operator precedence

### Phase 6: System Design Mini-Projects
Tie together multiple data structures into cohesive systems.

13. **URLShortener** — Base62 encoding, bidirectional maps, collision handling
14. **RateLimiter** — Token bucket, backpressure, rate limiting strategies
15. **SearchEngineIndexing** — Inverted index, TF-IDF, tokenization
16. **LogAnalyzer** — Top-K with heap, pattern matching, aggregation
17. **FileSystemSimulator** — N-ary tree, composite pattern, path parsing
18. **TaskScheduler** — Heap-based scheduling strategies
19. **NewsFeedSystem** — Fan-out on read, K-way merge (Twitter design!)
20. **ChatAppBackend** — Multi-structure system combining all concepts

---

## 🧠 Key Interview Concepts by Topic

### Trie (Prefix Tree)
- `O(L)` insert/search where L = word length (not collection size!)
- Use cases: autocomplete, dictionary, spell check, IP routing
- Can be enhanced with frequency counts for ranking

### LRU / LFU Cache
- **LRU**: HashMap + Doubly Linked List → `O(1)` everything
- **LFU**: Maintains frequency buckets, evicts lowest-frequency item
- **Sentinel nodes**: Eliminate null checks for head/tail operations
- **Key insight**: Store key in the DLL node for eviction-time HashMap removal

### Dijkstra's Algorithm
- Greedy approach: always process the closest unvisited node
- Requires **non-negative** weights (use Bellman-Ford for negative)
- Time: `O((V + E) log V)` with min-heap

### TreeMap
- Sorted keys with `O(log n)` operations
- Killer methods: `floorKey()`, `ceilingKey()`, `subMap()`
- Perfect for interval problems, calendar booking, stock tracking

### Inverted Index
- Maps term → set of documents (reverse of document → terms)
- Foundation of search engines, log analysis, and full-text search
- Combined with TF-IDF for relevance scoring

---

## 🚀 How to Run Any File

```bash
# Compile and run
javac LRUCache.java
java LRUCache

# Or in one line
javac WordLadder.java && java WordLadder
```

Each program includes built-in test cases, an interactive REPL, inline comments, and INTERVIEW markers highlighting key concepts.

---

## 🔗 Prerequisites & Next Steps

**Before this folder:** Complete [Beginner](../Beginner/) — Stack, Queue, LinkedList, HashMap fundamentals

**After this folder:**
- **[Advanced](../Advanced/)** — Full system design: distributed systems, message queues, multi-level caching
- **[Algo-Based-Mixed](../Algo-Based-Mixed/)** — Algorithm-heavy: backtracking, graph traversal, sliding window
- **[DP-Trees-Advanced](../DynamicProgramming-Trees-Advanced/)** — Dynamic programming, segment trees, greedy optimization

---

## 💡 Study Tips

1. **LRU Cache and Dijkstra are top-10 interview questions** — implement them from memory
2. **For system design**: focus on trade-offs (why HashMap + DLL? why not just LinkedHashMap?)
3. **Draw the data structures** before coding — especially for cache problems
4. **Test edge cases**: empty cache, single element, capacity of 1, eviction order
5. **Know the LeetCode numbers** — interviewers often reference these directly
6. **Compare related files**: LRU vs LFU, AutocompleteSystem vs SpellCheckerTrie
