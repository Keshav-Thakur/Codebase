import java.util.*;

/**
 * ============================================================
 * PALINDROME PARTITIONING TOOL — DP + Backtracking
 * ============================================================
 *
 * CONCEPT: Partition a string into all possible sets of
 * palindromic substrings. LeetCode 131/132.
 *
 * EXAMPLE: "aab" → [["a","a","b"], ["aa","b"]]
 *
 * TWO PROBLEMS:
 * ┌────────────────────────────┬─────────────────────────────┐
 * │ LC 131: All partitions     │ Backtracking, return all    │
 * │ LC 132: Min cuts           │ DP, return minimum number   │
 * └────────────────────────────┴─────────────────────────────┘
 *
 * KEY OPTIMIZATION:
 * Pre-compute palindrome DP table:
 *   dp[i][j] = true if s[i..j] is palindrome
 *   dp[i][j] = s[i]==s[j] && dp[i+1][j-1]
 *
 * Time: O(N * 2^N) for all partitions (backtracking)
 *       O(N²) for min cuts (DP)
 * ============================================================
 */
public class PalindromePartitioning {

    // ==================== PRE-COMPUTE PALINDROME TABLE ====================
    /**
     * Build DP table: isPalin[i][j] = true if s[i..j] is palindrome.
     *
     * INTERVIEW: This is the key optimization.
     * O(N²) precomputation → O(1) palindrome check during backtracking.
     *
     * Base cases: single char always palindrome, two chars if equal.
     * Transition: dp[i][j] = (s[i] == s[j]) && dp[i+1][j-1]
     */
    private static boolean[][] buildPalindromeTable(String s) {
        int n = s.length();
        boolean[][] dp = new boolean[n][n];

        // Single characters
        for (int i = 0; i < n; i++) dp[i][i] = true;

        // Two characters
        for (int i = 0; i < n - 1; i++)
            dp[i][i + 1] = s.charAt(i) == s.charAt(i + 1);

        // Length 3+
        for (int len = 3; len <= n; len++) {
            for (int i = 0; i <= n - len; i++) {
                int j = i + len - 1;
                dp[i][j] = s.charAt(i) == s.charAt(j) && dp[i + 1][j - 1];
            }
        }
        return dp;
    }

