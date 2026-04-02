/*
 * PROBLEM: Subsets (LeetCode #78) — Medium
 * Given an integer array nums of unique elements, return all possible subsets (power set).
 * The solution set must not contain duplicate subsets. Return in any order.
 *
 * BRUTE FORCE — Iterative (Cascading):
 *   Start with [[]], for each num, copy all existing subsets and add num to each copy.
 *   Time: O(N × 2^N), Space: O(N × 2^N) for output
 *
 * OPTIMAL APPROACH — Backtracking (Include/Exclude):
 *   At each index, make a binary decision: include nums[i] or exclude it.
 *   Use a start index to avoid revisiting earlier elements (no duplicates).
 *   When start == nums.length, we've made all decisions → add current subset to result.
 *
 *   backtrack(start, current):
 *       result.add(copy of current)       ← every node is a valid subset
 *       for i = start to nums.length-1:
 *           current.add(nums[i])           ← CHOOSE
 *           backtrack(i + 1, current)      ← EXPLORE (i+1, not i, to avoid reuse)
 *           current.removeLast()           ← UNCHOOSE
 *
 *   Time: O(N × 2^N) — 2^N subsets, each takes O(N) to copy
 *   Space: O(N) recursion depth (excluding output)
 *
 * DRY RUN (Backtracking):
 *   nums = [1, 2, 3]
 *
 *   backtrack(0, [])
 *   ├── add [] to result
 *   ├── choose 1 → backtrack(1, [1])
 *   │   ├── add [1]
 *   │   ├── choose 2 → backtrack(2, [1,2])
 *   │   │   ├── add [1,2]
 *   │   │   ├── choose 3 → backtrack(3, [1,2,3])
 *   │   │   │   └── add [1,2,3]
 *   │   │   └── unchoose 3
 *   │   ├── unchoose 2
 *   │   ├── choose 3 → backtrack(3, [1,3])
 *   │   │   └── add [1,3]
 *   │   └── unchoose 3
 *   ├── unchoose 1
 *   ├── choose 2 → backtrack(2, [2])
 *   │   ├── add [2]
 *   │   ├── choose 3 → backtrack(3, [2,3])
 *   │   │   └── add [2,3]
 *   │   └── unchoose 3
 *   ├── unchoose 2
 *   ├── choose 3 → backtrack(3, [3])
 *   │   └── add [3]
 *   └── unchoose 3
 *
 *   Result: [[], [1], [1,2], [1,2,3], [1,3], [2], [2,3], [3]]  (2^3 = 8 subsets ✓)
 *
 * EDGE CASES:
 *   - Empty array → [[]]
 *   - Single element → [[], [x]]
 *   - All elements included → one subset of size N
 *
 * INTERVIEW TIPS:
 *   - Mention both approaches (iterative + backtracking) to show breadth.
 *   - Explain why start index prevents duplicates: each element used at most once.
 *   - Key insight: every node in the recursion tree is a valid subset (not just leaves).
 */

import java.util.*;

public class Subsets {

    // ======================== APPROACH 1: Backtracking ========================
    public static List<List<Integer>> subsets(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        backtrack(nums, 0, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack(int[] nums, int start, List<Integer> current,
                                  List<List<Integer>> result) {
        // WHY: Every partial combination is a valid subset — add at every node
        result.add(new ArrayList<>(current));

        for (int i = start; i < nums.length; i++) {
            current.add(nums[i]);                        // CHOOSE
            // WHY: i+1 ensures we never pick the same element twice
            backtrack(nums, i + 1, current, result);     // EXPLORE
            current.remove(current.size() - 1);          // UNCHOOSE
        }
    }

    // ======================== APPROACH 2: Iterative (Cascading) ========================
    public static List<List<Integer>> subsetsIterative(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        result.add(new ArrayList<>());  // start with empty subset

        for (int num : nums) {
            // INTERVIEW TIP: snapshot current size — we iterate over existing subsets only
            int size = result.size();
            for (int i = 0; i < size; i++) {
                // WHY: copy existing subset and extend it with current num
                List<Integer> newSubset = new ArrayList<>(result.get(i));
                newSubset.add(num);
                result.add(newSubset);
            }
        }
        return result;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[] nums1 = {1, 2, 3};
        System.out.println("Backtracking [1,2,3]: " + subsets(nums1));
        // [[],[1],[1,2],[1,2,3],[1,3],[2],[2,3],[3]]
        System.out.println("Iterative    [1,2,3]: " + subsetsIterative(nums1));

        // Test 2: Single element
        int[] nums2 = {0};
        System.out.println("Backtracking [0]: " + subsets(nums2));          // [[], [0]]
        System.out.println("Iterative    [0]: " + subsetsIterative(nums2));

        // Test 3: Two elements
        int[] nums3 = {1, 2};
        System.out.println("Backtracking [1,2]: " + subsets(nums3));
        // [[], [1], [1,2], [2]]

        // Test 4: Verify count = 2^N
        int[] nums4 = {1, 2, 3, 4};
        System.out.println("Count for [1,2,3,4]: " + subsets(nums4).size()); // 16
    }
}
