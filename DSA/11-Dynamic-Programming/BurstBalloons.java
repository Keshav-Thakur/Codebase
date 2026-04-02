/*
 * PROBLEM: 312. Burst Balloons (Hard)
 * https://leetcode.com/problems/burst-balloons/
 *
 * You have n balloons with values nums[i]. Bursting balloon i earns
 * nums[i-1] × nums[i] × nums[i+1] coins. After bursting, adjacent
 * balloons become neighbors. Find maximum coins collectible.
 *
 * BRUTE FORCE — Backtracking
 * Try bursting each balloon first, then recurse on remaining.
 * Time: O(N!) — all permutations of burst order
 *
 * KEY INSIGHT — Think LAST, not first
 * Instead of "which balloon to burst FIRST" (creates shifting subproblems),
 * think "which balloon to burst LAST in range [left..right]"
 * When balloon k is the LAST one burst in [left..right]:
 *   - All other balloons in [left..right] are already gone
 *   - Its neighbors are now the boundaries: nums[left-1] and nums[right+1]
 *   - Cost = nums[left-1] × nums[k] × nums[right+1]
 *   - Plus: max coins from [left..k-1] + max coins from [k+1..right]
 *
 * OPTIMAL APPROACH — Interval DP
 * Step 1: Pad array with 1s: [1, nums[0], ..., nums[n-1], 1]
 * Step 2: Define state → dp[l][r] = max coins from bursting all balloons in [l..r]
 *         (l, r reference the padded array, we solve for [1..n])
 * Step 3: Transition  → dp[l][r] = max over k in [l..r] of:
 *         dp[l][k-1] + padded[l-1]×padded[k]×padded[r+1] + dp[k+1][r]
 * Step 4: Base case   → dp[l][r] = 0 when l > r (no balloons)
 * Step 5: Answer      → dp[1][n]
 *
 * DRY RUN (nums = [3, 1, 5, 8]):
 * padded = [1, 3, 1, 5, 8, 1]
 *
 * Length 1 intervals:
 * dp[1][1]: burst 3 last → 1×3×1 = 3
 * dp[2][2]: burst 1 last → 3×1×5 = 15
 * dp[3][3]: burst 5 last → 1×5×8 = 40
 * dp[4][4]: burst 8 last → 5×8×1 = 40
 *
 * Length 2:
 * dp[1][2]: k=1→ 0+1×3×5+15=20, k=2→ 3+1×1×5+0=8 → max=20
 * dp[3][4]: k=3→ 0+1×5×1+40=45, k=4→ 40+1×8×1+0=48 → max=48
 * ...
 * dp[1][4] = 167
 * Answer: 167
 *
 * EDGE CASES:
 * - Single balloon → nums[0] (only one to burst)
 * - Two balloons → try both orders
 * - All same values → order may still matter due to boundary effects
 *
 * INTERVIEW TIPS:
 * - The "think LAST not FIRST" insight is CRUCIAL — mention it explicitly
 * - Padding with 1s simplifies boundary conditions elegantly
 * - Interval DP pattern: iterate by interval LENGTH, not endpoints
 * - Time: O(N³), Space: O(N²) — hard to improve beyond this
 * - If asked "why think last?": because the boundaries are FIXED for the last balloon
 */

public class BurstBalloons {

    public int maxCoins(int[] nums) {
        int n = nums.length;

        // WHY: pad with 1s to handle boundary conditions cleanly
        int[] padded = new int[n + 2];
        padded[0] = 1;
        padded[n + 1] = 1;
        for (int i = 0; i < n; i++) {
            padded[i + 1] = nums[i];
        }

        // WHY: dp[l][r] = max coins from bursting all balloons in padded[l..r]
        int[][] dp = new int[n + 2][n + 2];

        // WHY: iterate by interval length — smaller intervals first (bottom-up)
        for (int len = 1; len <= n; len++) {
            for (int l = 1; l + len - 1 <= n; l++) {
                int r = l + len - 1;

                // WHY: try each balloon k as the LAST one to burst in [l..r]
                for (int k = l; k <= r; k++) {
                    // WHY: when k is last burst, its neighbors are padded[l-1] and padded[r+1]
                    int coins = padded[l - 1] * padded[k] * padded[r + 1];
                    // WHY: add coins from left and right subproblems (already burst)
                    coins += dp[l][k - 1] + dp[k + 1][r];
                    dp[l][r] = Math.max(dp[l][r], coins);
                }
            }
        }
        return dp[1][n]; // WHY: max coins from bursting all balloons [1..n]
    }

