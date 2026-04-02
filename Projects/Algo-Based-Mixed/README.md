# 📂 Algo-Based-Mixed — Algorithm-Focused Interview Problems

> **20 Self-Contained Java Projects** covering the most frequently tested algorithm patterns: Backtracking, Graph Traversal, Greedy, Heap, Sliding Window, and Prefix Sum.

---

## 🎯 What This Folder Covers

This folder is **pure algorithm practice** — the problems you'll encounter in coding rounds. Each file implements a classic algorithm pattern through a practical project with visualization, making abstract algorithms concrete and memorable.

**Core Patterns:** Backtracking, BFS/DFS on Graphs & Grids, Dijkstra, Topological Sort, Min-Heap / Top-K, Sliding Window, Prefix Sum, Trie

---

## 🗂️ File Index

| # | File | Pattern | Algorithm | LeetCode | Difficulty |
|---|------|---------|-----------|----------|------------|
| 1 | `AutocompleteKeyboard.java` | Trie + DFS | Prefix tree traversal | — | ⭐⭐ Medium |
| 2 | `CombinationSumSolver.java` | Backtracking | Pruning, reuse vs single-use | #39, #40, #216 | ⭐⭐ Medium |
| 3 | `CoursePlannerSystem.java` | Topological Sort | DAG scheduling | #207, #210 | ⭐⭐ Medium |
| 4 | `FloodFillVisualizer.java` | BFS/DFS Grid | Connected components | #733 | ⭐ Easy |
| 5 | `GraphCycleDetection.java` | DFS 3-Color | Back edge detection | — | ⭐⭐ Medium |
| 6 | `IslandCounter.java` | DFS/BFS Grid | Connected component counting | #200 | ⭐⭐ Medium |
| 7 | `KthLargestStream.java` | Min-Heap | Online streaming K-th element | #703 | ⭐⭐ Medium |
| 8 | `MazePathFinder.java` | BFS + DFS | Shortest vs all paths | — | ⭐⭐ Medium |
| 9 | `MergeKSortedLists.java` | Min-Heap | K-way merge | #23 | ⭐⭐⭐ Hard |
| 10 | `NetworkDelaySimulator.java` | Dijkstra | Single-source shortest path | #743 | ⭐⭐ Medium |
| 11 | `NQueensVisualizer.java` | Backtracking | Constraint satisfaction | #51, #52 | ⭐⭐⭐ Hard |
| 12 | `PalindromePartitioning.java` | DP + Backtracking | Precompute + enumerate | #131, #132 | ⭐⭐ Medium |
| 13 | `PermutationGenerator.java` | Backtracking | Recursion tree, swap-based | #46, #47 | ⭐⭐ Medium |
| 14 | `ShortestPathFinder.java` | Dijkstra | Weighted graph paths | — | ⭐⭐ Medium |
| 15 | `SlidingWindowLogAnalyzer.java` | Sliding Window | Fixed-size window analysis | — | ⭐⭐ Medium |
| 16 | `SubarraySumVisualizer.java` | Prefix Sum | HashMap frequency trick | #560 | ⭐⭐ Medium |
| 17 | `SudokuSolver.java` | Backtracking | Constraint propagation | #37 | ⭐⭐⭐ Hard |
| 18 | `TaskDependencyResolver.java` | Topological Sort | Kahn's BFS algorithm | — | ⭐⭐ Medium |
| 19 | `TopKFrequentElements.java` | Min-Heap | Frequency counting + heap | #347 | ⭐⭐ Medium |
| 20 | `WordDictionaryWildcards.java` | Trie + DFS | Wildcard pattern matching | #211 | ⭐⭐ Medium |

---

## 📖 Recommended Study Order (By Pattern)

### Pattern 1: BFS/DFS on Grids
The most visual algorithm pattern — great for building intuition.

