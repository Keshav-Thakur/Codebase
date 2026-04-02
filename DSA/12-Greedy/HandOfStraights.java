/*
 * PROBLEM: Hand of Straights (LeetCode #846) — Medium
 * Alice has some cards in her hand. Given an integer array hand where hand[i]
 * is the value of the ith card, and an integer groupSize (W), return true if
 * she can rearrange the cards into groups of size W where each group consists
 * of W consecutive cards.
 *
 * Also known as: "Divide Array in Groups of Consecutive Numbers" (LeetCode #1296)
 *
 * BRUTE FORCE:
 *   Sort the array. Repeatedly find the smallest unused card, try to build a
 *   consecutive group of size W starting from it. Mark used cards.
 *   Time: O(N × W) — for each group, scan to find W consecutive cards
 *   Space: O(N)
 *
 * OPTIMAL APPROACH — TreeMap + Greedy:
 *   1. If N % W != 0 → impossible (can't divide evenly into groups of W).
 *   2. Use a TreeMap (sorted map) to count occurrences of each card.
 *   3. While the map is not empty:
 *      a. Get the smallest card (firstKey).
 *      b. Try to form a group [smallest, smallest+1, ..., smallest+W-1].
 *      c. For each card in the group, decrement count. If count reaches 0, remove.
 *      d. If any card is missing → return false.
 *
 *   WHY GREEDY WORKS:
 *   The smallest card MUST start some group (it can't be in the middle or end of
 *   a consecutive group since there's nothing smaller). So we greedily assign it
 *   to start a group.
 *
 *   Time: O(N log N) — N insertions/removals from TreeMap, each O(log N)
 *   Space: O(N) — TreeMap storage
 *
 * DRY RUN:
 *   hand = [1, 2, 3, 6, 2, 3, 4, 7, 8], groupSize = 3
 *   N=9, 9 % 3 == 0 ✓
 *   TreeMap: {1:1, 2:2, 3:2, 4:1, 6:1, 7:1, 8:1}
 *
 *   Group 1: smallest=1 → need [1,2,3]
 *     1:1→0(remove), 2:2→1, 3:2→1
 *     Map: {2:1, 3:1, 4:1, 6:1, 7:1, 8:1}
 *
 *   Group 2: smallest=2 → need [2,3,4]
 *     2:1→0(remove), 3:1→0(remove), 4:1→0(remove)
 *     Map: {6:1, 7:1, 8:1}
 *
 *   Group 3: smallest=6 → need [6,7,8]
 *     6:1→0(remove), 7:1→0(remove), 8:1→0(remove)
 *     Map: {} → empty → return true ✓
 *
 * EDGE CASES:
 *   - N % W != 0 → immediately false
 *   - W == 1 → always true (every card is its own group)
 *   - All same cards [3,3,3], W=1 → true;  W=3 → false (not consecutive)
 *   - Duplicate cards need multiple groups: [1,1,2,2,3,3], W=3 → true
 *   - Single card [5], W=1 → true
 *
 * INTERVIEW TIPS:
 *   - Start with the N % W check — easy win for edge cases.
 *   - Explain why smallest must start a group (greedy choice property).
 *   - TreeMap vs sorting: TreeMap handles duplicates naturally with counts.
 *   - Mention the alternative name (#1296) — same problem reworded.
 *   - Time is O(N log N) not O(N) because of TreeMap operations.
 */

import java.util.*;

public class HandOfStraights {

    public static boolean isNStraightHand(int[] hand, int groupSize) {
        // WHY: if cards don't divide evenly into groups, impossible
        if (hand.length % groupSize != 0) return false;

        // WHY: TreeMap keeps cards sorted, lets us always pick the smallest
        TreeMap<Integer, Integer> countMap = new TreeMap<>();
        for (int card : hand) {
            countMap.merge(card, 1, Integer::sum);
        }

        // WHY: process groups starting from the smallest available card
        while (!countMap.isEmpty()) {
            // WHY: smallest card must start a group — nothing smaller to precede it
            int first = countMap.firstKey();

            // INTERVIEW TIP: try to build consecutive group [first, first+1, ..., first+W-1]
            for (int i = first; i < first + groupSize; i++) {
                Integer count = countMap.get(i);

                // WHY: if card i doesn't exist, can't form a consecutive group
                if (count == null) return false;

                if (count == 1) {
                    // WHY: last occurrence — remove from map entirely
                    countMap.remove(i);
                } else {
                    countMap.put(i, count - 1);
                }
            }
        }

        return true;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case — can form groups
        int[] h1 = {1, 2, 3, 6, 2, 3, 4, 7, 8};
        System.out.println("[1,2,3,6,2,3,4,7,8] W=3: "
                + isNStraightHand(h1, 3));  // true → [1,2,3],[2,3,4],[6,7,8]

        // Test 2: Cannot form groups
        int[] h2 = {1, 2, 3, 4, 5};
        System.out.println("[1,2,3,4,5] W=4: "
                + isNStraightHand(h2, 4));  // false — 5 % 4 != 0

        // Test 3: Group size 1 — always works
        int[] h3 = {3, 1, 2};
        System.out.println("[3,1,2] W=1: "
                + isNStraightHand(h3, 1));  // true

        // Test 4: Same values, can't form consecutive
        int[] h4 = {1, 1, 1};
        System.out.println("[1,1,1] W=3: "
                + isNStraightHand(h4, 3));  // false — [1,1,1] not consecutive

        // Test 5: Duplicates forming multiple groups
        int[] h5 = {1, 1, 2, 2, 3, 3};
        System.out.println("[1,1,2,2,3,3] W=3: "
                + isNStraightHand(h5, 3));  // true → [1,2,3],[1,2,3]

        // Test 6: Single card
        int[] h6 = {5};
        System.out.println("[5] W=1: "
                + isNStraightHand(h6, 1));  // true

        // Test 7: Gap in sequence
        int[] h7 = {1, 2, 4, 5, 6, 7};
        System.out.println("[1,2,4,5,6,7] W=3: "
                + isNStraightHand(h7, 3));  // false — gap at 3
    }
}
