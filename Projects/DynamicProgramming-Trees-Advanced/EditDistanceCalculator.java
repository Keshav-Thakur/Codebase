import java.util.*;

/**
 * ============================================================
 * EDIT DISTANCE CALCULATOR — Dynamic Programming
 * ============================================================
 *
 * CONCEPT: Minimum operations to convert word1 → word2.
 * Operations: Insert, Delete, Replace. LeetCode 72.
 *
 * DP RECURRENCE:
 *   If word1[i] == word2[j]:
 *     dp[i][j] = dp[i-1][j-1]          // No operation
 *   Else:
 *     dp[i][j] = 1 + min(
 *       dp[i-1][j],      // DELETE from word1
 *       dp[i][j-1],      // INSERT into word1
 *       dp[i-1][j-1]     // REPLACE in word1
 *     )
 *
 * REAL-WORLD: Spell checkers, DNA alignment, diff tools,
 * fuzzy string matching, plagiarism detection.
 *
 * Time: O(M*N), Space: O(M*N) → optimizable to O(min(M,N))
 * ============================================================
 */
public class EditDistanceCalculator {

    // ==================== BASIC EDIT DISTANCE ====================
    /**
     * Classic 2D DP. LeetCode 72.
     *
     * INTERVIEW: Draw the table. Base cases:
     *   dp[i][0] = i (delete all from word1)
     *   dp[0][j] = j (insert all from word2)
     *
     * Time: O(M*N), Space: O(M*N)
     */
    public static int editDistance(String word1, String word2) {
        int m = word1.length(), n = word2.length();
        int[][] dp = new int[m + 1][n + 1];

        // Base cases
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (word1.charAt(i - 1) == word2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1],  // Replace
                                    Math.min(dp[i - 1][j],      // Delete
                                             dp[i][j - 1]));    // Insert
                }
            }
        }
        return dp[m][n];
    }

    // ==================== SPACE OPTIMIZED ====================
    /**
     * Use two 1D arrays instead of 2D.
     * Time: O(M*N), Space: O(min(M,N))
     */
    public static int editDistanceOptimized(String word1, String word2) {
        if (word1.length() < word2.length()) { String t = word1; word1 = word2; word2 = t; }
        int m = word1.length(), n = word2.length();
        int[] prev = new int[n + 1], curr = new int[n + 1];

        for (int j = 0; j <= n; j++) prev[j] = j;

        for (int i = 1; i <= m; i++) {
            curr[0] = i;
            for (int j = 1; j <= n; j++) {
                if (word1.charAt(i - 1) == word2.charAt(j - 1)) {
                    curr[j] = prev[j - 1];
                } else {
                    curr[j] = 1 + Math.min(prev[j - 1], Math.min(prev[j], curr[j - 1]));
                }
            }
            int[] temp = prev; prev = curr; curr = temp;
        }
        return prev[n];
    }

    // ==================== WITH OPERATIONS TRACE ====================
    /**
     * Reconstruct the sequence of operations.
     * Returns list of operation strings.
     */
    public static List<String> editDistanceWithOps(String word1, String word2) {
        int m = word1.length(), n = word2.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;

        for (int i = 1; i <= m; i++)
            for (int j = 1; j <= n; j++) {
                if (word1.charAt(i - 1) == word2.charAt(j - 1))
                    dp[i][j] = dp[i - 1][j - 1];
                else
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1], Math.min(dp[i - 1][j], dp[i][j - 1]));
            }

        // Backtrack
        List<String> ops = new ArrayList<>();
        int i = m, j = n;
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && word1.charAt(i - 1) == word2.charAt(j - 1)) {
                ops.add("KEEP '" + word1.charAt(i - 1) + "'");
                i--; j--;
            } else if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + 1) {
                ops.add("REPLACE '" + word1.charAt(i - 1) + "' → '" + word2.charAt(j - 1) + "'");
                i--; j--;
            } else if (j > 0 && dp[i][j] == dp[i][j - 1] + 1) {
                ops.add("INSERT '" + word2.charAt(j - 1) + "'");
                j--;
            } else {
                ops.add("DELETE '" + word1.charAt(i - 1) + "'");
                i--;
            }
        }
        Collections.reverse(ops);
        return ops;
    }

    // ==================== LONGEST COMMON SUBSEQUENCE (RELATED) ====================
    /**
     * LCS can derived from edit distance if only insert/delete allowed:
     * editDist(inserts+deletes only) = m + n - 2 * LCS
     */
    public static int lcs(String a, String b) {
        int m = a.length(), n = b.length();
        int[] prev = new int[n + 1], curr = new int[n + 1];
        for (int i = 1; i <= m; i++) {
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

    // ==================== VISUALIZATION ====================
    public static void visualize(String word1, String word2) {
        int m = word1.length(), n = word2.length();
        System.out.printf("\n  \"%s\" → \"%s\"%n", word1, word2);

        // Build DP table
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;
        for (int i = 1; i <= m; i++)
            for (int j = 1; j <= n; j++) {
                if (word1.charAt(i - 1) == word2.charAt(j - 1))
                    dp[i][j] = dp[i - 1][j - 1];
                else
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1], Math.min(dp[i - 1][j], dp[i][j - 1]));
            }

        // Print table
        System.out.print("       ");
        for (int j = 0; j < n; j++) System.out.printf(" %c ", word2.charAt(j));
        System.out.println();
        System.out.print("    ");
        for (int j = 0; j <= n; j++) System.out.printf("%2d ", dp[0][j]);
        System.out.println();
        for (int i = 1; i <= m; i++) {
            System.out.printf("  %c ", word1.charAt(i - 1));
            for (int j = 0; j <= n; j++) System.out.printf("%2d ", dp[i][j]);
            System.out.println();
        }

        System.out.println("  Edit distance: " + dp[m][n]);
        System.out.println("  Operations:");
        for (String op : editDistanceWithOps(word1, word2))
            System.out.println("    " + op);

        System.out.println("  LCS length: " + lcs(word1, word2));
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Edit Distance Calculator (DP) =====\n");

        System.out.println("--- Classic Examples ---");
        visualize("horse", "ros");
        visualize("intention", "execution");
        visualize("kitten", "sitting");

        // Similar words
        System.out.println("\n--- Similarity Score ---");
        String[][] pairs = {{"cat", "car"}, {"sunday", "saturday"}, {"abc", "abc"}, {"", "hello"}};
        for (String[] p : pairs) {
            int dist = editDistance(p[0], p[1]);
            int maxLen = Math.max(p[0].length(), p[1].length());
            double sim = maxLen == 0 ? 1.0 : 1.0 - (double) dist / maxLen;
            System.out.printf("  \"%s\" vs \"%s\" → dist=%d, similarity=%.0f%%%n", p[0], p[1], dist, sim * 100);
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Edit distance  2. Compare words  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Word 1: "); String w1 = scanner.nextLine();
                    System.out.print("  Word 2: "); String w2 = scanner.nextLine();
                    visualize(w1, w2); break;
                case 2:
                    System.out.print("  Word: "); String target = scanner.nextLine();
                    System.out.print("  Candidates (comma-separated): ");
                    String[] cands = scanner.nextLine().split(",");
                    System.out.println("  Distances:");
                    for (String cd : cands) {
                        cd = cd.trim();
                        System.out.printf("    \"%s\" → %d%n", cd, editDistance(target, cd));
                    }
                    break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
