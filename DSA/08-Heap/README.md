# Heap / Priority Queue

## Core Patterns

### 1. Top-K Pattern
Use a **min-heap of size K** to efficiently track the K largest elements. The root always holds the Kth largest. Push new elements and pop when size exceeds K.
- **Time:** O(N log K) — each of N elements does a log K heap operation
- **Space:** O(K)
- **When to use:** "Find K largest/smallest", "K most frequent", "K closest"

### 2. Two-Heap Median (Dual Heap)
Maintain two heaps — a **max-heap** for the lower half and a **min-heap** for the upper half. Balance their sizes so the median is always accessible from the tops.
- **Time:** O(log N) per insertion, O(1) for median query
- **Space:** O(N)
- **When to use:** "Find median in a stream", "sliding window median"

### 3. K-Way Merge
Use a **min-heap of size K** to merge K sorted sequences. Always extract the smallest element and push the next element from the same sequence.
- **Time:** O(N log K) where N = total elements
- **Space:** O(K)
- **When to use:** "Merge K sorted lists/arrays", "smallest range covering K lists"

### 4. Scheduling / Greedy with Heap
Use a **max-heap** to greedily pick the highest-priority task. Often combined with a cooldown queue to re-insert tasks after a delay.
- **Time:** O(N log K) where K = unique tasks
- **Space:** O(K)
- **When to use:** "Task scheduler with cooldown", "meeting rooms", "reorganize string"

---

## Problems

| # | Problem | Pattern | Difficulty | File |
|---|---------|---------|------------|------|
| 1 | Kth Largest Element in an Array (#215) | Top-K | Medium | `KthLargestElement.java` |
| 2 | Task Scheduler (#621) | Scheduling | Medium | `TaskScheduler.java` |
| 3 | Find Median from Data Stream (#295) | Two-Heap | Hard | `FindMedianFromDataStream.java` |
| 4 | K Closest Points to Origin (#973) | Top-K | Medium | `KClosestPointsToOrigin.java` |

---

## Interview Tips

- **Min-heap vs Max-heap:** Java's `PriorityQueue` is a min-heap by default. Use `Collections.reverseOrder()` for max-heap.
- **Top-K trick:** For K *largest*, use a **min-heap** of size K (counter-intuitive). The smallest among the K largest is the Kth largest.
- **QuickSelect alternative:** For one-time Top-K queries, QuickSelect gives O(N) average but O(N²) worst case. Mention both in interviews.
- **Two-heap invariant:** Always keep `|maxHeap.size() - minHeap.size()| <= 1`. Rebalance after every insertion.
- **Heap vs Sorting:** Heap is better when K << N or data is streaming. Sorting wins when you need all elements ordered.
