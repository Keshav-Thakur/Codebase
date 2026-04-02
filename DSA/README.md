# 🧠 Complete DSA Pattern Guide — Java Interview Preparation

> **A pattern-first approach to mastering Data Structures & Algorithms.**  
> Don't memorize solutions — understand the WHY behind each pattern.

---

## 📁 Folder Structure

```
DSA/
├── 00-DataStructures/          ← Quick-reference cards for each data structure
│   ├── Arrays.md
│   ├── Strings.md
│   ├── LinkedList.md
│   ├── Stack.md
│   ├── Queue.md
│   ├── HashMap-HashSet.md
│   ├── Trees.md
│   ├── Heaps.md
│   ├── Graphs.md
│   └── Trie.md
│
├── 01-Arrays-Hashing/          ← HashMap tricks, frequency counting, grouping
├── 02-Two-Pointers/            ← Sorted arrays, pair finding, container problems
├── 03-Sliding-Window/          ← Subarray/substring optimization
├── 04-Stack/                   ← Monotonic stack, matching, expression evaluation
├── 05-Binary-Search/           ← Search space reduction, rotated arrays
├── 06-Linked-List/             ← Pointer manipulation, fast/slow, merge
├── 07-Trees/                   ← DFS/BFS traversal, BST operations
├── 08-Heap/                    ← Top-K, median, scheduling
├── 09-Backtracking/            ← Permutations, combinations, constraint satisfaction
├── 10-Graphs/                  ← BFS/DFS, topological sort, connected components
├── 11-Dynamic-Programming/     ← 1D, 2D, knapsack, interval DP
├── 12-Greedy/                  ← Local optimal → global optimal
├── 13-Intervals/               ← Merge, insert, scheduling
├── 14-Bit-Manipulation/        ← XOR tricks, counting bits, masks
├── 15-Tries/                   ← Prefix trees, word search
└── 16-Math-Geometry/           ← Matrix rotation, spiral, math tricks
```

---

## 🗺️ Study Plan — Recommended Order

### Week 1-2: Foundations
| Day | Pattern | Key Problems | Why First? |
|-----|---------|-------------|-----------|
| 1-2 | **Arrays & Hashing** | Two Sum, Group Anagrams, Top K Frequent | HashMap is used EVERYWHERE |
| 3-4 | **Two Pointers** | Valid Palindrome, 3Sum, Container With Most Water | Foundational O(N) technique |
| 5-6 | **Sliding Window** | Best Time to Buy/Sell, Longest Substring Without Repeating | Builds on two pointers |
| 7 | **Stack** | Valid Parentheses, Daily Temperatures | Classic pattern recognition |

### Week 3-4: Core Structures
| Day | Pattern | Key Problems | Why Now? |
|-----|---------|-------------|---------|
| 8-9 | **Binary Search** | Search Rotated Array, Koko Eating Bananas | O(log N) thinking |
| 10-11 | **Linked List** | Reverse, Merge Two Sorted, Linked List Cycle | Pointer manipulation |
| 12-14 | **Trees** | Max Depth, Validate BST, LCA, Level Order | Tree recursion is fundamental |

### Week 5-6: Advanced Patterns
| Day | Pattern | Key Problems | Why Now? |
|-----|---------|-------------|---------|
| 15-16 | **Heap** | Kth Largest, Task Scheduler, Find Median | Priority-based processing |
| 17-18 | **Backtracking** | Subsets, Combination Sum, N-Queens | Recursive enumeration |
| 19-21 | **Graphs** | Number of Islands, Course Schedule, Word Ladder | BFS/DFS at scale |

### Week 7-8: Hard Patterns
| Day | Pattern | Key Problems | Why Now? |
|-----|---------|-------------|---------|
| 22-26 | **Dynamic Programming** | Climbing Stairs → Coin Change → LCS → Edit Distance | Build DP intuition gradually |
| 27-28 | **Greedy & Intervals** | Jump Game, Merge Intervals, Meeting Rooms | Optimization strategies |

### Week 9: Polish
| Day | Pattern | Key Problems | Why Now? |
|-----|---------|-------------|---------|
| 29 | **Bit Manipulation** | Single Number, Counting Bits | Quick wins, niche questions |
| 30 | **Tries & Math** | Implement Trie, Rotate Image | Specialized patterns |

---

## 📐 Pattern Selection Flowchart

```
Is the input SORTED or can it be SORTED?
├── YES → Is it about PAIRS or SECTIONS of the array?
│         ├── PAIRS → Two Pointers
│         └── SECTIONS → Binary Search
└── NO → Is it about SUBARRAYS or SUBSTRINGS?
          ├── YES → Sliding Window or Prefix Sum
          └── NO → Is it about ORDERING or MATCHING?
                    ├── MATCHING → Stack or HashMap
                    └── NO → Is it a TREE or GRAPH?
                              ├── TREE → DFS/BFS recursion
                              ├── GRAPH → BFS/DFS/Topological Sort
                              └── NO → Does it ask for MIN/MAX/COUNT of ways?
                                        ├── Can GREEDY work? → Greedy
                                        └── Overlapping subproblems? → DP
```

---

## 📝 How Each File Is Structured

Every problem file follows this format:

```
1. PROBLEM STATEMENT — Simple, intuitive explanation
2. BRUTE FORCE — First approach, why it's slow
3. OPTIMAL APPROACH — Step-by-step intuition building
4. DRY RUN — Walk through an example
5. JAVA CODE — Clean, commented, with INTERVIEW TIP markers
6. EDGE CASES — What to watch for
7. INTERVIEW TIPS — What the interviewer expects
8. FOLLOW-UPS — Common variations
```

---

## 🏃 How to Use This Guide

1. **Read the Data Structure doc** in `00-DataStructures/` before starting a pattern
2. **Read the pattern README** — understand WHEN to apply the pattern
3. **Try the problem yourself** for 20 minutes before reading the solution
4. **Study the brute force FIRST** — understand why it's suboptimal
5. **Read the optimal approach** — focus on the WHY, not just the code
6. **Trace through the dry run** with pen and paper
7. **Re-implement from memory** the next day

---

## ⏱️ Complexity Cheat Sheet

| Pattern | Typical Time | Typical Space |
|--------|-------------|--------------|
| Two Pointers | O(N) | O(1) |
| Sliding Window | O(N) | O(K) |
| Binary Search | O(log N) | O(1) |
| BFS/DFS (Tree) | O(N) | O(H) |
| BFS/DFS (Graph) | O(V + E) | O(V) |
| Backtracking | O(2^N) or O(N!) | O(N) |
| Dynamic Programming | O(N²) or O(N×M) | O(N) or O(N×M) |
| Heap Operations | O(N log K) | O(K) |
| Trie Operations | O(L) per word | O(total chars) |

---

*Total: 16 patterns • 80+ problems • 10 data structure references*
