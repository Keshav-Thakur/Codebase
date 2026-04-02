# ⛰️ Heaps (Priority Queue) — Quick Reference

## What Is It?
A **complete binary tree** where every parent is smaller (min-heap) or larger (max-heap) than its children. Efficiently supports getting the min/max element.

## Min-Heap vs Max-Heap
```
MIN-HEAP (parent ≤ children)    MAX-HEAP (parent ≥ children)
        1                              9
       / \                            / \
      3   5                          7   8
     / \                            / \
    7   8                          1   3
```

## Operations & Complexity

| Operation | Complexity |
|-----------|-----------|
| peek() / top | **O(1)** |
| offer() / insert | **O(log N)** |
| poll() / extract min/max | **O(log N)** |
| heapify (build heap) | **O(N)** |
| size() | **O(1)** |
| search | **O(N)** |

## Java PriorityQueue
```java
// Min-Heap (default)
PriorityQueue<Integer> minHeap = new PriorityQueue<>();

// Max-Heap
PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Collections.reverseOrder());
// Or
PriorityQueue<Integer> maxHeap = new PriorityQueue<>((a, b) -> b - a);

// Custom comparator
PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> a[1] - b[1]); // sort by index 1

// Operations
pq.offer(element);    // insert → O(log N)
pq.poll();            // remove & return min/max → O(log N)
pq.peek();            // view min/max → O(1)
pq.size();            // count → O(1)
pq.isEmpty();         // check empty
pq.contains(element); // membership → O(N)
pq.remove(element);   // remove specific → O(N)
```

## When to Use Heaps
✅ **Top-K / Kth largest/smallest** — maintain heap of size K  
✅ **Merge K sorted lists** — K-way merge  
✅ **Running median** — two heaps (max-heap + min-heap)  
✅ **Task scheduling** — process highest priority first  
✅ **Dijkstra's algorithm** — always process closest node  
✅ **Huffman coding** — greedy tree building  

## Common Patterns

### Top-K Frequent Elements
```java
// Step 1: Count frequencies → HashMap
// Step 2: Use min-heap of size K
PriorityQueue<Map.Entry<Integer, Integer>> minHeap =
    new PriorityQueue<>((a, b) -> a.getValue() - b.getValue());
for (Map.Entry<Integer, Integer> entry : freqMap.entrySet()) {
    minHeap.offer(entry);
    if (minHeap.size() > k) minHeap.poll(); // remove smallest frequency
}
// Heap now contains K most frequent elements
```

### Kth Largest (Min-Heap of size K)
```java
PriorityQueue<Integer> minHeap = new PriorityQueue<>();
for (int num : nums) {
    minHeap.offer(num);
    if (minHeap.size() > k) minHeap.poll();
}
return minHeap.peek(); // Kth largest = root of min-heap of size K
```

### Running Median (Two Heaps)
```java
PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Collections.reverseOrder()); // lower half
PriorityQueue<Integer> minHeap = new PriorityQueue<>(); // upper half

void addNum(int num) {
    maxHeap.offer(num);
    minHeap.offer(maxHeap.poll()); // balance
    if (minHeap.size() > maxHeap.size())
        maxHeap.offer(minHeap.poll());
}

double findMedian() {
    if (maxHeap.size() > minHeap.size()) return maxHeap.peek();
    return (maxHeap.peek() + minHeap.peek()) / 2.0;
}
```

### Merge K Sorted Lists
```java
PriorityQueue<ListNode> pq = new PriorityQueue<>((a, b) -> a.val - b.val);
for (ListNode head : lists)
    if (head != null) pq.offer(head);
ListNode dummy = new ListNode(0), curr = dummy;
while (!pq.isEmpty()) {
    ListNode node = pq.poll();
    curr.next = node;
    curr = curr.next;
    if (node.next != null) pq.offer(node.next);
}
return dummy.next;
```

## Heap vs Sorting
| Approach | Time | Use When |
|----------|------|----------|
| Sort + pick K | O(N log N) | Need all elements sorted |
| Heap of size K | **O(N log K)** | Only need top K, K << N |
| Quickselect | **O(N)** avg | Need Kth element only |

## Internal Array Representation
```
For node at index i (0-based):
  Parent:      (i - 1) / 2
  Left child:  2 * i + 1
  Right child: 2 * i + 2
```

## Interview Gotchas
- **Min-heap for Kth LARGEST** — seems counterintuitive but correct
- **Max-heap for Kth SMALLEST** — same logic reversed
- **PriorityQueue is NOT sorted** — only guarantees min/max at root
- **remove(element) is O(N)** — avoid if possible
- **Comparator pitfall**: `(a, b) -> a - b` can overflow for large ints → use `Integer.compare(a, b)`
