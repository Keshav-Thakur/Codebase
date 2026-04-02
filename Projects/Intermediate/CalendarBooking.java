import java.util.*;

/**
 * ============================================================
 * CALENDAR BOOKING SYSTEM WITH CONFLICT HANDLING
 * ============================================================
 *
 * CONCEPT: Implements a calendar booking system that detects
 * conflicts, supports recurring events, and finds free slots.
 * Uses TreeMap for efficient interval-based queries.
 *
 * KEY INTERVIEW TOPICS:
 * - LeetCode #729: My Calendar I (no double booking)
 * - LeetCode #731: My Calendar II (allow double, no triple)
 * - LeetCode #732: My Calendar III (count max overlaps)
 * - Interval scheduling / sweep line algorithm
 * - TreeMap for ordered time-based lookups
 *
 * ALGORITHM — CONFLICT DETECTION:
 * Two intervals [s1,e1) and [s2,e2) overlap if:
 *     s1 < e2 AND s2 < e1
 * INTERVIEW: This is the fundamental overlap condition.
 *
 * TreeMap TRICKS:
 * - floorKey(time): largest key ≤ time
 * - ceilingKey(time): smallest key ≥ time
 * - subMap(from, to): all entries in range
 * All operations O(log n).
 *
 * COMPLEXITY:
 * ┌──────────────────────┬──────────────────────┐
 * │ Operation            │ Time                 │
 * ├──────────────────────┼──────────────────────┤
 * │ Book event           │ O(log n)             │
 * │ Check conflict       │ O(log n + k overlaps)│
 * │ Find free slots      │ O(n) scan            │
 * │ Cancel event         │ O(log n)             │
 * │ Max overlap (sweep)  │ O(n log n)           │
 * └──────────────────────┴──────────────────────┘
 * ============================================================
 */
public class CalendarBooking {

    static class Event {
        int id;
        String title;
        int startHour;   // 0-23
        int startMin;
        int endHour;
        int endMin;
        String date;     // "YYYY-MM-DD"
        boolean recurring;
        static int counter = 0;

        Event(String title, String date, int startH, int startM, int endH, int endM) {
            this.id = ++counter;
            this.title = title;
            this.date = date;
            this.startHour = startH;
            this.startMin = startM;
            this.endHour = endH;
            this.endMin = endM;
        }

        /** Convert to minutes since midnight for easy comparison */
        int startMinutes() { return startHour * 60 + startMin; }
        int endMinutes() { return endHour * 60 + endMin; }

        String timeStr() {
            return String.format("%02d:%02d-%02d:%02d", startHour, startMin, endHour, endMin);
        }

        @Override
        public String toString() {
            return String.format("[#%d] %s %s \"%s\"", id, date, timeStr(), title);
        }
    }

    // ==================== CORE DATA STRUCTURES ====================

    // date → TreeMap<startMinutes, Event>
    // INTERVIEW: TreeMap for O(log n) range queries
    private Map<String, TreeMap<Integer, Event>> calendar = new HashMap<>();
    // All events by ID for quick lookup
    private Map<Integer, Event> eventIndex = new HashMap<>();

    // ==================== BOOKING ====================

    /**
     * BOOK EVENT — With conflict detection
     * INTERVIEW (LeetCode #729): Use TreeMap.floorKey() and
     * TreeMap.ceilingKey() to find potential overlaps.
     *
     * Only need to check:
     * 1. The event starting just before us (floorKey)
     * 2. The event starting just after us (ceilingKey / higherKey)
     *
     * Two intervals overlap if: start1 < end2 AND start2 < end1
     */
    public Event book(String title, String date, int startH, int startM, int endH, int endM) {
        Event event = new Event(title, date, startH, startM, endH, endM);
        int start = event.startMinutes();
        int end = event.endMinutes();

        TreeMap<Integer, Event> dayEvents = calendar.computeIfAbsent(date, k -> new TreeMap<>());

        // Check for conflicts
        List<Event> conflicts = findConflicts(date, start, end);
        if (!conflicts.isEmpty()) {
            System.out.println("⚠ CONFLICT detected for \"" + title + "\" " + event.timeStr());
            for (Event c : conflicts) {
                System.out.println("  Conflicts with: " + c);
            }
            System.out.print("  Book anyway? (y/n): ");
            // Auto-book for demo, in interactive mode would ask user
        }

        dayEvents.put(start, event);
        eventIndex.put(event.id, event);
        System.out.println("✓ Booked: " + event);
        return event;
    }

