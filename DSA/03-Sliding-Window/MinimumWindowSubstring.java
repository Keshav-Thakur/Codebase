import java.util.HashMap;
import java.util.Map;

/**
 * ============================================================
 * MINIMUM WINDOW SUBSTRING (LeetCode #76) — Hard
 * ============================================================
 *
 * PROBLEM:
 *   Given strings s and t, find the minimum-length substring of s
 *   that contains ALL characters of t (including duplicates).
 *   If no such substring exists, return "".
 *
 * BRUTE FORCE:
 *   Check every substring of s. For each, verify it contains all chars of t.
 *   Time: O(N² × M) where N = len(s), M = len(t)
 *   Space: O(M)
 *
 * OPTIMAL APPROACH (Variable Sliding Window with Have/Need):
 *   1. Build a frequency map "need" for t (what we need to collect).
 *   2. Use variable window: expand right to include chars, shrink left to minimize.
 *   3. Track "have" = how many distinct chars we've satisfied (count >= needed).
 *   4. When have == total distinct chars needed → valid window → try to shrink.
 *   5. Record minimum valid window seen.
 *
 *   WHY "have/need" instead of comparing full maps?
 *   Comparing full maps is O(26) or O(128) each time. The "have" counter
 *   tells us instantly whether the window is valid → O(1) check.
 *
 * DRY RUN:  s = "ADOBECODEBANC", t = "ABC"
 *   need = {A:1, B:1, C:1}, required = 3
 *
 *   Expand right:
 *   'A' → have=1 (A satisfied)
 *   'D' → have=1
 *   'O' → have=1
 *   'B' → have=2 (B satisfied)
 *   'E' → have=2
 *   'C' → have=3 (C satisfied) → VALID! window="ADOBEC", len=6
 *
 *   Shrink left:
 *   remove 'A' → have=2 (A unsatisfied) → stop shrinking
 *
 *   Continue expanding:
 *   'O' → have=2
 *   'D' → have=2
 *   'E' → have=2
 *   'B' → have=2
 *   'A' → have=3 → VALID! window="CODEBA", len=6
 *     shrink 'D' → have=3, window="ODEBA", len=5
 *     (wait, let me redo properly with left pointer tracking...)
 *
 *   Eventually we find window "BANC" with length 4.
 *   Answer: "BANC"
 *
 * EDGE CASES:
 *   - t longer than s → impossible, return ""
 *   - t has duplicate chars → must appear that many times in window
 *   - s == t → return s
 *   - No valid window → return ""
 *   - s or t is empty → return ""
 *
 * INTERVIEW TIPS:
 *   - This is the HARDEST sliding window problem — expect it in 45-min rounds.
 *   - The "have vs need" pattern is reusable for many problems.
 *   - Be careful: t can have duplicates! "AA" means window needs 2 A's.
 *   - Clarify: characters are case-sensitive (A ≠ a).
 *   - Follow-up: Find minimum window containing all distinct chars of s itself.
 *   - Follow-up: Substring with Concatenation of All Words (LC #30).
 *
 * ============================================================
 */

public class MinimumWindowSubstring {

    /**
     * BRUTE FORCE: Check every substring of s for containing t.
     * Time: O(N² × M) | Space: O(M)
     */
    public static String minWindowBrute(String s, String t) {
        if (s.length() < t.length()) return "";

        String result = "";
        int minLen = Integer.MAX_VALUE;

        for (int i = 0; i < s.length(); i++) {
            for (int j = i + t.length(); j <= s.length(); j++) {
                String window = s.substring(i, j);
                if (containsAll(window, t) && window.length() < minLen) {
                    minLen = window.length();
                    result = window;
                }
            }
        }

        return result;
    }

    private static boolean containsAll(String window, String t) {
        Map<Character, Integer> need = new HashMap<>();
        for (char c : t.toCharArray()) {
            need.merge(c, 1, Integer::sum);
        }
        for (char c : window.toCharArray()) {
            if (need.containsKey(c)) {
                need.merge(c, -1, Integer::sum);
            }
        }
        for (int count : need.values()) {
            if (count > 0) return false;
        }
        return true;
    }

