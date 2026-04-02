/*
 * PROBLEM: Merge Intervals (LeetCode #56) — Medium
 * Given an array of intervals where intervals[i] = [start_i, end_i],
 * merge all overlapping intervals and return an array of the
 * non-overlapping intervals that cover all the intervals in the input.
 *
 * BRUTE FORCE:
 *   Compare every pair of intervals — if they overlap, merge them.
 *   Repeat until no more merges are possible.
 *   Time: O(N^2) or worse. Very messy to implement.
 *
 * OPTIMAL APPROACH — Sort by Start + Linear Merge:
 *   1. Sort intervals by start time.
 *   2. Initialize result with the first interval.
 *   3. For each subsequent interval:
 *      - If current.start <= last_merged.end → overlap → extend:
 *        last_merged.end = max(last_merged.end, current.end)
 *      - Else → no overlap → add current as a new merged interval.
 *
 *   Why sorting works:
 *   After sorting by start, if interval[i] doesn't overlap with the
 *   merged interval, then no future interval can overlap with it either,
 *   because all future intervals have start >= interval[i].start.
 *
 *   Time:  O(N log N) — dominated by sort
 *   Space: O(N) — for the output list (O(log N) for sort itself)
 *
 * DRY RUN:
 *   intervals = [[1,3], [2,6], [8,10], [15,18]]
 *   sorted    = [[1,3], [2,6], [8,10], [15,18]] (already sorted)
 *
 *   merged = [[1,3]]
 *   Process [2,6]: 2 <= 3 → overlap → end = max(3,6) = 6 → merged = [[1,6]]
 *   Process [8,10]: 8 > 6 → no overlap → merged = [[1,6], [8,10]]
 *   Process [15,18]: 15 > 10 → no overlap → merged = [[1,6], [8,10], [15,18]]
 *
 *   Result: [[1,6], [8,10], [15,18]] ✓
 *
 * EDGE CASES:
 *   - Single interval → return as-is
 *   - All intervals overlap → one merged interval
 *   - No overlaps → return sorted input
 *   - Nested intervals: [1,10], [2,5] → [1,10] (inner is absorbed)
 *   - Adjacent: [1,2], [2,3] → [1,3] (touching = overlapping per problem)
 *
 * INTERVIEW TIPS:
 *   - This is THE foundational interval problem — master it first.
 *   - Always clarify: are intervals [inclusive, inclusive]? (Yes for this problem.)
 *   - The key insight: sorting reduces 2D overlap checks to a 1D linear scan.
 *   - Use max(end, current.end), NOT just current.end — handles nested intervals.
 */

import java.util.*;

public class MergeIntervals {

    public static int[][] merge(int[][] intervals) {
        // WHY: Sorting by start ensures we process intervals left-to-right,
        // so overlaps can only occur with the most recent merged interval
        Arrays.sort(intervals, (a, b) -> a[0] - b[0]);

        List<int[]> merged = new ArrayList<>();
        merged.add(intervals[0]);

        for (int i = 1; i < intervals.length; i++) {
            int[] last = merged.get(merged.size() - 1);
            int[] curr = intervals[i];

            if (curr[0] <= last[1]) {
                // WHY: Use max — handles nested case like [1,10] and [2,5]
                // where current.end (5) is actually smaller than last.end (10)
                last[1] = Math.max(last[1], curr[1]);
            } else {
                // INTERVIEW TIP: No overlap means a new group starts here.
                // Because array is sorted, no future interval can merge with 'last'.
                merged.add(curr);
            }
        }

        // WHY: toArray(new int[0][]) lets Java infer the correct array size
        return merged.toArray(new int[0][]);
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard merging
        int[][] t1 = {{1, 3}, {2, 6}, {8, 10}, {15, 18}};
        System.out.println("Test 1: " + Arrays.deepToString(merge(t1)));
        // [[1,6], [8,10], [15,18]]

        // Test 2: All overlapping
        int[][] t2 = {{1, 4}, {2, 5}, {3, 6}};
        System.out.println("Test 2: " + Arrays.deepToString(merge(t2)));
        // [[1,6]]

        // Test 3: No overlapping
        int[][] t3 = {{1, 2}, {4, 5}, {7, 8}};
        System.out.println("Test 3: " + Arrays.deepToString(merge(t3)));
        // [[1,2], [4,5], [7,8]]

        // Test 4: Nested interval
        int[][] t4 = {{1, 10}, {2, 5}, {3, 7}};
        System.out.println("Test 4: " + Arrays.deepToString(merge(t4)));
        // [[1,10]]

        // Test 5: Adjacent (touching)
        int[][] t5 = {{1, 2}, {2, 3}, {3, 4}};
        System.out.println("Test 5: " + Arrays.deepToString(merge(t5)));
        // [[1,4]]

        // Test 6: Single interval
        int[][] t6 = {{5, 7}};
        System.out.println("Test 6: " + Arrays.deepToString(merge(t6)));
        // [[5,7]]

        // Test 7: Unsorted input
        int[][] t7 = {{8, 10}, {1, 3}, {2, 6}, {15, 18}};
        System.out.println("Test 7: " + Arrays.deepToString(merge(t7)));
        // [[1,6], [8,10], [15,18]]
    }
}
