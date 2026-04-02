/*
 * PROBLEM: Meeting Rooms II (LeetCode #253) — Medium
 * Given an array of meeting time intervals, find the minimum number of
 * conference rooms required.
 *
 * BRUTE FORCE:
 *   For each meeting, check how many other meetings overlap with it.
 *   Track the maximum overlap count. Time: O(N^2).
 *
 * OPTIMAL APPROACH 1 — Min-Heap of End Times:
 *   1. Sort meetings by start time.
 *   2. Use a min-heap (priority queue) to track end times of ongoing meetings.
 *   3. For each meeting:
 *      - If the earliest ending meeting (heap top) ends before or when
 *        the current meeting starts → reuse that room (poll from heap).
 *      - Always add the current meeting's end time to the heap.
 *   4. Heap size at the end = minimum rooms needed.
 *
 *   Why min-heap?
 *   The heap always tells us the earliest available room. If the current
 *   meeting can't even use the earliest-ending room, it can't use any room.
 *
 *   Time:  O(N log N) — sort + N heap operations each O(log N)
 *   Space: O(N) — heap can hold all N meetings in worst case
 *
 * OPTIMAL APPROACH 2 — Sweep Line (Start/End Events):
 *   1. Separate all start times and end times into two sorted arrays.
 *   2. Use two pointers to process events in chronological order:
 *      - If start[i] < end[j]: a meeting starts → rooms++ → i++
 *      - Else: a meeting ends → rooms-- → j++
 *   3. Track the maximum rooms at any point.
 *
 *   Why it works:
 *   We're essentially "sweeping" a line across time. At each event,
 *   we know how many meetings are concurrently active. The max
 *   concurrency = min rooms needed.
 *
 *   Time:  O(N log N) — two sorts of size N
 *   Space: O(N) — for the two event arrays
 *
 * DRY RUN (Min-Heap):
 *   intervals = [[0,30], [5,10], [15,20]]
 *   sorted by start = [[0,30], [5,10], [15,20]]
 *
 *   Process [0,30]:  heap = []     → empty → add 30         → heap = [30]
 *   Process [5,10]:  heap = [30]   → 5 < 30 → can't reuse → add 10 → heap = [10,30]
 *   Process [15,20]: heap = [10,30] → 15 >= 10 → reuse! poll 10, add 20 → heap = [20,30]
 *
 *   Max heap size = 2 rooms ✓
 *
 * DRY RUN (Sweep Line):
 *   intervals = [[0,30], [5,10], [15,20]]
 *   starts = [0, 5, 15], ends = [10, 20, 30]
 *   i=0, j=0:
 *
 *   0 < 10 → start → rooms=1, i=1, max=1
 *   5 < 10 → start → rooms=2, i=2, max=2
 *   15 >= 10 → end → rooms=1, j=1
 *   15 < 20 → start → rooms=2, i=3, max=2
 *   (i exhausted) → done
 *
 *   Max = 2 rooms ✓
 *
 * EDGE CASES:
 *   - No meetings → 0 rooms
 *   - One meeting → 1 room
 *   - All meetings sequential → 1 room
 *   - All meetings overlap → N rooms
 *   - [1,5] and [5,10] → 1 room (meeting ends exactly when next starts)
 *
 * INTERVIEW TIPS:
 *   - Mention BOTH approaches — shows depth.
 *   - Min-heap is more intuitive ("tracking active rooms").
 *   - Sweep line is more elegant and generalizes to many problems.
 *   - For the heap approach: poll BEFORE offer — this is the "reuse" logic.
 *   - For sweep line: when start == end, process end first (room frees up
 *     before new one starts) → that's why we use < not <=.
 */

import java.util.*;

public class MeetingRoomsII {