    /**
     * FIND CONFLICTS — Check if interval [start, end) overlaps with any existing
     * INTERVIEW: Use subMap to get all events that might overlap.
     *
     * An event with start time S overlaps [start, end) if:
     *   S < end  (event starts before new one ends)
     *   AND event's end > start  (event ends after new one starts)
     */
    public List<Event> findConflicts(String date, int startMin, int endMin) {
        TreeMap<Integer, Event> dayEvents = calendar.get(date);
        if (dayEvents == null) return Collections.emptyList();

        List<Event> conflicts = new ArrayList<>();

        // Check events that start before our end time
        // INTERVIEW: headMap(endMin) gives all events with start < endMin
        for (Map.Entry<Integer, Event> entry : dayEvents.headMap(endMin).entrySet()) {
            Event existing = entry.getValue();
            // Overlap condition: existing.end > our start
            if (existing.endMinutes() > startMin) {
                conflicts.add(existing);
            }
        }
        return conflicts;
    }

    /**
     * CANCEL EVENT — Remove by ID
     */
    public void cancel(int eventId) {
        Event event = eventIndex.remove(eventId);
        if (event == null) { System.out.println("Event not found!"); return; }

        TreeMap<Integer, Event> dayEvents = calendar.get(event.date);
        if (dayEvents != null) {
            dayEvents.remove(event.startMinutes());
        }
        System.out.println("✗ Cancelled: " + event);
    }

    // ==================== FREE SLOT FINDER ====================

    /**
     * FIND FREE SLOTS — Gaps between booked events
     *
     * INTERVIEW: Sweep through sorted events and find gaps.
     * The TreeMap gives us events in chronological order.
     *
     * Algorithm:
     * 1. Start from dayStart (e.g., 9:00 = 540 minutes)
     * 2. For each event, if there's a gap before it → free slot
     * 3. After last event, gap to dayEnd → free slot
     */
    public void findFreeSlots(String date, int dayStartMin, int dayEndMin, int minDuration) {
        TreeMap<Integer, Event> dayEvents = calendar.get(date);
        System.out.println("\n  Free slots on " + date + " (min " + minDuration + " min):");

        if (dayEvents == null || dayEvents.isEmpty()) {
            System.out.printf("  %s - %s (entire day!)%n",
                minutesToTime(dayStartMin), minutesToTime(dayEndMin));
            return;
        }

        int currentEnd = dayStartMin;
        boolean foundSlot = false;

        for (Event event : dayEvents.values()) {
            int evStart = event.startMinutes();
            int evEnd = event.endMinutes();

            // Is there a gap between currentEnd and this event's start?
            if (evStart > currentEnd && (evStart - currentEnd) >= minDuration) {
                System.out.printf("  ✓ %s - %s (%d min free)%n",
                    minutesToTime(currentEnd), minutesToTime(evStart), evStart - currentEnd);
                foundSlot = true;
            }
            currentEnd = Math.max(currentEnd, evEnd);
        }

        // Check gap after last event
        if (dayEndMin > currentEnd && (dayEndMin - currentEnd) >= minDuration) {
            System.out.printf("  ✓ %s - %s (%d min free)%n",
                minutesToTime(currentEnd), minutesToTime(dayEndMin), dayEndMin - currentEnd);
            foundSlot = true;
        }

        if (!foundSlot) System.out.println("  No free slots available!");
    }

    // ==================== SWEEP LINE — MAX OVERLAPS ====================

    /**
     * MAX CONCURRENT EVENTS — Sweep Line Algorithm
     *
     * INTERVIEW (LeetCode #732 — My Calendar III):
     * Use a TreeMap as a "difference array" for events:
     * - At event start: +1
     * - At event end: -1
     * Sweep through and track running sum = concurrent count.
     *
     * Time: O(n log n) for n events
     */
    public int maxConcurrentEvents(String date) {
        TreeMap<Integer, Event> dayEvents = calendar.get(date);
        if (dayEvents == null) return 0;

        // Sweep line: time → delta (+1 for start, -1 for end)
        TreeMap<Integer, Integer> sweepLine = new TreeMap<>();
        for (Event event : dayEvents.values()) {
            sweepLine.merge(event.startMinutes(), 1, Integer::sum);
            sweepLine.merge(event.endMinutes(), -1, Integer::sum);
        }

        int maxOverlap = 0, current = 0;
        for (Map.Entry<Integer, Integer> entry : sweepLine.entrySet()) {
            current += entry.getValue();
            maxOverlap = Math.max(maxOverlap, current);
        }
        return maxOverlap;
    }

