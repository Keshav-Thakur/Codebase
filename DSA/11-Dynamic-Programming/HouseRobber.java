/*
 * PROBLEM: 198. House Robber (Medium)
 * https://leetcode.com/problems/house-robber/
 *
 * Given an array where nums[i] = money in house i, determine the maximum
 * amount you can rob without robbing two adjacent houses.
 *
 * BRUTE FORCE — Recursion
 * At each house: rob it (skip next) or skip it (move to next).
 * rob(i) = max(nums[i] + rob(i+2), rob(i+1))
 * Time: O(2^N) — exponential branching
 * Space: O(N) — recursion depth
 *
 * OPTIMAL APPROACH — Bottom-Up DP
 * Step 1: Define state → dp[i] = max money robbing from houses 0..i
 * Step 2: Transition  → dp[i] = max(dp[i-1], dp[i-2] + nums[i])
 *         Rob house i  → can't use i-1, so dp[i-2] + nums[i]
 *         Skip house i → keep dp[i-1]
 * Step 3: Base cases  → dp[0] = nums[0], dp[1] = max(nums[0], nums[1])
 * Step 4: Answer      → dp[n-1]
 * Step 5: Space opt   → Only need last two values → O(1) space
 *
 * DRY RUN (nums = [2, 7, 9, 3, 1]):
 * i=0: dp=2  (rob house 0)
 * i=1: dp=7  (max(2, 7) → skip house 0, rob house 1)
 * i=2: dp=11 (max(7, 2+9) → rob houses 0,2)
 * i=3: dp=11 (max(11, 7+3) → rob houses 0,2 still best)
 * i=4: dp=12 (max(11, 11+1) → rob houses 0,2,4)
 * Answer: 12
 *
 * EDGE CASES:
 * - Single house → return nums[0]
 * - Two houses → return max(nums[0], nums[1])
 * - All same values → alternating pattern
 * - One very large value → should always pick it
 *
 * INTERVIEW TIPS:
 * - Classic "include/exclude" DP pattern — appears in many variants
 * - Always mention the O(1) space optimization
 * - This is the BUILDING BLOCK for House Robber II, III, and Delete & Earn
 */

public class HouseRobber {

    // WHY: O(1) space — only track two previous results
    public int rob(int[] nums) {
        if (nums.length == 1) return nums[0];

        int prev2 = 0; // WHY: represents dp[i-2], nothing robbed before first house
        int prev1 = 0; // WHY: represents dp[i-1]

        for (int num : nums) {
            int current = Math.max(prev1, prev2 + num); // WHY: skip or rob current
            prev2 = prev1;
            prev1 = current;
        }
        return prev1; // WHY: prev1 holds the final answer after last iteration
    }

    // INTERVIEW TIP: Show DP array version for explanation clarity
    public int robDP(int[] nums) {
        if (nums.length == 1) return nums[0];

        int[] dp = new int[nums.length];
        dp[0] = nums[0];
        dp[1] = Math.max(nums[0], nums[1]);

        for (int i = 2; i < nums.length; i++) {
            dp[i] = Math.max(
                dp[i - 1],          // WHY: skip house i → best from 0..i-1
                dp[i - 2] + nums[i] // WHY: rob house i → best from 0..i-2 + current
            );
        }
        return dp[nums.length - 1];
    }

    // Brute force — show to interviewer first
    public int robBrute(int[] nums) {
        return robHelper(nums, 0);
    }

    private int robHelper(int[] nums, int i) {
        if (i >= nums.length) return 0;
        // WHY: At each house, choose to rob (skip next) or skip (try next)
        return Math.max(
            nums[i] + robHelper(nums, i + 2), // rob current
            robHelper(nums, i + 1)             // skip current
        );
    }

    // Memoized version — bridge between brute force and bottom-up
    public int robMemo(int[] nums) {
        int[] memo = new int[nums.length];
        java.util.Arrays.fill(memo, -1);
        return robMemoHelper(nums, 0, memo);
    }

    private int robMemoHelper(int[] nums, int i, int[] memo) {
        if (i >= nums.length) return 0;
        if (memo[i] != -1) return memo[i];
        memo[i] = Math.max(
            nums[i] + robMemoHelper(nums, i + 2, memo),
            robMemoHelper(nums, i + 1, memo)
        );
        return memo[i];
    }

    public static void main(String[] args) {
        HouseRobber sol = new HouseRobber();

        // Test 1: Standard case
        int[] t1 = {2, 7, 9, 3, 1};
        assert sol.rob(t1) == 12 : "Test 1 failed";
        System.out.println("Test 1 passed: [2,7,9,3,1] → " + sol.rob(t1));

        // Test 2: LeetCode example
        int[] t2 = {1, 2, 3, 1};
        assert sol.rob(t2) == 4 : "Test 2 failed";
        System.out.println("Test 2 passed: [1,2,3,1] → " + sol.rob(t2));

        // Test 3: Single house
        int[] t3 = {5};
        assert sol.rob(t3) == 5 : "Test 3 failed";
        System.out.println("Test 3 passed: [5] → " + sol.rob(t3));

        // Test 4: Two houses
        int[] t4 = {1, 2};
        assert sol.rob(t4) == 2 : "Test 4 failed";
        System.out.println("Test 4 passed: [1,2] → " + sol.rob(t4));

        // Test 5: All same values
        int[] t5 = {3, 3, 3, 3, 3};
        assert sol.rob(t5) == 9 : "Test 5 failed";
        System.out.println("Test 5 passed: [3,3,3,3,3] → " + sol.rob(t5));

        // Test 6: Verify all approaches agree
        int[] t6 = {2, 7, 9, 3, 1};
        assert sol.rob(t6) == sol.robDP(t6) : "DP mismatch";
        assert sol.rob(t6) == sol.robMemo(t6) : "Memo mismatch";
        System.out.println("Test 6 passed: All approaches agree");

        System.out.println("\nAll tests passed!");
    }
}
