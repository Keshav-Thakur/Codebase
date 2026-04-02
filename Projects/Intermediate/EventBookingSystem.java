import java.util.*;

/**
 * ============================================================
 * EVENT BOOKING SYSTEM
 * ============================================================
 *
 * CONCEPT: Calendar-style event booking that detects conflicts.
 * Uses a TreeMap (balanced BST / Red-Black Tree) for efficient
 * time-range queries and overlap detection.
 *
 * KEY INTERVIEW TOPICS:
 * - Interval overlap detection (classic problem)
 * - TreeMap: sorted map with O(log n) operations
 * - floorKey() / ceilingKey() for range queries
 * - Sweep line algorithm for conflict detection
 *
 * OVERLAP CONDITION:
 * Two intervals [s1,e1) and [s2,e2) overlap if: s1 < e2 AND s2 < e1
 * They DON'T overlap if: e1 <= s2 OR e2 <= s1
 *
 * TREEMAP vs HASHMAP:
 * | Feature           | TreeMap             | HashMap            |
 * |-------------------|---------------------|--------------------|
 * | Ordering          | Sorted by keys      | Unordered          |
 * | Implementation    | Red-Black Tree      | Hash Table         |
 * | get/put           | O(log n)            | O(1) average       |
 * | Range queries     | Efficient           | Not supported      |
 * | floorKey/ceilingKey| O(log n)           | N/A                |
 * | Best for          | Sorted data, ranges | Fast key lookup    |
 * ============================================================
 */
public class EventBookingSystem {

    static class Event {
        int id;
        String title;
        int startHour;   // 0-23
        int endHour;     // 0-23 (exclusive)
        String organizer;

        Event(int id, String title, int startHour, int endHour, String organizer) {
            this.id = id;
            this.title = title;
            this.startHour = startHour;
            this.endHour = endHour;
            this.organizer = organizer;
        }

        @Override
        public String toString() {
            return String.format("[%02d:00-%02d:00] %s (by %s, ID:%d)",
                startHour, endHour, title, organizer, id);
        }
    }

    // TreeMap<startHour, Event> — sorted by start time
    // INTERVIEW: TreeMap uses a Red-Black Tree (self-balancing BST)
    // Guarantees O(log n) for all operations
    private TreeMap<Integer, List<Event>> schedule = new TreeMap<>();
    private Map<Integer, Event> eventById = new HashMap<>();
    private int eventCounter = 0;

    /**
     * BOOK EVENT — Check for conflicts, then add
     *
     * INTERVIEW CONCEPT: Interval overlap detection
     * For a new event [start, end), check if any existing event overlaps.
     * Using TreeMap, we can efficiently find nearby events with
     * floorKey() and ceilingKey().
     */
    public Event bookEvent(String title, int startHour, int endHour, String organizer) {
        if (startHour < 0 || endHour > 24 || startHour >= endHour) {
            System.out.println("Invalid time range!");
            return null;
        }

        // Check for conflicts
        List<Event> conflicts = findConflicts(startHour, endHour);
        if (!conflicts.isEmpty()) {
            System.out.println("CONFLICT detected with:");
            for (Event e : conflicts) {
                System.out.println("  " + e);
            }
            System.out.print("Book anyway? (y/n): ");
            Scanner sc = new Scanner(System.in);
            if (!sc.nextLine().equalsIgnoreCase("y")) {
                System.out.println("Booking cancelled.");
                return null;
            }
        }

        eventCounter++;
        Event event = new Event(eventCounter, title, startHour, endHour, organizer);

        // Add to TreeMap (multiple events can start at same time)
        schedule.computeIfAbsent(startHour, k -> new ArrayList<>()).add(event);
        eventById.put(eventCounter, event);

        return event;
    }

    /**
     * FIND CONFLICTS — O(log n + k) where k = overlapping events
     *
     * INTERVIEW KEY LOGIC:
     * Two events [s1,e1) and [s2,e2) OVERLAP if s1 < e2 AND s2 < e1.
     *
     * Using TreeMap.subMap() to get events in the relevant time window:
     * We only need to check events that START before our END, and END after our START.
     */
    public List<Event> findConflicts(int newStart, int newEnd) {
        List<Event> conflicts = new ArrayList<>();

        // Check all events that could potentially overlap
        // An event overlaps if: existingStart < newEnd AND existingEnd > newStart
        // INTERVIEW: TreeMap.headMap(newEnd) gives all entries with keys < newEnd
        for (Map.Entry<Integer, List<Event>> entry : schedule.headMap(newEnd).entrySet()) {
            for (Event event : entry.getValue()) {
                // Overlap condition: event.start < newEnd AND event.end > newStart
                if (event.startHour < newEnd && event.endHour > newStart) {
                    conflicts.add(event);
                }
            }
        }
        return conflicts;
    }

