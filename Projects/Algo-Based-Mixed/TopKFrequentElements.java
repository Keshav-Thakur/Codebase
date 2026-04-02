import java.util.*;

/**
 * ============================================================
 * TOP K FREQUENT ELEMENTS SYSTEM — Heap + HashMap
 * ============================================================
 *
 * CONCEPT: Given a collection of elements, find the K most
 * frequently occurring ones. Classic LeetCode 347.
 *
 * THREE APPROACHES:
 * ┌──────────────────────┬──────────────────┬────────────────┐
 * │ Approach             │ Time             │ Space          │
 * ├──────────────────────┼──────────────────┼────────────────┤
 * │ Sort by frequency    │ O(N log N)       │ O(N)           │
 * │ Min-Heap of size K   │ O(N log K)       │ O(N + K)       │
 * │ Bucket Sort          │ O(N)             │ O(N)           │
 * │ Quickselect          │ O(N) avg         │ O(N)           │
 * └──────────────────────┴──────────────────┴────────────────┘
 *
 * INTERVIEW TIP: Min-Heap approach is the sweet spot:
 * - Better than sorting when K << N
 * - Works on streaming data (online algorithm)
 * - Easy to explain and implement
 *
 * KEY INSIGHT for Min-Heap:
 *   Maintain heap of size K. Poll MINIMUM when size > K.
 *   At end, heap contains K elements with HIGHEST frequency.
 * ============================================================
 */
public class TopKFrequentElements {

    // ==================== APPROACH 1: MIN-HEAP (Optimal) ====================
    /**
     * Find top K frequent elements using Min-Heap.
     *
     * Step 1: Count frequencies → O(N)
     * Step 2: Maintain min-heap of size K → O(N log K)
     *
     * INTERVIEW: Why min-heap, not max-heap?
     * We want to REMOVE the smallest frequency when size > K.
     * After processing all, the K remaining are the top K.
     *
     * Time: O(N log K) — better than O(N log N) sorting when K << N
     * Space: O(N) for frequency map
     */
    public static List<int[]> topKHeap(int[] nums, int k) {
        // Step 1: Count frequencies
        Map<Integer, Integer> freqMap = new HashMap<>();
        for (int num : nums) freqMap.merge(num, 1, Integer::sum);

        // Step 2: Min-heap by frequency, size K
        PriorityQueue<int[]> minHeap = new PriorityQueue<>(
            Comparator.comparingInt(a -> a[1])); // Sort by frequency (ascending)

        for (Map.Entry<Integer, Integer> entry : freqMap.entrySet()) {
            minHeap.offer(new int[]{entry.getKey(), entry.getValue()});
            if (minHeap.size() > k) {
                minHeap.poll(); // Remove element with smallest frequency
            }
        }

        // Collect results (highest frequency first)
        List<int[]> result = new ArrayList<>();
        while (!minHeap.isEmpty()) result.add(minHeap.poll());
        Collections.reverse(result);
        return result;
    }

    // ==================== APPROACH 2: BUCKET SORT (O(N)) ====================
    /**
     * Bucket Sort approach — O(N) time!
     *
     * INTERVIEW: Frequencies range from 1 to N, so use frequency
     * as index into bucket array. Each bucket holds elements with
     * that frequency.
     *
     * bucket[i] = list of elements with frequency i
     * Walk buckets from high to low, collect K elements.
     *
     * Time: O(N), Space: O(N)
     */
    @SuppressWarnings("unchecked")
    public static List<int[]> topKBucketSort(int[] nums, int k) {
        Map<Integer, Integer> freqMap = new HashMap<>();
        for (int num : nums) freqMap.merge(num, 1, Integer::sum);

        // Buckets: index = frequency, value = list of elements
        List<Integer>[] buckets = new List[nums.length + 1];
        for (int i = 0; i <= nums.length; i++) buckets[i] = new ArrayList<>();

        for (Map.Entry<Integer, Integer> entry : freqMap.entrySet()) {
            buckets[entry.getValue()].add(entry.getKey());
        }

        // Collect from highest frequency bucket downward
        List<int[]> result = new ArrayList<>();
        for (int freq = buckets.length - 1; freq >= 0 && result.size() < k; freq--) {
            for (int num : buckets[freq]) {
                result.add(new int[]{num, freq});
                if (result.size() == k) break;
            }
        }
        return result;
    }

