/*
 * PROBLEM: 72. Edit Distance (Medium)
 * https://leetcode.com/problems/edit-distance/
 *
 * Given two strings word1 and word2, return the minimum number of operations
 * to convert word1 into word2. Operations: Insert, Delete, Replace a character.
 * Also known as Levenshtein distance.
 *
 * BRUTE FORCE — Recursion
 * Compare from end. If match: move both pointers. If not: try all 3 operations.
 * Time: O(3^(M+N)) — exponential branching
 *
 * OPTIMAL APPROACH — 2D DP
 * Step 1: Define state → dp[i][j] = min edits to convert word1[0..i-1] to word2[0..j-1]
 * Step 2: Transition  →
 *   If word1[i-1] == word2[j-1]:
 *     dp[i][j] = dp[i-1][j-1]           (no edit needed, characters match)
 *   Else:
 *     dp[i][j] = 1 + min(
 *       dp[i-1][j-1],  → Replace word1[i-1] with word2[j-1]
 *       dp[i-1][j],    → Delete word1[i-1]
 *       dp[i][j-1]     → Insert word2[j-1] into word1
 *     )
 * Step 3: Base cases →
 *     dp[i][0] = i (delete all i characters from word1)
 *     dp[0][j] = j (insert all j characters from word2)
 * Step 4: Answer → dp[m][n]
 *
 * DRY RUN (word1 = "horse", word2 = "ros"):
 *       ""  r  o  s
 *  ""  [ 0  1  2  3 ]
 *  h   [ 1  1  2  3 ]
 *  o   [ 2  2  1  2 ]
 *  r   [ 3  2  2  2 ]
 *  s   [ 4  3  3  2 ]
 *  e   [ 5  4  4  3 ]
 * Answer: 3 (replace h→r, delete r, delete e)
 *
 * EDGE CASES:
 * - One string empty → answer = length of other string
 * - Identical strings → 0
 * - Completely different strings of same length → all replacements
 *
 * INTERVIEW TIPS:
 * - This is the CLASSIC 2D DP problem — know it cold
 * - Used in spell checkers, DNA sequence alignment, diff tools
 * - The 3 operations map cleanly to 3 directions in the DP table
 * - Space can be optimized to O(min(M,N)) with single row
 */

public class EditDistance {

    // WHY: Standard 2D DP — O(M×N) time and space
    public int minDistance(String word1, String word2) {
        int m = word1.length(), n = word2.length();
        int[][] dp = new int[m + 1][n + 1];

        // WHY: converting word1[0..i-1] to empty string requires i deletions
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        // WHY: converting empty string to word2[0..j-1] requires j insertions
        for (int j = 0; j <= n; j++) dp[0][j] = j;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (word1.charAt(i - 1) == word2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1]; // WHY: match → no operation needed
                } else {
                    dp[i][j] = 1 + Math.min(
                        dp[i - 1][j - 1], // WHY: replace
                        Math.min(
                            dp[i - 1][j],  // WHY: delete from word1
                            dp[i][j - 1]   // WHY: insert into word1
                        )
                    );
                }
            }
        }
        return dp[m][n];
    }

    // INTERVIEW TIP: Space-optimized O(N) using single row
    public int minDistanceOptimized(String word1, String word2) {
        int m = word1.length(), n = word2.length();
        int[] dp = new int[n + 1];

        for (int j = 0; j <= n; j++) dp[j] = j;

        for (int i = 1; i <= m; i++) {
            int prev = dp[0]; // WHY: dp[i-1][j-1] diagonal value
            dp[0] = i;        // WHY: base case — delete all from word1[0..i-1]

            for (int j = 1; j <= n; j++) {
                int temp = dp[j]; // WHY: save before overwrite (becomes diagonal for next j)
                if (word1.charAt(i - 1) == word2.charAt(j - 1)) {
                    dp[j] = prev;
                } else {
                    dp[j] = 1 + Math.min(prev, Math.min(dp[j], dp[j - 1]));
                }
                prev = temp;
            }
        }
        return dp[n];
    }

    // Recursive with memoization — good for interview explanation
    public int minDistanceMemo(String word1, String word2) {
        int[][] memo = new int[word1.length()][word2.length()];
        for (int[] row : memo) java.util.Arrays.fill(row, -1);
        return solve(word1, word2, word1.length() - 1, word2.length() - 1, memo);
    }

    private int solve(String w1, String w2, int i, int j, int[][] memo) {
        if (i < 0) return j + 1; // WHY: insert remaining j+1 characters
        if (j < 0) return i + 1; // WHY: delete remaining i+1 characters
        if (memo[i][j] != -1) return memo[i][j];

        if (w1.charAt(i) == w2.charAt(j)) {
            memo[i][j] = solve(w1, w2, i - 1, j - 1, memo);
        } else {
            memo[i][j] = 1 + Math.min(
                solve(w1, w2, i - 1, j - 1, memo), // replace
                Math.min(
                    solve(w1, w2, i - 1, j, memo),  // delete
                    solve(w1, w2, i, j - 1, memo)   // insert
                )
            );
        }
        return memo[i][j];
    }

    public static void main(String[] args) {
        EditDistance sol = new EditDistance();

        // Test 1: LeetCode example
        assert sol.minDistance("horse", "ros") == 3 : "Test 1 failed";
        System.out.println("Test 1 passed: \"horse\"→\"ros\" = " + sol.minDistance("horse", "ros"));

        // Test 2: LeetCode example
        assert sol.minDistance("intention", "execution") == 5 : "Test 2 failed";
        System.out.println("Test 2 passed: \"intention\"→\"execution\" = " + sol.minDistance("intention", "execution"));

        // Test 3: Identical strings
        assert sol.minDistance("abc", "abc") == 0 : "Test 3 failed";
        System.out.println("Test 3 passed: identical → 0");

        // Test 4: One empty
        assert sol.minDistance("", "abc") == 3 : "Test 4 failed";
        System.out.println("Test 4 passed: \"\"→\"abc\" = 3");

        // Test 5: Both empty
        assert sol.minDistance("", "") == 0 : "Test 5 failed";
        System.out.println("Test 5 passed: \"\"→\"\" = 0");

        // Test 6: All approaches agree
        String[] pairs1 = {"horse", "kitten", "sunday", "abc"};
        String[] pairs2 = {"ros", "sitting", "saturday", "yabd"};
        for (int i = 0; i < pairs1.length; i++) {
            int a = sol.minDistance(pairs1[i], pairs2[i]);
            int b = sol.minDistanceOptimized(pairs1[i], pairs2[i]);
            int c = sol.minDistanceMemo(pairs1[i], pairs2[i]);
            assert a == b && b == c : "Mismatch at " + pairs1[i];
        }
        System.out.println("Test 6 passed: all approaches agree");

        System.out.println("\nAll tests passed!");
    }
}
