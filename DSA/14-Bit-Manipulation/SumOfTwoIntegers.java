/**
 * ============================================================
 * SUM OF TWO INTEGERS (LeetCode #371) — Medium
 * ============================================================
 * PROBLEM:
 * Given two integers a and b, return the sum of the two integers
 * without using the + or - operators.
 *
 * BRUTE FORCE:
 * There's no simpler alternative — this IS the bit manipulation problem.
 * Any approach without +/- must use bit operations.
 *
 * OPTIMAL APPROACH (Bit-level addition):
 * 1. How does binary addition work?
 *    - 0+0=0, 0+1=1, 1+0=1, 1+1=10 (0 with carry 1)
 *    - XOR gives sum WITHOUT carry:  1^1=0, 1^0=1, 0^1=1, 0^0=0
 *    - AND gives carry positions:    1&1=1, rest are 0
 *    - Left shift carry by 1:        carry needs to be added at next position
 * 2. Algorithm:
 *    - sum = a ^ b          (add without carry)
 *    - carry = (a & b) << 1 (carry shifted to next position)
 *    - Repeat with a=sum, b=carry until carry is 0
 *
 * DRY RUN: a = 5 (101), b = 3 (011)
 *   Iteration 1:
 *     sum   = 101 ^ 011  = 110  (6)   ← XOR gives sum without carry
 *     carry = (101 & 011) << 1 = (001) << 1 = 010  (2)  ← carry at bit 1
 *     a = 110, b = 010
 *   Iteration 2:
 *     sum   = 110 ^ 010  = 100  (4)
 *     carry = (110 & 010) << 1 = (010) << 1 = 100  (4)
 *     a = 100, b = 100
 *   Iteration 3:
 *     sum   = 100 ^ 100  = 000  (0)
 *     carry = (100 & 100) << 1 = (100) << 1 = 1000  (8)
 *     a = 000, b = 1000
 *   Iteration 4:
 *     sum   = 000 ^ 1000 = 1000  (8)
 *     carry = (000 & 1000) << 1 = 0
 *     a = 1000, b = 0
 *   carry = 0, stop. Result = 8 = 5 + 3 ✓
 *
 * EDGE CASES:
 * - One or both inputs are 0
 * - Negative numbers → two's complement handles this naturally
 * - a + b could overflow → Java wraps around, which is correct
 * - Both negative → carry propagation still works
 *
 * INTERVIEW TIPS:
 * - Explain the three steps clearly: XOR for sum, AND for carry, shift carry left
 * - Draw the binary addition table (0+0, 0+1, 1+0, 1+1)
 * - In Java, use a while loop. In Python, need masking for negative numbers
 *   (Python has arbitrary-precision ints)
 * - Follow-up: How to subtract? → a + (-b), and -b = ~b + 1 (two's complement)
 * - This loops at most 32 times (carry can propagate at most through all 32 bits)
 * ============================================================
 */

public class SumOfTwoIntegers {

    /**
     * OPTIMAL: XOR for bitwise sum, AND+shift for carry
     * Time: O(1) — at most 32 iterations | Space: O(1)
     */
    public static int getSum(int a, int b) {
        // WHY: We loop until there's no carry left to propagate
        while (b != 0) {
            // WHY: AND finds positions where both bits are 1 → these produce carry
            // Shift left because carry is added to the next higher bit
            int carry = (a & b) << 1;

            // WHY: XOR adds bits without carrying — 1+1=0 (carry handled separately)
            a = a ^ b;

            // WHY: Now we need to add the carry to our partial sum
            // Set b = carry and repeat until no more carry
            b = carry;
        }
        // INTERVIEW TIP: When b (carry) becomes 0, a holds the final sum
        return a;
    }

    /**
     * RECURSIVE version — same logic, different style
     * Time: O(1) | Space: O(1) stack depth (max 32)
     */
    public static int getSumRecursive(int a, int b) {
        // WHY: Base case — no carry means addition is complete
        if (b == 0) return a;
        // WHY: Recurse with (sum without carry, carry shifted left)
        return getSumRecursive(a ^ b, (a & b) << 1);
    }

    /**
     * SUBTRACTION: a - b = a + (~b + 1) using two's complement
     * Time: O(1) | Space: O(1)
     */
    public static int subtract(int a, int b) {
        // WHY: -b in two's complement is ~b + 1 (flip all bits, add 1)
        // INTERVIEW TIP: Subtraction is just addition with the negated number
        int negB = getSum(~b, 1);
        return getSum(a, negB);
    }

    public static void main(String[] args) {
        // Test Case 1: Basic positive addition
        System.out.println("Test 1: " + getSum(1, 2));
        // Expected: 3

        // Test Case 2: Larger numbers
        System.out.println("Test 2: " + getSum(5, 3));
        // Expected: 8

        // Test Case 3: Adding zero
        System.out.println("Test 3: " + getSum(0, 7));
        // Expected: 7

        // Test Case 4: Negative + positive
        System.out.println("Test 4: " + getSum(-2, 3));
        // Expected: 1

        // Test Case 5: Both negative
        System.out.println("Test 5: " + getSum(-5, -3));
        // Expected: -8

        // Test Case 6: Result is zero
        System.out.println("Test 6: " + getSum(5, -5));
        // Expected: 0

        // Test Case 7: Subtraction
        System.out.println("Test 7 (subtract): " + subtract(10, 4));
        // Expected: 6

        // Verify recursive version
        System.out.println("Recursive: " + getSumRecursive(5, 3));
        // Expected: 8
    }
}