1. **FloodFillVisualizer** — Paint bucket BFS/DFS, connected components (LeetCode #733)
2. **IslandCounter** — Count connected components, mark-as-visited technique (#200)
3. **MazePathFinder** — BFS for shortest path vs DFS for all paths, parent tracking

### Pattern 2: Graph Algorithms
Build on grid traversal to handle adjacency list graphs.

4. **GraphCycleDetection** — White/Gray/Black 3-color DFS, back edge = cycle
5. **CoursePlannerSystem** — Topological sort for DAGs, prerequisite validation (#207, #210)
6. **TaskDependencyResolver** — Kahn's BFS-based topological sort with in-degree tracking
7. **NetworkDelaySimulator** — Dijkstra from source, unreachable node handling (#743)
8. **ShortestPathFinder** — Full Dijkstra with path reconstruction

### Pattern 3: Backtracking
The essential pattern for combinatorial/NP-complete problems.

9. **PermutationGenerator** — The backtracking template: choose → explore → unchoose (#46, #47)
10. **CombinationSumSolver** — Pruning, reuse vs single-use elements (#39, #40, #216)
11. **PalindromePartitioning** — DP precomputation + backtracking enumeration (#131, #132)
12. **NQueensVisualizer** — Column/diagonal/anti-diagonal constraint sets (#51, #52)
13. **SudokuSolver** — MRV heuristic, row/col/box validation, NP-complete (#37)

### Pattern 4: Heap / Priority Queue (Top-K)
Min-heap is the Swiss army knife for streaming and ranking problems.

14. **KthLargestStream** — Maintain heap of size K, root = answer (#703)
15. **TopKFrequentElements** — Frequency map + min-heap of size K (#347)
16. **MergeKSortedLists** — K-way merge, optimal `O(N log K)` (#23)

### Pattern 5: Sliding Window & Prefix Sum
Two essential `O(N)` techniques for subarray/substring problems.

17. **SlidingWindowLogAnalyzer** — Fixed-size window, event counting, rate calculation
18. **SubarraySumVisualizer** — Prefix sum + HashMap for `O(N)` target finding (#560)

### Pattern 6: Trie
Efficient prefix-based search and matching.

19. **AutocompleteKeyboard** — Trie traversal for autocompletion
20. **WordDictionaryWildcards** — Wildcard `.` matching with DFS backtracking (#211)

---

## 🧠 Algorithm Pattern Cheat Sheet

### Backtracking Template
```
void backtrack(state, choices):
    if goal_reached(state):
        record(state)
        return
    for choice in choices:
        if valid(choice):
            make(choice)          // Choose
            backtrack(next_state) // Explore
            undo(choice)          // Unchoose (backtrack!)
```

### BFS on Grid Template
```
queue.add(start)
visited[start] = true
while (!queue.isEmpty()):
    cell = queue.poll()
    for each neighbor (up, down, left, right):
        if inBounds && !visited && condition:
            visited[neighbor] = true
            queue.add(neighbor)
```

### Dijkstra Template
```
pq.add((0, source))    // (distance, node)
while (!pq.isEmpty()):
    (dist, u) = pq.poll()
    if dist > best[u]: continue  // already found better
    for each (v, weight) in adj[u]:
        if dist + weight < best[v]:
            best[v] = dist + weight
            pq.add((best[v], v))
```

### Prefix Sum + HashMap
```
prefixSum = 0, map = {0: 1}, count = 0
for num in array:
    prefixSum += num
    count += map.getOrDefault(prefixSum - target, 0)
    map[prefixSum]++
```

### Topological Sort (Kahn's BFS)
```
Calculate in-degree for all nodes
Add all nodes with in-degree 0 to queue
while (!queue.isEmpty()):
    node = queue.poll() → add to result
    for each neighbor: in-degree[neighbor]--
        if in-degree[neighbor] == 0: queue.add(neighbor)
if result.size != totalNodes → CYCLE EXISTS
```

---

## 🔢 LeetCode Cross-Reference

| LeetCode # | Problem Name | File |
|-----------|-------------|------|
| #23 | Merge K Sorted Lists | `MergeKSortedLists` |
| #37 | Sudoku Solver | `SudokuSolver` |
| #39, #40, #216 | Combination Sum I/II/III | `CombinationSumSolver` |
| #46, #47 | Permutations I/II | `PermutationGenerator` |
| #51, #52 | N-Queens I/II | `NQueensVisualizer` |
| #131, #132 | Palindrome Partitioning I/II | `PalindromePartitioning` |
| #200 | Number of Islands | `IslandCounter` |
| #207, #210 | Course Schedule I/II | `CoursePlannerSystem` |
| #211 | Design Add and Search Words | `WordDictionaryWildcards` |
| #347 | Top K Frequent Elements | `TopKFrequentElements` |
| #560 | Subarray Sum Equals K | `SubarraySumVisualizer` |
| #703 | Kth Largest Element in a Stream | `KthLargestStream` |
| #733 | Flood Fill | `FloodFillVisualizer` |
| #743 | Network Delay Time | `NetworkDelaySimulator` |

---

## 🚀 How to Run Any File

```bash
# Compile and run
javac NQueensVisualizer.java
java NQueensVisualizer

# Or in one line
javac SudokuSolver.java && java SudokuSolver
```

Each program includes built-in examples, visual output (grids, trees, paths), an interactive REPL, and detailed inline comments with INTERVIEW markers.

---

## 🔗 Prerequisites & Next Steps

**Before this folder:**
- [Beginner](../Beginner/) — Stack, Queue, LinkedList, HashMap fundamentals
- [Intermediate](../Intermediate/) — Trie, Graph basics, Priority Queue

**Complementary:**
- **[DynamicProgramming-Trees-Advanced](../DynamicProgramming-Trees-Advanced/)** — DP patterns, Tree problems (pairs well with this folder!)
- **[Advanced](../Advanced/)** — System Design interviews (different skill from coding rounds)

---

## 💡 Study Tips

1. **Learn the PATTERN, not just the problem** — backtracking template works for permutations, combinations, N-Queens, Sudoku
2. **Always identify the pattern first**: Is it BFS (shortest)? DFS (all paths)? Backtracking (constraints)?
3. **Draw the recursion tree** for every backtracking problem — it reveals pruning opportunities
4. **For heap problems**: ask "Do I need the K largest or K smallest?" — that determines min-heap vs max-heap
5. **Time complexity matters**: know that backtracking is exponential, Dijkstra is `O((V+E) log V)`, prefix sum is `O(N)`
6. **Practice the templates** — write Dijkstra, BFS-grid, and backtracking from memory
