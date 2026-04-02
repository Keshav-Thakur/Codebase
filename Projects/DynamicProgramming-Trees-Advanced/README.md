# 📂 DynamicProgramming-Trees-Advanced — DP, Trees & Optimization

> **20 Self-Contained Java Projects** covering Dynamic Programming patterns, advanced tree structures, greedy optimization, and range query data structures.

---

## 🎯 What This Folder Covers

This folder is the **capstone of algorithm preparation** — Dynamic Programming (the most feared interview topic), advanced tree problems, segment trees, Fenwick trees, and greedy strategies. Mastering these unlocks the hardest coding interview questions.

**Core Topics:** 1D DP, 2D DP, Interval DP, Knapsack, LIS, LCS, Edit Distance, Binary Trees, BST, Segment Tree, Fenwick Tree, Greedy, Huffman Coding

---

## 🗂️ File Index

| # | File | Category | Algorithm/Pattern | LeetCode | Difficulty |
|---|------|----------|------------------|----------|------------|
| 1 | `BalancedBSTGenerator.java` | Trees | BST from sorted data | #108, #109, #98 | ⭐⭐ Medium |
| 2 | `BTreeSerializerDeserializer.java` | Trees | Preorder serialize/deserialize | #297 | ⭐⭐⭐ Hard |
| 3 | `BurstBalloonsSolver.java` | Interval DP | Think "last balloon in range" | #312 | ⭐⭐⭐ Hard |
| 4 | `CoinChangeCalculator.java` | 1D DP | Unbounded knapsack variant | #322, #518 | ⭐⭐ Medium |
| 5 | `EditDistanceCalculator.java` | 2D DP | Levenshtein distance | #72 | ⭐⭐ Medium |
| 6 | `FenwickTree.java` | Range Queries | Binary Indexed Tree | — | ⭐⭐⭐ Hard |
| 7 | `GridPathOptimizer.java` | 2D DP | Matrix path counting/cost | #62, #63, #64, #221 | ⭐⭐ Medium |
| 8 | `HuffmanCodingCompressor.java` | Greedy | Optimal prefix-free encoding | — | ⭐⭐ Medium |
| 9 | `IntervalScheduling.java` | Greedy | Max non-overlapping intervals | #435, #56, #57 | ⭐⭐ Medium |
| 10 | `KnapsackSimulator.java` | DP | 0/1 and unbounded knapsack | — | ⭐⭐ Medium |
| 11 | `LISAnalyzer.java` | 1D DP | Longest Increasing Subsequence | #300 | ⭐⭐ Medium |
| 12 | `LongestCommonSubsequence.java` | 2D DP | LCS with backtracking | #1143 | ⭐⭐ Medium |
| 13 | `LowestCommonAncestor.java` | Trees | Post-order DFS LCA | #236, #235, #1650 | ⭐⭐ Medium |
| 14 | `MatrixChainMultiplication.java` | Interval DP | Optimal parenthesization | — | ⭐⭐ Medium |
| 15 | `MeetingRoomAllocator.java` | Greedy + Heap | Min rooms via sorting + heap | #252, #253 | ⭐⭐ Medium |
| 16 | `MinCostPathFinder.java` | 2D DP | Weighted grid DP vs Dijkstra | #64 | ⭐⭐ Medium |
| 17 | `RangeMinimumQuery.java` | Range Queries | Sparse table, `O(1)` queries | — | ⭐⭐⭐ Hard |
| 18 | `SchedulingWithDeadlines.java` | Greedy | Job sequencing, max profit | — | ⭐⭐ Medium |
| 19 | `SegmentTreeRangeQuery.java` | Range Queries | `O(log N)` queries + updates | — | ⭐⭐⭐ Hard |
| 20 | `WordBreakValidator.java` | 1D DP | String segmentation | #139, #140 | ⭐⭐ Medium |

---

## 📖 Recommended Study Order

