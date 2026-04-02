/**
 * ============================================================
 * PRODUCT OF ARRAY EXCEPT SELF (LeetCode #238) — Medium
 * ============================================================
 * PROBLEM:
 * Given an integer array nums, return an array answer such that
 * answer[i] is equal to the product of all elements of nums
 * except nums[i]. You must solve it WITHOUT using division and
 * in O(N) time.
 *
 * BRUTE FORCE:
 * For each index i, multiply all elements except nums[i].
 * Time: O(N²) | Space: O(1) extra (output doesn't count)
 *
 * OPTIMAL APPROACH (Two Arrays):
 * 1. Build prefix product array: prefix[i] = product of all elements before i.
 * 2. Build suffix product array: suffix[i] = product of all elements after i.
 * 3. answer[i] = prefix[i] × suffix[i].
 * Time: O(N) | Space: O(N) for prefix and suffix arrays
 *
 * SPACE-OPTIMIZED APPROACH:
 * 1. Use the output array to store prefix products.
 * 2. Use a running variable for suffix product (right to left).
 * 3. Multiply in-place: answer[i] *= running suffix.
 * Time: O(N) | Space: O(1) extra (output array doesn't count)
 *
 * DRY RUN: nums = [1, 2, 3, 4]
 *   Prefix pass (left to right):
 *     answer = [1, 1, 2, 6]  (product of all elements to the LEFT)
 *   Suffix pass (right to left), running suffix = 1:
 *     i=3: answer[3] = 6 * 1 = 6,   suffix = 1 * 4 = 4
 *     i=2: answer[2] = 2 * 4 = 8,   suffix = 4 * 3 = 12
 *     i=1: answer[1] = 1 * 12 = 12,  suffix = 12 * 2 = 24
 *     i=0: answer[0] = 1 * 24 = 24,  suffix = 24 * 1 = 24
 *   Result: [24, 12, 8, 6] ✓ (verified: 2×3×4, 1×3×4, 1×2×4, 1×2×3)
 *
 * EDGE CASES:
 * - Array contains a zero (all products except that index become 0)
 * - Array contains multiple zeros (all products are 0)
 * - Array of size 2 (minimum valid input per constraints)
 * - Negative numbers (products can flip signs)
 * - Very large numbers (potential integer overflow)
 *
 * INTERVIEW TIPS:
 * - The constraint "without division" is KEY — rules out total_product / nums[i]
 * - Even with division, zeros cause division-by-zero issues
 * - Start with the two-array approach, then optimize to O(1) space
 * - This is a classic prefix/suffix pattern — appears in many variations
 * - Follow-up: Trapping Rain Water (#42) uses similar prefix/suffix max
 * - Follow-up: What about integer overflow? → Use long or modular arithmetic
 * ============================================================
 */

import java.util.Arrays;

public class ProductExceptSelf {

    /**
     * BRUTE FORCE: For each element, multiply all others
     * Time: O(N²) | Space: O(1) extra
     */
    public static int[] productExceptSelfBrute(int[] nums) {
        int n = nums.length;
        int[] answer = new int[n];

        for (int i = 0; i < n; i++) {
            int product = 1;
            for (int j = 0; j < n; j++) {
                if (i != j) {
                    product *= nums[j];
                }
            }
            answer[i] = product;
        }
        return answer;
    }

    /**
     * OPTIMAL WITH EXTRA SPACE: Prefix and Suffix arrays
     * Time: O(N) | Space: O(N)
     */
    public static int[] productExceptSelfTwoArrays(int[] nums) {
        int n = nums.length;
        int[] prefix = new int[n];   // prefix[i] = product of elements BEFORE index i
        int[] suffix = new int[n];   // suffix[i] = product of elements AFTER index i

        // WHY: prefix[0] = 1 because there are no elements before index 0
        prefix[0] = 1;
        for (int i = 1; i < n; i++) {
            prefix[i] = prefix[i - 1] * nums[i - 1];
        }

        // WHY: suffix[n-1] = 1 because there are no elements after last index
        suffix[n - 1] = 1;
        for (int i = n - 2; i >= 0; i--) {
            suffix[i] = suffix[i + 1] * nums[i + 1];
        }

        // INTERVIEW TIP: answer[i] = everything before i × everything after i
        int[] answer = new int[n];
        for (int i = 0; i < n; i++) {
            answer[i] = prefix[i] * suffix[i];
        }
        return answer;
    }

    /**
     * SPACE-OPTIMIZED: Use output array for prefix, running var for suffix
     * Time: O(N) | Space: O(1) extra (output array doesn't count per problem)
     */
    public static int[] productExceptSelfOptimal(int[] nums) {
        int n = nums.length;
        int[] answer = new int[n];

        // Pass 1: Build prefix products in the answer array
        // WHY: answer[i] stores the product of all elements to the LEFT of i
        answer[0] = 1;
        for (int i = 1; i < n; i++) {
            answer[i] = answer[i - 1] * nums[i - 1];
        }

        // Pass 2: Multiply by suffix products using a running variable
        // WHY: We don't need a whole suffix array — one variable suffices
        // because we process right-to-left and only need the cumulative product
        int suffix = 1;
        for (int i = n - 1; i >= 0; i--) {
            answer[i] *= suffix;   // Multiply existing prefix by suffix
            suffix *= nums[i];     // Update running suffix product
        }

        // INTERVIEW TIP: This achieves O(1) extra space because the problem
        // states the output array doesn't count as extra space
        return answer;
    }

    public static void main(String[] args) {
        // Test Case 1: Standard case
        int[] nums1 = {1, 2, 3, 4};
        System.out.println("Test 1: " + Arrays.toString(productExceptSelfOptimal(nums1)));
        // Expected: [24, 12, 8, 6]

        // Test Case 2: Contains zero
        int[] nums2 = {-1, 1, 0, -3, 3};
        System.out.println("Test 2: " + Arrays.toString(productExceptSelfOptimal(nums2)));
        // Expected: [0, 0, 9, 0, 0]

        // Test Case 3: Two elements
        int[] nums3 = {4, 3};
        System.out.println("Test 3: " + Arrays.toString(productExceptSelfOptimal(nums3)));
        // Expected: [3, 4]

        // Test Case 4: Contains multiple zeros
        int[] nums4 = {0, 0, 1};
        System.out.println("Test 4: " + Arrays.toString(productExceptSelfOptimal(nums4)));
        // Expected: [0, 0, 0]

        // Test Case 5: Negative numbers
        int[] nums5 = {-1, -2, -3};
        System.out.println("Test 5: " + Arrays.toString(productExceptSelfOptimal(nums5)));
        // Expected: [6, 3, 2]

        // Verify brute force matches optimal
        System.out.println("Brute:  " + Arrays.toString(productExceptSelfBrute(nums1)));
        System.out.println("2-Arr:  " + Arrays.toString(productExceptSelfTwoArrays(nums1)));
    }
}
