/**
 * ============================================================
 * NUMBER OF 1 BITS (LeetCode #191) — Easy
 * ============================================================
 * PROBLEM:
 * Given an integer n, return the number of '1' bits in its binary
 * representation (also known as the Hamming weight).
 *
 * BRUTE FORCE:
 * Check each of the 32 bits using a mask. Shift mask left each time
 * and AND with n. Count how many are non-zero.
 * Time: O(32) = O(1) | Space: O(1)
 *
 * OPTIMAL APPROACH (Brian Kernighan's algorithm):
 * 1. Key trick: n & (n - 1) removes the lowest set bit.
 *    Why? n-1 flips the lowest set bit and all bits below it.
 *    AND with n clears that lowest set bit.
 * 2. Count how many times we can do this until n becomes 0.
 * 3. Number of iterations = number of set bits.
 *
 * DRY RUN: n = 11 (binary: 1011)
 *   Iteration 1: n = 1011, n-1 = 1010, n & (n-1) = 1010, count = 1
 *                 (removed the lowest set bit at position 0)
 *   Iteration 2: n = 1010, n-1 = 1001, n & (n-1) = 1000, count = 2
 *                 (removed the set bit at position 1)
 *   Iteration 3: n = 1000, n-1 = 0111, n & (n-1) = 0000, count = 3
 *                 (removed the set bit at position 3)
 *   n = 0, stop. Answer = 3 ✓
 *
 * EDGE CASES:
 * - n = 0 → 0 set bits
 * - n = all 1s (e.g., -1 in two's complement) → 32 set bits
 * - Negative numbers → Java treats int as signed, use >>> for unsigned shift
 *
 * INTERVIEW TIPS:
 * - Name-drop "Brian Kernighan's algorithm" — shows depth of knowledge
 * - Explain WHY n & (n-1) works by showing the bit flip visually
 * - Follow-up: How to check if n is a power of 2?
 *   → n > 0 && (n & (n-1)) == 0 (only one set bit)
 * - Follow-up: Hamming distance between two numbers?
 *   → Count set bits in x ^ y (LeetCode #461)
 * ============================================================
 */

public class NumberOf1Bits {

    /**
     * BRUTE FORCE: Check each of 32 bits with a shifting mask
     * Time: O(32) = O(1) | Space: O(1)
     */
    public static int hammingWeightBrute(int n) {
        int count = 0;
        for (int i = 0; i < 32; i++) {
            // WHY: (1 << i) creates a mask with only bit i set
            // AND with n checks if that specific bit is set
            if ((n & (1 << i)) != 0) {
                count++;
            }
        }
        // INTERVIEW TIP: Always iterates 32 times regardless of input
        // Brian Kernighan's approach is faster when few bits are set
        return count;
    }

    /**
     * OPTIMAL: Brian Kernighan's — n & (n-1) removes lowest set bit
     * Time: O(k) where k = number of set bits | Space: O(1)
     */
    public static int hammingWeightOptimal(int n) {
        int count = 0;
        while (n != 0) {
            // WHY: n & (n-1) clears the lowest set bit
            // n-1 flips the lowest set bit and all bits below it
            // AND with original n clears exactly that lowest set bit
            n = n & (n - 1);
            count++;
        }
        // INTERVIEW TIP: This runs in O(k) where k = number of 1-bits
        // For sparse numbers (few 1s), this is much faster than checking all 32 bits
        return count;
    }

    /**
     * ALTERNATIVE: Unsigned right shift approach
     * Time: O(32) = O(1) | Space: O(1)
     */
    public static int hammingWeightShift(int n) {
        int count = 0;
        while (n != 0) {
            // WHY: n & 1 checks the last bit (0 or 1)
            count += (n & 1);
            // WHY: >>> is unsigned right shift — fills with 0 on the left
            // >> would fill with the sign bit, causing infinite loop for negative n
            n >>>= 1;
        }
        return count;
    }

    public static void main(String[] args) {
        // Test Case 1: Basic case — 1011 has three 1-bits
        System.out.println("Test 1: " + hammingWeightOptimal(11));
        // Expected: 3 (binary: 1011)

        // Test Case 2: Power of 2 — only one set bit
        System.out.println("Test 2: " + hammingWeightOptimal(128));
        // Expected: 1 (binary: 10000000)

        // Test Case 3: All low bits set
        System.out.println("Test 3: " + hammingWeightOptimal(15));
        // Expected: 4 (binary: 1111)

        // Test Case 4: Large number
        System.out.println("Test 4: " + hammingWeightOptimal(2147483645));
        // Expected: 30

        // Test Case 5: Zero
        System.out.println("Test 5: " + hammingWeightOptimal(0));
        // Expected: 0

        // Test Case 6: Negative number (all 32 bits set for -1)
        System.out.println("Test 6: " + hammingWeightShift(-1));
        // Expected: 32

        // Verify brute force gives same results
        System.out.println("Brute: " + hammingWeightBrute(11));
        // Expected: 3
    }
}
