/*
 * PROBLEM: Permutations (LeetCode #46) — Medium
 * Given an array nums of distinct integers, return all possible permutations in any order.
 *
 * BRUTE FORCE: Generate all N^N arrangements and filter for those using each element
 * exactly once. Extremely inefficient.
 *
 * OPTIMAL APPROACH 1 — Backtracking with Used Array:
 *   Use a boolean[] used to track which elements are already in the current permutation.
 *   At each level, try every unused element.
 *
 *   backtrack(current):
 *       if current.size() == nums.length: add copy to result
 *       for i = 0 to nums.length-1:
 *           if used[i]: continue
 *           used[i] = true, current.add(nums[i])     ← CHOOSE
 *           backtrack(current)                        ← EXPLORE
 *           used[i] = false, current.removeLast()     ← UNCHOOSE
 *
 *   Time: O(N × N!) — N! permutations, each takes O(N) to copy
 *   Space: O(N) for used array + recursion depth
 *
 * OPTIMAL APPROACH 2 — Swap-Based:
 *   Fix elements by swapping nums[start] with nums[i] for i = start..end.
 *   No extra boolean array needed — position itself encodes "used".
 *
 *   backtrack(start):
 *       if start == nums.length: add copy to result
 *       for i = start to nums.length-1:
 *           swap(nums, start, i)         ← CHOOSE
 *           backtrack(start + 1)         ← EXPLORE
 *           swap(nums, start, i)         ← UNCHOOSE
 *
 * DRY RUN (Used Array approach):
 *   nums = [1, 2, 3], used = [F, F, F]
 *
 *   backtrack([])
 *   ├── pick 1 (used[0]=T) → backtrack([1])
 *   │   ├── skip 1 (used)
 *   │   ├── pick 2 (used[1]=T) → backtrack([1,2])
 *   │   │   ├── skip 1, skip 2
 *   │   │   ├── pick 3 → backtrack([1,2,3]) → ✓ ADD [1,2,3]
 *   │   │   └── unchoose 3
 *   │   ├── unchoose 2
 *   │   ├── pick 3 (used[2]=T) → backtrack([1,3])
 *   │   │   ├── pick 2 → backtrack([1,3,2]) → ✓ ADD [1,3,2]
 *   │   │   └── unchoose 2
 *   │   └── unchoose 3
 *   ├── unchoose 1
 *   ├── pick 2 → [2] → [2,1,3] ✓, [2,3,1] ✓
 *   ├── pick 3 → [3] → [3,1,2] ✓, [3,2,1] ✓
 *
 *   Result: [[1,2,3],[1,3,2],[2,1,3],[2,3,1],[3,1,2],[3,2,1]]  (3! = 6 ✓)
 *
 * EDGE CASES:
 *   - Single element → [[x]]
 *   - Two elements → [[a,b], [b,a]]
 *   - Elements can be negative — doesn't affect logic
 *
 * INTERVIEW TIPS:
 *   - Mention both approaches. Used-array is clearer; swap is more space-efficient.
 *   - For permutations with duplicates (#47), sort + skip same value at same level.
 *   - Complexity: N! grows extremely fast. 10! = 3.6M, 12! = 479M.
 */

import java.util.*;

public class Permutations {

    // ======================== APPROACH 1: Used Array ========================
    public static List<List<Integer>> permute(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        boolean[] used = new boolean[nums.length];
        backtrack(nums, used, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack(int[] nums, boolean[] used, List<Integer> current,
                                  List<List<Integer>> result) {
        if (current.size() == nums.length) {
            // INTERVIEW TIP: Must create a new list — current is mutable
            result.add(new ArrayList<>(current));
            return;
        }

        // WHY: Unlike subsets, we start from 0 every time — order matters
        for (int i = 0; i < nums.length; i++) {
            if (used[i]) continue;  // WHY: skip elements already in current permutation

            used[i] = true;                             // CHOOSE
            current.add(nums[i]);
            backtrack(nums, used, current, result);     // EXPLORE
            current.remove(current.size() - 1);         // UNCHOOSE
            used[i] = false;
        }
    }

    // ======================== APPROACH 2: Swap-Based ========================
    public static List<List<Integer>> permuteSwap(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        backtrackSwap(nums, 0, result);
        return result;
    }

    private static void backtrackSwap(int[] nums, int start, List<List<Integer>> result) {
        if (start == nums.length) {
            // WHY: Convert array to list for result (swap modifies nums in-place)
            List<Integer> perm = new ArrayList<>();
            for (int n : nums) perm.add(n);
            result.add(perm);
            return;
        }

        for (int i = start; i < nums.length; i++) {
            // INTERVIEW TIP: Swap-based needs no extra space for used array
            swap(nums, start, i);                          // CHOOSE
            backtrackSwap(nums, start + 1, result);        // EXPLORE
            swap(nums, start, i);                          // UNCHOOSE
        }
    }

    private static void swap(int[] nums, int a, int b) {
        int tmp = nums[a];
        nums[a] = nums[b];
        nums[b] = tmp;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[] nums1 = {1, 2, 3};
        System.out.println("Used array [1,2,3]: " + permute(nums1));
        System.out.println("Swap-based [1,2,3]: " + permuteSwap(nums1));
        // Both: [[1,2,3],[1,3,2],[2,1,3],[2,3,1],[3,1,2],[3,2,1]]

        // Test 2: Single element
        int[] nums2 = {1};
        System.out.println("Used array [1]: " + permute(nums2));       // [[1]]
        System.out.println("Swap-based [1]: " + permuteSwap(nums2));

        // Test 3: Two elements
        int[] nums3 = {0, 1};
        System.out.println("Used array [0,1]: " + permute(nums3));     // [[0,1],[1,0]]

        // Test 4: Verify count = N!
        int[] nums4 = {1, 2, 3, 4};
        System.out.println("Count for [1,2,3,4]: " + permute(nums4).size()); // 24

        // Test 5: Negative numbers
        int[] nums5 = {-1, 0, 1};
        System.out.println("Used array [-1,0,1]: " + permute(nums5));
    }
}
