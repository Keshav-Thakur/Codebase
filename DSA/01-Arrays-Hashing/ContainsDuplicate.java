/**
 * ============================================================
 * CONTAINS DUPLICATE (LeetCode #217) — Easy
 * ============================================================
 * PROBLEM:
 * Given an integer array nums, return true if any value appears
 * at least twice in the array, and return false if every element
 * is distinct.
 *
 * BRUTE FORCE:
 * Approach 1: Compare every pair — O(N²) time, O(1) space.
 * Approach 2: Sort the array, check adjacent elements — O(N log N) time, O(1) space.
 *
 * OPTIMAL APPROACH:
 * 1. Use a HashSet to track seen elements.
 * 2. For each element, check if it's already in the set.
 * 3. If yes → duplicate found, return true.
 * 4. If no → add it to the set and continue.
 * 5. If we finish the loop → no duplicates, return false.
 *
 * DRY RUN: nums = [1, 2, 3, 1]
 *   i=0: set={}, 1 not in set → add → set={1}
 *   i=1: set={1}, 2 not in set → add → set={1,2}
 *   i=2: set={1,2}, 3 not in set → add → set={1,2,3}
 *   i=3: set={1,2,3}, 1 IS in set → return true ✓
 *
 * EDGE CASES:
 * - Empty array → false
 * - Single element → false
 * - All elements the same → true
 * - All elements unique → false
 * - Large array with duplicate at the very end
 *
 * INTERVIEW TIPS:
 * - This is often a warm-up problem — solve it quickly and cleanly
 * - Mention the sort approach as middle ground between brute and optimal
 * - Follow-up: Contains Duplicate II (#219) — duplicates within distance k
 * - Follow-up: Contains Duplicate III (#220) — values within t, indices within k
 * - Variation: Find all duplicates, or count of duplicates
 * ============================================================
 */

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class ContainsDuplicate {

    /**
     * BRUTE FORCE: Compare every pair
     * Time: O(N²) | Space: O(1)
     */
    public static boolean containsDuplicateBrute(int[] nums) {
        for (int i = 0; i < nums.length; i++) {
            for (int j = i + 1; j < nums.length; j++) {
                if (nums[i] == nums[j]) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * SORTING APPROACH: Sort then check neighbors
     * Time: O(N log N) | Space: O(1) if in-place sort allowed
     */
    public static boolean containsDuplicateSort(int[] nums) {
        // WHY: After sorting, duplicates must be adjacent
        Arrays.sort(nums);
        for (int i = 1; i < nums.length; i++) {
            if (nums[i] == nums[i - 1]) {
                return true;
            }
        }
        return false;
        // INTERVIEW TIP: Mention this modifies the input array.
        // Ask interviewer if that's acceptable.
    }

    /**
     * OPTIMAL: HashSet for O(1) lookup
     * Time: O(N) | Space: O(N)
     */
    public static boolean containsDuplicateOptimal(int[] nums) {
        // WHY: HashSet.add() returns false if element already exists
        // This is a cleaner alternative to contains() + add()
        Set<Integer> seen = new HashSet<>();

        for (int num : nums) {
            // INTERVIEW TIP: HashSet.add() returns boolean — use it directly
            if (!seen.add(num)) {
                return true; // Element was already in the set
            }
        }
        return false;
    }

    /**
     * ONE-LINER APPROACH: Compare set size to array length
     * Time: O(N) | Space: O(N)
     */
    public static boolean containsDuplicateOneLiner(int[] nums) {
        // WHY: If set size < array length, there must be duplicates
        Set<Integer> set = new HashSet<>();
        for (int num : nums) set.add(num);
        return set.size() < nums.length;
        // INTERVIEW TIP: This creates the full set even if duplicate is at index 1.
        // The HashSet.add() approach above can short-circuit early.
    }

    public static void main(String[] args) {
        // Test Case 1: Has duplicates
        int[] nums1 = {1, 2, 3, 1};
        System.out.println("Test 1: " + containsDuplicateOptimal(nums1));
        // Expected: true

        // Test Case 2: No duplicates
        int[] nums2 = {1, 2, 3, 4};
        System.out.println("Test 2: " + containsDuplicateOptimal(nums2));
        // Expected: false

        // Test Case 3: Multiple duplicates
        int[] nums3 = {1, 1, 1, 3, 3, 4, 3, 2, 4, 2};
        System.out.println("Test 3: " + containsDuplicateOptimal(nums3));
        // Expected: true

        // Test Case 4: Single element
        int[] nums4 = {1};
        System.out.println("Test 4: " + containsDuplicateOptimal(nums4));
        // Expected: false

        // Test Case 5: Two same elements
        int[] nums5 = {7, 7};
        System.out.println("Test 5: " + containsDuplicateOptimal(nums5));
        // Expected: true

        // Verify brute force
        System.out.println("Brute: " + containsDuplicateBrute(new int[]{1, 2, 3, 1}));
        // Expected: true
    }
}
