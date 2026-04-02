import java.util.*;

/**
 * ============================================================
 * KNAPSACK SIMULATOR — Dynamic Programming
 * ============================================================
 *
 * CONCEPT: Given items with weight and value, maximize value
 * within a weight capacity. The "king" of DP problems.
 *
 * VARIANTS:
 * ┌────────────────────┬─────────────────────────────────────┐
 * │ 0/1 Knapsack       │ Each item used at most once         │
 * │ Unbounded          │ Items can be reused                 │
 * │ Bounded            │ Each item used limited times        │
 * │ Subset Sum         │ Does a subset sum to target?        │
 * │ Equal Partition    │ Can array be split into equal sums? │
 * └────────────────────┴─────────────────────────────────────┘
 *
 * 0/1 KNAPSACK DP:
 *   dp[i][w] = max value using items 0..i with capacity w
 *   dp[i][w] = max(dp[i-1][w],  // skip item i
 *                  dp[i-1][w-wt[i]] + val[i])  // take item i
 *
 * Time: O(N*W), Space: O(N*W) → optimizable to O(W)
 * ============================================================
 */
public class KnapsackSimulator {

    // ==================== 0/1 KNAPSACK (2D DP) ====================
    /**
     * Classic 2D table approach.
     * INTERVIEW: Draw the table to explain. Most asked DP problem.
     *
     * Time: O(N*W), Space: O(N*W)
     */
    public static int knapsack01_2D(int[] weights, int[] values, int capacity) {
        int n = weights.length;
        int[][] dp = new int[n + 1][capacity + 1];

        for (int i = 1; i <= n; i++) {
            for (int w = 0; w <= capacity; w++) {
                dp[i][w] = dp[i - 1][w]; // Skip item i
                if (weights[i - 1] <= w) {
                    dp[i][w] = Math.max(dp[i][w],
                        dp[i - 1][w - weights[i - 1]] + values[i - 1]);
                }
            }
        }
        return dp[n][capacity];
    }

    /**
     * Reconstruct which items were selected.
     */
    public static List<Integer> knapsack01WithItems(int[] weights, int[] values, int capacity) {
        int n = weights.length;
        int[][] dp = new int[n + 1][capacity + 1];

        for (int i = 1; i <= n; i++) {
            for (int w = 0; w <= capacity; w++) {
                dp[i][w] = dp[i - 1][w];
                if (weights[i - 1] <= w)
                    dp[i][w] = Math.max(dp[i][w], dp[i - 1][w - weights[i - 1]] + values[i - 1]);
            }
        }

        // Backtrack to find selected items
        List<Integer> items = new ArrayList<>();
        int w = capacity;
        for (int i = n; i > 0; i--) {
            if (dp[i][w] != dp[i - 1][w]) {
                items.add(i - 1); // Item i-1 was selected
                w -= weights[i - 1];
            }
        }
        Collections.reverse(items);
        return items;
    }

    // ==================== 0/1 KNAPSACK (1D OPTIMIZED) ====================
    /**
     * Space-optimized: single 1D array, iterate w from right to left.
     *
     * INTERVIEW: Right-to-left ensures each item is used at most once.
     * If left-to-right → becomes unbounded knapsack!
     *
     * Time: O(N*W), Space: O(W)
     */
    public static int knapsack01_1D(int[] weights, int[] values, int capacity) {
        int[] dp = new int[capacity + 1];

        for (int i = 0; i < weights.length; i++) {
            for (int w = capacity; w >= weights[i]; w--) {  // RIGHT to LEFT
                dp[w] = Math.max(dp[w], dp[w - weights[i]] + values[i]);
            }
        }
        return dp[capacity];
    }

    // ==================== UNBOUNDED KNAPSACK ====================
    /**
     * Items can be reused unlimited times.
     * Only difference: iterate w left-to-right.
     *
     * Time: O(N*W), Space: O(W)
     */
    public static int knapsackUnbounded(int[] weights, int[] values, int capacity) {
        int[] dp = new int[capacity + 1];

        for (int i = 0; i < weights.length; i++) {
            for (int w = weights[i]; w <= capacity; w++) {  // LEFT to RIGHT
                dp[w] = Math.max(dp[w], dp[w - weights[i]] + values[i]);
            }
        }
        return dp[capacity];
    }

    // ==================== SUBSET SUM ====================
    /**
     * Can a subset sum to exactly target?
     * Special case of 0/1 knapsack where weight == value.
     *
     * INTERVIEW: Boolean DP. dp[j] = can we make sum j?
     * Time: O(N*S), Space: O(S)
     */
    public static boolean subsetSum(int[] nums, int target) {
        boolean[] dp = new boolean[target + 1];
        dp[0] = true;

        for (int num : nums) {
            for (int j = target; j >= num; j--) { // Right to left
                dp[j] = dp[j] || dp[j - num];
            }
        }
        return dp[target];
    }

    // ==================== EQUAL PARTITION ====================
    /**
     * LeetCode 416: Can array be partitioned into two equal-sum subsets?
     * Reduce to subset sum with target = totalSum / 2.
     *
     * Time: O(N*S), Space: O(S)
     */
    public static boolean canPartition(int[] nums) {
        int sum = 0;
        for (int n : nums) sum += n;
        if (sum % 2 != 0) return false;
        return subsetSum(nums, sum / 2);
    }

