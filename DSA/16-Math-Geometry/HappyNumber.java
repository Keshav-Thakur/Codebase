/*
 * PROBLEM: Happy Number (LeetCode #202) — Easy
 * A number is "happy" if repeatedly summing the squares of its digits eventually
 * reaches 1. If it loops endlessly in a cycle that does not include 1, it's not happy.
 * Determine if n is a happy number.
 *
 * BRUTE FORCE — HashSet:
 *   Compute digit-square-sum repeatedly. Store each result in a HashSet.
 *   If we see 1 → happy. If we see a repeat → cycle, not happy.
 *   Time: O(log N) per step × number of steps before cycle.
 *   Space: O(log N) for the set (cycle length is bounded).
 *
 * OPTIMAL APPROACH — Floyd's Cycle Detection (Fast/Slow):
 *   Treat the digit-square-sum as a linked-list "next" function.
 *   Use a slow pointer (1 step) and fast pointer (2 steps).
 *   If they meet at 1 → happy. If they meet at any other value → not happy.
 *   Time: O(log N), Space: O(1).
 *
 * WHY CYCLES ARE GUARANTEED:
 *   The digit-square-sum of any number < 10 billion is at most 9² × 10 = 810.
 *   So after at most one step, we're in the range [1, 810].
 *   With finite range and deterministic function, a cycle must eventually form.
 *
 * DRY RUN (n = 19 → happy):
 *   19 → 1² + 9² = 82
 *   82 → 8² + 2² = 68
 *   68 → 6² + 8² = 100
 *   100 → 1² + 0² + 0² = 1  → HAPPY ✓
 *
 * DRY RUN (n = 2 → not happy):
 *   2 → 4 → 16 → 37 → 58 → 89 → 145 → 42 → 20 → 4 (CYCLE at 4) → NOT HAPPY
 *
 * EDGE CASES:
 *   - n = 1 → immediately happy
 *   - n = 0 → 0 → 0 (cycle, not happy — though constraints say n >= 1)
 *   - Large n → quickly reduces to small range
 *   - Negative n → problem guarantees n >= 1
 *
 * INTERVIEW TIPS:
 *   - Start with HashSet, then optimize to Floyd's.
 *   - Explain why the sequence is guaranteed to enter a cycle (bounded range).
 *   - The helper function to sum digit squares is clean to extract separately.
 *   - Floyd's here is the same pattern as detecting a cycle in a linked list.
 */

import java.util.*;

public class HappyNumber {

    // ======================== HELPER: Sum of digit squares ========================
    private static int digitSquareSum(int n) {
        int sum = 0;
        while (n > 0) {
            int digit = n % 10;    // WHY: Extract last digit
            sum += digit * digit;  // WHY: Square it and accumulate
            n /= 10;               // WHY: Remove last digit
        }
        return sum;
    }

    // ======================== APPROACH 1: HashSet ========================
    public static boolean isHappyHashSet(int n) {
        Set<Integer> seen = new HashSet<>();

        // WHY: Keep computing until we hit 1 (happy) or see a repeat (cycle)
        while (n != 1 && !seen.contains(n)) {
            seen.add(n);
            n = digitSquareSum(n);
        }

        return n == 1;
    }

    // ======================== APPROACH 2: Floyd's Cycle Detection ========================
    public static boolean isHappy(int n) {
        int slow = n;
        int fast = digitSquareSum(n);

        // WHY: Same logic as linked-list cycle detection
        // INTERVIEW TIP: fast moves 2 steps, slow moves 1 step — they meet in any cycle
        while (fast != 1 && slow != fast) {
            slow = digitSquareSum(slow);               // WHY: 1 step
            fast = digitSquareSum(digitSquareSum(fast)); // WHY: 2 steps
        }

        // WHY: If fast reached 1, the sequence converges to 1 → happy
        return fast == 1;
    }

    // ======================== HELPER: Trace the sequence ========================
    private static void traceSequence(int n) {
        System.out.print("  Trace " + n + ": ");
        Set<Integer> seen = new HashSet<>();
        int current = n;
        while (current != 1 && !seen.contains(current)) {
            System.out.print(current + " → ");
            seen.add(current);
            current = digitSquareSum(current);
        }
        System.out.println(current + (current == 1 ? " (HAPPY)" : " (CYCLE)"));
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Classic happy number
        System.out.println("19 happy (Set):    " + isHappyHashSet(19));    // true
        System.out.println("19 happy (Floyd):  " + isHappy(19));           // true
        traceSequence(19);

        // Test 2: Not happy — enters cycle at 4
        System.out.println("2 happy (Set):     " + isHappyHashSet(2));     // false
        System.out.println("2 happy (Floyd):   " + isHappy(2));            // false
        traceSequence(2);

        // Test 3: n = 1 — trivially happy
        System.out.println("1 happy:           " + isHappy(1));            // true

        // Test 4: n = 7 — happy
        System.out.println("7 happy:           " + isHappy(7));            // true
        traceSequence(7);

        // Test 5: n = 4 — starts in the cycle
        System.out.println("4 happy:           " + isHappy(4));            // false

        // Test 6: Large number
        System.out.println("100 happy:         " + isHappy(100));          // true

        // Test 7: Another non-happy number
        System.out.println("116 happy:         " + isHappy(116));          // false

        // Test 8: Verify both approaches agree
        boolean allMatch = true;
        for (int i = 1; i <= 200; i++) {
            if (isHappy(i) != isHappyHashSet(i)) {
                allMatch = false;
                System.out.println("MISMATCH at " + i);
            }
        }
        System.out.println("Both match 1-200:  " + allMatch);             // true
    }
}
