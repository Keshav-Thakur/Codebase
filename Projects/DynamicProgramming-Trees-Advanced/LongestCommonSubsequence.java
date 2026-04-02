import java.util.*;

/**
 * ============================================================
 * LONGEST COMMON SUBSEQUENCE — Dynamic Programming
 * ============================================================
 *
 * CONCEPT: Find the longest subsequence common to two sequences.
 * Classic DP problem. LeetCode 1143.
 *
 * RECURRENCE:
 *   If a[i] == b[j]: dp[i][j] = dp[i-1][j-1] + 1
 *   Else:            dp[i][j] = max(dp[i-1][j], dp[i][j-1])
 *
 * RELATED PROBLEMS:
 * ┌──────────────────────────┬──────┬──────────────────────────┐
 * │ Problem                  │ LC # │ Relation to LCS          │
 * ├──────────────────────────┼──────┼──────────────────────────┤
 * │ LCS                      │ 1143 │ Base problem             │
 * │ Longest Common Substring │ —    │ dp[i][j]=0 if mismatch   │
 * │ Edit Distance            │ 72   │ Related DP structure     │
 * │ Shortest Common Superseq │ 1092 │ len = m+n-LCS            │
 * │ Min insertions palindrome│ 1312 │ n - LCS(s, reverse(s))   │
 * │ Delete ops for 2 strings │ 583  │ m+n - 2*LCS              │
 * └──────────────────────────┴──────┴──────────────────────────┘
 *
 * Time: O(M*N), Space: O(M*N) → optimizable to O(min(M,N))
 * ============================================================
 */
public class LongestCommonSubsequence {

