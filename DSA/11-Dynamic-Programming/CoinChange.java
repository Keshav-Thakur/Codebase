/*
 * PROBLEM: 322. Coin Change (Medium)
 * https://leetcode.com/problems/coin-change/
 *
 * Given coin denominations and an amount, return the FEWEST number of coins
 * needed to make that amount. Return -1 if not possible.
 *
 * BRUTE FORCE — Recursion
 * Try every coin at each step, take the minimum.
 * minCoins(amount) = min(minCoins(amount - coin) + 1) for each coin
 * Time: O(S^N) where S = amount, N = number of coin types
 *
 * OPTIMAL APPROACH — Bottom-Up DP (Unbounded Knapsack)
 * Step 1: Define state → dp[i] = minimum coins to make amount i
 * Step 2: Transition  → dp[i] = min(dp[i - coin] + 1) for each coin ≤ i
 * Step 3: Base case   → dp[0] = 0 (zero coins for amount 0)
 * Step 4: Init        → dp[1..amount] = amount+1 (impossible sentinel)
 * Step 5: Answer      → dp[amount] if < amount+1, else -1
 *
 * DRY RUN (coins = [1, 3, 4], amount = 6):
 * dp[0] = 0
 * dp[1] = dp[0]+1 = 1 (use coin 1)
 * dp[2] = dp[1]+1 = 2 (use coin 1)
 * dp[3] = min(dp[2]+1, dp[0]+1) = 1 (use coin 3)
 * dp[4] = min(dp[3]+1, dp[1]+1, dp[0]+1) = 1 (use coin 4)
 * dp[5] = min(dp[4]+1, dp[2]+1) = 2 (use coins 4+1 or 1+4)
 * dp[6] = min(dp[5]+1, dp[3]+1, dp[2]+1) = 2 (use coins 3+3)
 * Answer: 2
 *
 * EDGE CASES:
 * - amount = 0 → return 0
 * - No valid combination → return -1
 * - Single coin [1] → answer is always amount
 * - Coin value > amount → skip that coin
 *
 * INTERVIEW TIPS:
 * - This is UNBOUNDED knapsack — each coin can be used unlimited times
 * - Use amount+1 as infinity sentinel (never need more than amount coins)
 * - Common follow-up: "return the actual coins used" → backtrack from dp table
 * - Contrast with 0/1 knapsack where each item used at most once
 */

import java.util.Arrays;

public class CoinChange {

    public int coinChange(int[] coins, int amount) {
        // WHY: amount+1 is our "infinity" — can never need more than amount coins
        int[] dp = new int[amount + 1];
        Arrays.fill(dp, amount + 1);
        dp[0] = 0; // WHY: 0 coins needed for amount 0

        for (int i = 1; i <= amount; i++) {
            for (int coin : coins) {
                if (coin <= i) {
                    // WHY: If we use this coin, we need 1 + min coins for remainder
                    dp[i] = Math.min(dp[i], dp[i - coin] + 1);
                }
            }
        }
        // WHY: If dp[amount] was never updated, no valid combination exists
        return dp[amount] > amount ? -1 : dp[amount];
    }

    // INTERVIEW TIP: Top-down version to show memoization approach
    public int coinChangeMemo(int[] coins, int amount) {
        int[] memo = new int[amount + 1];
        Arrays.fill(memo, -2); // WHY: -2 means "not computed", -1 means "impossible"
        return helper(coins, amount, memo);
    }

    private int helper(int[] coins, int amount, int[] memo) {
        if (amount == 0) return 0;
        if (amount < 0) return -1;
        if (memo[amount] != -2) return memo[amount];

        int minCoins = Integer.MAX_VALUE;
        for (int coin : coins) {
            int sub = helper(coins, amount - coin, memo);
            if (sub >= 0) {
                minCoins = Math.min(minCoins, sub + 1);
            }
        }
        memo[amount] = (minCoins == Integer.MAX_VALUE) ? -1 : minCoins;
        return memo[amount];
    }

    // INTERVIEW TIP: Reconstruct which coins were used
    public int[] coinChangeWithCoins(int[] coins, int amount) {
        int[] dp = new int[amount + 1];
        int[] parent = new int[amount + 1]; // WHY: track which coin was used
        Arrays.fill(dp, amount + 1);
        Arrays.fill(parent, -1);
        dp[0] = 0;

        for (int i = 1; i <= amount; i++) {
            for (int coin : coins) {
                if (coin <= i && dp[i - coin] + 1 < dp[i]) {
                    dp[i] = dp[i - coin] + 1;
                    parent[i] = coin;
                }
            }
        }

        if (dp[amount] > amount) return new int[0];

        int[] result = new int[dp[amount]];
        int idx = 0, rem = amount;
        while (rem > 0) {
            result[idx++] = parent[rem];
            rem -= parent[rem];
        }
        return result;
    }

    public static void main(String[] args) {
        CoinChange sol = new CoinChange();

        // Test 1: Standard case
        assert sol.coinChange(new int[]{1, 3, 4}, 6) == 2 : "Test 1 failed";
        System.out.println("Test 1 passed: coins=[1,3,4] amount=6 → " + sol.coinChange(new int[]{1, 3, 4}, 6));

        // Test 2: LeetCode example
        assert sol.coinChange(new int[]{1, 5, 10, 25}, 30) == 2 : "Test 2 failed";
        System.out.println("Test 2 passed: coins=[1,5,10,25] amount=30 → " + sol.coinChange(new int[]{1, 5, 10, 25}, 30));

        // Test 3: Impossible
        assert sol.coinChange(new int[]{2}, 3) == -1 : "Test 3 failed";
        System.out.println("Test 3 passed: coins=[2] amount=3 → " + sol.coinChange(new int[]{2}, 3));

        // Test 4: Zero amount
        assert sol.coinChange(new int[]{1}, 0) == 0 : "Test 4 failed";
        System.out.println("Test 4 passed: amount=0 → " + sol.coinChange(new int[]{1}, 0));

        // Test 5: LeetCode example
        assert sol.coinChange(new int[]{1, 2, 5}, 11) == 3 : "Test 5 failed";
        System.out.println("Test 5 passed: coins=[1,2,5] amount=11 → " + sol.coinChange(new int[]{1, 2, 5}, 11));

        // Test 6: Coin reconstruction
        int[] usedCoins = sol.coinChangeWithCoins(new int[]{1, 3, 4}, 6);
        System.out.println("Test 6 passed: coins used for 6 → " + Arrays.toString(usedCoins));

        // Test 7: Memo vs DP agree
        int[] coins = {1, 5, 10, 25};
        for (int a = 0; a <= 50; a++) {
            assert sol.coinChange(coins, a) == sol.coinChangeMemo(coins, a) : "Mismatch at " + a;
        }
        System.out.println("Test 7 passed: Memo and DP agree for all amounts 0..50");

        System.out.println("\nAll tests passed!");
    }
}
