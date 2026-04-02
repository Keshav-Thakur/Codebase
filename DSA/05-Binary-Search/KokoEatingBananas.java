/**
 * ============================================================
 * KOKO EATING BANANAS (LeetCode #875) — Medium
 * ============================================================
 *
 * PROBLEM:
 *   Koko has N piles of bananas. The i-th pile has piles[i] bananas.
 *   Guards return in H hours. Koko eats at speed K bananas/hour.
 *   Each hour she picks ONE pile and eats K bananas from it.
 *   If the pile has < K bananas, she eats all and waits the rest of the hour.
 *   Find the MINIMUM integer K such that she can eat all bananas within H hours.
 *
 * BRUTE FORCE:
 *   Try K = 1, 2, 3, ... up to max(piles).
 *   For each K, calculate total hours needed. Return first K that works.
 *   Time: O(max(piles) × N) | Space: O(1)
 *
 * OPTIMAL APPROACH (Binary Search on Answer Space):
 *   1. The answer K lies in range [1, max(piles)].
 *      - K=1 is the slowest possible speed.
 *      - K=max(piles) always finishes each pile in 1 hour.
 *   2. Binary search for the minimum K:
 *      a. mid = candidate speed.
 *      b. Calculate total hours at speed mid: for each pile,
 *         hours += ceil(pile / mid) = (pile + mid - 1) / mid.
 *      c. If totalHours <= h → mid is fast enough → try slower (right = mid - 1).
 *         But save mid as a potential answer.
 *      d. If totalHours > h → too slow → try faster (left = mid + 1).
 *   3. Return the saved answer.
 *
 * DRY RUN:  piles = [3, 6, 7, 11], h = 8
 *   Range: [1, 11]
 *   left=1, right=11 → mid=6 → hours: ceil(3/6)+ceil(6/6)+ceil(7/6)+ceil(11/6) = 1+1+2+2 = 6 ≤ 8 → ans=6, right=5
 *   left=1, right=5  → mid=3 → hours: 1+2+3+4 = 10 > 8 → left=4
 *   left=4, right=5  → mid=4 → hours: 1+2+2+3 = 8 ≤ 8 → ans=4, right=3
 *   left=4, right=3  → exit → return 4 ✓
 *
 * EDGE CASES:
 *   - h == piles.length → must eat each pile in 1 hour → K = max(piles)
 *   - h is very large → K = 1 might work
 *   - Single pile → K = ceil(piles[0] / h)
 *   - All piles equal → uniform calculation
 *
 * INTERVIEW TIPS:
 *   - This is the CLASSIC "binary search on answer space" problem.
 *   - Key insight: the answer K is monotonic — if K works, K+1 also works.
 *     This monotonicity is what enables binary search.
 *   - Clearly state: "I'm binary searching on the answer, not on the array."
 *   - The ceiling division trick: ceil(a/b) = (a + b - 1) / b using integers.
 *   - Similar problems: minimum speed to arrive (LC #1870), ship packages (LC #1011).
 *
 * ============================================================
 */

public class KokoEatingBananas {

    // ─── BRUTE FORCE: Try every speed from 1 to max ───
    // Time: O(max(piles) × N) | Space: O(1)
    public static int minEatingSpeedBrute(int[] piles, int h) {
        int maxPile = 0;
        for (int pile : piles) {
            maxPile = Math.max(maxPile, pile);
        }

        // WHY: Try from slowest speed upward, return first that works
        for (int k = 1; k <= maxPile; k++) {
            if (canFinish(piles, k, h)) {
                return k;
            }
        }

        return maxPile;
    }

    // ─── OPTIMAL: Binary search on answer space ───
    // Time: O(N log M) where M = max(piles) | Space: O(1)
    public static int minEatingSpeed(int[] piles, int h) {
        int left = 1;
        int right = 0;

        // WHY: Maximum speed needed is max pile — eats any pile in 1 hour
        for (int pile : piles) {
            right = Math.max(right, pile);
        }

        int answer = right;

        while (left <= right) {
            int mid = left + (right - left) / 2;

            if (canFinish(piles, mid, h)) {
                // WHY: This speed works, but maybe we can go slower → search left
                answer = mid;
                right = mid - 1;
            } else {
                // WHY: Too slow — need to eat faster → search right
                left = mid + 1;
            }
        }

        // INTERVIEW TIP: answer holds the minimum K that satisfies the constraint
        return answer;
    }

    /**
     * Helper: Can Koko finish all piles at speed k within h hours?
     * WHY separate method: keeps binary search logic clean and testable.
     */
    private static boolean canFinish(int[] piles, int k, int h) {
        long totalHours = 0;

        for (int pile : piles) {
            // WHY: Ceiling division without floating point
            // ceil(pile / k) = (pile + k - 1) / k
            totalHours += (pile + k - 1) / k;

            // INTERVIEW TIP: Early exit if already exceeded — avoids overflow too
            if (totalHours > h) return false;
        }

        return totalHours <= h;
    }

    public static void main(String[] args) {
        // Test 1: Standard case
        int[] piles1 = {3, 6, 7, 11};
        System.out.println("Test 1: " + minEatingSpeed(piles1, 8));       // Expected: 4
        System.out.println("Brute:  " + minEatingSpeedBrute(piles1, 8));  // Expected: 4

        // Test 2: Tight constraint
        int[] piles2 = {30, 11, 23, 4, 20};
        System.out.println("Test 2: " + minEatingSpeed(piles2, 5));       // Expected: 30

        // Test 3: Relaxed constraint
        System.out.println("Test 3: " + minEatingSpeed(piles2, 6));       // Expected: 23

        // Test 4: Single pile
        int[] piles3 = {10};
        System.out.println("Test 4: " + minEatingSpeed(piles3, 5));       // Expected: 2

        // Test 5: h equals number of piles → must eat each in 1 hour
        int[] piles4 = {3, 6, 7, 11};
        System.out.println("Test 5: " + minEatingSpeed(piles4, 4));       // Expected: 11

        // Test 6: Large h → eat slowly
        System.out.println("Test 6: " + minEatingSpeed(piles1, 20));      // Expected: 2
    }
}
