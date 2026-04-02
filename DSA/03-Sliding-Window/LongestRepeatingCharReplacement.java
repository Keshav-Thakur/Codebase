/**
 * ============================================================
 * LONGEST REPEATING CHARACTER REPLACEMENT (LeetCode #424) — Medium
 * ============================================================
 *
 * PROBLEM:
 *   Given string s (uppercase only) and integer k, you can replace at most k
 *   characters. Return the length of the longest substring containing the
 *   same letter after performing at most k replacements.
 *
 * BRUTE FORCE:
 *   Try every substring. For each, find the most frequent char. If
 *   (substringLen - mostFreqCount) <= k, it's valid. Track max length.
 *   Time: O(N² × 26) ≈ O(N²) | Space: O(26)
 *
 * OPTIMAL APPROACH (Variable Sliding Window):
 *   Key Insight: A window is VALID if (windowLen - maxFreqInWindow) <= k.
 *     - maxFreqInWindow = count of the most frequent character in current window
 *     - (windowLen - maxFreq) = number of chars we'd need to replace
 *     - If that's ≤ k, we have enough replacements
 *
 *   1. Expand right pointer, increment freq[char].
 *   2. Track maxFreq = max frequency of any single char in window.
 *   3. If (windowLen - maxFreq) > k → window invalid → shrink from left.
 *   4. Update result = max(result, windowLen).
 *
 *   TRICK: We never decrease maxFreq when shrinking. WHY?
 *   Because we only care about the LONGEST valid window. If maxFreq was
 *   high enough to give us a long window before, we need an even higher
 *   maxFreq to beat it. A stale maxFreq never gives a WRONG answer —
 *   it just means we might not shrink when we could, keeping window
 *   size stable until we find something better.
 *
 * DRY RUN:  s = "AABABBA", k = 1
 *   right=0 'A': freq={A:1},       maxF=1, winLen=1, replace=0 ≤ 1 ✓  len=1
 *   right=1 'A': freq={A:2},       maxF=2, winLen=2, replace=0 ≤ 1 ✓  len=2
 *   right=2 'B': freq={A:2,B:1},   maxF=2, winLen=3, replace=1 ≤ 1 ✓  len=3
 *   right=3 'A': freq={A:3,B:1},   maxF=3, winLen=4, replace=1 ≤ 1 ✓  len=4
 *   right=4 'B': freq={A:3,B:2},   maxF=3, winLen=5, replace=2 > 1 ✗
 *       shrink: remove 'A', freq={A:2,B:2}, left=1, winLen=4, len=4
 *   right=5 'B': freq={A:2,B:3},   maxF=3, winLen=5, replace=2 > 1 ✗
 *       shrink: remove 'A', freq={A:1,B:3}, left=2, winLen=4, len=4
 *   right=6 'A': freq={A:2,B:3},   maxF=3, winLen=5, replace=2 > 1 ✗
 *       shrink: remove 'B', freq={A:2,B:2}, left=3, winLen=4, len=4
 *   Answer: 4  (e.g., "AABA" → replace B → "AAAA")
 *
 * EDGE CASES:
 *   - k >= length of string → answer is length (replace everything)
 *   - k = 0 → longest run of same character
 *   - String of length 1 → answer is 1
 *   - All same characters → answer is length
 *
 * INTERVIEW TIPS:
 *   - The "maxFreq never decreases" optimization is a common interview question.
 *     Be ready to explain WHY it's correct (won't produce false positives).
 *   - Alternative: you CAN properly update maxFreq, but it requires O(26) scan.
 *     Both are O(N) overall, but the trick version is more elegant.
 *   - Follow-up: What if the string has lowercase too? → Just use freq[128].
 *   - Variation: Max consecutive ones III (LC #1004) — same idea with binary array.
 *
 * ============================================================
 */

public class LongestRepeatingCharReplacement {

