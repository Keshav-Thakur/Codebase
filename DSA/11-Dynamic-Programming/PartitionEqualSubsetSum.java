/*
 * PROBLEM: 416. Partition Equal Subset Sum (Medium)
 * https://leetcode.com/problems/partition-equal-subset-sum/
 *
 * Given a non-empty array of positive integers, determine if the array can
 * be partitioned into two subsets with equal sum.
 *
 * BRUTE FORCE — Recursion / Backtracking
 * Try including/excluding each element. Check if any subset sums to totalSum/2.
 * Time: O(2^N)
 *
 * OPTIMAL APPROACH — 0/1 Knapsack DP
 * Key insight: If total sum is S, we need to find a subset with sum = S/2.
 * If S is odd, impossible → return false.
 *
 * Step 1: Define state → dp[j] = can we form sum j using some subset?
 * Step 2: Transition  → For each num, dp[j] = dp[j] || dp[j - num]
 * Step 3: Base case   → dp[0] = true (empty subset sums to 0)
 * Step 4: Answer      → dp[target] where target = totalSum / 2
 * Step 5: CRITICAL    → Iterate j from RIGHT to LEFT (0/1 knapsack — use each item once)
 *
 * DRY RUN (nums = [1, 5, 11, 5], target = 11):
 * dp = [T, F, F, F, F, F, F, F, F, F, F, F]  (size 12, indices 0-11)
 *
 * Process 1: dp = [T, T, F, F, F, F, F, F, F, F, F, F]
 * Process 5: dp = [T, T, F, F, F, T, T, F, F, F, F, F]
 * Process 11: dp = [T, T, F, F, F, T, T, F, F, F, F, T] ← dp[11] = true!
 * Answer: true (subsets {1,5,5} and {11})
 *
 * EDGE CASES:
 * - Odd total sum → false immediately
 * - Single element → false
 * - Array = [1, 1] → true
 * - All same even numbers → depends on count being even
 * - Very large sum → DP array size = sum/2 (watch memory)
 *
 * INTERVIEW TIPS:
 * - Immediately recognize as SUBSET SUM → 0/1 Knapsack
 * - RIGHT-TO-LEFT iteration is critical — prevents using same element twice
 * - Contrast with coin change (left-to-right, unbounded — items reusable)
 * - Total sum odd? Return false immediately — great early termination
 */

public class PartitionEqualSubsetSum {

    public boolean canPartition(int[] nums) {
        int totalSum = 0;
        for (int num : nums) totalSum += num;

        // WHY: odd sum can never be split into two equal integer halves
        if (totalSum % 2 != 0) return false;

        int target = totalSum / 2;
        boolean[] dp = new boolean[target + 1];
        dp[0] = true; // WHY: empty subset achieves sum 0

        for (int num : nums) {
            // WHY: iterate RIGHT-TO-LEFT to ensure each number is used at most once
            // (Left-to-right would let us use the same number multiple times)
            for (int j = target; j >= num; j--) {
                dp[j] = dp[j] || dp[j - num]; // WHY: either already achievable, or achievable by adding num
            }
            // INTERVIEW TIP: early termination
            if (dp[target]) return true;
        }
        return dp[target];
    }

    // INTERVIEW TIP: 2D DP version for clearer understanding
    public boolean canPartition2D(int[] nums) {
        int totalSum = 0;
        for (int num : nums) totalSum += num;
        if (totalSum % 2 != 0) return false;

        int target = totalSum / 2;
        int n = nums.length;
        // WHY: dp[i][j] = can we make sum j using elements from nums[0..i-1]?
        boolean[][] dp = new boolean[n + 1][target + 1];

        // WHY: base case — sum 0 is achievable with any number of elements (empty subset)
        for (int i = 0; i <= n; i++) dp[i][0] = true;

        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= target; j++) {
                dp[i][j] = dp[i - 1][j]; // WHY: skip current number
                if (j >= nums[i - 1]) {
                    dp[i][j] = dp[i][j] || dp[i - 1][j - nums[i - 1]]; // WHY: include current
                }
            }
        }
        return dp[n][target];
    }

    // Recursive with memoization
    public boolean canPartitionMemo(int[] nums) {
        int totalSum = 0;
        for (int num : nums) totalSum += num;
        if (totalSum % 2 != 0) return false;

        Boolean[][] memo = new Boolean[nums.length][totalSum / 2 + 1];
        return canPartitionHelper(nums, 0, totalSum / 2, memo);
    }

    private boolean canPartitionHelper(int[] nums, int idx, int remaining, Boolean[][] memo) {
        if (remaining == 0) return true;
        if (idx >= nums.length || remaining < 0) return false;
        if (memo[idx][remaining] != null) return memo[idx][remaining];

        // WHY: include current element or skip it
        memo[idx][remaining] = canPartitionHelper(nums, idx + 1, remaining - nums[idx], memo)
                            || canPartitionHelper(nums, idx + 1, remaining, memo);
        return memo[idx][remaining];
    }

    public static void main(String[] args) {
        PartitionEqualSubsetSum sol = new PartitionEqualSubsetSum();

        // Test 1: LeetCode example — can partition
        assert sol.canPartition(new int[]{1, 5, 11, 5}) : "Test 1 failed";
        System.out.println("Test 1 passed: [1,5,11,5] → true");

        // Test 2: LeetCode example — cannot partition
        assert !sol.canPartition(new int[]{1, 2, 3, 5}) : "Test 2 failed";
        System.out.println("Test 2 passed: [1,2,3,5] → false");

        // Test 3: Odd total sum
        assert !sol.canPartition(new int[]{1, 2, 4}) : "Test 3 failed";
        System.out.println("Test 3 passed: [1,2,4] → false (odd sum)");

        // Test 4: Simple partition
        assert sol.canPartition(new int[]{1, 1}) : "Test 4 failed";
        System.out.println("Test 4 passed: [1,1] → true");

        // Test 5: Single element
        assert !sol.canPartition(new int[]{1}) : "Test 5 failed";
        System.out.println("Test 5 passed: [1] → false");

        // Test 6: All approaches agree
        int[][] testCases = {{1, 5, 11, 5}, {1, 2, 3, 5}, {3, 3, 3, 3}, {1, 2, 3, 4, 5, 6, 7}};
        for (int[] tc : testCases) {
            boolean a = sol.canPartition(tc);
            boolean b = sol.canPartition2D(tc);
            boolean c = sol.canPartitionMemo(tc);
            assert a == b && b == c : "Mismatch at " + java.util.Arrays.toString(tc);
        }
        System.out.println("Test 6 passed: all approaches agree on multiple test cases");

        // Test 7: Equal elements
        assert sol.canPartition(new int[]{3, 3, 3, 3}) : "Test 7 failed";
        System.out.println("Test 7 passed: [3,3,3,3] → true");

        System.out.println("\nAll tests passed!");
    }
}
