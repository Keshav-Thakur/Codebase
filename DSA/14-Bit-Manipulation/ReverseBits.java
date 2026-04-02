/**
 * ============================================================
 * REVERSE BITS (LeetCode #190) — Easy
 * ============================================================
 * PROBLEM:
 * Reverse the bits of a given 32-bit unsigned integer.
 * For example, input 00000010100101000001111010011100 returns
 * 00111001011110000010100101000000.
 *
 * BRUTE FORCE:
 * Convert to binary string, reverse the string, parse back to integer.
 * Awkward with padding and unsigned handling in Java.
 * Time: O(32) | Space: O(32) for the string
 *
 * OPTIMAL APPROACH (Bit-by-bit reversal):
 * 1. Process all 32 bits: extract the last bit of n, place it
 *    in the correct position of result.
 * 2. For each iteration:
 *    - Shift result LEFT by 1 (make room for the next bit)
 *    - Add the last bit of n to result: result |= (n & 1)
 *    - Shift n RIGHT by 1 (move to the next bit)
 * 3. After 32 iterations, all bits are reversed.
 *
 * DRY RUN: n = 13 (binary: 00...01101, showing last 4 bits)
 *   Bit 0: n & 1 = 1, result = 0...01,                n >> 1 → 0...0110
 *   Bit 1: n & 1 = 0, result = 0...010,               n >> 1 → 0...011
 *   Bit 2: n & 1 = 1, result = 0...0101,              n >> 1 → 0...01
 *   Bit 3: n & 1 = 1, result = 0...01011,             n >> 1 → 0...0
 *   ... remaining 28 bits are 0, result gets shifted left 28 more times
 *   Final: 10110000...00 = 2952790016 (unsigned) ✓
 *
 * EDGE CASES:
 * - n = 0 → result is 0
 * - n = all 1s (0xFFFFFFFF) → result is all 1s (still 0xFFFFFFFF)
 * - Java uses signed int → use >>> for unsigned right shift
 *
 * INTERVIEW TIPS:
 * - Use >>> (unsigned right shift) in Java, not >> (preserves sign bit)
 * - Must iterate exactly 32 times — leading zeros matter in reversal
 * - Follow-up: "If called many times, how to optimize?"
 *   → Cache results for each byte (4 lookups for 32-bit int)
 * - Mention: This is O(1) time and space since input size is fixed at 32 bits
 * ============================================================
 */

public class ReverseBits {

    /**
     * BRUTE FORCE: String-based reversal
     * Time: O(32) | Space: O(32) for string
     */
    public static int reverseBitsBrute(int n) {
        // WHY: toBinaryString drops leading zeros, so we must pad to 32 chars
        String binary = String.format("%32s", Integer.toBinaryString(n)).replace(' ', '0');
        String reversed = new StringBuilder(binary).reverse().toString();
        // WHY: parseUnsignedInt handles the full 32-bit range (including values > Integer.MAX_VALUE)
        return Integer.parseUnsignedInt(reversed, 2);
    }

    /**
     * OPTIMAL: Bit-by-bit reversal — extract LSB, place at MSB end
     * Time: O(1) — always 32 iterations | Space: O(1)
     */
    public static int reverseBitsOptimal(int n) {
        int result = 0;
        for (int i = 0; i < 32; i++) {
            // WHY: Shift result left first to make room for the next bit
            result <<= 1;
            // WHY: n & 1 extracts the least significant bit
            // OR it into the result's least significant position
            result |= (n & 1);
            // WHY: >>> is unsigned right shift — fills with 0 regardless of sign
            // >> would fill with the sign bit, giving wrong results for negative n
            n >>>= 1;
        }
        // INTERVIEW TIP: Must do exactly 32 iterations — leading zeros must be reversed too
        return result;
    }

    /**
     * ALTERNATIVE: Direct bit placement
     * Time: O(1) — always 32 iterations | Space: O(1)
     */
    public static int reverseBitsAlt(int n) {
        int result = 0;
        for (int i = 0; i < 32; i++) {
            // WHY: Extract bit at position i from n
            int bit = (n >>> i) & 1;
            // WHY: Place it at position (31 - i) in result — the mirror position
            result |= (bit << (31 - i));
        }
        return result;
    }

    public static void main(String[] args) {
        // Test Case 1: Basic case
        // Input:  00000010100101000001111010011100
        // Output: 00111001011110000010100101000000
        int n1 = 43261596;
        System.out.println("Test 1: " + Integer.toUnsignedString(reverseBitsOptimal(n1)));
        // Expected: 964176192

        // Test Case 2: Another case
        // Input:  11111111111111111111111111111101 (4294967293 unsigned)
        int n2 = -3;
        System.out.println("Test 2: " + Integer.toUnsignedString(reverseBitsOptimal(n2)));
        // Expected: 3221225471

        // Test Case 3: Zero
        System.out.println("Test 3: " + reverseBitsOptimal(0));
        // Expected: 0

        // Test Case 4: All 1s
        System.out.println("Test 4: " + Integer.toUnsignedString(reverseBitsOptimal(-1)));
        // Expected: 4294967295 (all 1s reversed = all 1s)

        // Test Case 5: Power of 2 (single bit)
        System.out.println("Test 5: " + Integer.toUnsignedString(reverseBitsOptimal(1)));
        // Expected: 2147483648 (bit 0 moves to bit 31)

        // Verify brute force gives same results
        System.out.println("Brute: " + Integer.toUnsignedString(reverseBitsBrute(n1)));
        // Expected: 964176192
    }
}