    // ==================== LCS LENGTH ====================
    /**
     * Classic 2D DP for LCS length.
     * Time: O(M*N), Space: O(M*N)
     */
    public static int lcsLength(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1))
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                else
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
            }
        }
        return dp[m][n];
    }

    // ==================== LCS STRING ====================
    /**
     * Reconstruct the actual LCS string by backtracking.
     */
    public static String lcsString(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 1; i <= m; i++)
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1))
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                else
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
            }

        // Backtrack
        StringBuilder sb = new StringBuilder();
        int i = m, j = n;
        while (i > 0 && j > 0) {
            if (a.charAt(i - 1) == b.charAt(j - 1)) {
                sb.append(a.charAt(i - 1));
                i--; j--;
            } else if (dp[i - 1][j] > dp[i][j - 1]) {
                i--;
            } else {
                j--;
            }
        }
        return sb.reverse().toString();
    }

    // ==================== SPACE OPTIMIZED ====================
    /**
     * Two-row optimization. Only maintains current and previous row.
     * Time: O(M*N), Space: O(min(M,N))
     */
    public static int lcsOptimized(String a, String b) {
        if (a.length() < b.length()) { String t = a; a = b; b = t; }
        int n = b.length();
        int[] prev = new int[n + 1], curr = new int[n + 1];

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1))
                    curr[j] = prev[j - 1] + 1;
                else
                    curr[j] = Math.max(prev[j], curr[j - 1]);
            }
            int[] t = prev; prev = curr; curr = t;
            Arrays.fill(curr, 0);
        }
        return prev[n];
    }

    // ==================== LONGEST COMMON SUBSTRING ====================
    /**
     * Longest Common Substring (contiguous, not subsequence).
     *
     * INTERVIEW: Key difference from LCS:
     *   If mismatch: dp[i][j] = 0 (reset, must be contiguous)
     *
     * Time: O(M*N), Space: O(N)
     */
    public static String longestCommonSubstring(String a, String b) {
        int m = a.length(), n = b.length();
        int[] dp = new int[n + 1];
        int maxLen = 0, endIdx = 0;

        for (int i = 1; i <= m; i++) {
            // Must iterate right to left (or use prev variable)
            int prev = 0;
            for (int j = 1; j <= n; j++) {
                int temp = dp[j];
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[j] = prev + 1;
                    if (dp[j] > maxLen) { maxLen = dp[j]; endIdx = i; }
                } else {
                    dp[j] = 0;
                }
                prev = temp;
            }
        }
        return a.substring(endIdx - maxLen, endIdx);
    }

    // ==================== SHORTEST COMMON SUPERSEQUENCE (LC 1092) ====================
    /**
     * Shortest string containing both a and b as subsequences.
     * Length = m + n - LCS(a, b)
     *
     * INTERVIEW: Build SCS by merging both strings using LCS alignment.
     */
    public static String shortestCommonSupersequence(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 1; i <= m; i++)
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1))
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                else
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
            }

        StringBuilder sb = new StringBuilder();
        int i = m, j = n;
        while (i > 0 && j > 0) {
            if (a.charAt(i - 1) == b.charAt(j - 1)) {
                sb.append(a.charAt(i - 1));
                i--; j--;
            } else if (dp[i - 1][j] > dp[i][j - 1]) {
                sb.append(a.charAt(i - 1));
                i--;
            } else {
                sb.append(b.charAt(j - 1));
                j--;
            }
        }
        while (i > 0) sb.append(a.charAt(--i));
        while (j > 0) sb.append(b.charAt(--j));
        return sb.reverse().toString();
    }

    // ==================== MIN INSERTIONS FOR PALINDROME (LC 1312) ====================
    /**
     * Min insertions to make string palindrome = n - LCS(s, reverse(s))
     */
    public static int minInsertionsPalindrome(String s) {
        String rev = new StringBuilder(s).reverse().toString();
        return s.length() - lcsLength(s, rev);
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(String a, String b) {
        int m = a.length(), n = b.length();
        System.out.printf("\n  A: \"%s\"%n  B: \"%s\"%n", a, b);

        // Build and show DP table (if small enough)
        if (m <= 12 && n <= 12) {
            int[][] dp = new int[m + 1][n + 1];
            for (int i = 1; i <= m; i++)
                for (int j = 1; j <= n; j++) {
                    if (a.charAt(i - 1) == b.charAt(j - 1))
                        dp[i][j] = dp[i - 1][j - 1] + 1;
                    else
                        dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                }

            System.out.print("       ");
            for (int j = 0; j < n; j++) System.out.printf(" %c ", b.charAt(j));
            System.out.println();
            System.out.print("    ");
            for (int j = 0; j <= n; j++) System.out.printf("%2d ", dp[0][j]);
            System.out.println();
            for (int i = 1; i <= m; i++) {
                System.out.printf("  %c ", a.charAt(i - 1));
                for (int j = 0; j <= n; j++) System.out.printf("%2d ", dp[i][j]);
                System.out.println();
            }
        }

        String lcs = lcsString(a, b);
        String lcSubstr = longestCommonSubstring(a, b);
        String scs = shortestCommonSupersequence(a, b);

        System.out.println("  LCS: \"" + lcs + "\" (length " + lcs.length() + ")");
        System.out.println("  Longest Common Substring: \"" + lcSubstr + "\" (length " + lcSubstr.length() + ")");
        System.out.println("  Shortest Common Supersequence: \"" + scs + "\" (length " + scs.length() + ")");
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Longest Common Subsequence (DP) =====\n");

        System.out.println("--- Classic Examples ---");
        visualize("abcde", "ace");
        visualize("AGGTAB", "GXTXAYB");
        visualize("abcdef", "fbdamn");

        // Palindrome insertions
        System.out.println("\n--- Min Insertions for Palindrome ---");
        String[] pTests = {"zzazz", "mbadm", "leetcode"};
        for (String s : pTests)
            System.out.printf("  \"%s\" → %d insertions%n", s, minInsertionsPalindrome(s));

        // Delete operations (LC 583)
        System.out.println("\n--- Delete Operations for Two Strings (LC 583) ---");
        String[][] delPairs = {{"sea", "eat"}, {"leetcode", "etco"}};
        for (String[] p : delPairs) {
            int lcs = lcsLength(p[0], p[1]);
            int delOps = p[0].length() + p[1].length() - 2 * lcs;
            System.out.printf("  \"%s\" & \"%s\" → %d deletions (LCS=%d)%n", p[0], p[1], delOps, lcs);
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. LCS analysis  2. Min palindrome insertions  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  String A: "); String sa = scanner.nextLine();
                    System.out.print("  String B: "); String sb = scanner.nextLine();
                    visualize(sa, sb); break;
                case 2:
                    System.out.print("  String: "); String sp = scanner.nextLine();
                    System.out.println("  Min insertions: " + minInsertionsPalindrome(sp)); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
