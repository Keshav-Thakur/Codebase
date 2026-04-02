import java.util.*;

/**
 * ============================================================
 * WORD BREAK VALIDATOR — DP + Hashing
 * ============================================================
 *
 * CONCEPT: Can string s be segmented into space-separated
 * sequence of dictionary words? LeetCode 139/140.
 *
 * APPROACH:
 * ┌──────────────────┬──────────┬─────────────────────────────┐
 * │ Problem          │ LC #     │ Method                      │
 * ├──────────────────┼──────────┼─────────────────────────────┤
 * │ Word Break       │ 139      │ DP boolean, O(N²*L)         │
 * │ Word Break II    │ 140      │ DP + Backtracking           │
 * │ Concatenated     │ 472      │ DP with sorted word list    │
 * └──────────────────┴──────────┴─────────────────────────────┘
 *
 * DP: dp[i] = true if s[0..i-1] can be segmented
 *     dp[i] = any dp[j] && s[j..i-1] in dict, for 0 ≤ j < i
 *
 * INTERVIEW TIP: Use HashSet for O(1) dictionary lookup.
 * Check all possible last-word lengths, not just each j.
 *
 * Time: O(N² * L) where L = max word length
 * Space: O(N)
 * ============================================================
 */
public class WordBreakValidator {

    // ==================== WORD BREAK (LC 139) ====================
    /**
     * dp[i] = can s[0..i-1] be segmented using dictionary words?
     * dp[0] = true (empty string)
     * dp[i] = true if exists j such that dp[j]==true AND s[j..i-1] in dict
     *
     * INTERVIEW: Optimize by limiting inner loop to maxWordLength.
     *
     * Time: O(N² * L), Space: O(N)
     */
    public static boolean wordBreak(String s, List<String> wordDict) {
        Set<String> dict = new HashSet<>(wordDict);
        int n = s.length();
        boolean[] dp = new boolean[n + 1];
        dp[0] = true;

        // Find max word length for optimization
        int maxLen = 0;
        for (String w : dict) maxLen = Math.max(maxLen, w.length());

        for (int i = 1; i <= n; i++) {
            for (int j = Math.max(0, i - maxLen); j < i; j++) {
                if (dp[j] && dict.contains(s.substring(j, i))) {
                    dp[i] = true;
                    break;
                }
            }
        }
        return dp[n];
    }

    /**
     * DP with detailed trace showing which words match at each position.
     */
    public static void wordBreakTrace(String s, List<String> wordDict) {
        Set<String> dict = new HashSet<>(wordDict);
        int n = s.length();
        boolean[] dp = new boolean[n + 1];
        int[] parent = new int[n + 1]; // Which j led to dp[i]=true
        Arrays.fill(parent, -1);
        dp[0] = true;

        int maxLen = 0;
        for (String w : dict) maxLen = Math.max(maxLen, w.length());

        System.out.printf("  String: \"%s\"%n", s);
        System.out.println("  Dictionary: " + wordDict);
        System.out.println("  DP trace:");

        for (int i = 1; i <= n; i++) {
            for (int j = Math.max(0, i - maxLen); j < i; j++) {
                String sub = s.substring(j, i);
                if (dp[j] && dict.contains(sub)) {
                    dp[i] = true;
                    parent[i] = j;
                    System.out.printf("    dp[%d]=T  ← dp[%d]=T + \"%s\"%n", i, j, sub);
                    break;
                }
            }
            if (!dp[i]) System.out.printf("    dp[%d]=F%n", i);
        }

        // Reconstruct
        if (dp[n]) {
            List<String> words = new LinkedList<>();
            int idx = n;
            while (idx > 0) {
                words.add(0, s.substring(parent[idx], idx));
                idx = parent[idx];
            }
            System.out.println("  Result: " + String.join(" ", words));
        } else {
            System.out.println("  Result: CANNOT segment");
        }
    }

    // ==================== WORD BREAK II (LC 140) ====================
    /**
     * Return ALL valid segmentations.
     *
     * INTERVIEW: Backtracking with memoization.
     * Without memo: O(2^N) worst case.
     * With memo: O(N² * # results).
     *
     * Key: Use DP first to check feasibility, then backtrack.
     */
    public static List<String> wordBreakII(String s, List<String> wordDict) {
        Set<String> dict = new HashSet<>(wordDict);
        Map<Integer, List<String>> memo = new HashMap<>();
        return backtrack(s, 0, dict, memo);
    }

