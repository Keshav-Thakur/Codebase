import java.util.*;

/**
 * ============================================================
 * COIN CHANGE CALCULATOR — Dynamic Programming
 * ============================================================
 *
 * CONCEPT: Given coin denominations and a target amount,
 * find minimum coins needed (LC 322) or count ways (LC 518).
 *
 * VARIANTS:
 * ┌────────────────────┬──────────┬─────────┬───────────────────┐
 * │ Problem            │ Time     │ Space   │ Type              │
 * ├────────────────────┼──────────┼─────────┼───────────────────┤
 * │ Min coins (LC 322) │ O(N*A)   │ O(A)    │ Unbounded knapsack│
 * │ # Ways (LC 518)    │ O(N*A)   │ O(A)    │ Unbounded knapsack│
 * │ # Permutations     │ O(N*A)   │ O(A)    │ Order matters     │
 * └────────────────────┴──────────┴─────────┴───────────────────┘
 * N = number of coin types, A = amount
 *
 * INTERVIEW TIP: Coin Change is an unbounded knapsack variant.
 * Min coins: dp[a] = min(dp[a], dp[a - coin] + 1)
 * # Ways:    dp[a] += dp[a - coin]
 *
 * KEY INSIGHT  (combinations vs permutations):
 *   Combinations: outer loop = coins, inner = amount
 *   Permutations: outer loop = amount, inner = coins
 * ============================================================
 */
public class CoinChangeCalculator {

    // ==================== MINIMUM COINS (LC 322) ====================
    /**
     * dp[a] = minimum coins to make amount a
     * dp[0] = 0, dp[a] = INF initially
     * For each coin: dp[a] = min(dp[a], dp[a - coin] + 1)
     *
     * INTERVIEW: Classic DP. Return -1 if impossible.
     * Time: O(N*A), Space: O(A)
     */
    public static int minCoins(int[] coins, int amount) {
        int[] dp = new int[amount + 1];
        Arrays.fill(dp, amount + 1); // Large sentinel
        dp[0] = 0;

        for (int coin : coins) {
            for (int a = coin; a <= amount; a++) {
                dp[a] = Math.min(dp[a], dp[a - coin] + 1);
            }
        }
        return dp[amount] > amount ? -1 : dp[amount];
    }

    /**
     * Reconstruct which coins are used.
     */
    public static List<Integer> minCoinsWithPath(int[] coins, int amount) {
        int[] dp = new int[amount + 1];
        int[] parent = new int[amount + 1]; // Which coin was used
        Arrays.fill(dp, amount + 1);
        Arrays.fill(parent, -1);
        dp[0] = 0;

        for (int coin : coins) {
            for (int a = coin; a <= amount; a++) {
                if (dp[a - coin] + 1 < dp[a]) {
                    dp[a] = dp[a - coin] + 1;
                    parent[a] = coin;
                }
            }
        }

        if (dp[amount] > amount) return Collections.emptyList();

        List<Integer> result = new ArrayList<>();
        int a = amount;
        while (a > 0) {
            result.add(parent[a]);
            a -= parent[a];
        }
        return result;
    }

    // ==================== COUNT COMBINATIONS (LC 518) ====================
    /**
     * dp[a] = number of COMBINATIONS to make amount a
     * Outer loop: coins (ensures each combination counted once)
     *
     * INTERVIEW: This is combinations (order doesn't matter).
     * {1,2} and {2,1} are the SAME combination.
     *
     * Time: O(N*A), Space: O(A)
     */
    public static int countCombinations(int[] coins, int amount) {
        int[] dp = new int[amount + 1];
        dp[0] = 1;

        for (int coin : coins) {            // Outer: coins
            for (int a = coin; a <= amount; a++) {  // Inner: amount
                dp[a] += dp[a - coin];
            }
        }
        return dp[amount];
    }

    // ==================== COUNT PERMUTATIONS (LC 377) ====================
    /**
     * dp[a] = number of PERMUTATIONS to make amount a
     * Outer loop: amount (allows reordering)
     *
     * INTERVIEW: {1,2} and {2,1} are DIFFERENT permutations.
     *
     * Time: O(N*A), Space: O(A)
     */
    public static int countPermutations(int[] coins, int amount) {
        int[] dp = new int[amount + 1];
        dp[0] = 1;

        for (int a = 1; a <= amount; a++) {       // Outer: amount
            for (int coin : coins) {              // Inner: coins
                if (coin <= a) dp[a] += dp[a - coin];
            }
        }
        return dp[amount];
    }

    // ==================== CAN MAKE AMOUNT ====================
    public static boolean canMake(int[] coins, int amount) {
        boolean[] dp = new boolean[amount + 1];
        dp[0] = true;
        for (int coin : coins)
            for (int a = coin; a <= amount; a++)
                dp[a] = dp[a] || dp[a - coin];
        return dp[amount];
    }