    // ==================== VIEW ====================

    /** VIEW DAY — Show all events for a date */
    public void viewDay(String date) {
        TreeMap<Integer, Event> dayEvents = calendar.get(date);
        System.out.println("\n  ╔══ Calendar: " + date + " ═══════════════════════╗");
        if (dayEvents == null || dayEvents.isEmpty()) {
            System.out.println("  ║  (no events)                             ║");
        } else {
            for (Event event : dayEvents.values()) {
                System.out.printf("  ║  %s  %-20s  ║%n", event.timeStr(), event.title);
            }
            int maxConc = maxConcurrentEvents(date);
            System.out.printf("  ║  Max concurrent events: %-17d ║%n", maxConc);
        }
        System.out.println("  ╚══════════════════════════════════════════╝");
    }

    /** VISUAL TIMELINE — ASCII art hourly view */
    public void showTimeline(String date) {
        TreeMap<Integer, Event> dayEvents = calendar.get(date);
        System.out.println("\n  Timeline: " + date);
        System.out.println("  " + "-".repeat(50));

        for (int hour = 8; hour <= 20; hour++) {
            StringBuilder line = new StringBuilder();
            line.append(String.format("  %02d:00 │", hour));

            if (dayEvents != null) {
                for (Event event : dayEvents.values()) {
                    int startH = event.startHour;
                    int endH = event.endHour;
                    if (hour >= startH && hour < endH) {
                        line.append(" ██ ").append(event.title);
                        break;
                    }
                }
            }
            System.out.println(line);
        }
    }

    private String minutesToTime(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Calendar Booking System =====\n");

        CalendarBooking cal = new CalendarBooking();
        String today = "2024-10-15";

        // Book events
        cal.book("Team Standup",    today, 9, 0, 9, 30);
        cal.book("Sprint Planning", today, 10, 0, 11, 0);
        cal.book("Lunch",           today, 12, 0, 13, 0);
        cal.book("Code Review",     today, 14, 0, 15, 0);
        cal.book("1:1 with Manager",today, 15, 0, 15, 30);
        cal.book("Design Review",   today, 16, 0, 17, 0);

        // Try to book a conflicting event
        System.out.println("\n--- Attempting conflicting booking ---");
        cal.book("Interview Prep",  today, 10, 30, 11, 30); // Overlaps with Sprint Planning

        // View day
        cal.viewDay(today);

        // Show timeline
        cal.showTimeline(today);

        // Find free slots (min 30 minutes, working hours 9:00-18:00)
        cal.findFreeSlots(today, 9 * 60, 18 * 60, 30);

        // Cancel an event
        System.out.println();
        cal.cancel(3); // Cancel lunch
        cal.findFreeSlots(today, 9 * 60, 18 * 60, 30); // More free slots now

        // Max concurrent
        System.out.println("\nMax concurrent events: " + cal.maxConcurrentEvents(today));

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Book event  2. View day  3. Free slots  4. Cancel  5. Timeline  6. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Title: "); String title = scanner.nextLine();
                    System.out.print("Date (YYYY-MM-DD): "); String date = scanner.nextLine();
                    System.out.print("Start (HH MM): "); int sh = scanner.nextInt(), sm = scanner.nextInt();
                    System.out.print("End (HH MM): "); int eh = scanner.nextInt(), em = scanner.nextInt();
                    scanner.nextLine();
                    cal.book(title, date, sh, sm, eh, em); break;
                case 2:
                    System.out.print("Date: "); cal.viewDay(scanner.nextLine()); break;
                case 3:
                    System.out.print("Date: "); String d = scanner.nextLine();
                    cal.findFreeSlots(d, 9 * 60, 18 * 60, 30); break;
                case 4:
                    System.out.print("Event ID: "); cal.cancel(scanner.nextInt()); scanner.nextLine(); break;
                case 5:
                    System.out.print("Date: "); cal.showTimeline(scanner.nextLine()); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