    // INTERVIEW TIP: Top-down memoization — more intuitive thought process
    public int maxCoinsMemo(int[] nums) {
        int n = nums.length;
        int[] padded = new int[n + 2];
        padded[0] = 1;
        padded[n + 1] = 1;
        for (int i = 0; i < n; i++) padded[i + 1] = nums[i];

        int[][] memo = new int[n + 2][n + 2];
        // WHY: -1 marks uncomputed (all values will be ≥ 0)
        for (int[] row : memo) java.util.Arrays.fill(row, -1);

        return solve(padded, 1, n, memo);
    }

    private int solve(int[] padded, int l, int r, int[][] memo) {
        if (l > r) return 0; // WHY: no balloons in range
        if (memo[l][r] != -1) return memo[l][r];

        int maxCoins = 0;
        for (int k = l; k <= r; k++) {
            // WHY: burst k last in range [l..r]
            int coins = padded[l - 1] * padded[k] * padded[r + 1]
                      + solve(padded, l, k - 1, memo)
                      + solve(padded, k + 1, r, memo);
            maxCoins = Math.max(maxCoins, coins);
        }
        memo[l][r] = maxCoins;
        return maxCoins;
    }

    // Brute force — for verification on small inputs
    public int maxCoinsBrute(int[] nums) {
        java.util.List<Integer> list = new java.util.ArrayList<>();
        for (int num : nums) list.add(num);
        return bruteDFS(list);
    }

    private int bruteDFS(java.util.List<Integer> balloons) {
        if (balloons.isEmpty()) return 0;

        int maxCoins = 0;
        for (int i = 0; i < balloons.size(); i++) {
            int left = (i - 1 >= 0) ? balloons.get(i - 1) : 1;
            int right = (i + 1 < balloons.size()) ? balloons.get(i + 1) : 1;
            int coins = left * balloons.get(i) * right;

            int removed = balloons.remove(i);
            coins += bruteDFS(balloons);
            balloons.add(i, removed); // WHY: backtrack

            maxCoins = Math.max(maxCoins, coins);
        }
        return maxCoins;
    }

    public static void main(String[] args) {
        BurstBalloons sol = new BurstBalloons();

        // Test 1: LeetCode example
        assert sol.maxCoins(new int[]{3, 1, 5, 8}) == 167 : "Test 1 failed";
        System.out.println("Test 1 passed: [3,1,5,8] → " + sol.maxCoins(new int[]{3, 1, 5, 8}));

        // Test 2: Single balloon
        assert sol.maxCoins(new int[]{5}) == 5 : "Test 2 failed";
        System.out.println("Test 2 passed: [5] → " + sol.maxCoins(new int[]{5}));

        // Test 3: Two balloons
        int[] t3 = {3, 5};
        assert sol.maxCoins(t3) == 20 : "Test 3 failed"; // burst 3 first: 1×3×5=15, then 1×5×1=5 → 20
        System.out.println("Test 3 passed: [3,5] → " + sol.maxCoins(t3));

        // Test 4: LeetCode example
        assert sol.maxCoins(new int[]{1, 5}) == 10 : "Test 4 failed";
        System.out.println("Test 4 passed: [1,5] → " + sol.maxCoins(new int[]{1, 5}));

        // Test 5: Memo matches bottom-up
        int[] t5 = {3, 1, 5, 8};
        assert sol.maxCoins(t5) == sol.maxCoinsMemo(t5) : "Test 5 failed";
        System.out.println("Test 5 passed: memo matches bottom-up");

        // Test 6: Verify against brute force on small inputs
        int[][] smallCases = {{3, 1, 5}, {1, 2, 3}, {5}, {2, 4}};
        for (int[] tc : smallCases) {
            assert sol.maxCoins(tc) == sol.maxCoinsBrute(tc) : "Brute mismatch at " + java.util.Arrays.toString(tc);
        }
        System.out.println("Test 6 passed: DP matches brute force on small inputs");

        System.out.println("\nAll tests passed!");
    }
}
