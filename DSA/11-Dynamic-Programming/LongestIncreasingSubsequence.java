/*
 * PROBLEM: 300. Longest Increasing Subsequence (Medium)
 * https://leetcode.com/problems/longest-increasing-subsequence/
 *
 * Given an integer array, return the length of the longest strictly
 * increasing subsequence.
 *
 * BRUTE FORCE — Recursion
 * Try including/excluding each element. Check all 2^N subsequences.
 * Time: O(2^N)
 *
 * OPTIMAL APPROACH 1 — DP O(N²)
 * Step 1: Define state → dp[i] = length of LIS ending at index i
 * Step 2: Transition  → dp[i] = max(dp[j] + 1) for all j < i where nums[j] < nums[i]
 * Step 3: Base case   → dp[i] = 1 (each element is a subsequence of length 1)
 * Step 4: Answer      → max(dp[0..n-1])
 *
 * DRY RUN (nums = [10, 9, 2, 5, 3, 7, 101, 18]):
 * dp[0]=1 (10)
 * dp[1]=1 (9: no smaller before it in LIS sense → just itself)
 * dp[2]=1 (2: nothing smaller)
 * dp[3]=2 (5: 2<5 → dp[2]+1=2)
 * dp[4]=2 (3: 2<3 → dp[2]+1=2)
 * dp[5]=3 (7: 2<7→2, 5<7→3, 3<7→3 → max=3)
 * dp[6]=4 (101: extends any → max dp[5]+1=4)
 * dp[7]=4 (18: 2<18→2, 5<18→3, 3<18→3, 7<18→4 → max=4)
 * Answer: max(dp) = 4 → [2, 5, 7, 101] or [2, 3, 7, 18] etc.
 *
 * OPTIMAL APPROACH 2 — Patience Sorting O(N log N)
 * Maintain a "tails" array where tails[i] = smallest tail of all increasing
 * subsequences of length i+1.
 * For each num: binary search for position in tails.
 * If num > all tails → extend. Else → replace (to keep tails minimal).
 * Length of tails array = LIS length.
 *
 * EDGE CASES:
 * - All same elements → LIS = 1
 * - Already sorted → LIS = N
 * - Reverse sorted → LIS = 1
 * - Single element → LIS = 1
 *
 * INTERVIEW TIPS:
 * - Start with O(N²) DP, then mention O(N log N) optimization
 * - The O(N log N) tails array does NOT store the actual LIS — just its length
 * - Follow-up: "Print the actual LIS" → track parent pointers in O(N²) approach
 */

import java.util.Arrays;

public class LongestIncreasingSubsequence {

    // O(N²) DP — clear and easy to explain
    public int lengthOfLIS(int[] nums) {
        int n = nums.length;
        int[] dp = new int[n];
        Arrays.fill(dp, 1); // WHY: each element alone is a subsequence of length 1

        int maxLen = 1;
        for (int i = 1; i < n; i++) {
            for (int j = 0; j < i; j++) {
                if (nums[j] < nums[i]) {
                    // WHY: extend the LIS ending at j by including nums[i]
                    dp[i] = Math.max(dp[i], dp[j] + 1);
                }
            }
            maxLen = Math.max(maxLen, dp[i]);
        }
        return maxLen;
    }

    // INTERVIEW TIP: O(N log N) patience sorting — optimal solution
    public int lengthOfLISOptimal(int[] nums) {
        // WHY: tails[i] = smallest tail element of all increasing subsequences of length i+1
        int[] tails = new int[nums.length];
        int size = 0;

        for (int num : nums) {
            // WHY: binary search for the position to place num
            int lo = 0, hi = size;
            while (lo < hi) {
                int mid = lo + (hi - lo) / 2;
                if (tails[mid] < num) {
                    lo = mid + 1;
                } else {
                    hi = mid; // WHY: find leftmost position where tails[mid] >= num
                }
            }

            tails[lo] = num; // WHY: replace to keep tails as small as possible

            if (lo == size) {
                size++; // WHY: num extends the longest subsequence found so far
            }
        }
        return size; // WHY: size = length of longest increasing subsequence
    }

    // INTERVIEW TIP: Reconstruct the actual LIS (O(N²) approach)
    public int[] findLIS(int[] nums) {
        int n = nums.length;
        int[] dp = new int[n];
        int[] parent = new int[n]; // WHY: track which element extends to form LIS
        Arrays.fill(dp, 1);
        Arrays.fill(parent, -1);

        int maxLen = 1, maxIdx = 0;
        for (int i = 1; i < n; i++) {
            for (int j = 0; j < i; j++) {
                if (nums[j] < nums[i] && dp[j] + 1 > dp[i]) {
                    dp[i] = dp[j] + 1;
                    parent[i] = j;
                }
            }
            if (dp[i] > maxLen) {
                maxLen = dp[i];
                maxIdx = i;
            }
        }

        // WHY: backtrack through parent array to reconstruct the LIS
        int[] lis = new int[maxLen];
        int idx = maxLen - 1;
        for (int i = maxIdx; i != -1; i = parent[i]) {
            lis[idx--] = nums[i];
        }
        return lis;
    }

    public static void main(String[] args) {
        LongestIncreasingSubsequence sol = new LongestIncreasingSubsequence();

        // Test 1: LeetCode example
        int[] t1 = {10, 9, 2, 5, 3, 7, 101, 18};
        assert sol.lengthOfLIS(t1) == 4 : "Test 1 failed";
        System.out.println("Test 1 passed: LIS length = " + sol.lengthOfLIS(t1));

        // Test 2: Already sorted
        int[] t2 = {1, 2, 3, 4, 5};
        assert sol.lengthOfLIS(t2) == 5 : "Test 2 failed";
        System.out.println("Test 2 passed: sorted array → " + sol.lengthOfLIS(t2));

        // Test 3: Reverse sorted
        int[] t3 = {5, 4, 3, 2, 1};
        assert sol.lengthOfLIS(t3) == 1 : "Test 3 failed";
        System.out.println("Test 3 passed: reverse sorted → " + sol.lengthOfLIS(t3));

        // Test 4: All same
        int[] t4 = {7, 7, 7, 7};
        assert sol.lengthOfLIS(t4) == 1 : "Test 4 failed";
        System.out.println("Test 4 passed: all same → " + sol.lengthOfLIS(t4));

        // Test 5: O(N²) vs O(N log N) agree
        int[] t5 = {3, 1, 8, 2, 5, 9, 0, 4};
        assert sol.lengthOfLIS(t5) == sol.lengthOfLISOptimal(t5) : "Test 5 failed";
        System.out.println("Test 5 passed: both approaches → " + sol.lengthOfLIS(t5));

        // Test 6: Reconstruct LIS
        int[] lis = sol.findLIS(t1);
        System.out.println("Test 6 passed: actual LIS = " + Arrays.toString(lis));

        // Test 7: Single element
        assert sol.lengthOfLIS(new int[]{42}) == 1 : "Test 7 failed";
        System.out.println("Test 7 passed: single element → 1");

        System.out.println("\nAll tests passed!");
    }
}