    // ==================== ALL PALINDROME PARTITIONS (Backtracking) ====================
    /**
     * LeetCode 131: Return all palindrome partitions.
     *
     * INTERVIEW: Backtracking with palindrome DP optimization.
     * At each position, try all substrings starting here.
     * If substring is palindrome → choose it, recurse on rest.
     *
     * Time: O(N * 2^N) — 2^(N-1) ways to partition, O(N) per partition
     */
    public static List<List<String>> partition(String s) {
        boolean[][] isPalin = buildPalindromeTable(s);
        List<List<String>> result = new ArrayList<>();
        backtrack(s, 0, isPalin, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack(String s, int start, boolean[][] isPalin,
                                   List<String> current, List<List<String>> result) {
        if (start == s.length()) {
            result.add(new ArrayList<>(current));
            return;
        }

        for (int end = start; end < s.length(); end++) {
            if (isPalin[start][end]) {          // O(1) check thanks to DP
                current.add(s.substring(start, end + 1));  // Choose
                backtrack(s, end + 1, isPalin, current, result);  // Explore
                current.remove(current.size() - 1);  // Backtrack
            }
        }
    }

    // ==================== MINIMUM CUTS (DP) ====================
    /**
     * LeetCode 132: Minimum cuts for palindrome partitioning.
     *
     * INTERVIEW: DP problem.
     * cuts[i] = minimum cuts for s[0..i]
     * If s[j..i] is palindrome: cuts[i] = min(cuts[i], cuts[j-1] + 1)
     *
     * Time: O(N²), Space: O(N²) for palindrome table + O(N) for cuts
     */
    public static int minCuts(String s) {
        int n = s.length();
        boolean[][] isPalin = buildPalindromeTable(s);
        int[] cuts = new int[n];

        for (int i = 0; i < n; i++) {
            if (isPalin[0][i]) {
                cuts[i] = 0; // Whole prefix is palindrome, no cuts needed
            } else {
                cuts[i] = i; // Maximum cuts = i (each character separate)
                for (int j = 1; j <= i; j++) {
                    if (isPalin[j][i]) {
                        cuts[i] = Math.min(cuts[i], cuts[j - 1] + 1);
                    }
                }
            }
        }
        return cuts[n - 1];
    }

    // ==================== LONGEST PALINDROMIC SUBSTRING ====================
    /**
     * LeetCode 5: Longest Palindromic Substring.
     * Expand around center approach.
     *
     * Time: O(N²), Space: O(1)
     */
    public static String longestPalindrome(String s) {
        int start = 0, maxLen = 1;
        for (int i = 0; i < s.length(); i++) {
            // Odd length palindromes
            int len1 = expandFromCenter(s, i, i);
            // Even length palindromes
            int len2 = expandFromCenter(s, i, i + 1);

            int len = Math.max(len1, len2);
            if (len > maxLen) {
                maxLen = len;
                start = i - (len - 1) / 2;
            }
        }
        return s.substring(start, start + maxLen);
    }

    private static int expandFromCenter(String s, int left, int right) {
        while (left >= 0 && right < s.length() && s.charAt(left) == s.charAt(right)) {
            left--; right++;
        }
        return right - left - 1;
    }

    // ==================== PALINDROME CHECK ====================
    public static boolean isPalindrome(String s) {
        int l = 0, r = s.length() - 1;
        while (l < r) { if (s.charAt(l++) != s.charAt(r--)) return false; }
        return true;
    }

    // ==================== VISUALIZATION ====================
    public static void visualizePartitions(String s, List<List<String>> partitions) {
        System.out.printf("\n  String: \"%s\"%n", s);
        System.out.printf("  Found %d palindrome partitions:%n", partitions.size());

        for (int i = 0; i < partitions.size(); i++) {
            List<String> part = partitions.get(i);
            System.out.printf("  %2d. [", i + 1);
            for (int j = 0; j < part.size(); j++) {
                System.out.printf("\"%s\"", part.get(j));
                if (j < part.size() - 1) System.out.print(", ");
            }
            System.out.println("]");
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Palindrome Partitioning Tool (DP + Backtracking) =====\n");

        // All partitions
        String s1 = "aab";
        System.out.println("--- All Palindrome Partitions ---");
        visualizePartitions(s1, partition(s1));

        String s2 = "abcba";
        visualizePartitions(s2, partition(s2));

        String s3 = "aabb";
        visualizePartitions(s3, partition(s3));

        // Minimum cuts
        System.out.println("\n--- Minimum Cuts ---");
        String[] testStrings = {"aab", "abcba", "abcdef", "aabb", "racecar"};
        for (String s : testStrings) {
            System.out.printf("  \"%s\" → %d cut(s)%n", s, minCuts(s));
        }

        // Longest palindromic substring
        System.out.println("\n--- Longest Palindromic Substring ---");
        String[] tests = {"babad", "cbbd", "racecar", "abcdef", "aabbaa"};
        for (String s : tests) {
            System.out.printf("  \"%s\" → \"%s\"%n", s, longestPalindrome(s));
        }

        // Palindrome table visualization
        System.out.println("\n--- Palindrome Table for 'abcba' ---");
        String demo = "abcba";
        boolean[][] table = buildPalindromeTable(demo);
        System.out.print("      ");
        for (int i = 0; i < demo.length(); i++) System.out.printf("%3c", demo.charAt(i));
        System.out.println();
        for (int i = 0; i < demo.length(); i++) {
            System.out.printf("  %c   ", demo.charAt(i));
            for (int j = 0; j < demo.length(); j++) {
                if (j < i) System.out.print("  ·");
                else System.out.printf("%3s", table[i][j] ? "T" : "F");
            }
            System.out.println();
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Partitions  2. Min cuts  3. Longest palindrome  4. Check palindrome  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  String: "); String p1 = scanner.nextLine();
                    visualizePartitions(p1, partition(p1)); break;
                case 2:
                    System.out.print("  String: "); String p2 = scanner.nextLine();
                    System.out.println("  Min cuts: " + minCuts(p2)); break;
                case 3:
                    System.out.print("  String: "); String p3 = scanner.nextLine();
                    System.out.println("  Longest: \"" + longestPalindrome(p3) + "\""); break;
                case 4:
                    System.out.print("  String: "); String p4 = scanner.nextLine();
                    System.out.println("  Is palindrome? " + isPalindrome(p4)); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