    // ==================== APPROACH 3: QUICKSELECT ====================
    /**
     * Quickselect-based approach — O(N) average.
     *
     * INTERVIEW: Same idea as finding K-th largest in unsorted array.
     * Partition frequencies; only recurse into the side containing
     * the K-th element. Average O(N), worst O(N²).
     */
    public static List<int[]> topKQuickSelect(int[] nums, int k) {
        Map<Integer, Integer> freqMap = new HashMap<>();
        for (int num : nums) freqMap.merge(num, 1, Integer::sum);

        int[][] entries = new int[freqMap.size()][2];
        int idx = 0;
        for (Map.Entry<Integer, Integer> e : freqMap.entrySet())
            entries[idx++] = new int[]{e.getKey(), e.getValue()};

        // Quickselect to find top K by frequency
        quickSelect(entries, 0, entries.length - 1, entries.length - k);

        List<int[]> result = new ArrayList<>();
        for (int i = entries.length - k; i < entries.length; i++)
            result.add(entries[i]);
        result.sort((a, b) -> b[1] - a[1]); // Sort by freq descending
        return result;
    }

    private static void quickSelect(int[][] arr, int lo, int hi, int target) {
        if (lo >= hi) return;
        int pivot = partition(arr, lo, hi);
        if (pivot == target) return;
        else if (pivot < target) quickSelect(arr, pivot + 1, hi, target);
        else quickSelect(arr, lo, pivot - 1, target);
    }

    private static int partition(int[][] arr, int lo, int hi) {
        int pivotFreq = arr[hi][1];
        int i = lo;
        for (int j = lo; j < hi; j++) {
            if (arr[j][1] <= pivotFreq) {
                int[] tmp = arr[i]; arr[i] = arr[j]; arr[j] = tmp;
                i++;
            }
        }
        int[] tmp = arr[i]; arr[i] = arr[hi]; arr[hi] = tmp;
        return i;
    }

    // ==================== STRING VERSION ====================
    public static List<Map.Entry<String, Integer>> topKStrings(String[] words, int k) {
        Map<String, Integer> freq = new HashMap<>();
        for (String w : words) freq.merge(w, 1, Integer::sum);

        PriorityQueue<Map.Entry<String, Integer>> heap = new PriorityQueue<>(
            (a, b) -> a.getValue().equals(b.getValue()) ?
                b.getKey().compareTo(a.getKey()) : // Tie-break: lexicographic
                a.getValue() - b.getValue());

        for (Map.Entry<String, Integer> entry : freq.entrySet()) {
            heap.offer(entry);
            if (heap.size() > k) heap.poll();
        }

        List<Map.Entry<String, Integer>> result = new ArrayList<>();
        while (!heap.isEmpty()) result.add(heap.poll());
        Collections.reverse(result);
        return result;
    }

    // ==================== DISPLAY ====================
    private static void printResults(String label, List<int[]> results) {
        System.out.printf("  %s:%n", label);
        for (int[] r : results)
            System.out.printf("    Element %d → frequency %d%n", r[0], r[1]);
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Top K Frequent Elements System (Heap + HashMap) =====\n");

        int[] nums = {1, 1, 1, 2, 2, 3, 3, 3, 3, 4, 4, 5, 5, 5, 5, 5, 6, 7, 7};
        int k = 3;

        System.out.println("  Input: " + Arrays.toString(nums));
        System.out.println("  K = " + k);

        System.out.println("\n--- Approach 1: Min-Heap O(N log K) ---");
        printResults("Top " + k, topKHeap(nums, k));

        System.out.println("\n--- Approach 2: Bucket Sort O(N) ---");
        printResults("Top " + k, topKBucketSort(nums, k));

        System.out.println("\n--- Approach 3: QuickSelect O(N) avg ---");
        printResults("Top " + k, topKQuickSelect(nums, k));

        // String version
        System.out.println("\n--- Top K Words ---");
        String[] words = {"the", "day", "is", "the", "sunny", "the", "is",
                          "sunny", "day", "day", "day", "is"};
        System.out.println("  Words: " + Arrays.toString(words));
        topKStrings(words, 3).forEach(e ->
            System.out.printf("    '%s' → %d%n", e.getKey(), e.getValue()));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Top K from numbers  2. Top K from words  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Enter numbers (space-separated): ");
                    int[] input = Arrays.stream(scanner.nextLine().split("\\s+"))
                        .mapToInt(Integer::parseInt).toArray();
                    System.out.print("  K: "); int kn = Integer.parseInt(scanner.nextLine());
                    printResults("Heap", topKHeap(input, kn));
                    printResults("Bucket", topKBucketSort(input, kn));
                    break;
                case 2:
                    System.out.print("  Enter words (space-separated): ");
                    String[] ws = scanner.nextLine().split("\\s+");
                    System.out.print("  K: "); int kw = Integer.parseInt(scanner.nextLine());
                    topKStrings(ws, kw).forEach(e ->
                        System.out.printf("    '%s' → %d%n", e.getKey(), e.getValue()));
                    break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
