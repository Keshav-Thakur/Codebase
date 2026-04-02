/*
 * PROBLEM: Palindrome Partitioning (LeetCode #131) — Medium
 * Given a string s, partition s such that every substring of the partition is a
 * palindrome. Return all possible palindrome partitionings of s.
 *
 * BRUTE FORCE: Generate all possible partitions (2^(N-1) ways to place dividers),
 * then check if every part is a palindrome. Very wasteful.
 *
 * OPTIMAL APPROACH — Backtracking with Palindrome Check:
 *   Try each prefix s[start..i]. If it's a palindrome, recurse on the rest s[i+1..end].
 *   Only explore branches where the prefix IS a palindrome (natural pruning).
 *
 *   backtrack(start, current):
 *       if start == s.length(): add copy of current     ← used entire string
 *       for end = start to s.length()-1:
 *           if isPalindrome(s, start, end):
 *               current.add(s.substring(start, end+1))  ← CHOOSE
 *               backtrack(end + 1, current)              ← EXPLORE
 *               current.removeLast()                     ← UNCHOOSE
 *
 *   Time: O(N × 2^N) — 2^N partitions, palindrome check/copy O(N)
 *   Space: O(N) recursion depth
 *
 * DRY RUN:
 *   s = "aab"
 *
 *   backtrack(0, [])
 *   ├── "a" palindrome? YES → backtrack(1, ["a"])
 *   │   ├── "a" palindrome? YES → backtrack(2, ["a","a"])
 *   │   │   ├── "b" palindrome? YES → backtrack(3, ["a","a","b"])
 *   │   │   │   └── start==3 → ✓ ADD ["a","a","b"]
 *   │   │   └── unchoose "b"
 *   │   ├── unchoose "a"
 *   │   ├── "ab" palindrome? NO → skip
 *   │   └── done
 *   ├── unchoose "a"
 *   ├── "aa" palindrome? YES → backtrack(2, ["aa"])
 *   │   ├── "b" palindrome? YES → backtrack(3, ["aa","b"])
 *   │   │   └── start==3 → ✓ ADD ["aa","b"]
 *   │   └── unchoose "b"
 *   ├── unchoose "aa"
 *   ├── "aab" palindrome? NO → skip
 *
 *   Result: [["a","a","b"], ["aa","b"]] ✓
 *
 * EDGE CASES:
 *   - Single character → [["x"]] (every single char is a palindrome)
 *   - Already a palindrome → includes the whole string as one partition
 *   - All same characters "aaa" → [["a","a","a"],["a","aa"],["aa","a"],["aaa"]]
 *   - No palindromic substrings beyond singles → split into individual chars
 *
 * INTERVIEW TIPS:
 *   - Mention DP optimization: precompute isPalindrome[i][j] in O(N²) to avoid
 *     redundant palindrome checks during backtracking.
 *   - The palindrome check is the natural pruning — if prefix isn't palindrome, skip.
 *   - Clarify: we're partitioning, not subsequencing. Every char must be in exactly
 *     one partition.
 */

import java.util.*;

public class PalindromePartitioning {

    public static List<List<String>> partition(String s) {
        List<List<String>> result = new ArrayList<>();
        backtrack(s, 0, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack(String s, int start, List<String> current,
                                  List<List<String>> result) {
        // WHY: start == length means we've partitioned the entire string
        if (start == s.length()) {
            result.add(new ArrayList<>(current));
            return;
        }

        for (int end = start; end < s.length(); end++) {
            // WHY: Only recurse if s[start..end] is a palindrome — this IS the pruning
            if (isPalindrome(s, start, end)) {
                current.add(s.substring(start, end + 1));            // CHOOSE
                backtrack(s, end + 1, current, result);              // EXPLORE
                current.remove(current.size() - 1);                  // UNCHOOSE
            }
            // INTERVIEW TIP: If not palindrome, we skip — no need for explicit prune
        }
    }

    private static boolean isPalindrome(String s, int left, int right) {
        // WHY: Two-pointer check is O(N) but simple and cache-friendly
        while (left < right) {
            if (s.charAt(left) != s.charAt(right)) return false;
            left++;
            right--;
        }
        return true;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        System.out.println("\"aab\": " + partition("aab"));
        // [["a","a","b"], ["aa","b"]]

        // Test 2: Single character
        System.out.println("\"a\": " + partition("a"));
        // [["a"]]

        // Test 3: All same characters
        System.out.println("\"aaa\": " + partition("aaa"));
        // [["a","a","a"],["a","aa"],["aa","a"],["aaa"]]

        // Test 4: Full palindrome
        System.out.println("\"aba\": " + partition("aba"));
        // [["a","b","a"], ["aba"]]

        // Test 5: No multi-char palindromes
        System.out.println("\"abc\": " + partition("abc"));
        // [["a","b","c"]]

        // Test 6: Longer input
        System.out.println("\"abba\": " + partition("abba"));
        // [["a","b","b","a"],["a","bb","a"],["abba"]]
    }
}
