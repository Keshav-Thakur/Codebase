/*
 * PROBLEM: K Closest Points to Origin (LeetCode #973) — Medium
 * Given an array of points on a 2D plane, find the K closest points to the origin (0,0).
 * Distance = sqrt(x² + y²), but we compare x² + y² to avoid floating point.
 *
 * BRUTE FORCE: Compute distance for all points, sort, return first K.
 * O(N log N) time, O(N) space for sorting.
 *
 * OPTIMAL APPROACH 1 — Max-Heap of size K:
 *   - Maintain a max-heap of size K ordered by distance.
 *   - For each point, push to heap. If size > K, pop the farthest point.
 *   - After processing all points, the heap contains the K closest.
 *   Time: O(N log K), Space: O(K).
 *
 * OPTIMAL APPROACH 2 — QuickSelect:
 *   - Partition points by distance. Place the Kth closest at index K-1.
 *   - Return all points at indices 0 to K-1.
 *   Time: O(N) average, O(N²) worst case. Space: O(1).
 *
 * DRY RUN (Max-Heap, K=2):
 *   points = [[3,3],[5,-1],[-2,4],[1,1]]
 *   distances: 18, 26, 20, 2
 *   Process [3,3](d=18) → heap: [[3,3]]
 *   Process [5,-1](d=26) → heap: [[5,-1],[3,3]] (max at top = 26)
 *   Process [-2,4](d=20) → heap size=3, pop max [5,-1] → heap: [[3,3],[-2,4]]
 *     Recheck: max is 20 ([-2,4])... heap: [[-2,4],[3,3]]
 *   Process [1,1](d=2)  → heap size=3, pop max [-2,4] → heap: [[3,3],[1,1]]
 *   Result: [[3,3],[1,1]] ✓
 *
 * EDGE CASES:
 *   - K = points.length → return all points
 *   - K = 1 → return the single closest point
 *   - Points at the origin → distance = 0
 *   - Negative coordinates → x² + y² still works
 *   - Multiple points with same distance → any K of them is valid
 *
 * INTERVIEW TIPS:
 *   - Mention: "We compare squared distances to avoid sqrt — it preserves ordering."
 *   - For max-heap of size K: K closest → use max-heap (evict the farthest).
 *   - QuickSelect is great for follow-up: O(N) average without full sort.
 *   - Clarify output order doesn't matter (problem says "in any order").
 */

import java.util.*;

public class KClosestPointsToOrigin {

    // ======================== APPROACH 1: Max-Heap ========================
    public static int[][] kClosestHeap(int[][] points, int k) {
        // WHY: Max-heap by distance — root = farthest among K closest candidates
        PriorityQueue<int[]> maxHeap = new PriorityQueue<>(
            (a, b) -> distSq(b) - distSq(a)
        );

        for (int[] point : points) {
            maxHeap.offer(point);
            // WHY: When size exceeds K, evict the farthest — it can't be in K closest
            if (maxHeap.size() > k) {
                maxHeap.poll();
            }
        }

        // INTERVIEW TIP: Heap now contains exactly K closest points
        int[][] result = new int[k][2];
        for (int i = 0; i < k; i++) {
            result[i] = maxHeap.poll();
        }
        return result;
    }

    // WHY: Squared distance avoids floating point — ordering is preserved
    private static int distSq(int[] point) {
        return point[0] * point[0] + point[1] * point[1];
    }

    // ======================== APPROACH 2: QuickSelect ========================
    public static int[][] kClosestQuickSelect(int[][] points, int k) {
        int left = 0, right = points.length - 1;
        Random rand = new Random();

        while (left < right) {
            int pivotIdx = left + rand.nextInt(right - left + 1);
            pivotIdx = partitionPoints(points, left, right, pivotIdx);

            if (pivotIdx == k - 1) {
                break;
            } else if (pivotIdx < k - 1) {
                // INTERVIEW TIP: K closest not all on left yet — search right
                left = pivotIdx + 1;
            } else {
                right = pivotIdx - 1;
            }
        }

        // WHY: After partitioning, first K elements are the K closest (unordered)
        return Arrays.copyOfRange(points, 0, k);
    }

    private static int partitionPoints(int[][] points, int left, int right, int pivotIdx) {
        int pivotDist = distSq(points[pivotIdx]);
        swap(points, pivotIdx, right);
        int storeIdx = left;

        for (int i = left; i < right; i++) {
            if (distSq(points[i]) < pivotDist) {
                swap(points, i, storeIdx);
                storeIdx++;
            }
        }
        swap(points, storeIdx, right);
        return storeIdx;
    }

    private static void swap(int[][] points, int i, int j) {
        int[] temp = points[i];
        points[i] = points[j];
        points[j] = temp;
    }

    // ======================== HELPER ========================
    private static String formatPoints(int[][] points) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < points.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append("[").append(points[i][0]).append(",").append(points[i][1]).append("]");
        }
        sb.append("]");
        return sb.toString();
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[][] p1 = {{3,3},{5,-1},{-2,4},{1,1}};
        System.out.println("Heap  k=2: " + formatPoints(kClosestHeap(p1, 2)));
        // Expected: [1,1] and [3,3] in any order

        // Test 2: LeetCode example
        int[][] p2 = {{1,3},{-2,2}};
        System.out.println("Heap  k=1: " + formatPoints(kClosestHeap(p2, 1)));
        // Expected: [[-2,2]]

        // Test 3: K = all points
        int[][] p3 = {{0,1},{1,0}};
        System.out.println("Heap  k=2: " + formatPoints(kClosestHeap(p3, 2)));
        // Expected: both points

        // Test 4: Point at origin
        int[][] p4 = {{0,0},{1,1},{2,2}};
        System.out.println("Heap  k=1: " + formatPoints(kClosestHeap(p4, 1)));
        // Expected: [[0,0]]

        // Test 5: Negative coordinates
        int[][] p5 = {{-3,-4},{-1,-1},{2,3}};
        System.out.println("Heap  k=2: " + formatPoints(kClosestHeap(p5, 2)));
        // Expected: [-1,-1] and [2,3] in any order

        // Test 6: QuickSelect approach
        int[][] p6 = {{3,3},{5,-1},{-2,4},{1,1}};
        System.out.println("QSel  k=2: " + formatPoints(kClosestQuickSelect(p6, 2)));
        // Expected: [1,1] and [3,3] in any order

        // Test 7: Single point
        int[][] p7 = {{5,5}};
        System.out.println("Heap  k=1: " + formatPoints(kClosestHeap(p7, 1)));
        // Expected: [[5,5]]
    }
}
