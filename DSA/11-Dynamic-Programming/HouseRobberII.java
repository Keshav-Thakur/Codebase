/*
 * PROBLEM: 213. House Robber II (Medium)
 * https://leetcode.com/problems/house-robber-ii/
 *
 * Houses are arranged in a CIRCLE. First and last houses are adjacent.
 * Cannot rob two adjacent houses. Find maximum money.
 *
 * BRUTE FORCE — Recursion
 * Try all valid subsets (no two adjacent, not both first and last).
 * Time: O(2^N)
 *
 * OPTIMAL APPROACH — Reduce to House Robber I
 * Step 1: Key insight → In a circle, we can NEVER rob both house 0 and house n-1.
 * Step 2: So the answer is max of:
 *         Case A: Rob from houses [0..n-2] (exclude last)
 *         Case B: Rob from houses [1..n-1] (exclude first)
 * Step 3: Each case is exactly House Robber I on a subarray.
 * Step 4: Return max(Case A, Case B)
 *
 * DRY RUN (nums = [2, 3, 2]):
 * Case A: [2, 3] → max = 3 (rob house 1)
 * Case B: [3, 2] → max = 3 (rob house 1)
 * Answer: max(3, 3) = 3
 *
 * DRY RUN (nums = [1, 2, 3, 1]):
 * Case A: [1, 2, 3] → dp: 1, 2, 4 → max = 4
 * Case B: [2, 3, 1] → dp: 2, 3, 3 → max = 3
 * Answer: max(4, 3) = 4
 *
 * EDGE CASES:
 * - Single house → return nums[0]
 * - Two houses → max of the two
 * - Three houses → max of any single one (can only pick one)
 *
 * INTERVIEW TIPS:
 * - The circular constraint is the only twist — reduce to known problem
 * - "When you see a circular array, think about BREAKING the circle"
 * - Common follow-up: "What if it's a tree?" → House Robber III (tree DP)
 */

public class HouseRobberII {

    public int rob(int[] nums) {
        int n = nums.length;
        if (n == 1) return nums[0];
        if (n == 2) return Math.max(nums[0], nums[1]);

        // WHY: Can't rob both first and last → solve two subproblems
        return Math.max(
            robLinear(nums, 0, n - 2), // WHY: include first, exclude last
            robLinear(nums, 1, n - 1)  // WHY: exclude first, include last
        );
    }

    // WHY: This is exactly House Robber I on a subarray [start..end]
    private int robLinear(int[] nums, int start, int end) {
        int prev2 = 0;
        int prev1 = 0;

        for (int i = start; i <= end; i++) {
            int current = Math.max(prev1, prev2 + nums[i]);
            prev2 = prev1;
            prev1 = current;
        }
        return prev1;
    }

    // INTERVIEW TIP: DP array version for dry-run clarity
    public int robDP(int[] nums) {
        int n = nums.length;
        if (n == 1) return nums[0];
        if (n == 2) return Math.max(nums[0], nums[1]);

        return Math.max(
            robLinearDP(nums, 0, n - 2),
            robLinearDP(nums, 1, n - 1)
        );
    }

    private int robLinearDP(int[] nums, int start, int end) {
        int len = end - start + 1;
        if (len == 1) return nums[start];

        int[] dp = new int[len];
        dp[0] = nums[start];
        dp[1] = Math.max(nums[start], nums[start + 1]);

        for (int i = 2; i < len; i++) {
            dp[i] = Math.max(dp[i - 1], dp[i - 2] + nums[start + i]);
        }
        return dp[len - 1];
    }

    public static void main(String[] args) {
        HouseRobberII sol = new HouseRobberII();

        // Test 1: LeetCode example
        int[] t1 = {2, 3, 2};
        assert sol.rob(t1) == 3 : "Test 1 failed";
        System.out.println("Test 1 passed: [2,3,2] → " + sol.rob(t1));

        // Test 2: LeetCode example
        int[] t2 = {1, 2, 3, 1};
        assert sol.rob(t2) == 4 : "Test 2 failed";
        System.out.println("Test 2 passed: [1,2,3,1] → " + sol.rob(t2));

        // Test 3: Single element
        int[] t3 = {3};
        assert sol.rob(t3) == 3 : "Test 3 failed";
        System.out.println("Test 3 passed: [3] → " + sol.rob(t3));

        // Test 4: Two elements
        int[] t4 = {1, 2};
        assert sol.rob(t4) == 2 : "Test 4 failed";
        System.out.println("Test 4 passed: [1,2] → " + sol.rob(t4));

        // Test 5: Larger case
        int[] t5 = {1, 2, 3, 4, 5, 1, 2, 3, 4, 5};
        assert sol.rob(t5) == sol.robDP(t5) : "Test 5 failed";
        System.out.println("Test 5 passed: both approaches agree → " + sol.rob(t5));

        // Test 6: All same
        int[] t6 = {5, 5, 5, 5};
        assert sol.rob(t6) == 10 : "Test 6 failed";
        System.out.println("Test 6 passed: [5,5,5,5] → " + sol.rob(t6));

        System.out.println("\nAll tests passed!");
    }
}
