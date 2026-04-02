/*
 * PROBLEM: Insert Interval (LeetCode #57) — Medium
 * Given a sorted array of non-overlapping intervals and a new interval,
 * insert the new interval and merge if necessary.
 * Return the resulting array of non-overlapping intervals, still sorted.
 *
 * BRUTE FORCE:
 *   Add the new interval to the list, then run Merge Intervals (#56).
 *   Time: O(N log N) due to sorting.
 *   Works but doesn't exploit the fact that input is already sorted.
 *
 * OPTIMAL APPROACH — Three-Phase Linear Scan:
 *   Phase 1: Add all intervals that come entirely BEFORE newInterval
 *            (interval.end < newInterval.start)
 *   Phase 2: Merge all overlapping intervals with newInterval
 *            (interval.start <= newInterval.end)
 *            Update: newStart = min(newStart, interval.start)
 *                    newEnd   = max(newEnd,   interval.end)
 *   Phase 3: Add all intervals that come entirely AFTER newInterval
 *            (remaining intervals)
 *
 *   Time:  O(N) — single pass through the array
 *   Space: O(N) — for the output list
 *
 * DRY RUN:
 *   intervals = [[1,2], [3,5], [6,7], [8,10], [12,16]]
 *   newInterval = [4,8]
 *
 *   Phase 1: [1,2] → 2 < 4 → add [1,2]                    result: [[1,2]]
 *   Phase 2: [3,5] → 3 <= 8 → merge → new = [min(4,3), max(8,5)] = [3,8]
 *            [6,7] → 6 <= 8 → merge → new = [min(3,6), max(8,7)] = [3,8]
 *            [8,10] → 8 <= 8 → merge → new = [min(3,8), max(8,10)] = [3,10]
 *            Add merged [3,10]                              result: [[1,2],[3,10]]
 *   Phase 3: [12,16] → add                                 result: [[1,2],[3,10],[12,16]]
 *
 *   Result: [[1,2],[3,10],[12,16]] ✓
 *
 * EDGE CASES:
 *   - Empty intervals list → return [newInterval]
 *   - New interval before all → insert at beginning
 *   - New interval after all → append at end
 *   - New interval swallows all → single merged interval
 *   - No overlap with any → insert in sorted position
 *
 * INTERVIEW TIPS:
 *   - The three-phase approach is clean and easy to explain.
 *   - Key: Phase 2 condition is interval.start <= newInterval.end (not <).
 *   - This achieves O(N) because input is already sorted — no re-sorting needed.
 *   - Common mistake: forgetting to add the merged newInterval after Phase 2.
 */

import java.util.*;

public class InsertInterval {

    public static int[][] insert(int[][] intervals, int[] newInterval) {
        List<int[]> result = new ArrayList<>();
        int i = 0;
        int n = intervals.length;

        // PHASE 1: Add all intervals that end before newInterval starts
        // WHY: These intervals are entirely to the left — no overlap possible
        while (i < n && intervals[i][1] < newInterval[0]) {
            result.add(intervals[i]);
            i++;
        }

        // PHASE 2: Merge all overlapping intervals with newInterval
        // WHY: condition intervals[i][0] <= newInterval[1] catches all overlaps
        // since we already skipped non-overlapping intervals in Phase 1
        while (i < n && intervals[i][0] <= newInterval[1]) {
            // INTERVIEW TIP: Use min for start, max for end — handles all overlap cases
            newInterval[0] = Math.min(newInterval[0], intervals[i][0]);
            newInterval[1] = Math.max(newInterval[1], intervals[i][1]);
            i++;
        }
        // WHY: Add the fully merged interval after processing all overlaps
        result.add(newInterval);

        // PHASE 3: Add all remaining intervals (entirely after newInterval)
        while (i < n) {
            result.add(intervals[i]);
            i++;
        }

        return result.toArray(new int[0][]);
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard merge in the middle
        int[][] t1 = {{1, 2}, {3, 5}, {6, 7}, {8, 10}, {12, 16}};
        System.out.println("Test 1: " + Arrays.deepToString(insert(t1, new int[]{4, 8})));
        // [[1,2], [3,10], [12,16]]

        // Test 2: Merge two adjacent
        int[][] t2 = {{1, 3}, {6, 9}};
        System.out.println("Test 2: " + Arrays.deepToString(insert(t2, new int[]{2, 5})));
        // [[1,5], [6,9]]

        // Test 3: Insert at beginning
        int[][] t3 = {{3, 5}, {7, 9}};
        System.out.println("Test 3: " + Arrays.deepToString(insert(t3, new int[]{1, 2})));
        // [[1,2], [3,5], [7,9]]

        // Test 4: Insert at end
        int[][] t4 = {{1, 3}, {5, 7}};
        System.out.println("Test 4: " + Arrays.deepToString(insert(t4, new int[]{9, 11})));
        // [[1,3], [5,7], [9,11]]

        // Test 5: Swallow all intervals
        int[][] t5 = {{2, 4}, {5, 7}, {8, 10}};
        System.out.println("Test 5: " + Arrays.deepToString(insert(t5, new int[]{1, 12})));
        // [[1,12]]

        // Test 6: Empty intervals
        int[][] t6 = {};
        System.out.println("Test 6: " + Arrays.deepToString(insert(t6, new int[]{5, 7})));
        // [[5,7]]

        // Test 7: No overlap — insert in middle
        int[][] t7 = {{1, 2}, {5, 6}};
        System.out.println("Test 7: " + Arrays.deepToString(insert(t7, new int[]{3, 4})));
        // [[1,2], [3,4], [5,6]]
    }
}