    private static List<String> backtrack(String s, int start, Set<String> dict,
                                           Map<Integer, List<String>> memo) {
        if (memo.containsKey(start)) return memo.get(start);

        List<String> result = new ArrayList<>();
        if (start == s.length()) {
            result.add("");
            return result;
        }

        for (int end = start + 1; end <= s.length(); end++) {
            String word = s.substring(start, end);
            if (dict.contains(word)) {
                List<String> rest = backtrack(s, end, dict, memo);
                for (String r : rest) {
                    result.add(word + (r.isEmpty() ? "" : " " + r));
                }
            }
        }

        memo.put(start, result);
        return result;
    }

    // ==================== CONCATENATED WORDS (LC 472) ====================
    /**
     * Find all words that can be formed by concatenating
     * at least 2 shorter words from the list.
     *
     * Sort by length, then use word break for each word.
     *
     * Time: O(N * L²) where L = max word length
     */
    public static List<String> findConcatenated(String[] words) {
        Arrays.sort(words, Comparator.comparingInt(String::length));
        Set<String> dict = new HashSet<>();
        List<String> result = new ArrayList<>();

        for (String word : words) {
            if (word.isEmpty()) continue;
            if (canForm(word, dict)) {
                result.add(word);
            }
            dict.add(word);
        }
        return result;
    }

    private static boolean canForm(String s, Set<String> dict) {
        if (dict.isEmpty()) return false;
        int n = s.length();
        boolean[] dp = new boolean[n + 1];
        dp[0] = true;

        for (int i = 1; i <= n; i++) {
            for (int j = 0; j < i; j++) {
                if (dp[j] && dict.contains(s.substring(j, i))) {
                    dp[i] = true;
                    break;
                }
            }
        }
        return dp[n];
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Word Break Validator (DP + Hashing) =====\n");

        // Word Break I
        System.out.println("--- Word Break I (LC 139) ---");
        wordBreakTrace("leetcode", Arrays.asList("leet", "code"));
        System.out.println();
        wordBreakTrace("applepenapple", Arrays.asList("apple", "pen"));
        System.out.println();
        wordBreakTrace("catsandog", Arrays.asList("cats", "dog", "sand", "and", "cat"));

        // Word Break II
        System.out.println("\n--- Word Break II (LC 140) ---");
        List<String> results = wordBreakII("catsanddog",
            Arrays.asList("cat", "cats", "and", "sand", "dog"));
        System.out.println("  \"catsanddog\" → " + results);

        results = wordBreakII("pineapplepenapple",
            Arrays.asList("apple", "pen", "applepen", "pine", "pineapple"));
        System.out.println("  \"pineapplepenapple\" → " + results);

        // Concatenated words
        System.out.println("\n--- Concatenated Words (LC 472) ---");
        String[] words = {"cat", "cats", "catsdogcats", "dog", "dogcatsdog",
                          "hippopotamuses", "rat", "ratcatdogcat"};
        System.out.println("  Words: " + Arrays.toString(words));
        System.out.println("  Concatenated: " + findConcatenated(words));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Word Break  2. All segmentations  3. Check word  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  String: "); String s1 = scanner.nextLine();
                    System.out.print("  Dict (comma-separated): ");
                    List<String> d1 = Arrays.asList(scanner.nextLine().split(",\\s*"));
                    wordBreakTrace(s1, d1); break;
                case 2:
                    System.out.print("  String: "); String s2 = scanner.nextLine();
                    System.out.print("  Dict (comma-separated): ");
                    List<String> d2 = Arrays.asList(scanner.nextLine().split(",\\s*"));
                    System.out.println("  All: " + wordBreakII(s2, d2)); break;
                case 3:
                    System.out.print("  String: "); String s3 = scanner.nextLine();
                    System.out.print("  Dict (comma-separated): ");
                    List<String> d3 = Arrays.asList(scanner.nextLine().split(",\\s*"));
                    System.out.println("  Can break: " + wordBreak(s3, d3)); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
