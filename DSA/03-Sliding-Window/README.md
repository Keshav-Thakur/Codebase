# Sliding Window Pattern

## Core Idea
The sliding window pattern maintains a **contiguous subset** (window) of elements and slides it across the data structure to avoid redundant computation. Instead of recalculating from scratch, we **add/remove elements at the edges**.

## Two Types of Sliding Windows

### 1. Fixed-Size Window
- Window size `k` is known beforehand
- Slide the window one element at a time: add the new right element, remove the old left element
- **Use when:** problem specifies a fixed subarray/substring length
- **Example:** Maximum sum subarray of size k, Permutation in String

### 2. Variable-Size Window
- Window size changes dynamically based on a condition
- **Expand** the right pointer to include more elements
- **Shrink** the left pointer when a constraint is violated
- **Use when:** finding the longest/shortest subarray/substring satisfying a condition
- **Example:** Longest substring without repeating characters, Minimum window substring

## When to Use Sliding Window
- Problem involves **contiguous subarray or substring**
- You need to find **optimal (min/max/longest/shortest)** among all contiguous subarrays
- Brute force would check all subarrays → O(N²) or O(N³)
- The constraint is **monotonic** — expanding the window can only make it "more violating" or "less violating"

## Expand-Shrink Technique (Variable Window Template)
```
left = 0
for right in range(n):
    // EXPAND: add arr[right] to window state
    
    while window_is_invalid():
        // SHRINK: remove arr[left] from window state
        left++
    
    // UPDATE: result = max(result, right - left + 1)
```

## Key Insight
Each element is added once and removed at most once → **O(N)** even though there's a nested loop.

---

## Problems in This Section

| # | Problem | Difficulty | Key Technique |
|---|---------|-----------|---------------|
| 1 | [Best Time to Buy and Sell Stock](BestTimeToBuySellStock.java) (LC #121) | Easy | Track min price, max profit |
| 2 | [Longest Substring Without Repeating](LongestSubstringWithoutRepeating.java) (LC #3) | Medium | Variable window + HashSet |
| 3 | [Longest Repeating Character Replacement](LongestRepeatingCharReplacement.java) (LC #424) | Medium | Variable window + max freq trick |
| 4 | [Permutation in String](PermutationInString.java) (LC #567) | Medium | Fixed window + freq matching |
| 5 | [Minimum Window Substring](MinimumWindowSubstring.java) (LC #76) | Hard | Variable window + have/need counts |
