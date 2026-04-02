# Backtracking

## Core Template — Choose / Explore / Unchoose

```
backtrack(state, choices):
    if goal_reached(state):
        add state to results
        return
    for choice in choices:
        if valid(choice):
            make choice          ← CHOOSE
            backtrack(state)     ← EXPLORE
            undo choice          ← UNCHOOSE (backtrack)
```

Every backtracking problem follows this skeleton. The three parts vary per problem:
- **Choose**: Add element to current path, mark cell visited, place queen
- **Explore**: Recurse with updated state
- **Unchoose**: Remove element, unmark cell, remove queen

## When to Use Backtracking

| Signal | Example |
|--------|---------|
| "Generate all…" | All subsets, permutations, combinations |
| "Find all valid…" | Palindrome partitions, N-Queens solutions |
| Constraint satisfaction | Sudoku, N-Queens, word search |
| Choices with undo | Path finding in grid, combination sum |
| Exponential output | 2^N subsets, N! permutations |

## Subsets vs Permutations vs Combinations

| Type | Order Matters? | Reuse? | Size | Template Variation |
|------|---------------|--------|------|-------------------|
| Subsets | No | No | All sizes | Include/exclude each element |
| Combinations | No | Depends | Fixed K | Start index, prune when too few left |
| Permutations | Yes | No | Fixed N | Used array or swap |

## Pruning Strategies

1. **Sort + skip** — Sort input, skip duplicates: `if (i > start && nums[i] == nums[i-1]) continue`
2. **Remaining sum** — In combination sum, prune when `remaining < 0`
3. **Constraint sets** — N-Queens: track columns, diagonals, anti-diagonals
4. **Length bound** — Stop if current path can't reach required length
5. **Early termination** — Word search: return `true` immediately when found

## Complexity Patterns

| Problem | Time | Space |
|---------|------|-------|
| Subsets | O(N × 2^N) | O(N) recursion depth |
| Permutations | O(N × N!) | O(N) recursion depth |
| Combination Sum | O(2^T) T=target | O(T) recursion depth |
| Word Search | O(M×N×4^L) | O(L) recursion depth |
| N-Queens | O(N!) | O(N) board state |
| Palindrome Partitioning | O(N × 2^N) | O(N) recursion depth |

---

## Problems

| # | Problem | Difficulty | Key Technique |
|---|---------|-----------|---------------|
| 1 | [Subsets](Subsets.java) | Medium | Include/exclude per element |
| 2 | [Combination Sum](CombinationSum.java) | Medium | Reuse elements + sort & prune |
| 3 | [Permutations](Permutations.java) | Medium | Used array or swap |
| 4 | [Word Search](WordSearch.java) | Medium | Grid DFS + in-place marking |
| 5 | [Palindrome Partitioning](PalindromePartitioning.java) | Medium | Try each prefix + palindrome check |
| 6 | [N-Queens](NQueens.java) | Hard | Row-by-row + diagonal sets |

---

## Interview Tips

- **Draw the recursion tree** — Always offer to draw the decision tree. Interviewers love it.
- **State management** — Be crystal clear about what you're adding/removing. Off-by-one in backtracking = wrong answer.
- **Copy vs reference** — When adding to results, always `new ArrayList<>(current)`. Forgetting this is the #1 bug.
- **Duplicates** — Sort first, then skip `nums[i] == nums[i-1]` for subset/combination problems with duplicates.
- **Grid backtracking** — Modify the grid in-place (mark `'#'`) instead of using a visited set — saves space and is cleaner.
- **Time complexity** — Don't panic. Most backtracking is exponential. State it confidently: "O(N × 2^N) for subsets because we copy each subset."
