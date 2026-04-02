/**
 * ============================================================
 * VALID ANAGRAM (LeetCode #242) — Easy
 * ============================================================
 * PROBLEM:
 * Given two strings s and t, return true if t is an anagram of s,
 * and false otherwise. An anagram uses the exact same characters
 * with the exact same frequencies, just rearranged.
 *
 * BRUTE FORCE:
 * Sort both strings and compare. If sorted versions are equal → anagram.
 * Time: O(N log N) | Space: O(N) for the sorted copies
 *
 * OPTIMAL APPROACH:
 * 1. If lengths differ → not an anagram (quick check).
 * 2. Create a frequency array of size 26 (for lowercase a-z).
 * 3. Increment count for each char in s, decrement for each char in t.
 * 4. If all counts are 0 → anagram. Any non-zero → not an anagram.
 *
 * DRY RUN: s = "anagram", t = "nagaram"
 *   After processing s: a=3, n=1, g=1, r=1, m=1
 *   After processing t: a=3-3=0, n=1-1=0, g=1-1=0, r=1-1=0, m=1-1=0
 *   All zeros → return true ✓
 *
 * EDGE CASES:
 * - Different lengths → false immediately
 * - Empty strings → true (both empty is valid anagram)
 * - Single character strings
 * - Strings with all same characters (e.g., "aaa" and "aaa")
 * - Unicode characters (follow-up question)
 *
 * INTERVIEW TIPS:
 * - Ask: Are inputs always lowercase English letters? (Determines array vs HashMap)
 * - If Unicode → use HashMap instead of int[26]
 * - Follow-up: Group Anagrams (#49) uses this as a building block
 * - Follow-up: What if inputs can contain Unicode? → HashMap<Character, Integer>
 * - Variation: Check if one string is a permutation of another (same problem)
 * ============================================================
 */

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class ValidAnagram {

    /**
     * BRUTE FORCE: Sort both strings and compare
     * Time: O(N log N) | Space: O(N) for char arrays
     */
    public static boolean isAnagramSort(String s, String t) {
        if (s.length() != t.length()) return false;

        char[] sArr = s.toCharArray();
        char[] tArr = t.toCharArray();
        Arrays.sort(sArr);
        Arrays.sort(tArr);

        // WHY: Arrays.equals compares element by element
        return Arrays.equals(sArr, tArr);
    }

    /**
     * OPTIMAL: Frequency counting with int[26]
     * Time: O(N) | Space: O(1) — fixed size array of 26
     */
    public static boolean isAnagramOptimal(String s, String t) {
        // WHY: Quick length check avoids unnecessary work
        if (s.length() != t.length()) return false;

        // WHY: int[26] instead of HashMap because we know it's lowercase a-z
        // This is faster due to no hashing overhead and better cache locality
        int[] freq = new int[26];

        for (int i = 0; i < s.length(); i++) {
            // INTERVIEW TIP: Single pass — increment for s, decrement for t
            freq[s.charAt(i) - 'a']++;
            freq[t.charAt(i) - 'a']--;
        }

        // WHY: If all frequencies are 0, every char in s has a match in t
        for (int count : freq) {
            if (count != 0) return false;
        }
        return true;
    }

    /**
     * UNICODE-SAFE: HashMap approach for any character set
     * Time: O(N) | Space: O(N)
     */
    public static boolean isAnagramUnicode(String s, String t) {
        if (s.length() != t.length()) return false;

        // WHY: HashMap handles any character, not just a-z
        Map<Character, Integer> freq = new HashMap<>();

        for (char c : s.toCharArray()) {
            freq.put(c, freq.getOrDefault(c, 0) + 1);
        }

        for (char c : t.toCharArray()) {
            freq.put(c, freq.getOrDefault(c, 0) - 1);
            // INTERVIEW TIP: Early exit if count goes negative
            // means t has a char that s doesn't have (or too many of it)
            if (freq.get(c) < 0) return false;
        }

        return true;
        // WHY: No need to check all values are 0 — same length + no negatives
        // guarantees all counts are exactly 0
    }

    public static void main(String[] args) {
        // Test Case 1: Valid anagram
        System.out.println("Test 1: " + isAnagramOptimal("anagram", "nagaram"));
        // Expected: true

        // Test Case 2: Not an anagram
        System.out.println("Test 2: " + isAnagramOptimal("rat", "car"));
        // Expected: false

        // Test Case 3: Different lengths
        System.out.println("Test 3: " + isAnagramOptimal("ab", "a"));
        // Expected: false

        // Test Case 4: Empty strings
        System.out.println("Test 4: " + isAnagramOptimal("", ""));
        // Expected: true

        // Test Case 5: Single characters
        System.out.println("Test 5: " + isAnagramOptimal("a", "a"));
        // Expected: true

        // Test Case 6: Same chars, different frequencies
        System.out.println("Test 6: " + isAnagramOptimal("aacc", "ccac"));
        // Expected: false

        // Verify sort approach
        System.out.println("Sort:  " + isAnagramSort("anagram", "nagaram"));
        // Expected: true
    }
}
