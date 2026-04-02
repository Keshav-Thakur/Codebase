/*
 * PROBLEM: Partition Labels (LeetCode #763) — Medium
 * Given a string s, partition it into as many parts as possible so that each letter
 * appears in at most one part. Return a list of the sizes of these parts.
 *
 * Concatenating all parts in order should give back the original string.
 *
 * BRUTE FORCE:
 *   Try every possible partition point. For each partition, check if any character
 *   appears in more than one partition. Exponential number of partitions to try.
 *   Time: O(2^N × N) — 2^(N-1) partition combinations, each checked in O(N)
 *
 * OPTIMAL APPROACH — Greedy (Last Occurrence + Expand Partition):
 *   1. Precompute the last occurrence index of each character.
 *   2. Scan left to right, maintaining a partition end boundary:
 *      - For each char, expand 'end' to max(end, lastOccurrence[char])
 *      - When i == end → current partition is complete (all characters within
 *        this range have their last occurrence inside it)
 *      - Record partition size, start a new partition
 *
 *   WHY GREEDY WORKS:
 *   When we encounter character c at index i, the partition MUST extend at least
 *   to lastOccurrence[c] to contain all of c. This only grows the partition end,
 *   and when i catches up to end, no character in [start..end] appears later.
 *
 *   Time: O(N) — two passes (one for last occurrence, one for partitioning)
 *   Space: O(1) — fixed 26-element array
 *
 * DRY RUN:
 *   s = "ababcbacadefegdehijhklij"
 *
 *   Last occurrence:
 *   a→8, b→5, c→7, d→14, e→15, f→11, g→13, h→19, i→22, j→23, k→20, l→21
 *
 *   Scan:
 *   i=0 'a': end = max(0, 8) = 8
 *   i=1 'b': end = max(8, 5) = 8
 *   i=2 'a': end = max(8, 8) = 8
 *   i=3 'b': end = max(8, 5) = 8
 *   i=4 'c': end = max(8, 7) = 8
 *   i=5 'b': end = max(8, 5) = 8
 *   i=6 'a': end = max(8, 8) = 8
 *   i=7 'c': end = max(8, 7) = 8
 *   i=8 'a': end = max(8, 8) = 8  → i == end! partition [0..8] size = 9
 *
 *   i=9  'd': end = max(9, 14) = 14
 *   i=10 'e': end = max(14, 15) = 15
 *   i=11 'f': end = max(15, 11) = 15
 *   i=12 'e': end = max(15, 15) = 15
 *   i=13 'g': end = max(15, 13) = 15
 *   i=14 'd': end = max(15, 14) = 15
 *   i=15 'e': end = max(15, 15) = 15 → i == end! partition [9..15] size = 7
 *
 *   i=16 'h': end = max(16, 19) = 19
 *   i=17 'i': end = max(19, 22) = 22
 *   i=18 'j': end = max(22, 23) = 23
 *   i=19 'h': end = max(23, 19) = 23
 *   i=20 'k': end = max(23, 20) = 23
 *   i=21 'l': end = max(23, 21) = 23
 *   i=22 'i': end = max(23, 22) = 23
 *   i=23 'j': end = max(23, 23) = 23 → i == end! partition [16..23] size = 8
 *
 *   Result: [9, 7, 8] ✓
 *
 * EDGE CASES:
 *   - Single character "a" → [1]
 *   - All same characters "aaaa" → [4] (one partition)
 *   - All unique characters "abcd" → [1, 1, 1, 1] (each char is its own partition)
 *   - Two characters interleaved "aba" → [3] (a forces one big partition)
 *
 * INTERVIEW TIPS:
 *   - The "record last occurrence" prepass is the key insight — mention it first.
 *   - Explain the invariant: "when i == end, ALL characters in the current window
 *     have their last occurrence within it, so it's safe to cut here."
 *   - This is a greedy merge/expand pattern — similar to merge intervals.
 *   - Time O(N) and space O(1) since alphabet is fixed at 26.
 */

import java.util.*;

public class PartitionLabels {

    public static List<Integer> partitionLabels(String s) {
        // WHY: precompute last occurrence so we know each char's boundary
        int[] lastIndex = new int[26];
        for (int i = 0; i < s.length(); i++) {
            lastIndex[s.charAt(i) - 'a'] = i;
        }

        List<Integer> result = new ArrayList<>();
        int start = 0;  // WHY: start of current partition
        int end = 0;     // WHY: farthest point current partition must extend to

        for (int i = 0; i < s.length(); i++) {
            // WHY: current char's last occurrence might push the partition end further
            end = Math.max(end, lastIndex[s.charAt(i) - 'a']);

            // WHY: when i catches up to end, every char in [start..end] has its
            // last occurrence within this range → safe to partition here
            if (i == end) {
                // INTERVIEW TIP: partition size = end - start + 1
                result.add(end - start + 1);
                start = i + 1;
            }
        }

        return result;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        System.out.println("\"ababcbacadefegdehijhklij\": "
                + partitionLabels("ababcbacadefegdehijhklij"));
        // [9, 7, 8]

        // Test 2: Smaller partitions
        System.out.println("\"eccbbbbdec\": "
                + partitionLabels("eccbbbbdec"));
        // [10] — e and c interleave everything

        // Test 3: All unique characters
        System.out.println("\"abcdef\": "
                + partitionLabels("abcdef"));
        // [1, 1, 1, 1, 1, 1]

        // Test 4: Single character
        System.out.println("\"a\": "
                + partitionLabels("a"));
        // [1]

        // Test 5: All same characters
        System.out.println("\"aaaa\": "
                + partitionLabels("aaaa"));
        // [4]

        // Test 6: Two groups
        System.out.println("\"aabbcc\": "
                + partitionLabels("aabbcc"));
        // [2, 2, 2]

        // Test 7: Interleaving forces merge
        System.out.println("\"abacdc\": "
                + partitionLabels("abacdc"));
        // [4, 2] — 'a' at index 0 and 2 forces [0..2], 'b' at 1 fits inside
    }
}