    // ==================== GREEDY (FOR CANONICAL COIN SYSTEMS) ====================
    /**
     * Greedy works for canonical systems (e.g., US coins: 25,10,5,1).
     * NOT always optimal for arbitrary coin sets!
     *
     * INTERVIEW TIP: If asked "why not greedy?" — give counterexample:
     * coins = [1, 3, 4], amount = 6 → greedy: 4+1+1=3 coins, optimal: 3+3=2 coins
     */
    public static List<Integer> greedy(int[] coins, int amount) {
        int[] sorted = coins.clone();
        Arrays.sort(sorted);
        List<Integer> result = new ArrayList<>();
        for (int i = sorted.length - 1; i >= 0 && amount > 0; i--) {
            while (amount >= sorted[i]) {
                result.add(sorted[i]);
                amount -= sorted[i];
            }
        }
        return amount == 0 ? result : Collections.emptyList();
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(int[] coins, int amount) {
        System.out.printf("\n  Coins: %s, Amount: %d%n", Arrays.toString(coins), amount);

        int minC = minCoins(coins, amount);
        List<Integer> path = minCoinsWithPath(coins, amount);
        int combos = countCombinations(coins, amount);
        int perms = countPermutations(coins, amount);

        System.out.printf("  Min coins:      %s%n", minC == -1 ? "IMPOSSIBLE" : minC + " → " + path);
        System.out.printf("  Combinations:   %d%n", combos);
        System.out.printf("  Permutations:   %d%n", perms);

        // DP table for min coins
        int[] dp = new int[amount + 1];
        Arrays.fill(dp, amount + 1);
        dp[0] = 0;
        for (int coin : coins)
            for (int a = coin; a <= amount; a++)
                dp[a] = Math.min(dp[a], dp[a - coin] + 1);

        System.out.print("  DP table: ");
        for (int a = 0; a <= Math.min(amount, 15); a++) {
            System.out.printf("%3d", a);
        }
        if (amount > 15) System.out.print(" ...");
        System.out.println();
        System.out.print("            ");
        for (int a = 0; a <= Math.min(amount, 15); a++) {
            System.out.printf("%3s", dp[a] > amount ? "X" : dp[a]);
        }
        if (amount > 15) System.out.printf(" ... %d", dp[amount] > amount ? -1 : dp[amount]);
        System.out.println();
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Coin Change Calculator (DP) =====\n");

        // Classic examples
        System.out.println("--- Classic Examples ---");
        visualize(new int[]{1, 5, 10, 25}, 41);
        visualize(new int[]{1, 3, 4}, 6);
        visualize(new int[]{2}, 3);

        // Greedy vs DP comparison
        System.out.println("\n--- Greedy vs DP ---");
        int[] coins = {1, 3, 4};
        int amount = 6;
        System.out.println("  Coins: " + Arrays.toString(coins) + ", Amount: " + amount);
        System.out.println("  Greedy: " + greedy(coins, amount) + " (" + greedy(coins, amount).size() + " coins)");
        System.out.println("  DP:     " + minCoinsWithPath(coins, amount) + " (" + minCoins(coins, amount) + " coins)");
        System.out.println("  → Greedy is WRONG here! DP gives optimal.");

        // Combinations vs Permutations
        System.out.println("\n--- Combinations vs Permutations ---");
        int[] c = {1, 2, 3};
        System.out.println("  Coins: " + Arrays.toString(c) + ", Amount: 4");
        System.out.println("  Combinations: " + countCombinations(c, 4) + " (order doesn't matter)");
        System.out.println("  Permutations: " + countPermutations(c, 4) + " (order matters)");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Full analysis  2. Min coins  3. Count ways  4. Greedy compare  5. Exit");
            System.out.print("Choose: ");
            int ch = scanner.nextInt();
            switch (ch) {
                case 1:
                    System.out.print("  Coins (space-separated): "); scanner.nextLine();
                    int[] ic = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Amount: "); int ia = scanner.nextInt();
                    visualize(ic, ia); break;
                case 2:
                    System.out.print("  Coins: "); scanner.nextLine();
                    int[] mc = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Amount: "); int ma = scanner.nextInt();
                    System.out.println("  Min: " + minCoins(mc, ma) + " → " + minCoinsWithPath(mc, ma)); break;
                case 3:
                    System.out.print("  Coins: "); scanner.nextLine();
                    int[] wc = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Amount: "); int wa = scanner.nextInt();
                    System.out.println("  Combinations: " + countCombinations(wc, wa));
                    System.out.println("  Permutations: " + countPermutations(wc, wa)); break;
                case 4:
                    System.out.print("  Coins: "); scanner.nextLine();
                    int[] gc = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Amount: "); int ga = scanner.nextInt();
                    System.out.println("  Greedy: " + greedy(gc, ga));
                    System.out.println("  DP:     " + minCoinsWithPath(gc, ga)); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
