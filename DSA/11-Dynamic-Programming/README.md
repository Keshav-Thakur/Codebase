# Dynamic Programming

## Pattern Overview

Dynamic Programming solves problems by breaking them into **overlapping subproblems** and storing results to avoid recomputation. Two approaches:
- **Top-Down (Memoization):** Recursive + cache. Natural to write, follows recurrence directly.
- **Bottom-Up (Tabulation):** Iterative, fill table from base cases. Often more space-efficient.

## Core Framework: Defining DP State

Every DP problem follows this template:
1. **Define State:** What does `dp[i]` (or `dp[i][j]`) represent?
2. **Transition:** How does `dp[i]` relate to smaller subproblems?
3. **Base Case:** What are the trivially known values?
4. **Answer:** Which cell holds the final result?
5. **Space Optimization:** Can we reduce dimensions? (Often 2D → 1D, or 1D → O(1))

## DP Categories

### 1D DP (Linear)
| Problem | State | Transition |
|---------|-------|------------|
| Climbing Stairs | `dp[i]` = ways to reach step i | `dp[i] = dp[i-1] + dp[i-2]` |
| House Robber | `dp[i]` = max money up to house i | `dp[i] = max(dp[i-1], dp[i-2]+nums[i])` |
| House Robber II | Circular variant | Run House Robber twice, skip first or last |
| Coin Change | `dp[i]` = min coins for amount i | `dp[i] = min(dp[i-coin]+1)` |
| Decode Ways | `dp[i]` = ways to decode s[0..i] | Check valid 1-digit and 2-digit splits |
| Word Break | `dp[i]` = can s[0..i] be segmented? | `dp[i] = any(dp[j] && s[j..i] in dict)` |
| LIS | `dp[i]` = LIS length ending at i | `dp[i] = max(dp[j]+1) for j < i, nums[j] < nums[i]` |

### 2D DP (Grid / Two Sequences)
| Problem | State | Transition |
|---------|-------|------------|
| Unique Paths | `dp[i][j]` = paths to (i,j) | `dp[i][j] = dp[i-1][j] + dp[i][j-1]` |
| LCS | `dp[i][j]` = LCS of s1[0..i], s2[0..j] | Match: `+1`, else `max(skip either)` |
| Edit Distance | `dp[i][j]` = min edits s1→s2 | `min(insert, delete, replace)` |
| Partition Equal Subset | `dp[j]` = can make sum j? | 0/1 Knapsack |

### Interval DP
| Problem | State | Transition |
|---------|-------|------------|
| Burst Balloons | `dp[l][r]` = max coins in range | Pick LAST balloon to burst in range |

## DP vs Greedy vs Backtracking — Decision Guide

```
Does the problem have OPTIMAL SUBSTRUCTURE?
├── YES → Are subproblems OVERLAPPING?
│   ├── YES → DYNAMIC PROGRAMMING
│   └── NO  → DIVIDE AND CONQUER
└── NO  → Does it need ALL solutions?
    ├── YES → BACKTRACKING
    └── NO  → Can a LOCAL choice lead to GLOBAL optimum?
        ├── YES → GREEDY
        └── NO  → BACKTRACKING / DP
```

**Key signals for DP:**
- "Minimum/maximum/count number of ways"
- "Can you reach/partition/break into...?"
- Choices at each step affect future choices
- Problem can be solved recursively with repeated subproblems

**Key signals for Greedy:**
- Locally optimal = globally optimal (provable)
- Sorting + one-pass often works
- No need to revisit decisions

**Key signals for Backtracking:**
- "Find ALL possible..." / "Generate all..."
- Constraint satisfaction (N-Queens, Sudoku)
- Need to explore and prune search space

## Knapsack Pattern Reference

| Type | Items | Capacity | Decision |
|------|-------|----------|----------|
| 0/1 Knapsack | Use each item once | Fixed | Take or skip |
| Unbounded Knapsack | Use items unlimited times | Fixed | Take (again) or skip |
| Partition Subset | Array elements | Target sum | Include or exclude |
| Coin Change | Coin denominations | Target amount | Use coin or not |

## Space Optimization Tricks

1. **1D → O(1):** If `dp[i]` only depends on `dp[i-1]` and `dp[i-2]`, use two variables.
2. **2D → 1D:** If `dp[i][j]` only depends on current and previous row, use a single row array.
3. **Iterate backwards** for 0/1 knapsack (to avoid using same item twice in 1D).

## Problems in This Section

| # | Problem | Difficulty | Pattern | Key Insight |
|---|---------|------------|---------|-------------|
| 1 | [Climbing Stairs](ClimbingStairs.java) | Easy | 1D DP / Fibonacci | `dp[i] = dp[i-1] + dp[i-2]` |
| 2 | [House Robber](HouseRobber.java) | Medium | 1D DP | Rob or skip: `max(dp[i-1], dp[i-2]+nums[i])` |
| 3 | [House Robber II](HouseRobberII.java) | Medium | 1D DP / Circular | Run twice: skip first OR skip last |
| 4 | [Coin Change](CoinChange.java) | Medium | Unbounded Knapsack | `dp[i] = min(dp[i-coin]+1)` |
| 5 | [Longest Increasing Subsequence](LongestIncreasingSubsequence.java) | Medium | 1D DP / Binary Search | O(N²) DP or O(N log N) patience sort |
| 6 | [Longest Common Subsequence](LongestCommonSubsequence.java) | Medium | 2D DP | Match → diagonal+1, else max(up, left) |
| 7 | [Word Break](WordBreak.java) | Medium | 1D DP | Check all splits against dictionary |
| 8 | [Unique Paths](UniquePaths.java) | Medium | 2D Grid DP | `dp[i][j] = dp[i-1][j] + dp[i][j-1]` |
| 9 | [Edit Distance](EditDistance.java) | Medium | 2D DP | Insert/delete/replace transitions |
| 10 | [Decode Ways](DecodeWays.java) | Medium | 1D DP | Valid single + valid double digit splits |
| 11 | [Partition Equal Subset Sum](PartitionEqualSubsetSum.java) | Medium | 0/1 Knapsack | Can we make sum/2 from elements? |
| 12 | [Burst Balloons](BurstBalloons.java) | Hard | Interval DP | Think LAST balloon burst in range |

## Interview Tips

- **Always start with recursion.** Show brute force, identify overlapping subproblems, then optimize.
- **Draw the DP table** for 2D problems — interviewers love visual dry runs.
- **State your state definition clearly** before writing code: "dp[i] represents..."
- **Mention space optimization** even if not asked — shows depth of understanding.
- **Common follow-up:** "Can you reconstruct the solution?" (trace back through DP table).
