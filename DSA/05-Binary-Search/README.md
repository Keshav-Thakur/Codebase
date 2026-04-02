# Binary Search Pattern

## When to Use
Binary Search is applicable when:
- The input is a **sorted array** (classic binary search)
- You need to find a target or boundary in **O(log N)** instead of O(N)
- You're searching for an **answer in a range** (binary search on answer space)
- The array is **rotated sorted** — still has partial ordering to exploit
- A brute force would **linearly scan** — binary search cuts the search space in half each step

## Core Intuition
Instead of checking every element, maintain two boundaries (`left`, `right`) and repeatedly check the **midpoint**. Based on the comparison, eliminate half the search space. Each step halves the problem → O(log N).

### Three Flavors
| Variant | Search Space | Movement | Example |
|---------|-------------|----------|---------|
| **Classic sorted array** | Array indices | Compare `nums[mid]` with target | Binary Search, Search 2D Matrix |
| **Answer space** | Range of possible answers | Check if `mid` is feasible | Koko Eating Bananas, Min Speed |
| **Rotated array** | Array with pivot | Determine which half is sorted | Search Rotated, Find Min Rotated |

## Binary Search Template
```java
int left = 0, right = nums.length - 1;
while (left <= right) {
    int mid = left + (right - left) / 2;  // avoid overflow
    if (nums[mid] == target) return mid;
    else if (nums[mid] < target) left = mid + 1;
    else right = mid - 1;
}
return -1;  // not found
```

### Key Detail: Mid Calculation
```java
// ❌ BAD — can overflow when left + right > Integer.MAX_VALUE
int mid = (left + right) / 2;

// ✅ GOOD — overflow-safe
int mid = left + (right - left) / 2;
```

## Complexity Advantage
| Approach | Time | Space |
|----------|------|-------|
| Linear Scan | O(N) | O(1) |
| Binary Search (classic) | O(log N) | O(1) |
| Binary Search on Answer | O(N log M) | O(1) |
| Binary Search on Partition | O(log(min(M,N))) | O(1) |

## Problems in This Section

| # | Problem | LeetCode | Difficulty | Key Idea |
|---|---------|----------|------------|----------|
| 1 | [Binary Search](BinarySearch.java) | #704 | Easy | Classic binary search — iterative & recursive |
| 2 | [Search a 2D Matrix](Search2DMatrix.java) | #74 | Medium | Treat 2D matrix as virtual 1D sorted array |
| 3 | [Koko Eating Bananas](KokoEatingBananas.java) | #875 | Medium | Binary search on answer space (min eating speed) |
| 4 | [Find Min in Rotated Sorted Array](FindMinRotatedSortedArray.java) | #153 | Medium | Compare mid with right to find pivot |
| 5 | [Search in Rotated Sorted Array](SearchRotatedSortedArray.java) | #33 | Medium | Determine sorted half, check if target is within |
| 6 | [Median of Two Sorted Arrays](MedianOfTwoSortedArrays.java) | #4 | Hard | Binary search on partition of smaller array |

## Interview Checklist
- [ ] Clarify if the array is sorted — if not, binary search doesn't apply directly
- [ ] Always use `mid = left + (right - left) / 2` to avoid integer overflow
- [ ] Be clear about `left <= right` vs `left < right` — depends on the variant
- [ ] Explain WHY you move `left` or `right` at each step
- [ ] For answer-space problems, clearly define the search range and feasibility check
- [ ] Handle edge cases: single element, target not present, all elements equal
- [ ] Know both iterative and recursive — iterative is preferred (no stack overhead)
