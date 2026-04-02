# 📬 Queue — Quick Reference

## What Is It?
A **FIFO (First In, First Out)** data structure. The first element added is the first one removed. Think: line at a ticket counter.

## Types

| Type | Description | Java Class |
|------|-------------|-----------|
| **Queue** | Basic FIFO | `LinkedList`, `ArrayDeque` |
| **Deque** | Double-ended | `ArrayDeque` |
| **PriorityQueue** | Sorted by priority | `PriorityQueue` |
| **BlockingQueue** | Thread-safe, waits | `ArrayBlockingQueue` |

## Operations & Complexity

| Operation | Queue | PriorityQueue |
|-----------|-------|--------------|
| offer(e) / add(e) | **O(1)** | **O(log N)** |
| poll() / remove() | **O(1)** | **O(log N)** |
| peek() | **O(1)** | **O(1)** |
| isEmpty() | **O(1)** | **O(1)** |
| size() | **O(1)** | **O(1)** |

## Java Implementation
```java
// Basic Queue (RECOMMENDED)
Queue<Integer> queue = new LinkedList<>();
// OR
Queue<Integer> queue = new ArrayDeque<>();

queue.offer(1);     // add to rear → O(1)
queue.poll();       // remove from front → O(1)
queue.peek();       // view front → O(1)
queue.isEmpty();    // check empty
queue.size();       // current size

// Deque (double-ended queue)
Deque<Integer> deque = new ArrayDeque<>();
deque.offerFirst(1);   deque.offerLast(2);
deque.pollFirst();     deque.pollLast();
deque.peekFirst();     deque.peekLast();

// PriorityQueue (min-heap by default)
PriorityQueue<Integer> minHeap = new PriorityQueue<>();
PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Collections.reverseOrder());
PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> a[0] - b[0]); // custom
```

## offer() vs add() | poll() vs remove()
| Method | On Failure | Preferred |
|--------|-----------|-----------|
| `offer(e)` | Returns `false` | ✅ Yes |
| `add(e)` | Throws exception | ❌ |
| `poll()` | Returns `null` | ✅ Yes |
| `remove()` | Throws exception | ❌ |
| `peek()` | Returns `null` | ✅ Yes |
| `element()` | Throws exception | ❌ |

## When to Use
✅ **BFS traversal** — level-by-level graph/tree exploration  
✅ **Task scheduling** — process in arrival order  
✅ **Sliding window maximum** — using Deque  
✅ **Top-K problems** — using PriorityQueue  
✅ **Stream processing** — first-come-first-served  

## Common Patterns

### BFS Template (using Queue)
```java
Queue<Node> queue = new LinkedList<>();
queue.offer(startNode);
Set<Node> visited = new HashSet<>();
visited.add(startNode);

while (!queue.isEmpty()) {
    int size = queue.size(); // level size
    for (int i = 0; i < size; i++) {
        Node curr = queue.poll();
        // process curr
        for (Node neighbor : curr.neighbors) {
            if (!visited.contains(neighbor)) {
                visited.add(neighbor);
                queue.offer(neighbor);
            }
        }
    }
}
```

### Sliding Window Maximum (using Deque)
```java
Deque<Integer> deque = new ArrayDeque<>(); // stores indices
for (int i = 0; i < arr.length; i++) {
    // Remove elements outside window
    while (!deque.isEmpty() && deque.peekFirst() < i - k + 1)
        deque.pollFirst();
    // Remove smaller elements (they'll never be max)
    while (!deque.isEmpty() && arr[deque.peekLast()] < arr[i])
        deque.pollLast();
    deque.offerLast(i);
    if (i >= k - 1) result.add(arr[deque.peekFirst()]);
}
```

## Interview Gotchas
- **Queue is an interface** — instantiate with `LinkedList` or `ArrayDeque`
- **PriorityQueue is NOT sorted** — only guarantees min/max at head
- **null elements** — `ArrayDeque` doesn't allow nulls, `LinkedList` does
- **Use offer/poll/peek** — not add/remove/element (avoid exceptions)
