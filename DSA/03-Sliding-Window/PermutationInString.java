/**
 * ============================================================
 * PERMUTATION IN STRING (LeetCode #567) — Medium
 * ============================================================
 *
 * PROBLEM:
 *   Given two strings s1 and s2, return true if s2 contains a
 *   permutation of s1 as a contiguous substring.
 *   In other words: does any anagram of s1 appear in s2?
 *
 * BRUTE FORCE:
 *   Generate all permutations of s1 (N! of them).
 *   Check if any permutation is a substring of s2.
 *   Time: O(N! × M) where N = len(s1), M = len(s2) — way too slow
 *   Space: O(N!)
 *
 * BETTER BRUTE FORCE:
 *   For each window of size len(s1) in s2, sort the window and compare
 *   with sorted s1.
 *   Time: O(M × N log N) | Space: O(N)
 *
 * OPTIMAL APPROACH (Fixed-Size Sliding Window + Frequency Match):
 *   Key Insight: Two strings are permutations iff they have the same
 *   character frequencies.
 *
 *   1. Build freq array for s1.
 *   2. Slide a window of size len(s1) over s2.
 *   3. Maintain freq array for the current window.
 *   4. At each position, compare the two freq arrays.
 *   5. If they match → return true.
 *
 *   Optimization: Instead of comparing full arrays each time,
 *   track a "matches" count — how many of the 26 freq slots currently match.
 *   When matches == 26, we found a permutation.
 *
 * DRY RUN:  s1 = "ab", s2 = "eidbaooo"
 *   s1Freq = {a:1, b:1}
 *   Window of size 2 sliding over s2:
 *     "ei" → freq={e:1,i:1}  → no match
 *     "id" → freq={i:1,d:1}  → no match
 *     "db" → freq={d:1,b:1}  → no match
 *     "ba" → freq={b:1,a:1}  → MATCH! ✓ return true
 *   Answer: true
 *
 * EDGE CASES:
 *   - s1 longer than s2 → impossible, return false
 *   - s1 equals s2 → return true
 *   - s1 is single char → just check if char exists in s2
 *   - s2 is empty → false (unless s1 also empty)
 *
 * INTERVIEW TIPS:
 *   - This is the classic FIXED-SIZE sliding window problem.
 *   - The "matches counter" optimization is impressive in interviews.
 *   - Variation: Find All Anagrams in a String (LC #438) — same logic,
 *     but collect ALL starting indices instead of returning at first match.
 *   - Don't generate permutations! Interviewers want the freq approach.
 *   - Time: O(26 + M) ≈ O(M), Space: O(26) = O(1) for the freq arrays.
 *
 * ============================================================
 */

public class PermutationInString {

    /**
     * BRUTE FORCE: Sort each window and compare with sorted s1.
     * Time: O(M × N log N) | Space: O(N)
     */
    public static boolean checkInclusionBrute(String s1, String s2) {
        if (s1.length() > s2.length()) return false;

        char[] s1Sorted = s1.toCharArray();
        java.util.Arrays.sort(s1Sorted);

        for (int i = 0; i <= s2.length() - s1.length(); i++) {
            // WHY: Extract each window of size s1.length(), sort it, compare
            char[] window = s2.substring(i, i + s1.length()).toCharArray();
            java.util.Arrays.sort(window);

            if (java.util.Arrays.equals(s1Sorted, window)) {
                return true;
            }
        }

        return false;
    }

    /**
     * OPTIMAL: Fixed sliding window with freq array comparison.
     * Time: O(26 × M) | Space: O(26)
     */
    public static boolean checkInclusionFreq(String s1, String s2) {
        if (s1.length() > s2.length()) return false;

        int[] s1Freq = new int[26];
        int[] windowFreq = new int[26];

        // Build freq for s1 and first window
        for (int i = 0; i < s1.length(); i++) {
            s1Freq[s1.charAt(i) - 'a']++;
            windowFreq[s2.charAt(i) - 'a']++;
        }

        // Check first window
        if (java.util.Arrays.equals(s1Freq, windowFreq)) return true;

        // Slide the window
        for (int i = s1.length(); i < s2.length(); i++) {
            // EXPAND: Add new right character
            windowFreq[s2.charAt(i) - 'a']++;
            // SHRINK: Remove old left character
            // WHY: Window is fixed size, so we remove the char that just left
            windowFreq[s2.charAt(i - s1.length()) - 'a']--;

            if (java.util.Arrays.equals(s1Freq, windowFreq)) return true;
        }

        return false;
    }

    /**
     * OPTIMAL + OPTIMIZED: Track "matches" counter to avoid comparing arrays.
     * Time: O(M) | Space: O(26) = O(1)
     */
    public static boolean checkInclusion(String s1, String s2) {
        if (s1.length() > s2.length()) return false;

        int[] s1Freq = new int[26];
        int[] s2Freq = new int[26];

        for (int i = 0; i < s1.length(); i++) {
            s1Freq[s1.charAt(i) - 'a']++;
            s2Freq[s2.charAt(i) - 'a']++;
        }

        // WHY: matches = number of character slots (out of 26) where frequencies match
        int matches = 0;
        for (int i = 0; i < 26; i++) {
            if (s1Freq[i] == s2Freq[i]) matches++;
        }

        // INTERVIEW TIP: When matches == 26, ALL character frequencies match → permutation found
        if (matches == 26) return true;

        int windowSize = s1.length();
        for (int i = windowSize; i < s2.length(); i++) {
            int rightChar = s2.charAt(i) - 'a';
            int leftChar = s2.charAt(i - windowSize) - 'a';

            // Add right character
            s2Freq[rightChar]++;
            if (s2Freq[rightChar] == s1Freq[rightChar]) {
                // WHY: This slot just became matching
                matches++;
            } else if (s2Freq[rightChar] == s1Freq[rightChar] + 1) {
                // WHY: This slot was matching before adding, now it's off by 1
                matches--;
            }

            // Remove left character
            s2Freq[leftChar]--;
            if (s2Freq[leftChar] == s1Freq[leftChar]) {
                matches++;
            } else if (s2Freq[leftChar] == s1Freq[leftChar] - 1) {
                // WHY: Was matching before removal, now off by 1
                matches--;
            }

            if (matches == 26) return true;
        }

        return false;
    }

    public static void main(String[] args) {
        // Test 1: Permutation exists
        System.out.println("Test 1: " + checkInclusion("ab", "eidbaooo"));    // Expected: true

        // Test 2: No permutation
        System.out.println("Test 2: " + checkInclusion("ab", "eidboaoo"));    // Expected: false

        // Test 3: s1 == s2
        System.out.println("Test 3: " + checkInclusion("abc", "abc"));        // Expected: true

        // Test 4: s1 longer than s2
        System.out.println("Test 4: " + checkInclusion("abcdef", "abc"));     // Expected: false

        // Test 5: Single character
        System.out.println("Test 5: " + checkInclusion("a", "a"));            // Expected: true

        // Test 6: Permutation at the end
        System.out.println("Test 6: " + checkInclusion("adc", "dcda"));       // Expected: true

        // Verify brute force
        System.out.println("Brute:  " + checkInclusionBrute("ab", "eidbaooo")); // Expected: true
    }
}
