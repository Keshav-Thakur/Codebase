/*
 * PROBLEM: Jump Game (LeetCode #55) — Medium
 * Given an integer array nums where nums[i] is the max jump length from position i,
 * return true if you can reach the last index, false otherwise.
 *
 * BRUTE FORCE — Recursion / BFS:
 *   From index 0, try every possible jump (1 to nums[0]).
 *   Recursively check if any jump chain reaches the end.
 *   Time: O(2^N) — exponential branching at each index
 *   Space: O(N) recursion depth
 *
 * OPTIMAL APPROACH — Greedy (Track Farthest Reachable):
 *   Maintain a variable 'farthest' = the farthest index we can reach so far.
 *   Scan left to right:
 *     - If current index i > farthest → we can't reach index i → return false
 *     - Otherwise, update farthest = max(farthest, i + nums[i])
 *     - If farthest >= last index → return true
 *
 *   WHY GREEDY WORKS:
 *   Greedy choice property: extending 'farthest' never hurts — it only
 *   expands the set of reachable indices. We never need to revisit a decision.
 *
 *   Time: O(N) — single pass
 *   Space: O(1) — one variable
 *
 * DRY RUN:
 *   nums = [2, 3, 1, 1, 4]
 *
 *   i=0: farthest = max(0, 0+2) = 2
 *   i=1: 1 <= 2 ✓, farthest = max(2, 1+3) = 4  → 4 >= 4 → return true ✓
 *
 *   nums = [3, 2, 1, 0, 4]
 *
 *   i=0: farthest = max(0, 0+3) = 3
 *   i=1: 1 <= 3 ✓, farthest = max(3, 1+2) = 3
 *   i=2: 2 <= 3 ✓, farthest = max(3, 2+1) = 3
 *   i=3: 3 <= 3 ✓, farthest = max(3, 3+0) = 3
 *   i=4: 4 > 3 → can't reach index 4 → return false ✓
 *
 * EDGE CASES:
 *   - Single element [x] → always true (already at the end)
 *   - All zeros [0, 0, ...] → false (stuck at index 0, except single element)
 *   - First element is 0 and length > 1 → false (can't leave start)
 *   - Very large jump at start → true immediately
 *
 * INTERVIEW TIPS:
 *   - Start by explaining the brute force, then show why greedy is sufficient.
 *   - Emphasize the greedy choice: "farthest only grows, so we never miss reachable indices."
 *   - Common follow-up: Jump Game II (#45) — minimum number of jumps.
 *   - Alternative greedy: work backwards, track last good index. Both O(N).
 */

public class JumpGame {

    public static boolean canJump(int[] nums) {
        // WHY: farthest tracks the maximum index reachable from indices 0..i
        int farthest = 0;

        for (int i = 0; i < nums.length; i++) {
            // WHY: if current index exceeds farthest, there's a gap we can't cross
            if (i > farthest) return false;

            // WHY: from index i, we can reach up to i + nums[i]
            farthest = Math.max(farthest, i + nums[i]);

            // INTERVIEW TIP: early exit — if we can already reach the end, no need to continue
            if (farthest >= nums.length - 1) return true;
        }

        return true;
    }

    // ======================== ALTERNATIVE: Backwards Greedy ========================
    public static boolean canJumpBackwards(int[] nums) {
        // WHY: work from end — track the leftmost index that can reach the end
        int lastGood = nums.length - 1;

        for (int i = nums.length - 2; i >= 0; i--) {
            // WHY: if i + nums[i] reaches lastGood, then i is a good position too
            if (i + nums[i] >= lastGood) {
                lastGood = i;
            }
        }

        // INTERVIEW TIP: if lastGood is 0, we can reach the end starting from index 0
        return lastGood == 0;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Can reach end
        int[] t1 = {2, 3, 1, 1, 4};
        System.out.println("[2,3,1,1,4]: " + canJump(t1));             // true
        System.out.println("[2,3,1,1,4] (back): " + canJumpBackwards(t1)); // true

        // Test 2: Stuck at zero
        int[] t2 = {3, 2, 1, 0, 4};
        System.out.println("[3,2,1,0,4]: " + canJump(t2));             // false
        System.out.println("[3,2,1,0,4] (back): " + canJumpBackwards(t2)); // false

        // Test 3: Single element
        int[] t3 = {0};
        System.out.println("[0]: " + canJump(t3));                     // true

        // Test 4: Large first jump
        int[] t4 = {10, 0, 0, 0, 0};
        System.out.println("[10,0,0,0,0]: " + canJump(t4));            // true

        // Test 5: All ones
        int[] t5 = {1, 1, 1, 1, 1};
        System.out.println("[1,1,1,1,1]: " + canJump(t5));             // true

        // Test 6: Zero at start, length > 1
        int[] t6 = {0, 1};
        System.out.println("[0,1]: " + canJump(t6));                   // false

        // Test 7: Two elements, just enough
        int[] t7 = {1, 0};
        System.out.println("[1,0]: " + canJump(t7));                   // true
    }
}
