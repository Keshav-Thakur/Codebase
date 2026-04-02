/*
 * PROBLEM: Jump Game II (LeetCode #45) — Medium
 * Given an array of non-negative integers nums where nums[i] is the max jump
 * length from position i, return the minimum number of jumps to reach the last index.
 * You can assume you can always reach the last index.
 *
 * BRUTE FORCE — BFS / DP:
 *   BFS: treat each index as a node, edges to i+1..i+nums[i]. Find shortest path.
 *   DP: dp[i] = min jumps to reach index i. For each i, update dp[i+1..i+nums[i]].
 *   Time: O(N²) — each index may update many others
 *   Space: O(N)
 *
 * OPTIMAL APPROACH — Greedy (BFS-like Level Traversal):
 *   Think of it as BFS by levels:
 *     - Level 0: index 0
 *     - Level 1: all indices reachable in 1 jump from level 0
 *     - Level 2: all indices reachable in 1 more jump from level 1
 *     - ...
 *
 *   Maintain two pointers:
 *     - currentEnd: right boundary of the current BFS level
 *     - farthest: farthest index reachable from the current level
 *
 *   When i reaches currentEnd → we must take a jump:
 *     jumps++
 *     currentEnd = farthest (move to next level)
 *
 *   Time: O(N) — single pass
 *   Space: O(1) — three variables
 *
 * DRY RUN:
 *   nums = [2, 3, 1, 1, 4]
 *
 *   jumps=0, currentEnd=0, farthest=0
 *
 *   i=0: farthest = max(0, 0+2) = 2
 *        i == currentEnd(0) → jumps=1, currentEnd=2
 *        Level 1: indices [1, 2]
 *
 *   i=1: farthest = max(2, 1+3) = 4
 *   i=2: farthest = max(4, 2+1) = 4
 *        i == currentEnd(2) → jumps=2, currentEnd=4
 *        4 >= 4 → we can reach end in 2 jumps ✓
 *
 *   Result: 2 ✓
 *
 *   nums = [2, 3, 0, 1, 4]
 *
 *   jumps=0, currentEnd=0, farthest=0
 *
 *   i=0: farthest = max(0, 0+2) = 2
 *        i == currentEnd(0) → jumps=1, currentEnd=2
 *
 *   i=1: farthest = max(2, 1+3) = 4
 *   i=2: farthest = max(4, 2+0) = 4
 *        i == currentEnd(2) → jumps=2, currentEnd=4
 *
 *   Result: 2 ✓
 *
 * EDGE CASES:
 *   - Single element → 0 jumps (already at end)
 *   - Two elements → always 1 jump (nums[0] >= 1 guaranteed)
 *   - First element covers entire array → 1 jump
 *   - All ones → N-1 jumps
 *
 * INTERVIEW TIPS:
 *   - Explain the BFS analogy — "each jump is a BFS level, currentEnd is the level boundary."
 *   - Contrast with Jump Game I: there we ask IF reachable, here we ask MIN jumps.
 *   - Note: we iterate only to nums.length - 2 to avoid counting an extra jump at the end.
 *   - Common mistake: iterating to nums.length - 1 and counting a phantom jump.
 */

public class JumpGameII {

    public static int jump(int[] nums) {
        // WHY: single element means already at the end
        if (nums.length <= 1) return 0;

        int jumps = 0;
        int currentEnd = 0;   // WHY: right boundary of current BFS level
        int farthest = 0;     // WHY: farthest reachable from current level

        // WHY: iterate to nums.length - 2 — if we reach the last index,
        // we don't need another jump; avoids off-by-one extra jump
        for (int i = 0; i < nums.length - 1; i++) {
            // WHY: from position i, we can reach up to i + nums[i]
            farthest = Math.max(farthest, i + nums[i]);

            // WHY: when we've exhausted the current level, we must jump
            if (i == currentEnd) {
                jumps++;
                currentEnd = farthest;

                // INTERVIEW TIP: early exit if farthest already covers the last index
                if (currentEnd >= nums.length - 1) break;
            }
        }

        return jumps;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[] t1 = {2, 3, 1, 1, 4};
        System.out.println("[2,3,1,1,4]: " + jump(t1));        // 2

        // Test 2: Another path
        int[] t2 = {2, 3, 0, 1, 4};
        System.out.println("[2,3,0,1,4]: " + jump(t2));        // 2

        // Test 3: Single element
        int[] t3 = {0};
        System.out.println("[0]: " + jump(t3));                // 0

        // Test 4: Two elements
        int[] t4 = {1, 0};
        System.out.println("[1,0]: " + jump(t4));              // 1

        // Test 5: All ones — worst case linear jumps
        int[] t5 = {1, 1, 1, 1, 1};
        System.out.println("[1,1,1,1,1]: " + jump(t5));        // 4

        // Test 6: Large first jump covers all
        int[] t6 = {10, 0, 0, 0, 1};
        System.out.println("[10,0,0,0,1]: " + jump(t6));       // 1

        // Test 7: Increasing jumps
        int[] t7 = {1, 2, 3, 4, 5};
        System.out.println("[1,2,3,4,5]: " + jump(t7));        // 3
    }
}
