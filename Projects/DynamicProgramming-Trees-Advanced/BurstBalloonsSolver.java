import java.util.*;

/**
 * ============================================================
 * BURST BALLOONS SOLVER — DP + Interval
 * ============================================================
 *
 * CONCEPT: Given n balloons with values, burst them in order
 * to maximize total coins. When you burst balloon i, you get
 * nums[left] * nums[i] * nums[right] coins. LeetCode 312.
 *
 * KEY INSIGHT: Think of which balloon to burst LAST in range.
 *
 * TRICK: Add 1 at both ends: [1] + nums + [1]
 *
 * DP RECURRENCE:
 *   dp[i][j] = max coins from bursting balloons i+1..j-1
 *   dp[i][j] = max over k (i<k<j) of:
 *     dp[i][k] + dp[k][j] + nums[i]*nums[k]*nums[j]
 *
 * INTERVIEW: Classic interval DP. Similar to MCM pattern.
 * Time: O(N³), Space: O(N²)
 *
 * RELATED INTERVAL DP PROBLEMS:
 * ┌──────────────────────┬──────┬──────────────────────────┐
 * │ Problem              │ LC # │ Pattern                  │
 * ├──────────────────────┼──────┼──────────────────────────┤
 * │ Burst Balloons       │ 312  │ burst LAST in range      │
 * │ Min Cost Merge Stones│ 1000 │ merge K consecutive      │
 * │ Strange Printer      │ 664  │ print last char first    │
 * │ Minimum Removal      │ —    │ remove to make palindrome│
 * └──────────────────────┴──────┴──────────────────────────┘
 * ============================================================
 */
public class BurstBalloonsSolver {

    // ==================== BURST BALLOONS (LC 312) ====================
    /**
     * Think of balloon k as the LAST to burst in range (i, j).
     * Then left part (i..k) and right part (k..j) are independent!
     *
     * nums padded with 1 at both ends → newNums[0] = 1, newNums[n+1] = 1
     *
     * dp[i][j] = max coins from bursting all balloons between i and j
     *            (exclusive, i.e., balloons i+1 through j-1)
     *
     * Time: O(N³), Space: O(N²)
     */
    public static int maxCoins(int[] nums) {
        int n = nums.length;
        int[] padded = new int[n + 2];
        padded[0] = padded[n + 1] = 1;
        System.arraycopy(nums, 0, padded, 1, n);

        int[][] dp = new int[n + 2][n + 2];

        for (int len = 2; len <= n + 1; len++) {
            for (int i = 0; i <= n + 1 - len; i++) {
                int j = i + len;
                for (int k = i + 1; k < j; k++) {
                    dp[i][j] = Math.max(dp[i][j],
                        dp[i][k] + dp[k][j] + padded[i] * padded[k] * padded[j]);
                }
            }
        }
        return dp[0][n + 1];
    }

    /**
     * With burst order reconstruction.
     */
    public static List<Integer> maxCoinsWithOrder(int[] nums) {
        int n = nums.length;
        int[] padded = new int[n + 2];
        padded[0] = padded[n + 1] = 1;
        System.arraycopy(nums, 0, padded, 1, n);

        int[][] dp = new int[n + 2][n + 2];
        int[][] lastBurst = new int[n + 2][n + 2];

        for (int len = 2; len <= n + 1; len++) {
            for (int i = 0; i <= n + 1 - len; i++) {
                int j = i + len;
                for (int k = i + 1; k < j; k++) {
                    int coins = dp[i][k] + dp[k][j] + padded[i] * padded[k] * padded[j];
                    if (coins > dp[i][j]) {
                        dp[i][j] = coins;
                        lastBurst[i][j] = k;
                    }
                }
            }
        }

        // Reverse the "last burst" to get burst order
        List<Integer> order = new ArrayList<>();
        collectOrder(lastBurst, 0, n + 1, order);
        Collections.reverse(order); // lastBurst gives reverse order
        return order;
    }

    private static void collectOrder(int[][] lastBurst, int i, int j, List<Integer> order) {
        if (j - i <= 1) return;
        int k = lastBurst[i][j];
        order.add(k); // k is burst last in this range
        collectOrder(lastBurst, i, k, order);
        collectOrder(lastBurst, k, j, order);
    }

    // ==================== RECURSIVE (MEMOIZATION) ====================
    /**
     * Top-down for comparison. More intuitive.
     */
    public static int maxCoinsMemo(int[] nums) {
        int n = nums.length;
        int[] padded = new int[n + 2];
        padded[0] = padded[n + 1] = 1;
        System.arraycopy(nums, 0, padded, 1, n);

        int[][] memo = new int[n + 2][n + 2];
        for (int[] row : memo) Arrays.fill(row, -1);
        return solve(padded, 0, n + 1, memo);
    }

