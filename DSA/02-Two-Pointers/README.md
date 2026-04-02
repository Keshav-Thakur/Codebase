# Two Pointers Pattern

## When to Use
The Two Pointers technique is applicable when:
- The input is a **sorted array** (or can be sorted)
- You need to find pairs/triplets satisfying a condition
- You're comparing elements from **opposite ends** (e.g., palindrome checks)
- You need **same-direction** pointers (slow/fast for linked lists, sliding window variants)
- A brute force would use **nested loops** — two pointers often reduces **O(N²) → O(N)**

## Core Intuition
Instead of checking every possible pair with two nested loops, maintain two pointers that intelligently move based on the current state. Each pointer moves at most N times, giving O(N) total work.

### Three Flavors
| Variant | Pointers Start | Movement | Example |
|---------|---------------|----------|---------|
| **Opposite ends** | `left = 0`, `right = n-1` | Move inward | Palindrome, Two Sum Sorted, Container Water |
| **Same direction** | Both at `0` (slow/fast) | One moves faster | Remove duplicates, linked list cycle |
| **Fix + Sweep** | Fix one, sweep rest | Outer loop + two pointers | Three Sum |

## Complexity Advantage
| Approach | Time | Space |
|----------|------|-------|
| Brute Force (nested loops) | O(N²) or O(N³) | O(1) |
| Two Pointers | O(N) or O(N²) for 3-element | O(1) |

## Problems in This Section

| # | Problem | LeetCode | Difficulty | Key Idea |
|---|---------|----------|------------|----------|
| 1 | [Valid Palindrome](ValidPalindrome.java) | #125 | Easy | Two pointers from both ends, skip non-alphanumeric |
| 2 | [Two Sum II - Sorted](TwoSumSorted.java) | #167 | Medium | Sorted array, narrow window based on sum comparison |
| 3 | [Three Sum](ThreeSum.java) | #15 | Medium | Sort + fix one + two pointers, skip duplicates |
| 4 | [Container With Most Water](ContainerWithMostWater.java) | #11 | Medium | Move the shorter line inward — only way area can increase |
| 5 | [Trapping Rain Water](TrappingRainWater.java) | #42 | Hard | Track leftMax/rightMax, process from the smaller side |

## Interview Checklist
- [ ] Clarify if input is sorted (or if you're allowed to sort it)
- [ ] Ask about duplicates — do you need unique results?
- [ ] Mention the brute force first, then optimize with two pointers
- [ ] Explain WHY each pointer moves (don't just say "move left pointer")
- [ ] Handle edge cases: empty input, single element, all same elements
