/**
 * ============================================================
 * GROUP ANAGRAMS (LeetCode #49) — Medium
 * ============================================================
 * PROBLEM:
 * Given an array of strings strs, group the anagrams together.
 * You can return the answer in any order. An anagram is a word
 * formed by rearranging the letters of another word.
 *
 * BRUTE FORCE:
 * For each string, compare with all others using isAnagram check.
 * Time: O(N² × K) where K is max string length | Space: O(N × K)
 *
 * OPTIMAL APPROACH:
 * 1. Two strings are anagrams if they produce the same sorted string.
 * 2. Use sorted string as HashMap key → group anagrams together.
 * 3. For each string: sort it, use as key, add original to that key's list.
 * 4. Return all values from the HashMap.
 *
 * ALTERNATIVE OPTIMAL (Frequency Key):
 * Instead of sorting, build a frequency count string as key.
 * e.g., "eat" → "#1#0#0#0#1#0#0#0#0#0#0#0#0#0#0#0#0#0#0#1#0#0#0#0#0#0"
 * Time: O(N × K) — avoids sorting each string
 *
 * DRY RUN: strs = ["eat","tea","tan","ate","nat","bat"]
 *   "eat" → sorted "aet" → map: {"aet": ["eat"]}
 *   "tea" → sorted "aet" → map: {"aet": ["eat","tea"]}
 *   "tan" → sorted "ant" → map: {"aet": ["eat","tea"], "ant": ["tan"]}
 *   "ate" → sorted "aet" → map: {"aet": ["eat","tea","ate"], "ant": ["tan"]}
 *   "nat" → sorted "ant" → map: {"aet": ["eat","tea","ate"], "ant": ["tan","nat"]}
 *   "bat" → sorted "abt" → map: {..., "abt": ["bat"]}
 *   Result: [["eat","tea","ate"], ["tan","nat"], ["bat"]] ✓
 *
 * EDGE CASES:
 * - Empty input array
 * - Array with single string
 * - All strings are anagrams of each other
 * - All strings are unique (no anagrams)
 * - Empty strings in the array (they're all anagrams of each other)
 *
 * INTERVIEW TIPS:
 * - Discuss both sorting key and frequency key approaches
 * - Sorting key: simpler to code, O(N × K log K)
 * - Frequency key: better time O(N × K), but more complex code
 * - Ask about character set: lowercase only? Unicode?
 * - Follow-up: Could you solve it if strings were very long? → Frequency key
 * ============================================================
 */

import java.util.*;

public class GroupAnagrams {

    /**
     * OPTIMAL: Sort each string as HashMap key
     * Time: O(N × K log K) where N = number of strings, K = max string length
     * Space: O(N × K) for the HashMap
     */
    public static List<List<String>> groupAnagramsSortKey(String[] strs) {
        // WHY: Map groups strings by their sorted form
        // All anagrams produce the same sorted string
        Map<String, List<String>> map = new HashMap<>();

        for (String s : strs) {
            char[] chars = s.toCharArray();
            Arrays.sort(chars);
            String key = new String(chars);

            // WHY: computeIfAbsent is cleaner than containsKey + put
            // INTERVIEW TIP: Know this Java API — it impresses interviewers
            map.computeIfAbsent(key, k -> new ArrayList<>()).add(s);
        }

        return new ArrayList<>(map.values());
    }

    /**
     * ALTERNATIVE OPTIMAL: Frequency count as key (avoids sorting)
     * Time: O(N × K) — better when K is large
     * Space: O(N × K)
     */
    public static List<List<String>> groupAnagramsFreqKey(String[] strs) {
        Map<String, List<String>> map = new HashMap<>();

        for (String s : strs) {
            // WHY: Build a frequency fingerprint instead of sorting
            int[] freq = new int[26];
            for (char c : s.toCharArray()) {
                freq[c - 'a']++;
            }

            // WHY: Convert frequency array to a string key
            // Using delimiter '#' to avoid ambiguity (e.g., "1#12" vs "11#2")
            StringBuilder keyBuilder = new StringBuilder();
            for (int count : freq) {
                keyBuilder.append('#').append(count);
            }
            String key = keyBuilder.toString();

            // INTERVIEW TIP: This approach is O(N×K) vs O(N×K log K) for sort
            // Better when strings are very long
            map.computeIfAbsent(key, k -> new ArrayList<>()).add(s);
        }

        return new ArrayList<>(map.values());
    }

    public static void main(String[] args) {
        // Test Case 1: Standard case
        String[] strs1 = {"eat", "tea", "tan", "ate", "nat", "bat"};
        System.out.println("Test 1 (Sort): " + groupAnagramsSortKey(strs1));
        // Expected: [["eat","tea","ate"], ["tan","nat"], ["bat"]] (order may vary)

        System.out.println("Test 1 (Freq): " + groupAnagramsFreqKey(strs1));
        // Expected: Same groups as above

        // Test Case 2: Empty string
        String[] strs2 = {""};
        System.out.println("Test 2: " + groupAnagramsSortKey(strs2));
        // Expected: [[""]]

        // Test Case 3: Single character
        String[] strs3 = {"a"};
        System.out.println("Test 3: " + groupAnagramsSortKey(strs3));
        // Expected: [["a"]]

        // Test Case 4: Multiple empty strings (they're anagrams!)
        String[] strs4 = {"", ""};
        System.out.println("Test 4: " + groupAnagramsSortKey(strs4));
        // Expected: [["", ""]]

        // Test Case 5: No anagrams
        String[] strs5 = {"abc", "def", "ghi"};
        System.out.println("Test 5: " + groupAnagramsSortKey(strs5));
        // Expected: [["abc"], ["def"], ["ghi"]]
    }
}