    // ==================== APPROACH 1: Min-Heap ====================
    public static int minMeetingRooms(int[][] intervals) {
        if (intervals.length == 0) return 0;

        // WHY: Sort by start time so we process meetings chronologically
        Arrays.sort(intervals, (a, b) -> a[0] - b[0]);

        // WHY: Min-heap tracks end times of all rooms in use
        // The root = the room that becomes free earliest
        PriorityQueue<Integer> heap = new PriorityQueue<>();
        heap.offer(intervals[0][1]);

        for (int i = 1; i < intervals.length; i++) {
            // WHY: If current meeting starts after (or when) the earliest room
            // frees up, reuse that room by removing its end time
            // INTERVIEW TIP: >= means [1,5] and [5,10] share a room
            if (intervals[i][0] >= heap.peek()) {
                heap.poll();
            }
            // WHY: Always add current meeting's end time — either we reused a
            // room (replaced old end with new end) or allocated a new room
            heap.offer(intervals[i][1]);
        }

        // WHY: Heap size = number of rooms in use at peak concurrency
        return heap.size();
    }

    // ==================== APPROACH 2: Sweep Line ====================
    public static int minMeetingRoomsSweepLine(int[][] intervals) {
        if (intervals.length == 0) return 0;

        int n = intervals.length;
        int[] starts = new int[n];
        int[] ends = new int[n];

        // WHY: Decompose intervals into separate start and end events
        for (int i = 0; i < n; i++) {
            starts[i] = intervals[i][0];
            ends[i] = intervals[i][1];
        }

        // WHY: Sort events independently — we don't need to know which
        // start pairs with which end, only the chronological order
        Arrays.sort(starts);
        Arrays.sort(ends);

        int rooms = 0, maxRooms = 0;
        int i = 0, j = 0;

        // WHY: Process all start events; end events naturally follow
        while (i < n) {
            if (starts[i] < ends[j]) {
                // WHY: A meeting starts before any current meeting ends
                // → need an additional room
                rooms++;
                i++;
                // INTERVIEW TIP: Update max here — this is where rooms increase
                maxRooms = Math.max(maxRooms, rooms);
            } else {
                // WHY: A meeting ends before (or when) the next one starts
                // → a room is freed
                rooms--;
                j++;
            }
        }

        return maxRooms;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        System.out.println("=== Min-Heap Approach ===");

        // Test 1: Standard overlap
        int[][] t1 = {{0, 30}, {5, 10}, {15, 20}};
        System.out.println("Test 1: " + minMeetingRooms(t1));
        // 2

        // Test 2: No overlap — sequential meetings
        int[][] t2 = {{1, 5}, {5, 10}, {10, 15}};
        System.out.println("Test 2: " + minMeetingRooms(t2));
        // 1

        // Test 3: All overlap
        int[][] t3 = {{1, 10}, {2, 10}, {3, 10}};
        System.out.println("Test 3: " + minMeetingRooms(t3));
        // 3

        // Test 4: Single meeting
        int[][] t4 = {{1, 5}};
        System.out.println("Test 4: " + minMeetingRooms(t4));
        // 1

        // Test 5: Complex schedule
        int[][] t5 = {{1, 4}, {2, 5}, {7, 9}, {3, 6}};
        System.out.println("Test 5: " + minMeetingRooms(t5));
        // 3

        System.out.println("\n=== Sweep Line Approach ===");

        // Test 6: Same as Test 1
        int[][] t6 = {{0, 30}, {5, 10}, {15, 20}};
        System.out.println("Test 6: " + minMeetingRoomsSweepLine(t6));
        // 2

        // Test 7: Same as Test 3
        int[][] t7 = {{1, 10}, {2, 10}, {3, 10}};
        System.out.println("Test 7: " + minMeetingRoomsSweepLine(t7));
        // 3

        // Test 8: Sequential
        int[][] t8 = {{1, 2}, {3, 4}, {5, 6}};
        System.out.println("Test 8: " + minMeetingRoomsSweepLine(t8));
        // 1

        // Test 9: Empty
        int[][] t9 = {};
        System.out.println("Test 9: " + minMeetingRoomsSweepLine(t9));
        // 0
    }
}