    private static int solve(int[] nums, int i, int j, int[][] memo) {
        if (j - i <= 1) return 0;
        if (memo[i][j] != -1) return memo[i][j];

        int max = 0;
        for (int k = i + 1; k < j; k++) {
            max = Math.max(max,
                solve(nums, i, k, memo) + solve(nums, k, j, memo)
                + nums[i] * nums[k] * nums[j]);
        }
        return memo[i][j] = max;
    }

    // ==================== MIN COST TO MERGE STONES (LC 1000) ====================
    /**
     * Merge K consecutive piles at a time. Min cost.
     * Extension of interval DP.
     *
     * Note: Possible only if (n-1) % (K-1) == 0
     *
     * Time: O(N³/K), Space: O(N²)
     */
    public static int mergeStones(int[] stones, int K) {
        int n = stones.length;
        if ((n - 1) % (K - 1) != 0) return -1;

        int[] prefix = new int[n + 1];
        for (int i = 0; i < n; i++) prefix[i + 1] = prefix[i] + stones[i];

        int[][] dp = new int[n][n];
        for (int[] row : dp) Arrays.fill(row, Integer.MAX_VALUE);
        for (int i = 0; i < n; i++) dp[i][i] = 0;

        for (int len = 2; len <= n; len++) {
            for (int i = 0; i <= n - len; i++) {
                int j = i + len - 1;
                for (int k = i; k < j; k += K - 1) {
                    if (dp[i][k] != Integer.MAX_VALUE && dp[k + 1][j] != Integer.MAX_VALUE)
                        dp[i][j] = Math.min(dp[i][j], dp[i][k] + dp[k + 1][j]);
                }
                if ((j - i) % (K - 1) == 0 && dp[i][j] != Integer.MAX_VALUE)
                    dp[i][j] += prefix[j + 1] - prefix[i];
            }
        }
        return dp[0][n - 1];
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(int[] nums) {
        System.out.println("\n  Balloons: " + Arrays.toString(nums));

        int n = nums.length;
        int[] padded = new int[n + 2];
        padded[0] = padded[n + 1] = 1;
        System.arraycopy(nums, 0, padded, 1, n);
        System.out.println("  Padded:   " + Arrays.toString(padded));

        int maxCoins = maxCoins(nums);
        List<Integer> order = maxCoinsWithOrder(nums);

        System.out.println("  Max coins: " + maxCoins);
        System.out.print("  Burst order (last→first): ");
        for (int idx : order) System.out.print(padded[idx] + " ");
        System.out.println();

        // Simulate bursting
        System.out.println("  Simulation:");
        List<Integer> remaining = new ArrayList<>();
        remaining.add(1); // Left pad
        for (int v : nums) remaining.add(v);
        remaining.add(1); // Right pad

        int total = 0;
        for (int idx : order) {
            int pos = remaining.indexOf(padded[idx]);
            if (pos < 0) continue;
            int left = remaining.get(pos - 1);
            int right = remaining.get(pos + 1);
            int coins = left * padded[idx] * right;
            total += coins;
            System.out.printf("    Burst %d: %d×%d×%d = %d (total=%d) remaining=%s%n",
                padded[idx], left, padded[idx], right, coins, total,
                remaining.subList(1, remaining.size() - 1));
            remaining.remove(pos);
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Burst Balloons Solver (DP + Interval) =====\n");

        // Classic examples
        System.out.println("--- Examples ---");
        visualize(new int[]{3, 1, 5, 8});
        visualize(new int[]{1, 5});
        visualize(new int[]{3, 1, 5});

        // Compare approaches
        System.out.println("\n--- Approach Comparison ---");
        int[] test = {3, 1, 5, 8};
        System.out.println("  Bottom-up: " + maxCoins(test));
        System.out.println("  Top-down:  " + maxCoinsMemo(test));

        // Merge stones
        System.out.println("\n--- Merge Stones (LC 1000) ---");
        System.out.println("  [3,2,4,1], K=2: " + mergeStones(new int[]{3, 2, 4, 1}, 2));
        System.out.println("  [3,2,4,1], K=3: " + mergeStones(new int[]{3, 2, 4, 1}, 3));
        System.out.println("  [3,5,1,2,6], K=3: " + mergeStones(new int[]{3, 5, 1, 2, 6}, 3));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Burst balloons  2. Merge stones  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Enter balloon values: "); scanner.nextLine();
                    int[] b = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    visualize(b); break;
                case 2:
                    System.out.print("  Enter stone values: "); scanner.nextLine();
                    int[] s = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  K: "); int k = scanner.nextInt();
                    int result = mergeStones(s, k);
                    System.out.println("  Min cost: " + (result == -1 ? "IMPOSSIBLE" : result)); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