### Phase 1: 1D Dynamic Programming
Start with single-dimension DP to build the recurrence-relation mindset.

1. **CoinChangeCalculator** — Min coins + count ways, unbounded knapsack (#322, #518)
2. **LISAnalyzer** — `O(N²)` basic, then `O(N log N)` with patience sorting (#300)
3. **WordBreakValidator** — String segmentation DP, optimize by max word length (#139, #140)
4. **KnapsackSimulator** — The "king of DP": 0/1 vs unbounded, `O(N×W)` complexity

### Phase 2: 2D Dynamic Programming
Extend to two-dimensional state spaces.

5. **GridPathOptimizer** — Path counting, min cost, space optimization to `O(N)` (#62, #63, #64)
6. **LongestCommonSubsequence** — Foundation for many string DP problems (#1143)
7. **EditDistanceCalculator** — Insert/Delete/Replace operations, spell checking (#72)
8. **MinCostPathFinder** — When to use DP vs Dijkstra on grids (#64)

### Phase 3: Interval DP
The hardest DP pattern — think about "what happens LAST in the range."

9. **MatrixChainMultiplication** — Classic interval DP, optimal parenthesization
10. **BurstBalloonsSolver** — Think LAST balloon popped in each range, `O(N³)` (#312)

### Phase 4: Greedy Algorithms
When local optimal choices lead to global optimum.

11. **IntervalScheduling** — Sort by end time for max selection, merge/insert intervals (#435, #56)
12. **MeetingRoomAllocator** — Min rooms via sorting + min-heap (#252, #253)
13. **SchedulingWithDeadlines** — Assign latest available slot ≤ deadline, max profit
14. **HuffmanCodingCompressor** — Frequency-based variable-length codes, min-heap tree building

### Phase 5: Tree Problems
Binary tree algorithms fundamental to interviews.

15. **BalancedBSTGenerator** — Build BST from sorted array via binary search split (#108, #109)
16. **LowestCommonAncestor** — Post-order "both subtrees found → this is LCA" (#236, #235)
17. **BTreeSerializerDeserializer** — Preorder with null markers, recursive rebuild (#297)

### Phase 6: Advanced Range Query Structures
Competitive programming meets interview prep.

18. **FenwickTree** — Binary Indexed Tree, LSB trick `(i & -i)`, `O(log N)` updates/queries
19. **SegmentTreeRangeQuery** — `O(log N)` range queries + updates, lazy propagation
20. **RangeMinimumQuery** — Sparse table: `O(N log N)` build, `O(1)` queries (no updates)

---

## 🧠 DP Pattern Recognition Guide

### How to Identify the DP Pattern

| Signal | Pattern | Example |
|--------|---------|---------|
| "minimum/maximum cost" | Optimization DP | CoinChange, MinCostPath |
| "number of ways" | Counting DP | GridPath, CoinChange (ways) |
| "longest/shortest subsequence" | Sequence DP | LIS, LCS |
| "can you partition/break?" | Decision DP | WordBreak, Knapsack |
| "optimal split of range [i..j]" | Interval DP | MatrixChain, BurstBalloons |
| "with capacity W" | Knapsack DP | 0/1 Knapsack |

### DP Problem-Solving Framework
```
1. Define STATE: What variables describe a subproblem?
   → dp[i], dp[i][j], dp[i][w], dp[i][j] (interval)

2. Define TRANSITION: How does this state relate to smaller states?
   → dp[i] = min(dp[i-coin] + 1) for each coin

3. Define BASE CASE: What's the answer for the smallest subproblem?
   → dp[0] = 0 (0 coins for amount 0)

4. Define ORDER: Process states from small to large
   → Bottom-up: fill table iteratively
   → Top-down: recursion + memoization

5. OPTIMIZE SPACE if possible
   → 2D → 1D when current row only depends on previous row
```

### Greedy vs DP Decision
| Condition | Use |
|-----------|-----|
| Optimal substructure + greedy choice property | Greedy |
| Optimal substructure + overlapping subproblems | DP |
| "Maximize/minimize with constraints" but no greedy proof | Default to DP |

---

## 🔢 LeetCode Cross-Reference

| LeetCode # | Problem Name | File |
|-----------|-------------|------|
| #56, #57, #435 | Merge/Insert/Non-overlapping Intervals | `IntervalScheduling` |
| #62, #63, #64, #221 | Unique Paths, Min Path Sum, Max Square | `GridPathOptimizer` |
| #72 | Edit Distance | `EditDistanceCalculator` |
| #108, #109, #98 | Sorted Array/List to BST, Validate BST | `BalancedBSTGenerator` |
| #139, #140 | Word Break I/II | `WordBreakValidator` |
| #235, #236, #1650 | LCA of BST/Binary Tree | `LowestCommonAncestor` |
| #252, #253 | Meeting Rooms I/II | `MeetingRoomAllocator` |
| #297 | Serialize and Deserialize Binary Tree | `BTreeSerializerDeserializer` |
| #300 | Longest Increasing Subsequence | `LISAnalyzer` |
| #312 | Burst Balloons | `BurstBalloonsSolver` |
| #322, #518 | Coin Change I/II | `CoinChangeCalculator` |
| #1143 | Longest Common Subsequence | `LongestCommonSubsequence` |

---

## 📊 Complexity Quick Reference

| Algorithm | Time | Space |
|-----------|------|-------|
| Coin Change | `O(N × amount)` | `O(amount)` |
| LIS (basic / optimal) | `O(N²)` / `O(N log N)` | `O(N)` |
| LCS | `O(M × N)` | `O(M × N)` → `O(N)` |
| Edit Distance | `O(M × N)` | `O(M × N)` → `O(N)` |
| Knapsack 0/1 | `O(N × W)` | `O(N × W)` → `O(W)` |
| Matrix Chain / Burst Balloons | `O(N³)` | `O(N²)` |
| Segment Tree (build / query / update) | `O(N)` / `O(log N)` / `O(log N)` | `O(N)` |
| Fenwick Tree (query / update) | `O(log N)` / `O(log N)` | `O(N)` |
| Sparse Table (build / query) | `O(N log N)` / `O(1)` | `O(N log N)` |

---

## 🚀 How to Run Any File

```bash
# Compile and run
javac CoinChangeCalculator.java
java CoinChangeCalculator

# Or in one line
javac BurstBalloonsSolver.java && java BurstBalloonsSolver
```

Each program includes built-in examples, DP table visualizations, an interactive REPL, and detailed inline comments with INTERVIEW markers.

---

## 🔗 Prerequisites & Next Steps

**Before this folder:**
- [Beginner](../Beginner/) — Core data structures (Stack, Queue, Arrays)
- [Intermediate](../Intermediate/) — Graphs, Trees, Priority Queue basics

**Complementary:**
- **[Algo-Based-Mixed](../Algo-Based-Mixed/)** — Backtracking, Graph traversal patterns (pairs perfectly with this folder!)
- **[Advanced](../Advanced/)** — System Design interviews (different interview round)

---

## 💡 Study Tips

1. **DP is about states and transitions** — before coding, write the recurrence relation on paper
2. **Start with brute-force recursion** → add memoization → convert to bottom-up tabulation
3. **Draw the DP table** for 2D problems — it makes the pattern visible
4. **For interval DP**: always ask "what happens LAST?" (last balloon popped, last matrix multiplied)
5. **Space optimization**: if row `i` only depends on row `i-1`, use a 1D array
6. **Greedy needs a PROOF** — if you can't prove greedy choice property, use DP instead
7. **Segment Tree vs Fenwick Tree**: Fenwick is simpler but limited to prefix operations; Segment Tree is more general
8. **LCA, Serialize/Deserialize** are top tree interview questions — know them cold
