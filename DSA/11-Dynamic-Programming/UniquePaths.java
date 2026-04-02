/*
 * PROBLEM: 62. Unique Paths (Medium)
 * https://leetcode.com/problems/unique-paths/
 *
 * A robot is on an m×n grid at top-left corner. It can only move right or down.
 * How many unique paths exist to reach the bottom-right corner?
 *
 * BRUTE FORCE — Recursion
 * At each cell, branch into "go right" and "go down".
 * paths(i, j) = paths(i+1, j) + paths(i, j+1)
 * Time: O(2^(M+N))
 *
 * OPTIMAL APPROACH — 2D DP
 * Step 1: Define state → dp[i][j] = number of unique paths to reach cell (i, j)
 * Step 2: Transition  → dp[i][j] = dp[i-1][j] + dp[i][j-1]
 *         (come from above or from left)
 * Step 3: Base case   → dp[0][j] = 1 (first row), dp[i][0] = 1 (first column)
 *         Only one way to reach any cell in first row/column: go straight
 * Step 4: Answer      → dp[m-1][n-1]
 * Step 5: Space opt   → 2D → 1D array of size n
 *
 * DRY RUN (m=3, n=3):
 *   [ 1  1  1 ]
 *   [ 1  2  3 ]
 *   [ 1  3  6 ]
 * Answer: 6
 *
 * dp[1][1] = dp[0][1] + dp[1][0] = 1 + 1 = 2
 * dp[1][2] = dp[0][2] + dp[1][1] = 1 + 2 = 3
 * dp[2][1] = dp[1][1] + dp[2][0] = 2 + 1 = 3
 * dp[2][2] = dp[1][2] + dp[2][1] = 3 + 3 = 6
 *
 * EDGE CASES:
 * - m=1 or n=1 → only 1 path (straight line)
 * - m=1, n=1 → 1 (already at destination)
 * - Large m, n → use long to avoid overflow in math approach
 *
 * INTERVIEW TIPS:
 * - Also solvable with combinatorics: C(m+n-2, m-1) = (m+n-2)! / ((m-1)! × (n-1)!)
 * - The grid DP pattern appears in many problems: Unique Paths II (obstacles),
 *   Minimum Path Sum, Dungeon Game
 * - Follow-up: "What if some cells are blocked?" → Unique Paths II, set dp=0 for obstacles
 */

import java.util.Arrays;

public class UniquePaths {

    // WHY: Space-optimized 1D DP — O(N) space
    public int uniquePaths(int m, int n) {
        int[] dp = new int[n];
        Arrays.fill(dp, 1); // WHY: first row is all 1s (only path: go right)

        for (int i = 1; i < m; i++) {
            for (int j = 1; j < n; j++) {
                // WHY: dp[j] already has value from row above (dp[i-1][j])
                // dp[j-1] is the value from the left (dp[i][j-1])
                dp[j] += dp[j - 1];
            }
        }
        return dp[n - 1];
    }

    // INTERVIEW TIP: 2D version is clearer for explanation
    public int uniquePaths2D(int m, int n) {
        int[][] dp = new int[m][n];

        // WHY: first row and first column have exactly 1 path each
        for (int i = 0; i < m; i++) dp[i][0] = 1;
        for (int j = 0; j < n; j++) dp[0][j] = 1;

        for (int i = 1; i < m; i++) {
            for (int j = 1; j < n; j++) {
                dp[i][j] = dp[i - 1][j] + dp[i][j - 1]; // WHY: from above + from left
            }
        }
        return dp[m - 1][n - 1];
    }

    // INTERVIEW TIP: Combinatorics approach — O(min(M,N)) time, O(1) space
    // We need to make (m-1) down moves and (n-1) right moves in any order
    // Total moves = m+n-2, choose m-1 of them to be "down" → C(m+n-2, m-1)
    public int uniquePathsMath(int m, int n) {
        long result = 1;
        // WHY: C(m+n-2, min(m,n)-1) calculated iteratively to avoid overflow
        int smaller = Math.min(m, n) - 1;
        for (int i = 0; i < smaller; i++) {
            result = result * (m + n - 2 - i) / (i + 1);
        }
        return (int) result;
    }

    // Recursive with memoization
    public int uniquePathsMemo(int m, int n) {
        int[][] memo = new int[m][n];
        return pathsMemo(m - 1, n - 1, memo);
    }

    private int pathsMemo(int i, int j, int[][] memo) {
        if (i == 0 || j == 0) return 1; // WHY: edge cells have exactly one path
        if (memo[i][j] != 0) return memo[i][j];
        memo[i][j] = pathsMemo(i - 1, j, memo) + pathsMemo(i, j - 1, memo);
        return memo[i][j];
    }

    public static void main(String[] args) {
        UniquePaths sol = new UniquePaths();

        // Test 1: 3×3 grid
        assert sol.uniquePaths(3, 3) == 6 : "Test 1 failed";
        System.out.println("Test 1 passed: 3×3 → " + sol.uniquePaths(3, 3));

        // Test 2: 3×7 grid
        assert sol.uniquePaths(3, 7) == 28 : "Test 2 failed";
        System.out.println("Test 2 passed: 3×7 → " + sol.uniquePaths(3, 7));

        // Test 3: Single row
        assert sol.uniquePaths(1, 5) == 1 : "Test 3 failed";
        System.out.println("Test 3 passed: 1×5 → 1");

        // Test 4: Single cell
        assert sol.uniquePaths(1, 1) == 1 : "Test 4 failed";
        System.out.println("Test 4 passed: 1×1 → 1");

        // Test 5: All approaches agree
        for (int m = 1; m <= 10; m++) {
            for (int n = 1; n <= 10; n++) {
                int a = sol.uniquePaths(m, n);
                int b = sol.uniquePaths2D(m, n);
                int c = sol.uniquePathsMath(m, n);
                int d = sol.uniquePathsMemo(m, n);
                assert a == b && b == c && c == d : "Mismatch at " + m + "×" + n;
            }
        }
        System.out.println("Test 5 passed: all approaches agree for grids up to 10×10");

        // Test 6: Larger grid
        assert sol.uniquePaths(10, 10) == 48620 : "Test 6 failed";
        System.out.println("Test 6 passed: 10×10 → " + sol.uniquePaths(10, 10));

        System.out.println("\nAll tests passed!");
    }
}