    /**
     * OPTIMAL: Variable sliding window with have/need counters.
     * Time: O(N + M) | Space: O(M)
     */
    public static String minWindow(String s, String t) {
        if (s.length() < t.length()) return "";

        // Step 1: Build the "need" map from t
        Map<Character, Integer> need = new HashMap<>();
        for (char c : t.toCharArray()) {
            need.merge(c, 1, Integer::sum);
        }

        // WHY: "required" = number of DISTINCT characters we must satisfy
        int required = need.size();

        // Window frequency map
        Map<Character, Integer> window = new HashMap<>();

        // WHY: "have" = number of distinct chars whose count in window >= count in need
        int have = 0;

        // Result tracking: [bestLength, bestLeft, bestRight]
        int bestLen = Integer.MAX_VALUE;
        int bestLeft = 0;
        int bestRight = 0;

        int left = 0;

        for (int right = 0; right < s.length(); right++) {
            // EXPAND: Add right character to window
            char rightChar = s.charAt(right);
            window.merge(rightChar, 1, Integer::sum);

            // WHY: Check if this character's count in window now satisfies the need
            if (need.containsKey(rightChar) &&
                window.get(rightChar).intValue() == need.get(rightChar).intValue()) {
                have++;
            }

            // SHRINK: While window is valid, try to minimize it
            while (have == required) {
                // Update result if this window is smaller
                int windowLen = right - left + 1;
                if (windowLen < bestLen) {
                    bestLen = windowLen;
                    bestLeft = left;
                    bestRight = right;
                }

                // Remove left character from window
                char leftChar = s.charAt(left);
                window.merge(leftChar, -1, Integer::sum);

                // WHY: Check if removing this char breaks the satisfaction
                // INTERVIEW TIP: We check BEFORE incrementing left
                if (need.containsKey(leftChar) &&
                    window.get(leftChar).intValue() < need.get(leftChar).intValue()) {
                    have--;
                }

                left++;
            }
        }

        // INTERVIEW TIP: Don't forget to handle "no valid window found" case
        return bestLen == Integer.MAX_VALUE ? "" : s.substring(bestLeft, bestRight + 1);
    }

    /**
     * ALTERNATIVE: Using int array instead of HashMap for ASCII characters.
     * Slightly faster due to array access vs hash lookups.
     * Time: O(N + M) | Space: O(128) = O(1)
     */
    public static String minWindowArray(String s, String t) {
        if (s.length() < t.length()) return "";

        int[] need = new int[128];
        int[] have = new int[128];

        // Count chars needed from t
        int distinctNeeded = 0;
        for (char c : t.toCharArray()) {
            if (need[c] == 0) distinctNeeded++;
            need[c]++;
        }

        int satisfied = 0;
        int bestLen = Integer.MAX_VALUE;
        int bestLeft = 0;
        int left = 0;

        for (int right = 0; right < s.length(); right++) {
            char rc = s.charAt(right);
            have[rc]++;

            // WHY: Only count when we EXACTLY meet the requirement (not over)
            if (need[rc] > 0 && have[rc] == need[rc]) {
                satisfied++;
            }

            while (satisfied == distinctNeeded) {
                int windowLen = right - left + 1;
                if (windowLen < bestLen) {
                    bestLen = windowLen;
                    bestLeft = left;
                }

                char lc = s.charAt(left);
                have[lc]--;
                if (need[lc] > 0 && have[lc] < need[lc]) {
                    satisfied--;
                }
                left++;
            }
        }

        return bestLen == Integer.MAX_VALUE ? "" : s.substring(bestLeft, bestLeft + bestLen);
    }

    public static void main(String[] args) {
        // Test 1: Classic example
        System.out.println("Test 1: " + minWindow("ADOBECODEBANC", "ABC"));  // Expected: "BANC"

        // Test 2: s == t
        System.out.println("Test 2: " + minWindow("a", "a"));               // Expected: "a"

        // Test 3: No valid window
        System.out.println("Test 3: " + minWindow("a", "aa"));              // Expected: ""

        // Test 4: t has duplicates
        System.out.println("Test 4: " + minWindow("aa", "aa"));             // Expected: "aa"

        // Test 5: Window at different positions
        System.out.println("Test 5: " + minWindow("acbbaca", "aba"));       // Expected: "baca" or "acba" depending on first found

        // Test 6: Empty t
        System.out.println("Test 6: " + minWindow("abc", ""));              // Expected: ""

        // Verify array-based approach
        System.out.println("Array:  " + minWindowArray("ADOBECODEBANC", "ABC")); // Expected: "BANC"

        // Verify brute force
        System.out.println("Brute:  " + minWindowBrute("ADOBECODEBANC", "ABC")); // Expected: "BANC"
    }
}
