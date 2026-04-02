/*
 * PROBLEM: 139. Word Break (Medium)
 * https://leetcode.com/problems/word-break/
 *
 * Given a string s and a dictionary of words, return true if s can be
 * segmented into a space-separated sequence of dictionary words.
 *
 * BRUTE FORCE — Recursion
 * Try every prefix. If prefix is in dict, recurse on remainder.
 * Time: O(2^N) — try every split point
 *
 * OPTIMAL APPROACH — Bottom-Up DP
 * Step 1: Define state → dp[i] = true if s[0..i-1] can be segmented
 * Step 2: Transition  → dp[i] = true if there exists j where:
 *                        dp[j] == true AND s[j..i-1] is in wordDict
 * Step 3: Base case   → dp[0] = true (empty string is segmentable)
 * Step 4: Answer      → dp[n]
 *
 * DRY RUN (s = "leetcode", wordDict = ["leet", "code"]):
 * dp[0] = true (base)
 * dp[1] = dp[0] && "l" in dict? NO
 * dp[2] = ... NO
 * dp[3] = ... NO
 * dp[4] = dp[0] && "leet" in dict? YES → dp[4] = true
 * dp[5] = dp[4] && "c"? NO, dp[0] && "leetc"? NO
 * dp[6] = ... NO
 * dp[7] = ... NO
 * dp[8] = dp[4] && "code" in dict? YES → dp[8] = true
 * Answer: true
 *
 * EDGE CASES:
 * - s is a single dictionary word → true
 * - s cannot be segmented at all → false
 * - Dictionary contains s itself → true
 * - Empty string → true
 * - Repeated words: "catsandcat" with ["cats","and","cat"] → true
 *
 * INTERVIEW TIPS:
 * - Use a HashSet for O(1) dictionary lookup
 * - Inner loop: either iterate all j, or iterate all words in dict
 * - Time: O(N² × L) where L = average word length (for substring comparison)
 * - Follow-up: "Return all possible sentences" → Word Break II (backtracking + memo)
 */

import java.util.*;

public class WordBreak {

    public boolean wordBreak(String s, List<String> wordDict) {
        Set<String> wordSet = new HashSet<>(wordDict); // WHY: O(1) lookup
        int n = s.length();
        boolean[] dp = new boolean[n + 1];
        dp[0] = true; // WHY: empty string is always segmentable

        for (int i = 1; i <= n; i++) {
            for (int j = 0; j < i; j++) {
                // WHY: if s[0..j-1] is segmentable AND s[j..i-1] is a word → s[0..i-1] works
                if (dp[j] && wordSet.contains(s.substring(j, i))) {
                    dp[i] = true;
                    break; // WHY: found valid segmentation, no need to check more j's
                }
            }
        }
        return dp[n];
    }

    // INTERVIEW TIP: Alternative — iterate words instead of all j
    // Better when dict is small compared to string length
    public boolean wordBreakByWords(String s, List<String> wordDict) {
        int n = s.length();
        boolean[] dp = new boolean[n + 1];
        dp[0] = true;

        for (int i = 1; i <= n; i++) {
            for (String word : wordDict) {
                int len = word.length();
                // WHY: check if this word fits ending at position i
                if (i >= len && dp[i - len] && s.substring(i - len, i).equals(word)) {
                    dp[i] = true;
                    break;
                }
            }
        }
        return dp[n];
    }

    // Memoized recursion — more intuitive, good for interview explanation
    public boolean wordBreakMemo(String s, List<String> wordDict) {
        Set<String> wordSet = new HashSet<>(wordDict);
        Boolean[] memo = new Boolean[s.length()]; // WHY: null = not computed
        return canBreak(s, wordSet, 0, memo);
    }

    private boolean canBreak(String s, Set<String> wordSet, int start, Boolean[] memo) {
        if (start == s.length()) return true;
        if (memo[start] != null) return memo[start];

        for (int end = start + 1; end <= s.length(); end++) {
            // WHY: try every possible first word starting at 'start'
            if (wordSet.contains(s.substring(start, end)) && canBreak(s, wordSet, end, memo)) {
                memo[start] = true;
                return true;
            }
        }
        memo[start] = false;
        return false;
    }

    public static void main(String[] args) {
        WordBreak sol = new WordBreak();

        // Test 1: LeetCode example
        assert sol.wordBreak("leetcode", Arrays.asList("leet", "code")) : "Test 1 failed";
        System.out.println("Test 1 passed: \"leetcode\" → true");

        // Test 2: LeetCode example
        assert sol.wordBreak("applepenapple", Arrays.asList("apple", "pen")) : "Test 2 failed";
        System.out.println("Test 2 passed: \"applepenapple\" → true");

        // Test 3: Impossible segmentation
        assert !sol.wordBreak("catsandog", Arrays.asList("cats", "dog", "sand", "and", "cat")) : "Test 3 failed";
        System.out.println("Test 3 passed: \"catsandog\" → false");

        // Test 4: Single word in dict
        assert sol.wordBreak("hello", Arrays.asList("hello")) : "Test 4 failed";
        System.out.println("Test 4 passed: \"hello\" → true");

        // Test 5: Repeated word usage
        assert sol.wordBreak("aaaa", Arrays.asList("a", "aa")) : "Test 5 failed";
        System.out.println("Test 5 passed: \"aaaa\" → true");

        // Test 6: Alternative approach matches
        String s = "catsanddog";
        List<String> dict = Arrays.asList("cats", "dog", "sand", "and", "cat");
        assert sol.wordBreak(s, dict) == sol.wordBreakByWords(s, dict) : "Test 6 failed";
        assert sol.wordBreak(s, dict) == sol.wordBreakMemo(s, dict) : "Test 6 memo failed";
        System.out.println("Test 6 passed: all approaches agree for \"catsanddog\"");

        // Test 7: Multiple segmentations possible
        assert sol.wordBreak("catsandcat", Arrays.asList("cats", "and", "cat", "sand")) : "Test 7 failed";
        System.out.println("Test 7 passed: \"catsandcat\" → true");

        System.out.println("\nAll tests passed!");
    }
}
