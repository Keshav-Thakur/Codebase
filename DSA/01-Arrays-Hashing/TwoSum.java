/**
 * ============================================================
 * TWO SUM (LeetCode #1) — Easy
 * ============================================================
 * PROBLEM:
 * Given an array of integers nums and an integer target, return
 * the indices of the two numbers such that they add up to target.
 * Each input has exactly one solution. You may not use the same
 * element twice.
 *
 * BRUTE FORCE:
 * Check every pair (i, j) where i < j. If nums[i] + nums[j] == target, return {i, j}.
 * Time: O(N²) | Space: O(1)
 *
 * OPTIMAL APPROACH:
 * 1. For each number, the "complement" is (target - nums[i]).
 * 2. If we've already seen the complement, we have our answer.
 * 3. Use a HashMap to store {value → index} as we iterate.
 * 4. Single pass: for each element, check if complement exists in map.
 *    If yes → return both indices. If no → add current element to map.
 *
 * DRY RUN: nums = [2, 7, 11, 15], target = 9
 *   i=0: complement = 9-2 = 7, map={}, 7 not in map → add {2:0}
 *   i=1: complement = 9-7 = 2, map={2:0}, 2 IS in map → return [0, 1] ✓
 *
 * EDGE CASES:
 * - Array of size 2 (minimum valid input)
 * - Negative numbers in array
 * - Target is 0 (need two numbers that cancel out)
 * - Duplicate values (e.g., [3,3], target=6 — HashMap handles this)
 *
 * INTERVIEW TIPS:
 * - Clarify: Can there be multiple valid answers? (No, exactly one solution)
 * - Clarify: Can I use the same element twice? (No)
 * - Follow-up: What if array is sorted? → Two pointers O(N) time, O(1) space
 * - Follow-up: What if you need all pairs? → Don't return early, collect results
 * - Variation: Three Sum (#15) extends this with a loop + two pointers
 * ============================================================
 */

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class TwoSum {

    /**
     * BRUTE FORCE: Check every pair
     * Time: O(N²) | Space: O(1)
     */
    public static int[] twoSumBrute(int[] nums, int target) {
        for (int i = 0; i < nums.length; i++) {
            for (int j = i + 1; j < nums.length; j++) {
                // WHY: i+1 avoids using the same element twice and avoids duplicate pairs
                if (nums[i] + nums[j] == target) {
                    return new int[]{i, j};
                }
            }
        }
        return new int[]{}; // No solution found
    }

    /**
     * OPTIMAL: HashMap complement lookup
     * Time: O(N) | Space: O(N) for the HashMap
     */
    public static int[] twoSumOptimal(int[] nums, int target) {
        // WHY: HashMap stores {value → index} so we can look up complement in O(1)
        Map<Integer, Integer> seen = new HashMap<>();

        for (int i = 0; i < nums.length; i++) {
            int complement = target - nums[i];

            // WHY: Check complement BEFORE adding current element
            // This prevents using the same element twice
            if (seen.containsKey(complement)) {
                return new int[]{seen.get(complement), i};
            }

            // INTERVIEW TIP: We add to map AFTER checking, so if nums[i] == complement
            // and it's the same index, we won't falsely match it with itself
            seen.put(nums[i], i);
        }

        return new int[]{}; // No solution found
    }

    public static void main(String[] args) {
        // Test Case 1: Basic case
        int[] nums1 = {2, 7, 11, 15};
        System.out.println("Test 1: " + Arrays.toString(twoSumOptimal(nums1, 9)));
        // Expected: [0, 1]

        // Test Case 2: Answer not at beginning
        int[] nums2 = {3, 2, 4};
        System.out.println("Test 2: " + Arrays.toString(twoSumOptimal(nums2, 6)));
        // Expected: [1, 2]

        // Test Case 3: Duplicate values
        int[] nums3 = {3, 3};
        System.out.println("Test 3: " + Arrays.toString(twoSumOptimal(nums3, 6)));
        // Expected: [0, 1]

        // Test Case 4: Negative numbers
        int[] nums4 = {-1, -2, -3, -4, -5};
        System.out.println("Test 4: " + Arrays.toString(twoSumOptimal(nums4, -8)));
        // Expected: [2, 4]

        // Verify brute force gives same results
        System.out.println("Brute: " + Arrays.toString(twoSumBrute(nums1, 9)));
        // Expected: [0, 1]
    }
}
