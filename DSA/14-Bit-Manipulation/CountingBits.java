/**
 * ============================================================
 * COUNTING BITS (LeetCode #338) — Easy
 * ============================================================
 * PROBLEM:
 * Given an integer n, return an array ans of length n+1 such that
 * for each i (0 <= i <= n), ans[i] is the number of 1's in the
 * binary representation of i.
 *
 * BRUTE FORCE:
 * For each number 0..n, count its set bits using Brian Kernighan's trick.
 * Time: O(N × k) where k = avg set bits | Space: O(N) for output
 *
 * OPTIMAL APPROACH (DP with bit shift):
 * 1. Key insight: i >> 1 is i with its last bit removed.
 *    We already computed the answer for i >> 1!
 * 2. dp[i] = dp[i >> 1] + (i & 1)
 *    - dp[i >> 1] = count of 1-bits in i without its last bit
 *    - (i & 1) = 1 if i is odd (last bit is set), 0 if even
 *
 * ALTERNATIVE DP (using n & (n-1)):
 * dp[i] = dp[i & (i - 1)] + 1
 * i & (i - 1) removes the lowest set bit → we already have that answer.
 *
 * DRY RUN: n = 5
 *   dp[0] = 0                                  (binary: 000)
 *   dp[1] = dp[1>>1] + (1&1) = dp[0]+1 = 1    (binary: 001)
 *   dp[2] = dp[2>>1] + (2&1) = dp[1]+0 = 1    (binary: 010)
 *   dp[3] = dp[3>>1] + (3&1) = dp[1]+1 = 2    (binary: 011)
 *   dp[4] = dp[4>>1] + (4&1) = dp[2]+0 = 1    (binary: 100)
 *   dp[5] = dp[5>>1] + (5&1) = dp[2]+1 = 2    (binary: 101)
 *   Result: [0, 1, 1, 2, 1, 2] ✓
 *
 * EDGE CASES:
 * - n = 0 → return [0]
 * - n = 1 → return [0, 1]
 * - Large n → still O(N) time
 *
 * INTERVIEW TIPS:
 * - Start with the brute force (count bits per number), then optimize
 * - The DP recurrence dp[i] = dp[i >> 1] + (i & 1) is elegant — explain it clearly
 * - Mention both DP approaches: right-shift and n & (n-1)
 * - Follow-up: What pattern do the bit counts form? → Related to binary representations
 * ============================================================
 */

import java.util.Arrays;

public class CountingBits {

    /**
     * BRUTE FORCE: Count bits individually for each number
     * Time: O(N × k) | Space: O(N)
     */
    public static int[] countBitsBrute(int n) {
        int[] result = new int[n + 1];
        for (int i = 0; i <= n; i++) {
            // WHY: Brian Kernighan's trick counts set bits for each number
            int num = i;
            while (num != 0) {
                num = num & (num - 1);
                result[i]++;
            }
        }
        // INTERVIEW TIP: This works but doesn't reuse previous computations
        return result;
    }

    /**
     * OPTIMAL: DP with right shift — dp[i] = dp[i >> 1] + (i & 1)
     * Time: O(N) | Space: O(N)
     */
    public static int[] countBitsOptimal(int n) {
        int[] dp = new int[n + 1];
        // WHY: dp[0] = 0 is our base case (0 has no set bits)
        for (int i = 1; i <= n; i++) {
            // WHY: i >> 1 removes the last bit — we already solved that subproblem
            // (i & 1) adds 1 if the last bit is set (i is odd)
            dp[i] = dp[i >> 1] + (i & 1);
        }
        // INTERVIEW TIP: Each number builds on a previously computed value
        // This avoids recounting bits from scratch — true O(N)
        return dp;
    }

    /**
     * ALTERNATIVE DP: Using n & (n-1) — dp[i] = dp[i & (i-1)] + 1
     * Time: O(N) | Space: O(N)
     */
    public static int[] countBitsAlternative(int n) {
        int[] dp = new int[n + 1];
        for (int i = 1; i <= n; i++) {
            // WHY: i & (i-1) removes the lowest set bit
            // dp[i & (i-1)] has one fewer set bit → just add 1
            dp[i] = dp[i & (i - 1)] + 1;
        }
        // INTERVIEW TIP: This approach uses the Brian Kernighan trick in DP form
        // Both DP approaches are O(N) — pick whichever you explain more clearly
        return dp;
    }

    public static void main(String[] args) {
        // Test Case 1: Basic case
        System.out.println("Test 1: " + Arrays.toString(countBitsOptimal(2)));
        // Expected: [0, 1, 1]

        // Test Case 2: Slightly larger
        System.out.println("Test 2: " + Arrays.toString(countBitsOptimal(5)));
        // Expected: [0, 1, 1, 2, 1, 2]

        // Test Case 3: Edge case — n = 0
        System.out.println("Test 3: " + Arrays.toString(countBitsOptimal(0)));
        // Expected: [0]

        // Test Case 4: Powers of 2 range
        System.out.println("Test 4: " + Arrays.toString(countBitsOptimal(8)));
        // Expected: [0, 1, 1, 2, 1, 2, 2, 3, 1]

        // Verify alternative DP gives same results
        System.out.println("Alt:   " + Arrays.toString(countBitsAlternative(5)));
        // Expected: [0, 1, 1, 2, 1, 2]

        // Verify brute force gives same results
        System.out.println("Brute: " + Arrays.toString(countBitsBrute(5)));
        // Expected: [0, 1, 1, 2, 1, 2]
    }
}
