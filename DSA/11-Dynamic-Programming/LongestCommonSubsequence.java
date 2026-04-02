/*
 * PROBLEM: 1143. Longest Common Subsequence (Medium)
 * https://leetcode.com/problems/longest-common-subsequence/
 *
 * Given two strings, return the length of their longest common subsequence.
 * A subsequence maintains relative order but needn't be contiguous.
 *
 * BRUTE FORCE — Recursion
 * Compare characters from the end. If match: both move left + 1.
 * If no match: try dropping from either string, take max.
 * Time: O(2^(M+N)) — exponential
 *
 * OPTIMAL APPROACH — 2D DP
 * Step 1: Define state → dp[i][j] = LCS length of text1[0..i-1] and text2[0..j-1]
 * Step 2: Transition  →
 *         If text1[i-1] == text2[j-1]: dp[i][j] = dp[i-1][j-1] + 1 (match!)
 *         Else: dp[i][j] = max(dp[i-1][j], dp[i][j-1]) (skip from either)
 * Step 3: Base case   → dp[0][j] = 0, dp[i][0] = 0 (empty string has LCS 0)
 * Step 4: Answer      → dp[m][n]
 * Step 5: Space opt   → 2D → 1D (only need previous row)
 *
 * DRY RUN (text1 = "abcde", text2 = "ace"):
 *       ""  a  c  e
 *  ""  [ 0  0  0  0 ]
 *  a   [ 0  1  1  1 ]
 *  b   [ 0  1  1  1 ]
 *  c   [ 0  1  2  2 ]
 *  d   [ 0  1  2  2 ]
 *  e   [ 0  1  2  3 ]
 * Answer: 3 → "ace"
 *
 * EDGE CASES:
 * - One string empty → LCS = 0
 * - Identical strings → LCS = length of string
 * - No common characters → LCS = 0
 * - One is subsequence of other → LCS = shorter length
 *
 * INTERVIEW TIPS:
 * - Classic 2D DP problem — draw the table during interview
 * - This is the basis for Diff algorithms (git diff, file comparison)
 * - Follow-up: "Print the actual LCS" → backtrack through dp table
 * - Related: Longest Common Substring (must be contiguous) is different
 */

public class LongestCommonSubsequence {

    // WHY: Standard 2D DP — O(M×N) time and space
    public int longestCommonSubsequence(String text1, String text2) {
        int m = text1.length(), n = text2.length();
        int[][] dp = new int[m + 1][n + 1];
        // WHY: dp[0][j] and dp[i][0] are already 0 (empty string base case)

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (text1.charAt(i - 1) == text2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1] + 1; // WHY: characters match → extend diagonal
                } else {
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]); // WHY: skip from either string
                }
            }
        }
        return dp[m][n];
    }

    // INTERVIEW TIP: Space-optimized to O(N) using single row
    public int longestCommonSubsequenceOptimized(String text1, String text2) {
        int m = text1.length(), n = text2.length();
        int[] dp = new int[n + 1];

        for (int i = 1; i <= m; i++) {
            int prev = 0; // WHY: this holds dp[i-1][j-1] as we overwrite left-to-right
            for (int j = 1; j <= n; j++) {
                int temp = dp[j]; // WHY: save before overwriting (will become "prev" next iteration)
                if (text1.charAt(i - 1) == text2.charAt(j - 1)) {
                    dp[j] = prev + 1;
                } else {
                    dp[j] = Math.max(dp[j], dp[j - 1]);
                }
                prev = temp;
            }
        }
        return dp[n];
    }

    // INTERVIEW TIP: Reconstruct the actual LCS string
    public String findLCS(String text1, String text2) {
        int m = text1.length(), n = text2.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (text1.charAt(i - 1) == text2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                } else {
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                }
            }
        }

        // WHY: Backtrack from dp[m][n] to reconstruct the actual subsequence
        StringBuilder sb = new StringBuilder();
        int i = m, j = n;
        while (i > 0 && j > 0) {
            if (text1.charAt(i - 1) == text2.charAt(j - 1)) {
                sb.append(text1.charAt(i - 1)); // WHY: this char is in LCS
                i--;
                j--;
            } else if (dp[i - 1][j] > dp[i][j - 1]) {
                i--; // WHY: came from above
            } else {
                j--; // WHY: came from left
            }
        }
        return sb.reverse().toString();
    }

    public static void main(String[] args) {
        LongestCommonSubsequence sol = new LongestCommonSubsequence();

        // Test 1: LeetCode example
        assert sol.longestCommonSubsequence("abcde", "ace") == 3 : "Test 1 failed";
        System.out.println("Test 1 passed: \"abcde\",\"ace\" → " + sol.longestCommonSubsequence("abcde", "ace"));

        // Test 2: No common characters
        assert sol.longestCommonSubsequence("abc", "def") == 0 : "Test 2 failed";
        System.out.println("Test 2 passed: \"abc\",\"def\" → 0");

        // Test 3: Identical strings
        assert sol.longestCommonSubsequence("abc", "abc") == 3 : "Test 3 failed";
        System.out.println("Test 3 passed: identical strings → 3");

        // Test 4: One empty string
        assert sol.longestCommonSubsequence("", "abc") == 0 : "Test 4 failed";
        System.out.println("Test 4 passed: empty string → 0");

        // Test 5: Space-optimized matches standard
        String s1 = "oxcpqrsvwf", s2 = "shmtulqrypy";
        assert sol.longestCommonSubsequence(s1, s2) == sol.longestCommonSubsequenceOptimized(s1, s2) : "Test 5 failed";
        System.out.println("Test 5 passed: optimized matches standard → " + sol.longestCommonSubsequence(s1, s2));

        // Test 6: Reconstruct LCS
        String lcs = sol.findLCS("abcde", "ace");
        assert lcs.equals("ace") : "Test 6 failed: got " + lcs;
        System.out.println("Test 6 passed: actual LCS = \"" + lcs + "\"");

        // Test 7: Subsequence relationship
        assert sol.longestCommonSubsequence("abcdef", "adf") == 3 : "Test 7 failed";
        System.out.println("Test 7 passed: \"abcdef\",\"adf\" → 3");

        System.out.println("\nAll tests passed!");
    }
}