    /**
     * BRUTE FORCE: Check every substring.
     * Time: O(N² × 26) | Space: O(26)
     */
    public static int characterReplacementBrute(String s, int k) {
        int maxLen = 0;

        for (int i = 0; i < s.length(); i++) {
            int[] freq = new int[26];
            int maxFreq = 0;

            for (int j = i; j < s.length(); j++) {
                freq[s.charAt(j) - 'A']++;
                maxFreq = Math.max(maxFreq, freq[s.charAt(j) - 'A']);

                int windowLen = j - i + 1;
                // WHY: (windowLen - maxFreq) = number of replacements needed
                if (windowLen - maxFreq <= k) {
                    maxLen = Math.max(maxLen, windowLen);
                }
            }
        }

        return maxLen;
    }

    /**
     * OPTIMAL: Variable sliding window with frequency tracking.
     * Time: O(N) | Space: O(26) = O(1)
     */
    public static int characterReplacement(String s, int k) {
        int[] freq = new int[26];
        int left = 0;
        int maxFreq = 0; // WHY: Tracks the highest frequency of any single char in window
        int maxLen = 0;

        for (int right = 0; right < s.length(); right++) {
            // EXPAND: Add right char to frequency map
            freq[s.charAt(right) - 'A']++;
            maxFreq = Math.max(maxFreq, freq[s.charAt(right) - 'A']);

            int windowLen = right - left + 1;

            // INTERVIEW TIP: The condition is (windowLen - maxFreq) > k
            // This means "chars to replace" exceeds our budget
            if (windowLen - maxFreq > k) {
                // SHRINK: Remove left char and move left pointer
                freq[s.charAt(left) - 'A']--;
                left++;
                // WHY: We do NOT update maxFreq here. It's safe because:
                // We only care about windows LONGER than our current best.
                // A longer valid window requires a HIGHER maxFreq.
                // So a stale (too-high) maxFreq just keeps the window the same size
                // until a genuinely better maxFreq appears.
            }

            maxLen = Math.max(maxLen, right - left + 1);
        }

        return maxLen;
    }

    /**
     * ALTERNATIVE: Same idea but properly recomputes maxFreq (clearer but slightly more work).
     * Time: O(26N) = O(N) | Space: O(26)
     */
    public static int characterReplacementStrict(String s, int k) {
        int[] freq = new int[26];
        int left = 0;
        int maxLen = 0;

        for (int right = 0; right < s.length(); right++) {
            freq[s.charAt(right) - 'A']++;

            // Properly find maxFreq each time
            int maxFreq = 0;
            for (int f : freq) {
                maxFreq = Math.max(maxFreq, f);
            }

            int windowLen = right - left + 1;

            while (windowLen - maxFreq > k) {
                freq[s.charAt(left) - 'A']--;
                left++;
                windowLen--;
                // Recompute maxFreq after shrink
                maxFreq = 0;
                for (int f : freq) {
                    maxFreq = Math.max(maxFreq, f);
                }
            }

            maxLen = Math.max(maxLen, right - left + 1);
        }

        return maxLen;
    }

    public static void main(String[] args) {
        // Test 1: Basic
        System.out.println("Test 1: " + characterReplacement("ABAB", 2));     // Expected: 4

        // Test 2: Example from problem
        System.out.println("Test 2: " + characterReplacement("AABABBA", 1));   // Expected: 4

        // Test 3: k = 0 (longest same-char run)
        System.out.println("Test 3: " + characterReplacement("AABCCC", 0));    // Expected: 3

        // Test 4: k >= length
        System.out.println("Test 4: " + characterReplacement("ABCD", 4));      // Expected: 4

        // Test 5: All same
        System.out.println("Test 5: " + characterReplacement("AAAA", 2));      // Expected: 4

        // Test 6: Single char
        System.out.println("Test 6: " + characterReplacement("A", 0));         // Expected: 1

        // Verify brute force
        System.out.println("Brute:  " + characterReplacementBrute("AABABBA", 1)); // Expected: 4
    }
}
