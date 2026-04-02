/*
 * PROBLEM: Pow(x, n) (LeetCode #50) — Medium
 * Implement pow(x, n), which calculates x raised to the power n (x^n).
 * -100.0 < x < 100.0, n is a 32-bit signed integer.
 *
 * BRUTE FORCE:
 *   Multiply x by itself n times.
 *   Time: O(N), Space: O(1).
 *   Fails for large n (TLE) and doesn't handle negative n cleanly.
 *
 * OPTIMAL APPROACH — Binary Exponentiation (Fast Power):
 *   Key insight: x^n = (x^(n/2))^2 when n is even.
 *                x^n = x * (x^(n/2))^2 when n is odd.
 *   This halves the exponent each step → O(log N).
 *
 *   For negative n: x^(-n) = 1 / x^n → compute with positive exponent, invert.
 *
 *   CRITICAL: n = Integer.MIN_VALUE (-2147483648) cannot be negated to int
 *   because Integer.MAX_VALUE = 2147483647. Cast to long first!
 *
 *   Time: O(log N), Space: O(1) iterative / O(log N) recursive.
 *
 * DRY RUN (x=2, n=10):
 *   result=1, x=2, n=10
 *   n=10 (even): x = 2*2 = 4,   n = 5
 *   n=5  (odd):  result = 1*4 = 4, x = 4*4 = 16, n = 2
 *   n=2  (even): x = 16*16 = 256, n = 1
 *   n=1  (odd):  result = 4*256 = 1024, n = 0 → DONE
 *   2^10 = 1024 ✓
 *
 * DRY RUN (x=2, n=-3):
 *   Negative n → x = 1/2 = 0.5, n = 3
 *   result=1, x=0.5, n=3
 *   n=3 (odd):  result = 1*0.5 = 0.5, x = 0.25, n = 1
 *   n=1 (odd):  result = 0.5*0.25 = 0.125, n = 0 → DONE
 *   2^(-3) = 0.125 ✓
 *
 * EDGE CASES:
 *   - n = 0 → always 1 (even 0^0 returns 1 by convention)
 *   - x = 0 → always 0 (for n > 0)
 *   - x = 1 → always 1
 *   - x = -1 → 1 if n is even, -1 if n is odd
 *   - n = Integer.MIN_VALUE → overflow if negated as int, MUST use long
 *   - Very small x with very large n → approaches 0 (underflow to 0.0)
 *
 * INTERVIEW TIPS:
 *   - Always mention the Integer.MIN_VALUE overflow trap — interviewers love this.
 *   - Show both recursive and iterative versions.
 *   - Binary exponentiation is also called "exponentiation by squaring."
 *   - Relate to other "halving" algorithms: binary search, merge sort.
 */

public class PowXN {

    // ======================== APPROACH 1: Iterative Binary Exponentiation ========================
    public static double myPow(double x, int n) {
        // WHY: Cast to long to safely handle Integer.MIN_VALUE
        // INTERVIEW TIP: -Integer.MIN_VALUE overflows int. long handles it.
        long power = n;

        if (power < 0) {
            x = 1 / x;        // WHY: x^(-n) = (1/x)^n
            power = -power;    // WHY: Now work with positive exponent
        }

        double result = 1.0;

        // WHY: Process each bit of the exponent — if the bit is 1, multiply result by current x
        while (power > 0) {
            if (power % 2 == 1) {
                // WHY: Odd exponent — absorb one factor of x into result
                result *= x;
            }
            // WHY: Square x and halve the exponent
            x *= x;
            power /= 2;
        }

        return result;
    }

    // ======================== APPROACH 2: Recursive Binary Exponentiation ========================
    public static double myPowRecursive(double x, int n) {
        // WHY: Cast to long at the entry point to avoid MIN_VALUE issues
        return helper(x, (long) n);
    }

    private static double helper(double x, long n) {
        // WHY: Base case — anything to the power 0 is 1
        if (n == 0) return 1.0;

        // WHY: Negative exponent — invert x and flip sign
        if (n < 0) {
            x = 1 / x;
            n = -n;
        }

        // WHY: Recurse on half the exponent, then square the result
        double half = helper(x, n / 2);

        // INTERVIEW TIP: Compute half once — don't call helper twice (that's O(N), not O(log N))
        if (n % 2 == 0) {
            return half * half;
        } else {
            return half * half * x;  // WHY: Odd exponent — extra factor of x
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard positive exponent
        System.out.printf("2^10 iterative:  %.5f%n", myPow(2.0, 10));           // 1024.00000
        System.out.printf("2^10 recursive:  %.5f%n", myPowRecursive(2.0, 10));   // 1024.00000

        // Test 2: Fractional base
        System.out.printf("2.1^3 iterative: %.5f%n", myPow(2.1, 3));            // 9.26100
        System.out.printf("2.1^3 recursive: %.5f%n", myPowRecursive(2.1, 3));    // 9.26100

        // Test 3: Negative exponent
        System.out.printf("2^-3 iterative:  %.5f%n", myPow(2.0, -3));           // 0.12500
        System.out.printf("2^-3 recursive:  %.5f%n", myPowRecursive(2.0, -3));   // 0.12500

        // Test 4: n = 0 → always 1
        System.out.printf("5^0:             %.5f%n", myPow(5.0, 0));            // 1.00000

        // Test 5: x = 1 → always 1
        System.out.printf("1^2147483647:    %.5f%n", myPow(1.0, 2147483647));   // 1.00000

        // Test 6: x = -1
        System.out.printf("(-1)^3:          %.5f%n", myPow(-1.0, 3));           // -1.00000
        System.out.printf("(-1)^4:          %.5f%n", myPow(-1.0, 4));           // 1.00000

        // Test 7: CRITICAL — n = Integer.MIN_VALUE (overflow trap)
        System.out.printf("2^MIN_VALUE:     %.5f%n", myPow(2.0, Integer.MIN_VALUE));
        // Expected: 0.00000 (2^-2147483648 → essentially 0)

        System.out.printf("(-1)^MIN_VALUE:  %.5f%n", myPow(-1.0, Integer.MIN_VALUE));
        // Expected: 1.00000 (MIN_VALUE is even)

        // Test 8: Verify both approaches match
        boolean allMatch = true;
        double[] bases = {2.0, 0.5, -1.0, 3.0, 0.1};
        int[] exps = {0, 1, 2, 10, -1, -5, 15, -10};
        for (double b : bases) {
            for (int e : exps) {
                double iter = myPow(b, e);
                double rec = myPowRecursive(b, e);
                if (Math.abs(iter - rec) > 1e-9) {
                    allMatch = false;
                    System.out.printf("MISMATCH: %.1f^%d → %.10f vs %.10f%n", b, e, iter, rec);
                }
            }
        }
        System.out.println("Both match:      " + allMatch);                      // true
    }
}
