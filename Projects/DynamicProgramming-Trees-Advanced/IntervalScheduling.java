import java.util.*;

/**
 * ============================================================
 * INTERVAL SCHEDULING — Greedy + Sorting
 * ============================================================
 *
 * CONCEPT: Select maximum non-overlapping intervals, merge
 * overlapping intervals, or insert intervals. Classic greedy.
 *
 * PROBLEMS:
 * ┌───────────────────────┬──────┬──────────────────────────────┐
 * │ Problem               │ LC # │ Strategy                     │
 * ├───────────────────────┼──────┼──────────────────────────────┤
 * │ Max non-overlapping   │ 435  │ Sort by end, greedy pick     │
 * │ Merge intervals       │ 56   │ Sort by start, merge         │
 * │ Insert interval       │ 57   │ Binary search or linear scan │
 * │ Min arrows (balloons) │ 452  │ Sort by end, greedy shoot    │
 * │ Min removals          │ 435  │ N - max non-overlapping      │
 * └───────────────────────┴──────┴──────────────────────────────┘
 *
 * KEY GREEDY INSIGHT (max non-overlapping):
 * Sort by END time → always pick the interval that ends earliest.
 * This leaves maximum room for future intervals.
 *
 * INTERVIEW TIP: "Sort by end" vs "sort by start" depends on
 * the problem. Max selections → sort by end.
 * Merge/insert → sort by start.
 * ============================================================
 */
public class IntervalScheduling {

    // ==================== MAX NON-OVERLAPPING (Activity Selection) ====================
    /**
     * Select max # of non-overlapping intervals.
     * Sort by END time, greedily pick next non-conflicting.
     *
     * INTERVIEW: Classic greedy. Most important interval problem.
     *
     * Time: O(N log N), Space: O(1) extra
     */
    public static List<int[]> maxNonOverlapping(int[][] intervals) {
        Arrays.sort(intervals, Comparator.comparingInt(a -> a[1]));
        List<int[]> selected = new ArrayList<>();
        int lastEnd = Integer.MIN_VALUE;

        for (int[] interval : intervals) {
            if (interval[0] >= lastEnd) {
                selected.add(interval);
                lastEnd = interval[1];
            }
        }
        return selected;
    }

    // ==================== MIN REMOVALS FOR NON-OVERLAPPING (LC 435) ====================
    /**
     * Minimum intervals to remove for no overlaps.
     * = total - max non-overlapping.
     *
     * Time: O(N log N)
     */
    public static int minRemovals(int[][] intervals) {
        return intervals.length - maxNonOverlapping(intervals).size();
    }

    // ==================== MERGE INTERVALS (LC 56) ====================
    /**
     * Merge all overlapping intervals.
     * Sort by START, then merge adjacent.
     *
     * INTERVIEW: Very frequently asked. Sort by start is key.
     *
     * Time: O(N log N), Space: O(N) for result
     */
    public static int[][] mergeIntervals(int[][] intervals) {
        if (intervals.length <= 1) return intervals;
        Arrays.sort(intervals, Comparator.comparingInt(a -> a[0]));

        List<int[]> merged = new ArrayList<>();
        int[] current = intervals[0];

        for (int i = 1; i < intervals.length; i++) {
            if (intervals[i][0] <= current[1]) {
                current[1] = Math.max(current[1], intervals[i][1]);
            } else {
                merged.add(current);
                current = intervals[i];
            }
        }
        merged.add(current);
        return merged.toArray(new int[0][]);
    }

    // ==================== INSERT INTERVAL (LC 57) ====================
    /**
     * Insert new interval into sorted non-overlapping list,
     * merging if necessary.
     *
     * INTERVIEW: Three phases — before, overlapping, after.
     *
     * Time: O(N), Space: O(N)
     */
    public static int[][] insertInterval(int[][] intervals, int[] newInterval) {
        List<int[]> result = new ArrayList<>();
        int i = 0, n = intervals.length;

        // Add all intervals ending before new interval starts
        while (i < n && intervals[i][1] < newInterval[0])
            result.add(intervals[i++]);

        // Merge overlapping intervals
        while (i < n && intervals[i][0] <= newInterval[1]) {
            newInterval[0] = Math.min(newInterval[0], intervals[i][0]);
            newInterval[1] = Math.max(newInterval[1], intervals[i][1]);
            i++;
        }
        result.add(newInterval);

        // Add remaining
        while (i < n) result.add(intervals[i++]);

        return result.toArray(new int[0][]);
    }

    // ==================== MIN ARROWS (LC 452) ====================
    /**
     * Minimum arrows to burst all balloons (= max non-overlapping).
     * Balloons: intervals on x-axis. Arrow at x bursts all balloons
     * covering x.
     *
     * Sort by END, count groups that overlap.
     *
     * Time: O(N log N)
     */
    public static int minArrows(int[][] points) {
        if (points.length == 0) return 0;
        Arrays.sort(points, Comparator.comparingInt(a -> a[1]));
        int arrows = 1;
        int arrowPos = points[0][1];

        for (int i = 1; i < points.length; i++) {
            if (points[i][0] > arrowPos) {
                arrows++;
                arrowPos = points[i][1];
            }
        }
        return arrows;
    }