    // ==================== COUNT SUBSETS WITH SUM ====================
    /**
     * Count how many subsets sum to target.
     *
     * dp[j] += dp[j - num] for each num
     * Time: O(N*S), Space: O(S)
     */
    public static int countSubsets(int[] nums, int target) {
        int[] dp = new int[target + 1];
        dp[0] = 1;

        for (int num : nums) {
            for (int j = target; j >= num; j--) {
                dp[j] += dp[j - num];
            }
        }
        return dp[target];
    }

    // ==================== VISUALIZATION ====================
    public static void visualizeKnapsack(int[] weights, int[] values, String[] names, int capacity) {
        int n = weights.length;
        System.out.printf("\n  Capacity: %d%n", capacity);
        System.out.println("  ┌──────┬────────────┬────────┬───────┐");
        System.out.println("  │ Item │ Name       │ Weight │ Value │");
        System.out.println("  ├──────┼────────────┼────────┼───────┤");
        for (int i = 0; i < n; i++)
            System.out.printf("  │  %2d  │ %-10s │   %3d  │  %3d  │%n", i, names[i], weights[i], values[i]);
        System.out.println("  └──────┴────────────┴────────┴───────┘");

        // 2D table
        int[][] dp = new int[n + 1][capacity + 1];
        for (int i = 1; i <= n; i++)
            for (int w = 0; w <= capacity; w++) {
                dp[i][w] = dp[i - 1][w];
                if (weights[i - 1] <= w)
                    dp[i][w] = Math.max(dp[i][w], dp[i - 1][w - weights[i - 1]] + values[i - 1]);
            }

        System.out.print("  DP Table:  w=");
        for (int w = 0; w <= capacity; w++) System.out.printf("%4d", w);
        System.out.println();
        for (int i = 0; i <= n; i++) {
            System.out.printf("  item %d:      ", i);
            for (int w = 0; w <= capacity; w++) System.out.printf("%4d", dp[i][w]);
            System.out.println();
        }

        List<Integer> selected = knapsack01WithItems(weights, values, capacity);
        int totalW = 0, totalV = 0;
        System.out.print("  Selected: ");
        for (int idx : selected) {
            System.out.printf("%s(w=%d,v=%d) ", names[idx], weights[idx], values[idx]);
            totalW += weights[idx]; totalV += values[idx];
        }
        System.out.printf("%n  Total: weight=%d, value=%d%n", totalW, totalV);
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Knapsack Simulator (DP) =====\n");

        // Classic example
        System.out.println("--- 0/1 Knapsack ---");
        int[] wt = {2, 3, 4, 5};
        int[] val = {3, 4, 5, 6};
        String[] names = {"Ring", "Sword", "Shield", "Armor"};
        visualizeKnapsack(wt, val, names, 8);

        // Unbounded
        System.out.println("\n--- Unbounded Knapsack ---");
        int[] uwt = {1, 3, 4, 5};
        int[] uval = {1, 4, 5, 7};
        System.out.println("  Unbounded max value: " + knapsackUnbounded(uwt, uval, 7));

        // Subset sum
        System.out.println("\n--- Subset Sum ---");
        int[] ss = {3, 34, 4, 12, 5, 2};
        System.out.println("  " + Arrays.toString(ss) + " → target 9: " + subsetSum(ss, 9));
        System.out.println("  " + Arrays.toString(ss) + " → target 30: " + subsetSum(ss, 30));

        // Equal partition
        System.out.println("\n--- Equal Partition ---");
        int[] ep1 = {1, 5, 11, 5};
        int[] ep2 = {1, 2, 3, 5};
        System.out.println("  " + Arrays.toString(ep1) + " → " + canPartition(ep1));
        System.out.println("  " + Arrays.toString(ep2) + " → " + canPartition(ep2));

        // Count subsets
        System.out.println("\n--- Count Subsets with Sum ---");
        int[] cs = {1, 2, 3, 4, 5};
        System.out.println("  " + Arrays.toString(cs) + " → sum=5: " + countSubsets(cs, 5) + " subsets");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. 0/1 Knapsack  2. Unbounded  3. Subset Sum  4. Equal Partition  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  # items: "); int n = scanner.nextInt();
                    int[] w = new int[n], v = new int[n]; String[] nm = new String[n];
                    for (int i = 0; i < n; i++) {
                        System.out.printf("  Item %d name weight value: ", i);
                        nm[i] = scanner.next(); w[i] = scanner.nextInt(); v[i] = scanner.nextInt();
                    }
                    System.out.print("  Capacity: "); int cap = scanner.nextInt();
                    visualizeKnapsack(w, v, nm, cap); break;
                case 2:
                    System.out.print("  Enter weights: "); scanner.nextLine();
                    int[] uw = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Enter values: ");
                    int[] uv = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Capacity: "); int uc = scanner.nextInt();
                    System.out.println("  Max value: " + knapsackUnbounded(uw, uv, uc)); break;
                case 3:
                    System.out.print("  Enter numbers: "); scanner.nextLine();
                    int[] sn = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Target: "); int t = scanner.nextInt();
                    System.out.println("  Possible: " + subsetSum(sn, t)); break;
                case 4:
                    System.out.print("  Enter numbers: "); scanner.nextLine();
                    int[] pn = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.println("  Can partition: " + canPartition(pn)); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
