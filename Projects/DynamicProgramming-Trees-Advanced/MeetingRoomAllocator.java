import java.util.*;

/**
 * ============================================================
 * MEETING ROOM ALLOCATOR — Greedy + Heap
 * ============================================================
 *
 * CONCEPT: Allocate minimum meeting rooms such that no two
 * overlapping meetings share a room. LeetCode 252/253.
 *
 * VARIANTS:
 * ┌──────────────────────┬──────┬──────────────────────────────┐
 * │ Problem              │ LC # │ Approach                     │
 * ├──────────────────────┼──────┼──────────────────────────────┤
 * │ Can attend all?      │ 252  │ Sort, check overlap          │
 * │ Min rooms needed     │ 253  │ Min-heap of end times        │
 * │ Room assignment      │ —    │ Min-heap with room tracking  │
 * │ Max concurrent       │ —    │ Sweep line / event counting  │
 * └──────────────────────┴──────┴──────────────────────────────┘
 *
 * KEY APPROACHES:
 * 1. Min-Heap: Sort by start. Heap tracks earliest end time.
 *    If new meeting starts after heap top ends → reuse room.
 * 2. Sweep Line: Create +1 at start, -1 at end events.
 *    Sweep and find max overlap.
 *
 * Time: O(N log N), Space: O(N)
 * ============================================================
 */
public class MeetingRoomAllocator {

    // ==================== CAN ATTEND ALL MEETINGS (LC 252) ====================
    /**
     * Check if a person can attend all meetings (no overlap).
     * Sort by start time, check consecutive overlap.
     *
     * Time: O(N log N), Space: O(1)
     */
    public static boolean canAttendAll(int[][] meetings) {
        Arrays.sort(meetings, Comparator.comparingInt(a -> a[0]));
        for (int i = 1; i < meetings.length; i++) {
            if (meetings[i][0] < meetings[i - 1][1]) return false;
        }
        return true;
    }

    // ==================== MIN MEETING ROOMS (LC 253) — Heap ====================
    /**
     * Min-heap stores end times of ongoing meetings.
     * For each new meeting:
     *   - If it starts after earliest ending meeting → reuse room (poll)
     *   - Always add current end time to heap
     * Answer = heap size at peak.
     *
     * INTERVIEW: This is THE approach to know.
     *
     * Time: O(N log N), Space: O(N)
     */
    public static int minMeetingRooms(int[][] meetings) {
        if (meetings.length == 0) return 0;
        Arrays.sort(meetings, Comparator.comparingInt(a -> a[0]));

        PriorityQueue<Integer> heap = new PriorityQueue<>(); // Min-heap of end times
        heap.offer(meetings[0][1]);

        for (int i = 1; i < meetings.length; i++) {
            if (meetings[i][0] >= heap.peek()) {
                heap.poll(); // Reuse room
            }
            heap.offer(meetings[i][1]);
        }
        return heap.size();
    }

    // ==================== MIN MEETING ROOMS — Sweep Line ====================
    /**
     * Create events: +1 at start, -1 at end.
     * Sort events, sweep to find max concurrent meetings.
     *
     * INTERVIEW: Alternative to heap approach. More intuitive.
     *
     * Time: O(N log N), Space: O(N)
     */
    public static int minMeetingRoomsSweep(int[][] meetings) {
        int n = meetings.length;
        int[] starts = new int[n], ends = new int[n];
        for (int i = 0; i < n; i++) {
            starts[i] = meetings[i][0];
            ends[i] = meetings[i][1];
        }
        Arrays.sort(starts);
        Arrays.sort(ends);

        int rooms = 0, maxRooms = 0, s = 0, e = 0;
        while (s < n) {
            if (starts[s] < ends[e]) {
                rooms++;
                maxRooms = Math.max(maxRooms, rooms);
                s++;
            } else {
                rooms--;
                e++;
            }
        }
        return maxRooms;
    }

