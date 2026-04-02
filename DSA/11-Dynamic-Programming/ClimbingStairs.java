/*
 * PROBLEM: 70. Climbing Stairs (Easy)
 * https://leetcode.com/problems/climbing-stairs/
 *
 * You are climbing a staircase. It takes n steps to reach the top.
 * Each time you can climb 1 or 2 steps. How many distinct ways can you
 * climb to the top?
 *
 * BRUTE FORCE — Recursion
 * At each step, branch into "take 1" or "take 2".
 * climbStairs(n) = climbStairs(n-1) + climbStairs(n-2)
 * Time: O(2^N) — binary tree of calls
 * Space: O(N) — recursion depth
 * Problem: massive overlapping subproblems (same as naive Fibonacci)
 *
 * OPTIMAL APPROACH — Bottom-Up DP / Fibonacci
 * Step 1: Define state → dp[i] = number of distinct ways to reach step i
 * Step 2: Transition  → dp[i] = dp[i-1] + dp[i-2]
 *         (arrive from one step below OR two steps below)
 * Step 3: Base cases  → dp[0] = 1 (one way to stay at ground), dp[1] = 1
 * Step 4: Answer      → dp[n]
 * Step 5: Space opt   → Only need last two values → O(1) space
 *
 * DRY RUN (n = 5):
 * Step:   0  1  2  3  4  5
 * dp[]:   1  1  2  3  5  8
 *
 * dp[2] = dp[1] + dp[0] = 1 + 1 = 2
 * dp[3] = dp[2] + dp[1] = 2 + 1 = 3
 * dp[4] = dp[3] + dp[2] = 3 + 2 = 5
 * dp[5] = dp[4] + dp[3] = 5 + 3 = 8
 * Answer: 8 ways
 *
 * EDGE CASES:
 * - n = 1 → only 1 way (single step)
 * - n = 2 → 2 ways (1+1 or 2)
 * - Large n → no overflow concern for typical constraints (n ≤ 45)
 *
 * INTERVIEW TIPS:
 * - Immediately recognize this as Fibonacci variant
 * - Start with recursion, show memoization, then bottom-up, then O(1) space
 * - If asked "what if you can take 1,2,...,k steps?" → dp[i] = sum of dp[i-1..i-k]
 */

public class ClimbingStairs {

    // WHY: O(1) space — only need two previous values, just like Fibonacci
    public int climbStairs(int n) {
        if (n <= 2) return n;

        int prev2 = 1; // WHY: dp[0] = 1 way to be at ground level
        int prev1 = 1; // WHY: dp[1] = 1 way to reach step 1

        for (int i = 2; i <= n; i++) {
            int current = prev1 + prev2; // WHY: dp[i] = dp[i-1] + dp[i-2]
            prev2 = prev1;
            prev1 = current;
        }
        return prev1;
    }

    // INTERVIEW TIP: Show the DP array version first for clarity, then optimize
    public int climbStairsDP(int n) {
        if (n <= 2) return n;

        int[] dp = new int[n + 1];
        dp[0] = 1;
        dp[1] = 1;

        for (int i = 2; i <= n; i++) {
            dp[i] = dp[i - 1] + dp[i - 2]; // WHY: come from 1 step or 2 steps below
        }
        return dp[n];
    }

    // Brute force recursive — show this first in interview to demonstrate progression
    public int climbStairsBrute(int n) {
        if (n <= 2) return n;
        return climbStairsBrute(n - 1) + climbStairsBrute(n - 2);
    }

    // Memoization — intermediate step between brute force and bottom-up
    public int climbStairsMemo(int n) {
        int[] memo = new int[n + 1];
        return helper(n, memo);
    }

    private int helper(int n, int[] memo) {
        if (n <= 2) return n;
        if (memo[n] != 0) return memo[n];
        memo[n] = helper(n - 1, memo) + helper(n - 2, memo);
        return memo[n];
    }

    // INTERVIEW TIP: Generalized version — K steps allowed
    public int climbStairsKSteps(int n, int k) {
        int[] dp = new int[n + 1];
        dp[0] = 1;
        for (int i = 1; i <= n; i++) {
            for (int step = 1; step <= Math.min(i, k); step++) {
                dp[i] += dp[i - step]; // WHY: sum all reachable previous positions
            }
        }
        return dp[n];
    }

    public static void main(String[] args) {
        ClimbingStairs sol = new ClimbingStairs();

        // Test 1: Basic case
        assert sol.climbStairs(5) == 8 : "Test 1 failed";
        System.out.println("Test 1 passed: climbStairs(5) = " + sol.climbStairs(5));

        // Test 2: Minimum input
        assert sol.climbStairs(1) == 1 : "Test 2 failed";
        System.out.println("Test 2 passed: climbStairs(1) = " + sol.climbStairs(1));

        // Test 3: n = 2
        assert sol.climbStairs(2) == 2 : "Test 3 failed";
        System.out.println("Test 3 passed: climbStairs(2) = " + sol.climbStairs(2));

        // Test 4: Larger input
        assert sol.climbStairs(10) == 89 : "Test 4 failed";
        System.out.println("Test 4 passed: climbStairs(10) = " + sol.climbStairs(10));

        // Test 5: Verify all approaches match
        for (int i = 1; i <= 20; i++) {
            assert sol.climbStairs(i) == sol.climbStairsDP(i) : "Mismatch at " + i;
            assert sol.climbStairs(i) == sol.climbStairsMemo(i) : "Memo mismatch at " + i;
        }
        System.out.println("Test 5 passed: All approaches agree for n=1..20");

        // Test 6: K-step generalization (k=2 should match standard)
        assert sol.climbStairsKSteps(5, 2) == 8 : "Test 6 failed";
        System.out.println("Test 6 passed: K-step with k=2 matches standard");

        System.out.println("\nAll tests passed!");
    }
}
