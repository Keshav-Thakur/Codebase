/*
 * PROBLEM: Meeting Rooms (LeetCode #252) — Easy
 * Given an array of meeting time intervals where intervals[i] = [start_i, end_i],
 * determine if a person could attend all meetings.
 * Return true if no two meetings overlap, false otherwise.
 *
 * BRUTE FORCE:
 *   Compare every pair of intervals and check for overlap.
 *   Time: O(N^2). Works but unnecessary.
 *
 * OPTIMAL APPROACH — Sort by Start + Check Adjacent:
 *   1. Sort intervals by start time.
 *   2. For each consecutive pair, check if the current meeting starts
 *      before the previous meeting ends.
 *   3. If any overlap found → return false.
 *   4. If no overlaps → return true.
 *
 *   Why only check adjacent?
 *   After sorting by start, if interval[i] doesn't overlap with interval[i-1],
 *   it can't overlap with any interval before i-1 either (those end even earlier).
 *   So overlap can only happen between consecutive intervals.
 *
 *   Time:  O(N log N) — dominated by sort
 *   Space: O(1) — in-place sort (O(log N) for sort stack)
 *
 * DRY RUN:
 *   Example 1: intervals = [[0,30], [5,10], [15,20]]
 *   sorted = [[0,30], [5,10], [15,20]]
 *   Check: 5 < 30 → overlap! → return false ✓
 *
 *   Example 2: intervals = [[7,10], [2,4]]
 *   sorted = [[2,4], [7,10]]
 *   Check: 7 < 4? No → no overlap → return true ✓
 *
 * EDGE CASES:
 *   - Empty array or single meeting → true (can attend all)
 *   - Two meetings: [1,5] and [5,8] → depends on problem definition
 *     Usually [start, end) so 5 == 5 means no overlap → true
 *   - All meetings at same time → false
 *   - Meeting with zero duration [3,3] → doesn't block anything
 *
 * INTERVIEW TIPS:
 *   - This is the simplest interval problem — often asked as the "easy" warm-up.
 *   - Clarify: are intervals [start, end) or [start, end]?
 *     Typically [start, end) → touching is OK: [1,5] and [5,8] don't conflict.
 *   - Natural follow-up: "What if they do overlap? How many rooms needed?"
 *     → Meeting Rooms II.
 *   - Always mention: sorting is the key step. Without sorting,
 *     you'd need O(N^2) pairwise comparison.
 */

import java.util.*;

public class MeetingRooms {

    public static boolean canAttendMeetings(int[][] intervals) {
        if (intervals.length <= 1) return true;

        // WHY: Sorting by start time arranges meetings chronologically
        // so we only need to check consecutive pairs for overlap
        Arrays.sort(intervals, (a, b) -> a[0] - b[0]);

        for (int i = 1; i < intervals.length; i++) {
            // WHY: If current meeting starts before previous ends → overlap
            // INTERVIEW TIP: Using < (not <=) because [1,5] and [5,8] don't
            // conflict — the first meeting ends exactly when the second starts
            if (intervals[i][0] < intervals[i - 1][1]) {
                return false;
            }
        }

        // WHY: No overlap found between any consecutive pair → can attend all
        return true;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Overlap exists
        int[][] t1 = {{0, 30}, {5, 10}, {15, 20}};
        System.out.println("Test 1: " + canAttendMeetings(t1));
        // false — [0,30] overlaps with [5,10]

        // Test 2: No overlap
        int[][] t2 = {{7, 10}, {2, 4}};
        System.out.println("Test 2: " + canAttendMeetings(t2));
        // true

        // Test 3: Touching intervals (no overlap)
        int[][] t3 = {{1, 5}, {5, 10}, {10, 15}};
        System.out.println("Test 3: " + canAttendMeetings(t3));
        // true — touching boundaries are OK

        // Test 4: Single meeting
        int[][] t4 = {{1, 5}};
        System.out.println("Test 4: " + canAttendMeetings(t4));
        // true

        // Test 5: Empty input
        int[][] t5 = {};
        System.out.println("Test 5: " + canAttendMeetings(t5));
        // true

        // Test 6: All identical meetings
        int[][] t6 = {{1, 5}, {1, 5}, {1, 5}};
        System.out.println("Test 6: " + canAttendMeetings(t6));
        // false

        // Test 7: Nested meeting
        int[][] t7 = {{1, 10}, {3, 5}};
        System.out.println("Test 7: " + canAttendMeetings(t7));
        // false — [3,5] is inside [1,10]

        // Test 8: Many non-overlapping
        int[][] t8 = {{1, 2}, {3, 4}, {5, 6}, {7, 8}};
        System.out.println("Test 8: " + canAttendMeetings(t8));
        // true
    }
}
