/**
 * ============================================================
 * MISSING NUMBER (LeetCode #268) — Easy
 * ============================================================
 * PROBLEM:
 * Given an array nums containing n distinct numbers in the range
 * [0, n], return the one number in the range that is missing
 * from the array.
 *
 * BRUTE FORCE (Sorting):
 * Sort the array, then find the first index where nums[i] != i.
 * Time: O(N log N) | Space: O(1)
 *
 * MATH APPROACH:
 * Expected sum of 0..n = n*(n+1)/2. Subtract actual sum.
 * Time: O(N) | Space: O(1)
 * Caveat: Can overflow for very large n (not an issue for int range though).
 *
 * OPTIMAL APPROACH (XOR):
 * 1. XOR all numbers 0 to n: 0 ^ 1 ^ 2 ^ ... ^ n
 * 2. XOR all elements in the array.
 * 3. XOR both together: every number appears twice (once in 0..n,
 *    once in array) EXCEPT the missing number.
 * 4. Duplicate pairs cancel (a ^ a = 0), missing number remains.
 *
 * DRY RUN: nums = [3, 0, 1], n = 3
 *   XOR indices:   0 ^ 1 ^ 2 ^ 3 = 0
 *                  Step: 0^1=1, 1^2=3, 3^3=0
 *   XOR elements:  3 ^ 0 ^ 1 = 2
 *                  Step: 3^0=3, 3^1=2
 *   Combine: We XOR elements with (i) and (n) during iteration:
 *     Start: result = 3 (which is n)
 *     i=0: result ^= 0 ^ 3 = 3 ^ 0 ^ 3 = 0
 *     i=1: result ^= 1 ^ 0 = 0 ^ 1 ^ 0 = 1
 *     i=2: result ^= 2 ^ 1 = 1 ^ 2 ^ 1 = 2
 *   Result = 2 ✓
 *
 * EDGE CASES:
 * - Missing 0 (smallest) → e.g., [1] with n=1
 * - Missing n (largest) → e.g., [0] with n=1
 * - Array of size 1 → [0] missing 1, or [1] missing 0
 * - n = 0 → empty-ish input, return 0
 *
 * INTERVIEW TIPS:
 * - Mention all three approaches: sort, math, XOR
 * - XOR is preferred because: no overflow risk, O(1) space, O(N) time
 * - Math approach is also good — interviewer may ask for both
 * - Follow-up: What if TWO numbers are missing?
 *   → Math: use sum AND sum of squares, or XOR + partition trick
 * ============================================================
 */

import java.util.Arrays;

public class MissingNumber {

    /**
     * BRUTE FORCE: Sort and find the gap
     * Time: O(N log N) | Space: O(1) if in-place sort
     */
    public static int missingNumberSort(int[] nums) {
        Arrays.sort(nums);
        for (int i = 0; i < nums.length; i++) {
            // WHY: In a complete sequence [0..n], nums[i] should equal i
            if (nums[i] != i) {
                return i;
            }
        }
        // WHY: If all 0..n-1 are present, the missing number must be n
        return nums.length;
    }

    /**
     * MATH: Expected sum minus actual sum
     * Time: O(N) | Space: O(1)
     */
    public static int missingNumberMath(int[] nums) {
        int n = nums.length;
        // WHY: Gauss formula — sum of 0 to n = n*(n+1)/2
        int expectedSum = n * (n + 1) / 2;
        int actualSum = 0;
        for (int num : nums) {
            actualSum += num;
        }
        // INTERVIEW TIP: Simple and elegant, but mention potential integer overflow
        // for very large n. XOR approach avoids this entirely.
        return expectedSum - actualSum;
    }

    /**
     * OPTIMAL: XOR — every number appears twice except the missing one
     * Time: O(N) | Space: O(1)
     */
    public static int missingNumberXOR(int[] nums) {
        int n = nums.length;
        // WHY: Start with n because indices go 0..n-1 but values include n
        int result = n;
        for (int i = 0; i < n; i++) {
            // WHY: XOR index i and value nums[i] into result
            // Each number 0..n appears once as an index and once as a value
            // EXCEPT the missing number (only appears as index) and n (only as initial value)
            result ^= i ^ nums[i];
        }
        // INTERVIEW TIP: No overflow risk, truly O(1) space — the cleanest solution
        return result;
    }

    public static void main(String[] args) {
        // Test Case 1: Missing from middle
        int[] nums1 = {3, 0, 1};
        System.out.println("Test 1: " + missingNumberXOR(nums1));
        // Expected: 2

        // Test Case 2: Missing from end
        int[] nums2 = {0, 1};
        System.out.println("Test 2: " + missingNumberXOR(nums2));
        // Expected: 2

        // Test Case 3: Larger array
        int[] nums3 = {9, 6, 4, 2, 3, 5, 7, 0, 1};
        System.out.println("Test 3: " + missingNumberXOR(nums3));
        // Expected: 8

        // Test Case 4: Missing 0
        int[] nums4 = {1};
        System.out.println("Test 4: " + missingNumberXOR(nums4));
        // Expected: 0

        // Test Case 5: Single element, missing n
        int[] nums5 = {0};
        System.out.println("Test 5: " + missingNumberXOR(nums5));
        // Expected: 1

        // Verify math approach gives same results
        System.out.println("Math:  " + missingNumberMath(nums1));
        // Expected: 2

        // Verify sort approach gives same results
        System.out.println("Sort:  " + missingNumberSort(new int[]{3, 0, 1}));
        // Expected: 2
    }
}
