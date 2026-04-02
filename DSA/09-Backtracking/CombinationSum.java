/*
 * PROBLEM: Combination Sum (LeetCode #39) — Medium
 * Given an array of distinct integers candidates and a target integer,
 * return all unique combinations where the chosen numbers sum to target.
 * The same number may be used unlimited times. Return in any order.
 *
 * BRUTE FORCE: Generate all possible combinations (including repetitions),
 * filter those that sum to target. Extremely wasteful — exponential without pruning.
 *
 * OPTIMAL APPROACH — Backtracking with Sort + Prune:
 *   1. Sort candidates (enables pruning).
 *   2. Backtrack with a start index and remaining target.
 *   3. At each level, try each candidate from start to end.
 *   4. Prune: if candidates[i] > remaining, break (sorted, so all after are bigger).
 *   5. Key: pass i (not i+1) because we CAN reuse the same element.
 *
 *   backtrack(start, remaining, current):
 *       if remaining == 0: add copy of current
 *       if remaining < 0: return (overshoot)
 *       for i = start to end:
 *           if candidates[i] > remaining: break    ← PRUNE
 *           current.add(candidates[i])              ← CHOOSE
 *           backtrack(i, remaining - candidates[i]) ← EXPLORE (i, not i+1 = reuse)
 *           current.removeLast()                    ← UNCHOOSE
 *
 *   Time: O(N^(T/M)) where T = target, M = min candidate
 *   Space: O(T/M) recursion depth
 *
 * DRY RUN:
 *   candidates = [2, 3, 6, 7], target = 7
 *   sorted = [2, 3, 6, 7]
 *
 *   backtrack(0, 7, [])
 *   ├── pick 2 → backtrack(0, 5, [2])
 *   │   ├── pick 2 → backtrack(0, 3, [2,2])
 *   │   │   ├── pick 2 → backtrack(0, 1, [2,2,2])
 *   │   │   │   ├── pick 2 → remaining=-1 → PRUNE (2 > 1, break)
 *   │   │   │   └── backtrack
 *   │   │   ├── pick 3 → backtrack(1, 0, [2,2,3]) → ✓ ADD [2,2,3]
 *   │   │   └── 6 > 3 → break
 *   │   ├── pick 3 → backtrack(1, 2, [2,3])
 *   │   │   └── 3 > 2 → break (only 2 left but start=1, so no 2 available)
 *   │   └── ...
 *   ├── pick 3 → backtrack(1, 4, [3])
 *   │   └── ... no valid combos
 *   ├── pick 6 → backtrack(2, 1, [6]) → 6 > 1 → break
 *   ├── pick 7 → backtrack(3, 0, [7]) → ✓ ADD [7]
 *
 *   Result: [[2,2,3], [7]] ✓
 *
 * EDGE CASES:
 *   - Target = 0 → [[]] (empty combination sums to 0)
 *   - No combination possible → []
 *   - Single candidate equals target → [[candidate]]
 *   - Single candidate, target not divisible → []
 *
 * INTERVIEW TIPS:
 *   - Sorting enables the break optimization — always mention it.
 *   - Contrast with Combination Sum II (#40): there, use i+1 and skip duplicates.
 *   - Passing 'i' (not 'i+1') is what allows element reuse.
 */

import java.util.*;

public class CombinationSum {

    public static List<List<Integer>> combinationSum(int[] candidates, int target) {
        List<List<Integer>> result = new ArrayList<>();
        // WHY: Sorting enables pruning — once candidates[i] > remaining, break
        Arrays.sort(candidates);
        backtrack(candidates, 0, target, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack(int[] candidates, int start, int remaining,
                                  List<Integer> current, List<List<Integer>> result) {
        // WHY: remaining == 0 means current combination sums to target
        if (remaining == 0) {
            // INTERVIEW TIP: Must copy — current list will be modified later
            result.add(new ArrayList<>(current));
            return;
        }

        for (int i = start; i < candidates.length; i++) {
            // WHY: Array is sorted — if current candidate exceeds remaining,
            // all subsequent candidates will too → prune entire branch
            if (candidates[i] > remaining) break;

            current.add(candidates[i]);                                  // CHOOSE
            // WHY: pass i (not i+1) because same element can be reused
            backtrack(candidates, i, remaining - candidates[i],
                      current, result);                                  // EXPLORE
            current.remove(current.size() - 1);                          // UNCHOOSE
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[] c1 = {2, 3, 6, 7};
        System.out.println("candidates=[2,3,6,7] target=7: " + combinationSum(c1, 7));
        // [[2,2,3], [7]]

        // Test 2: Element reuse
        int[] c2 = {2, 3, 5};
        System.out.println("candidates=[2,3,5] target=8: " + combinationSum(c2, 8));
        // [[2,2,2,2], [2,3,3], [3,5]]

        // Test 3: Single candidate
        int[] c3 = {2};
        System.out.println("candidates=[2] target=1: " + combinationSum(c3, 1));
        // [] — no combination possible

        // Test 4: Exact match
        int[] c4 = {1};
        System.out.println("candidates=[1] target=3: " + combinationSum(c4, 3));
        // [[1,1,1]]

        // Test 5: Larger example
        int[] c5 = {2, 3, 5};
        System.out.println("candidates=[2,3,5] target=5: " + combinationSum(c5, 5));
        // [[2,3], [5]]
    }
}