    // ==================== INTERVAL INTERSECTION (LC 986) ====================
    /**
     * Find intersection of two sorted interval lists.
     * Two pointer approach.
     *
     * Time: O(M + N)
     */
    public static int[][] intervalIntersection(int[][] a, int[][] b) {
        List<int[]> result = new ArrayList<>();
        int i = 0, j = 0;

        while (i < a.length && j < b.length) {
            int lo = Math.max(a[i][0], b[j][0]);
            int hi = Math.min(a[i][1], b[j][1]);
            if (lo <= hi) result.add(new int[]{lo, hi});

            if (a[i][1] < b[j][1]) i++;
            else j++;
        }
        return result.toArray(new int[0][]);
    }

    // ==================== VISUALIZATION ====================
    public static void visualizeIntervals(int[][] intervals, String title) {
        System.out.println("\n  " + title);
        int maxEnd = 0;
        for (int[] iv : intervals) maxEnd = Math.max(maxEnd, iv[1]);

        for (int[] iv : intervals) {
            System.out.printf("    [%2d,%2d] ", iv[0], iv[1]);
            for (int t = 0; t <= Math.min(maxEnd, 30); t++) {
                if (t >= iv[0] && t <= iv[1]) System.out.print("█");
                else System.out.print("·");
            }
            System.out.println();
        }
    }

    public static String intervalsToString(int[][] intervals) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < intervals.length; i++) {
            sb.append("[").append(intervals[i][0]).append(",").append(intervals[i][1]).append("]");
            if (i < intervals.length - 1) sb.append(", ");
        }
        return sb.append("]").toString();
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Interval Scheduling (Greedy + Sorting) =====\n");

        // Max non-overlapping
        System.out.println("--- Max Non-Overlapping (Activity Selection) ---");
        int[][] activities = {{1,4},{2,6},{5,7},{3,5},{7,9},{8,10}};
        visualizeIntervals(activities, "All intervals:");
        List<int[]> selected = maxNonOverlapping(activities.clone());
        System.out.println("  Selected " + selected.size() + " intervals:");
        for (int[] s : selected) System.out.printf("    [%d,%d]%n", s[0], s[1]);
        System.out.println("  Min removals for non-overlapping: " + minRemovals(activities.clone()));

        // Merge intervals
        System.out.println("\n--- Merge Intervals (LC 56) ---");
        int[][] toMerge = {{1,3},{2,6},{8,10},{15,18}};
        System.out.println("  Input:  " + intervalsToString(toMerge));
        int[][] merged = mergeIntervals(toMerge.clone());
        System.out.println("  Merged: " + intervalsToString(merged));

        // Insert interval
        System.out.println("\n--- Insert Interval (LC 57) ---");
        int[][] existing = {{1,2},{3,5},{6,7},{8,10},{12,16}};
        int[] newIv = {4, 8};
        System.out.println("  Existing: " + intervalsToString(existing));
        System.out.printf("  Insert:   [%d,%d]%n", newIv[0], newIv[1]);
        int[][] inserted = insertInterval(existing, newIv);
        System.out.println("  Result:   " + intervalsToString(inserted));

        // Min arrows
        System.out.println("\n--- Min Arrows to Burst Balloons (LC 452) ---");
        int[][] balloons = {{10,16},{2,8},{1,6},{7,12}};
        System.out.println("  Balloons: " + intervalsToString(balloons));
        System.out.println("  Min arrows: " + minArrows(balloons));

        // Interval intersection
        System.out.println("\n--- Interval Intersection (LC 986) ---");
        int[][] listA = {{0,2},{5,10},{13,23},{24,25}};
        int[][] listB = {{1,5},{8,12},{15,24},{25,26}};
        System.out.println("  A: " + intervalsToString(listA));
        System.out.println("  B: " + intervalsToString(listB));
        System.out.println("  Intersection: " + intervalsToString(intervalIntersection(listA, listB)));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Max non-overlapping  2. Merge  3. Insert  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  # intervals: "); int n1 = scanner.nextInt();
                    int[][] iv1 = new int[n1][2];
                    for (int i = 0; i < n1; i++) {
                        System.out.printf("  Interval %d (start end): ", i);
                        iv1[i][0] = scanner.nextInt(); iv1[i][1] = scanner.nextInt();
                    }
                    List<int[]> sel = maxNonOverlapping(iv1);
                    System.out.println("  Selected: " + sel.size());
                    for (int[] s : sel) System.out.printf("    [%d,%d]%n", s[0], s[1]); break;
                case 2:
                    System.out.print("  # intervals: "); int n2 = scanner.nextInt();
                    int[][] iv2 = new int[n2][2];
                    for (int i = 0; i < n2; i++) {
                        System.out.printf("  Interval %d: ", i);
                        iv2[i][0] = scanner.nextInt(); iv2[i][1] = scanner.nextInt();
                    }
                    System.out.println("  Merged: " + intervalsToString(mergeIntervals(iv2))); break;
                case 3:
                    System.out.print("  # existing: "); int n3 = scanner.nextInt();
                    int[][] iv3 = new int[n3][2];
                    for (int i = 0; i < n3; i++) {
                        System.out.printf("  Interval %d: ", i);
                        iv3[i][0] = scanner.nextInt(); iv3[i][1] = scanner.nextInt();
                    }
                    System.out.print("  New interval (start end): ");
                    int[] nv = {scanner.nextInt(), scanner.nextInt()};
                    System.out.println("  Result: " + intervalsToString(insertInterval(iv3, nv))); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