    // ==================== ROOM ASSIGNMENT ====================
    /**
     * Actually assign rooms to meetings. Returns room # for each meeting.
     *
     * INTERVIEW: Extension of basic problem.
     * Use heap of (endTime, roomId). Reuse room with earliest end.
     */
    public static int[] assignRooms(int[][] meetings) {
        int n = meetings.length;
        Integer[] indices = new Integer[n];
        for (int i = 0; i < n; i++) indices[i] = i;
        Arrays.sort(indices, Comparator.comparingInt(i -> meetings[i][0]));

        int[] assignment = new int[n];
        // {endTime, roomId}
        PriorityQueue<int[]> heap = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
        int nextRoom = 0;

        for (int idx : indices) {
            if (!heap.isEmpty() && meetings[idx][0] >= heap.peek()[0]) {
                int[] freed = heap.poll();
                assignment[idx] = freed[1];
                heap.offer(new int[]{meetings[idx][1], freed[1]});
            } else {
                assignment[idx] = nextRoom;
                heap.offer(new int[]{meetings[idx][1], nextRoom});
                nextRoom++;
            }
        }
        return assignment;
    }

    // ==================== MAX CONCURRENT MEETINGS ====================
    /**
     * Find the time window with maximum concurrent meetings.
     */
    public static int[] maxConcurrentWindow(int[][] meetings) {
        List<int[]> events = new ArrayList<>();
        for (int[] m : meetings) {
            events.add(new int[]{m[0], 1});  // Start
            events.add(new int[]{m[1], -1}); // End
        }
        events.sort((a, b) -> a[0] != b[0] ? a[0] - b[0] : a[1] - b[1]);

        int concurrent = 0, maxConcurrent = 0, maxTime = 0;
        for (int[] event : events) {
            concurrent += event[1];
            if (concurrent > maxConcurrent) {
                maxConcurrent = concurrent;
                maxTime = event[0];
            }
        }
        return new int[]{maxConcurrent, maxTime};
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(int[][] meetings) {
        System.out.println("\n  Meetings:");
        int maxEnd = 0;
        for (int[] m : meetings) maxEnd = Math.max(maxEnd, m[1]);

        int[] rooms = assignRooms(meetings);
        int numRooms = 0;
        for (int r : rooms) numRooms = Math.max(numRooms, r + 1);

        for (int i = 0; i < meetings.length; i++) {
            System.out.printf("    M%d [%2d,%2d] Room %d: ", i, meetings[i][0], meetings[i][1], rooms[i]);
            for (int t = 0; t <= Math.min(maxEnd, 25); t++) {
                if (t >= meetings[i][0] && t < meetings[i][1]) System.out.print("█");
                else System.out.print("·");
            }
            System.out.println();
        }

        System.out.println("  Total rooms needed (heap): " + minMeetingRooms(meetings.clone()));
        System.out.println("  Total rooms needed (sweep): " + minMeetingRoomsSweep(meetings.clone()));
        int[] peak = maxConcurrentWindow(meetings);
        System.out.printf("  Max concurrent: %d at time %d%n", peak[0], peak[1]);
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Meeting Room Allocator (Greedy + Heap) =====\n");

        // Can attend all?
        System.out.println("--- Can Attend All Meetings (LC 252) ---");
        int[][] m1 = {{0,30},{5,10},{15,20}};
        int[][] m2 = {{7,10},{2,4}};
        System.out.println("  " + Arrays.deepToString(m1) + " → " + canAttendAll(m1));
        System.out.println("  " + Arrays.deepToString(m2) + " → " + canAttendAll(m2));

        // Min rooms
        System.out.println("\n--- Min Meeting Rooms (LC 253) ---");
        int[][] meetings = {{0,30},{5,10},{15,20}};
        visualize(meetings);

        System.out.println("\n  Complex example:");
        int[][] complex = {{1,5},{2,6},{4,8},{7,9},{8,12},{10,14}};
        visualize(complex);

        // Busy schedule
        System.out.println("\n  Busy day:");
        int[][] busy = {{9,10},{9,11},{9,12},{10,11},{10,12},{11,12}};
        visualize(busy);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Meeting rooms  2. Can attend all  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  # meetings: "); int n = scanner.nextInt();
                    int[][] iv = new int[n][2];
                    for (int i = 0; i < n; i++) {
                        System.out.printf("  Meeting %d (start end): ", i);
                        iv[i][0] = scanner.nextInt(); iv[i][1] = scanner.nextInt();
                    }
                    visualize(iv); break;
                case 2:
                    System.out.print("  # meetings: "); int n2 = scanner.nextInt();
                    int[][] iv2 = new int[n2][2];
                    for (int i = 0; i < n2; i++) {
                        System.out.printf("  Meeting %d (start end): ", i);
                        iv2[i][0] = scanner.nextInt(); iv2[i][1] = scanner.nextInt();
                    }
                    System.out.println("  Can attend all: " + canAttendAll(iv2)); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
