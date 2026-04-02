import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ============================================================
 * LONGEST SUBSTRING WITHOUT REPEATING CHARACTERS (LeetCode #3) — Medium
 * ============================================================
 *
 * PROBLEM:
 *   Given a string s, find the length of the longest substring
 *   that contains no repeating characters.
 *   "substring" = contiguous sequence of characters.
 *
 * BRUTE FORCE:
 *   Check every substring (i, j). For each, verify all chars are unique.
 *   Time: O(N³) — N² substrings × O(N) uniqueness check
 *   Space: O(min(N, alphabet_size))
 *
 * OPTIMAL APPROACH (Variable Sliding Window + HashSet):
 *   1. Use two pointers: left and right (the window).
 *   2. EXPAND: Move right pointer, add char to set.
 *   3. If char already in set → SHRINK: move left, remove chars until no duplicate.
 *   4. Update maxLen = max(maxLen, right - left + 1).
 *
 *   WHY: Each character is added and removed from the set at most once → O(N).
 *
 * EVEN BETTER (HashMap storing last index):
 *   Instead of shrinking one-by-one, jump left directly to (lastIndex + 1).
 *   Still O(N) but fewer operations.
 *
 * DRY RUN:  s = "abcabcbb"
 *   right=0 'a': set={a},         window="a",     maxLen=1
 *   right=1 'b': set={a,b},       window="ab",    maxLen=2
 *   right=2 'c': set={a,b,c},     window="abc",   maxLen=3
 *   right=3 'a': duplicate! remove 'a', left=1
 *                set={b,c,a},      window="bca",   maxLen=3
 *   right=4 'b': duplicate! remove 'b', left=2
 *                set={c,a,b},      window="cab",   maxLen=3
 *   right=5 'c': duplicate! remove 'c', left=3
 *                set={a,b,c},      window="abc",   maxLen=3
 *   right=6 'b': duplicate! remove 'a','b', left=5
 *                set={c,b},        window="cb",    maxLen=3
 *   right=7 'b': duplicate! remove 'c','b', left=7
 *                set={b},          window="b",     maxLen=3
 *   Answer: 3
 *
 * EDGE CASES:
 *   - Empty string → 0
 *   - All same characters "aaaa" → 1
 *   - All unique characters "abcd" → length of string
 *   - String with spaces and special chars
 *
 * INTERVIEW TIPS:
 *   - Clarify: is the string ASCII or Unicode? (affects space complexity)
 *   - HashMap approach is cleaner — interviewers prefer it.
 *   - Follow-up: At most K distinct characters (LC #340)
 *   - Follow-up: Longest substring with at most 2 distinct (LC #159)
 *   - This is a CLASSIC variable sliding window problem.
 *
 * ============================================================
 */

public class LongestSubstringWithoutRepeating {

    /**
     * BRUTE FORCE: Check every substring for uniqueness.
     * Time: O(N³) | Space: O(min(N, charset))
     */
    public static int lengthOfLongestSubstringBrute(String s) {
        int maxLen = 0;

        for (int i = 0; i < s.length(); i++) {
            for (int j = i; j < s.length(); j++) {
                // WHY: Check if substring s[i..j] has all unique chars
                if (allUnique(s, i, j)) {
                    maxLen = Math.max(maxLen, j - i + 1);
                }
            }
        }

        return maxLen;
    }

    private static boolean allUnique(String s, int start, int end) {
        Set<Character> set = new HashSet<>();
        for (int i = start; i <= end; i++) {
            if (!set.add(s.charAt(i))) return false;
        }
        return true;
    }

    /**
     * OPTIMAL: Variable sliding window with HashSet.
     * Time: O(N) | Space: O(min(N, charset))
     */
    public static int lengthOfLongestSubstringSet(String s) {
        Set<Character> window = new HashSet<>();
        int left = 0;
        int maxLen = 0;

        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);

            // SHRINK: Remove from left until no duplicate
            while (window.contains(c)) {
                // WHY: We must remove everything from left up to (and including)
                // the previous occurrence to restore the "no repeats" invariant
                window.remove(s.charAt(left));
                left++;
            }

            // EXPAND: Add current character
            window.add(c);

            // WHY: Window [left, right] is now valid — all unique chars
            maxLen = Math.max(maxLen, right - left + 1);
        }

        return maxLen;
    }

    /**
     * OPTIMAL (HashMap): Jump left pointer directly using last-seen index.
     * Time: O(N) | Space: O(min(N, charset))
     */
    public static int lengthOfLongestSubstring(String s) {
        // WHY: Map stores char → last seen index, so we can jump left directly
        Map<Character, Integer> lastSeen = new HashMap<>();
        int left = 0;
        int maxLen = 0;

        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);

            if (lastSeen.containsKey(c) && lastSeen.get(c) >= left) {
                // WHY: ">= left" check is crucial — the duplicate might be before
                // our current window, in which case we should ignore it
                // INTERVIEW TIP: Forgetting this check is the #1 bug in interviews
                left = lastSeen.get(c) + 1;
            }

            lastSeen.put(c, right);
            maxLen = Math.max(maxLen, right - left + 1);
        }

        return maxLen;
    }

    public static void main(String[] args) {
        // Test 1: Normal case
        System.out.println("Test 1: " + lengthOfLongestSubstring("abcabcbb")); // Expected: 3

        // Test 2: All same chars
        System.out.println("Test 2: " + lengthOfLongestSubstring("bbbbb"));    // Expected: 1

        // Test 3: Mixed
        System.out.println("Test 3: " + lengthOfLongestSubstring("pwwkew"));   // Expected: 3

        // Test 4: Empty string
        System.out.println("Test 4: " + lengthOfLongestSubstring(""));         // Expected: 0

        // Test 5: All unique
        System.out.println("Test 5: " + lengthOfLongestSubstring("abcdef"));   // Expected: 6

        // Test 6: Single char
        System.out.println("Test 6: " + lengthOfLongestSubstring("a"));        // Expected: 1

        // Test 7: Space in string
        System.out.println("Test 7: " + lengthOfLongestSubstring("ab cd"));    // Expected: 5

        // Verify brute force matches
        System.out.println("Brute:  " + lengthOfLongestSubstringBrute("abcabcbb")); // Expected: 3
    }
}
