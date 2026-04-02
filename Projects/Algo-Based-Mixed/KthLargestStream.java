import java.util.*;

/**
 * ============================================================
 * KTH LARGEST STREAM PROCESSOR — Min-Heap
 * ============================================================
 *
 * CONCEPT: Maintain the Kth largest element in a stream of numbers.
 * Classic LeetCode 703: Kth Largest Element in a Stream.
 *
 * KEY INSIGHT: Use a MIN-HEAP of size K.
 * The ROOT of the min-heap = Kth largest element.
 *
 *   Why? The heap always holds the K largest elements seen so far.
 *   The smallest of those K elements (heap root) = Kth largest.
 *
 * EXAMPLE (K=3, stream: 4,5,8,2):
 *   After 4:     heap=[4]         → Kth largest: N/A (< K elements)
 *   After 5:     heap=[4,5]       → N/A
 *   After 8:     heap=[4,5,8]     → Kth largest: 4
 *   After 2:     heap=[4,5,8]     → Kth largest: 4 (2 < root, ignored)
 *   After 9:     heap=[5,8,9]     → Kth largest: 5 (poll 4, add 9)
 *
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Operation            │ Time Complexity                  │
 * ├──────────────────────┼──────────────────────────────────┤
 * │ add(num)             │ O(log K) — heap insert/poll      │
 * │ getKthLargest()      │ O(1) — peek at root              │
 * │ Space                │ O(K)                              │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * INTERVIEW VARIATIONS:
 * - Kth largest in stream (this problem)
 * - Kth smallest → use MAX-heap of size K
 * - Kth largest in unsorted array → QuickSelect O(N) avg
 * - Median in stream → two heaps (max + min)
 * ============================================================
 */
public class KthLargestStream {

    // ==================== KTH LARGEST STREAM ====================
    static class KthLargest {
        private PriorityQueue<Integer> minHeap;
        private int k;

        /**
         * INTERVIEW: Initialize with K and initial array.
         * Build min-heap of size K from initial data.
         */
        KthLargest(int k, int[] initial) {
            this.k = k;
            this.minHeap = new PriorityQueue<>();
            for (int num : initial) add(num);
        }

        /**
         * ADD element to stream and return Kth largest.
         *
         * INTERVIEW LOGIC:
         * - If heap size < K → just add
         * - If new num > root → poll root, add num
         * - Root is always the Kth largest
         *
         * Time: O(log K)
         */
        int add(int num) {
            minHeap.offer(num);
            if (minHeap.size() > k) {
                minHeap.poll(); // Remove smallest → keep only K largest
            }
            return minHeap.peek(); // Root = Kth largest
        }

        int getKthLargest() {
            return minHeap.isEmpty() ? -1 : minHeap.peek();
        }

        List<Integer> getTopK() {
            List<Integer> top = new ArrayList<>(minHeap);
            Collections.sort(top, Collections.reverseOrder());
            return top;
        }
    }

    // ==================== MEDIAN FINDER (Bonus) ====================
    /**
     * MEDIAN in a stream — uses TWO heaps.
     *
     * INTERVIEW CLASSIC (LeetCode 295):
     * - maxHeap: lower half (largest of small numbers → root = median candidate)
     * - minHeap: upper half (smallest of large numbers → root = median candidate)
     *
     * Invariant: maxHeap.size() == minHeap.size() or maxHeap.size() == minHeap.size() + 1
     *
     * Time: O(log N) add, O(1) findMedian
     */
    static class MedianFinder {
        PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Collections.reverseOrder()); // Lower half
        PriorityQueue<Integer> minHeap = new PriorityQueue<>(); // Upper half

        void addNum(int num) {
            maxHeap.offer(num);
            minHeap.offer(maxHeap.poll()); // Balance: ensure upper half has correct elements

            if (minHeap.size() > maxHeap.size()) {
                maxHeap.offer(minHeap.poll()); // Keep maxHeap same or +1 in size
            }
        }

        double findMedian() {
            if (maxHeap.size() > minHeap.size()) return maxHeap.peek();
            return (maxHeap.peek() + minHeap.peek()) / 2.0;
        }
    }

    // ==================== KTH SMALLEST ====================
    /**
     * Kth Smallest — use MAX-heap of size K.
     * The root of max-heap = Kth smallest.
     *
     * Opposite logic of Kth largest!
     */
    static class KthSmallest {
        PriorityQueue<Integer> maxHeap;
        int k;

        KthSmallest(int k) {
            this.k = k;
            this.maxHeap = new PriorityQueue<>(Collections.reverseOrder());
        }

        int add(int num) {
            maxHeap.offer(num);
            if (maxHeap.size() > k) maxHeap.poll();
            return maxHeap.peek();
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Kth Largest Stream Processor (Min-Heap) =====\n");

        // Demo: Kth Largest
        int k = 3;
        int[] initial = {4, 5, 8, 2};
        KthLargest kthLargest = new KthLargest(k, initial);

        System.out.printf("--- Kth Largest (K=%d) ---%n", k);
        System.out.println("  Initial: " + Arrays.toString(initial));
        System.out.println("  Kth largest: " + kthLargest.getKthLargest());
        System.out.println("  Top K: " + kthLargest.getTopK());

        int[] stream = {3, 9, 10, 1, 7, 6};
        System.out.println("\n  Streaming new elements:");
        for (int num : stream) {
            int kth = kthLargest.add(num);
            System.out.printf("    add(%d) → Kth largest = %d  Top K: %s%n",
                num, kth, kthLargest.getTopK());
        }

        // Demo: Median Finder
        System.out.println("\n--- Median Finder ---");
        MedianFinder mf = new MedianFinder();
        int[] medianStream = {5, 15, 1, 3, 8, 7, 9, 10, 6, 11, 4};
        System.out.println("  Stream: " + Arrays.toString(medianStream));
        for (int num : medianStream) {
            mf.addNum(num);
            System.out.printf("    add(%2d) → median = %.1f%n", num, mf.findMedian());
        }

        // Demo: Kth Smallest
        System.out.println("\n--- Kth Smallest (K=3) ---");
        KthSmallest ks = new KthSmallest(3);
        int[] ksStream = {10, 5, 8, 2, 7, 1, 3, 9};
        for (int num : ksStream) {
            int kthSm = ks.add(num);
            System.out.printf("    add(%2d) → 3rd smallest = %d%n", num, kthSm);
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        System.out.println("\n--- Interactive Mode ---");
        System.out.print("  Set K: ");
        int userK = scanner.nextInt(); scanner.nextLine();
        KthLargest userKth = new KthLargest(userK, new int[]{});

        while (running) {
            System.out.println("1. Add number  2. Get Kth largest  3. Show top K  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Number: "); int n = scanner.nextInt();
                    System.out.println("  Kth largest = " + userKth.add(n)); break;
                case 2: System.out.println("  Kth largest = " + userKth.getKthLargest()); break;
                case 3: System.out.println("  Top K: " + userKth.getTopK()); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