    /**
     * CANCEL EVENT — Remove from both maps
     */
    public boolean cancelEvent(int eventId) {
        Event event = eventById.remove(eventId);
        if (event == null) return false;

        List<Event> list = schedule.get(event.startHour);
        if (list != null) {
            list.removeIf(e -> e.id == eventId);
            if (list.isEmpty()) schedule.remove(event.startHour);
        }
        return true;
    }

    /**
     * VIEW SCHEDULE — Display events in chronological order
     * INTERVIEW: TreeMap naturally gives sorted key order!
     */
    public void viewSchedule() {
        if (schedule.isEmpty()) {
            System.out.println("No events scheduled.");
            return;
        }

        System.out.println("\n--- Today's Schedule ---");
        // Print time blocks
        for (int hour = 0; hour < 24; hour++) {
            List<Event> events = schedule.get(hour);
            if (events != null) {
                for (Event e : events) {
                    System.out.printf("  %02d:00 │ %s%n", hour, e);
                }
            }
        }
    }

    /**
     * FIND FREE SLOTS — Find unbooked time ranges
     * INTERVIEW: Sweep line approach — merge intervals and find gaps
     */
    public void findFreeSlots(int dayStart, int dayEnd) {
        // Collect all booked intervals
        List<int[]> booked = new ArrayList<>();
        for (List<Event> events : schedule.values()) {
            for (Event e : events) {
                booked.add(new int[]{e.startHour, e.endHour});
            }
        }

        // Sort by start time (already sorted via TreeMap, but for clarity)
        booked.sort(Comparator.comparingInt(a -> a[0]));

        // MERGE OVERLAPPING INTERVALS — Interview classic!
        // INTERVIEW: LeetCode #56 — Merge Intervals
        List<int[]> merged = new ArrayList<>();
        for (int[] interval : booked) {
            if (merged.isEmpty() || merged.get(merged.size() - 1)[1] <= interval[0]) {
                merged.add(interval);
            } else {
                merged.get(merged.size() - 1)[1] =
                    Math.max(merged.get(merged.size() - 1)[1], interval[1]);
            }
        }

        // Find gaps between merged intervals
        System.out.println("\n--- Free Slots ---");
        int current = dayStart;
        boolean foundFree = false;
        for (int[] interval : merged) {
            if (current < interval[0]) {
                System.out.printf("  %02d:00 — %02d:00 (free)%n", current, interval[0]);
                foundFree = true;
            }
            current = Math.max(current, interval[1]);
        }
        if (current < dayEnd) {
            System.out.printf("  %02d:00 — %02d:00 (free)%n", current, dayEnd);
            foundFree = true;
        }
        if (!foundFree) System.out.println("  No free slots!");
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Event Booking System =====\n");

        EventBookingSystem system = new EventBookingSystem();

        // Book some events (no conflict prompts in demo)
        system.bookEventSilent("Team Standup", 9, 10, "Alice");
        system.bookEventSilent("Sprint Planning", 10, 12, "Bob");
        system.bookEventSilent("Lunch", 12, 13, "Team");
        system.bookEventSilent("Code Review", 14, 15, "Charlie");
        system.bookEventSilent("1:1 Meeting", 15, 16, "Diana");

        system.viewSchedule();
        system.findFreeSlots(8, 18);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Book event  2. View schedule  3. Free slots  4. Cancel  5. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Title: "); String t = scanner.nextLine();
                    System.out.print("Start hour (0-23): "); int s = scanner.nextInt();
                    System.out.print("End hour (0-23): "); int e = scanner.nextInt(); scanner.nextLine();
                    System.out.print("Organizer: "); String o = scanner.nextLine();
                    Event ev = system.bookEvent(t, s, e, o);
                    if (ev != null) System.out.println("Booked: " + ev);
                    break;
                case 2: system.viewSchedule(); break;
                case 3:
                    System.out.print("Day start hour: "); int ds = scanner.nextInt();
                    System.out.print("Day end hour: "); int de = scanner.nextInt();
                    system.findFreeSlots(ds, de); break;
                case 4:
                    System.out.print("Event ID: "); int id = scanner.nextInt();
                    System.out.println(system.cancelEvent(id) ? "Cancelled!" : "Not found!"); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }

    // Silent version for demo (no conflict prompt)
    private Event bookEventSilent(String title, int start, int end, String organizer) {
        eventCounter++;
        Event event = new Event(eventCounter, title, start, end, organizer);
        schedule.computeIfAbsent(start, k -> new ArrayList<>()).add(event);
        eventById.put(eventCounter, event);
        return event;
    }
}
