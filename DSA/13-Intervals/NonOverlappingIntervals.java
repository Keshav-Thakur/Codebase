/*
 * PROBLEM: Non-Overlapping Intervals (LeetCode #435) — Medium
 * Given an array of intervals, return the minimum number of intervals
 * you need to remove to make the rest non-overlapping.
 *
 * BRUTE FORCE:
 *   Try all 2^N subsets, find the largest non-overlapping subset.
 *   Removals = N - largest_subset. Time: O(2^N). Infeasible.
 *
 * OPTIMAL APPROACH — Sort by End Time (Greedy):
 *   Key insight: Min removals = N - max non-overlapping intervals.
 *   So the problem reduces to: find the MAX number of non-overlapping intervals.
 *
 *   This is the classic "Activity Selection" greedy problem:
 *   1. Sort intervals by END time.
 *   2. Keep track of the end time of the last kept interval.
 *   3. For each interval:
 *      - If its start >= last end → no overlap → keep it, update end.
 *      - Else → overlap → skip it (count as removal).
 *
 *   WHY sort by end time?
 *   Choosing the interval that ends earliest leaves maximum room for
 *   future intervals. This is the greedy choice that leads to the
 *   globally optimal solution.
 *
 *   Time:  O(N log N) — dominated by sort
 *   Space: O(1) — only tracking count and end (O(log N) for sort)
 *
 * DRY RUN:
 *   intervals = [[1,2], [2,3], [3,4], [1,3]]
 *   sorted by end = [[1,2], [2,3], [1,3], [3,4]]
 *
 *   end = -∞, count = 0 (non-overlapping count)
 *   [1,2]: 1 >= -∞ → keep → end = 2, count = 1
 *   [2,3]: 2 >= 2  → keep → end = 3, count = 2
 *   [1,3]: 1 < 3   → overlap → SKIP (this is the one we remove)
 *   [3,4]: 3 >= 3  → keep → end = 4, count = 3
 *
 *   Non-overlapping = 3, removals = 4 - 3 = 1 ✓
 *
 * EDGE CASES:
 *   - Already non-overlapping → 0 removals
 *   - All intervals identical → remove N-1
 *   - One interval → 0 removals
 *   - All intervals overlap with each other → remove N-1
 *   - Touching intervals [1,2],[2,3] → NOT overlapping (start == end is OK)
 *
 * INTERVIEW TIPS:
 *   - Mention "Activity Selection Problem" — shows you know the classic.
 *   - MUST sort by END time, not start. Sorting by start doesn't give the
 *     greedy property. Example: [[1,100],[2,3],[3,4]] — by start you'd pick
 *     [1,100] first and miss [2,3],[3,4].
 *   - Reframe the problem: "min removals" = "N minus max kept."
 *   - Clarify: does [1,2] and [2,3] overlap? Usually no (start == end is OK).
 */

import java.util.*;

public class NonOverlappingIntervals {

    public static int eraseOverlapIntervals(int[][] intervals) {
        if (intervals.length <= 1) return 0;

        // WHY: Sort by END time — greedy: keep intervals that finish earliest
        // to leave maximum room for future intervals
        Arrays.sort(intervals, (a, b) -> a[1] - b[1]);

        int nonOverlapping = 1;
        // WHY: Track the end of the last kept interval
        int end = intervals[0][1];

        for (int i = 1; i < intervals.length; i++) {
            // WHY: start >= end means no overlap → safe to keep this interval
            // INTERVIEW TIP: >= not > because touching intervals are NOT overlapping
            if (intervals[i][0] >= end) {
                nonOverlapping++;
                end = intervals[i][1];
            }
            // WHY: If overlapping, we skip (greedily remove) the current interval
            // because the one we kept ends earlier (sorted by end), giving more room
        }

        // WHY: min removals = total - max non-overlapping
        return intervals.length - nonOverlapping;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[][] t1 = {{1, 2}, {2, 3}, {3, 4}, {1, 3}};
        System.out.println("Test 1: " + eraseOverlapIntervals(t1));
        // 1 (remove [1,3])

        // Test 2: All overlapping
        int[][] t2 = {{1, 2}, {1, 2}, {1, 2}};
        System.out.println("Test 2: " + eraseOverlapIntervals(t2));
        // 2

        // Test 3: No overlaps
        int[][] t3 = {{1, 2}, {3, 4}, {5, 6}};
        System.out.println("Test 3: " + eraseOverlapIntervals(t3));
        // 0

        // Test 4: One interval
        int[][] t4 = {{1, 5}};
        System.out.println("Test 4: " + eraseOverlapIntervals(t4));
        // 0

        // Test 5: Chain touching
        int[][] t5 = {{1, 2}, {2, 3}, {3, 4}};
        System.out.println("Test 5: " + eraseOverlapIntervals(t5));
        // 0 (touching is not overlapping)

        // Test 6: Tricky — sorting by start would fail
        int[][] t6 = {{1, 100}, {2, 3}, {3, 4}, {4, 5}};
        System.out.println("Test 6: " + eraseOverlapIntervals(t6));
        // 1 (remove [1,100], keep the three short ones)

        // Test 7: Multiple overlaps at same region
        int[][] t7 = {{0, 2}, {1, 3}, {2, 4}, {3, 5}, {4, 6}};
        System.out.println("Test 7: " + eraseOverlapIntervals(t7));
        // 2
    }
}
