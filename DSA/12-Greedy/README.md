# Greedy

## When Greedy Works

A greedy algorithm makes the **locally optimal choice** at each step, hoping it leads to a **globally optimal solution**. Two properties must hold:

1. **Greedy Choice Property** — A locally optimal choice is part of some globally optimal solution. You never need to reconsider past decisions.
2. **Optimal Substructure** — An optimal solution to the problem contains optimal solutions to sub-problems.

If either property fails, greedy gives wrong answers → use DP instead.

## Greedy vs Dynamic Programming

| Aspect | Greedy | DP |
|--------|--------|----|
| Decision | Make best local choice once | Consider all choices, pick best |
| Revisiting | Never revisits past choices | Builds on overlapping sub-problems |
| Proof | Requires greedy choice proof | Requires recurrence relation |
| Speed | Usually O(N) or O(N log N) | Usually O(N²) or O(N × W) |
| Example | Jump Game (track farthest) | Longest Increasing Subsequence |

**Rule of thumb**: If you can prove "choosing the locally best option never hurts," use greedy. If choices interact or depend on future decisions, use DP.

## Common Greedy Patterns

1. **Track running max/min** — Maintain a running variable (farthest reachable, surplus, partition end) and update greedily.
2. **Sort + process in order** — Sort by some criteria, then greedily assign/group (intervals, cards).
3. **Reset on failure** — When a running metric drops below threshold, reset the starting point.
4. **Expand window greedily** — Extend a partition/window to cover all necessary elements.

## Complexity Patterns

| Problem | Time | Space | Key Greedy Decision |
|---------|------|-------|---------------------|
| Jump Game | O(N) | O(1) | Track farthest reachable |
| Jump Game II | O(N) | O(1) | Jump when reaching current boundary |
| Gas Station | O(N) | O(1) | Reset start when surplus < 0 |
| Hand of Straights | O(N log N) | O(N) | Form groups from smallest card |
| Partition Labels | O(N) | O(1) | Expand partition to max last occurrence |

---

## Problems

| # | Problem | Difficulty | Key Technique |
|---|---------|-----------|---------------|
| 1 | [Jump Game](JumpGame.java) | Medium | Track farthest reachable index |
| 2 | [Jump Game II](JumpGameII.java) | Medium | BFS-like level boundaries |
| 3 | [Gas Station](GasStation.java) | Medium | Running surplus + reset start |
| 4 | [Hand of Straights](HandOfStraights.java) | Medium | TreeMap + greedily form groups |
| 5 | [Partition Labels](PartitionLabels.java) | Medium | Last occurrence + expand end |

---

## Interview Tips

- **Prove greedy works** — Always state the greedy choice property. "Choosing the farthest reachable never hurts because it only expands our options."
- **Know when greedy fails** — If the interviewer adds constraints that break the greedy property, pivot to DP. Show you know the boundary.
- **Greedy ≠ brute force** — Greedy considers one option per step; brute force considers all. That's why greedy is fast.
- **Sort is your friend** — Many greedy problems become trivial after sorting (intervals, grouping, scheduling).
- **Running variables** — Most greedy problems boil down to maintaining 1-2 running variables (farthest, surplus, end). Identify them early.
