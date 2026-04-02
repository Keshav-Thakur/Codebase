/**
 * ============================================================
 * TOP K FREQUENT ELEMENTS (LeetCode #347) — Medium
 * ============================================================
 * PROBLEM:
 * Given an integer array nums and an integer k, return the k
 * most frequent elements. You may return the answer in any order.
 * It is guaranteed that the answer is unique.
 *
 * BRUTE FORCE:
 * Count frequencies with HashMap, sort entries by frequency, take top k.
 * Time: O(N log N) | Space: O(N)
 *
 * OPTIMAL APPROACH 1 — Bucket Sort:
 * 1. Count frequency of each element using HashMap.
 * 2. Create bucket array where index = frequency, value = list of elements.
 * 3. Iterate buckets from highest frequency down, collect k elements.
 * Time: O(N) | Space: O(N)
 *
 * OPTIMAL APPROACH 2 — Min Heap:
 * 1. Count frequencies with HashMap.
 * 2. Use a min-heap of size k. For each entry, add to heap.
 *    If heap size > k, remove the minimum.
 * 3. Heap contains top k frequent elements.
 * Time: O(N log K) | Space: O(N)
 *
 * DRY RUN (Bucket Sort): nums = [1,1,1,2,2,3], k = 2
 *   Frequency: {1:3, 2:2, 3:1}
 *   Buckets: [0]=[], [1]=[3], [2]=[2], [3]=[1], [4]=[], [5]=[], [6]=[]
 *   Iterate from index 6 down: index 3 → add 1, index 2 → add 2
 *   Result: [1, 2] ✓
 *
 * EDGE CASES:
 * - k equals number of unique elements (return all)
 * - k = 1 (return the single most frequent)
 * - All elements have same frequency
 * - Array with single element
 *
 * INTERVIEW TIPS:
 * - Know BOTH bucket sort and heap approaches
 * - Bucket sort is O(N) but uses O(N) space for buckets
 * - Heap is O(N log K) which is better when K << N
 * - Follow-up: What if elements are streaming? → Heap approach
 * - Follow-up: Top K frequent words (#692) — adds lexicographic ordering
 * - Quick Select is another O(N) average approach (like quicksort partition)
 * ============================================================
 */

import java.util.*;

public class TopKFrequentElements {

    /**
     * BRUTE FORCE: HashMap + Sort by frequency
     * Time: O(N log N) | Space: O(N)
     */
    public static int[] topKFrequentBrute(int[] nums, int k) {
        // Step 1: Count frequencies
        Map<Integer, Integer> freq = new HashMap<>();
        for (int num : nums) {
            freq.put(num, freq.getOrDefault(num, 0) + 1);
        }

        // Step 2: Sort entries by frequency (descending)
        List<Map.Entry<Integer, Integer>> entries = new ArrayList<>(freq.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());

        // Step 3: Take top k
        int[] result = new int[k];
        for (int i = 0; i < k; i++) {
            result[i] = entries.get(i).getKey();
        }
        return result;
    }

    /**
     * OPTIMAL: Bucket Sort approach
     * Time: O(N) | Space: O(N)
     */
    @SuppressWarnings("unchecked")
    public static int[] topKFrequentBucket(int[] nums, int k) {
        // Step 1: Count frequencies
        Map<Integer, Integer> freq = new HashMap<>();
        for (int num : nums) {
            freq.put(num, freq.getOrDefault(num, 0) + 1);
        }

        // Step 2: Create buckets — index represents frequency
        // WHY: Max possible frequency = nums.length (all elements same)
        // So we need array of size nums.length + 1
        List<Integer>[] buckets = new ArrayList[nums.length + 1];
        for (int i = 0; i < buckets.length; i++) {
            buckets[i] = new ArrayList<>();
        }

        // WHY: Place each number in the bucket matching its frequency
        for (Map.Entry<Integer, Integer> entry : freq.entrySet()) {
            buckets[entry.getValue()].add(entry.getKey());
        }

        // Step 3: Collect from highest frequency bucket down
        // INTERVIEW TIP: Iterate backwards — highest frequency first
        int[] result = new int[k];
        int idx = 0;
        for (int i = buckets.length - 1; i >= 0 && idx < k; i--) {
            for (int num : buckets[i]) {
                if (idx < k) {
                    result[idx++] = num;
                }
            }
        }
        return result;
    }

    /**
     * ALTERNATIVE OPTIMAL: Min Heap approach
     * Time: O(N log K) | Space: O(N)
     */
    public static int[] topKFrequentHeap(int[] nums, int k) {
        // Step 1: Count frequencies
        Map<Integer, Integer> freq = new HashMap<>();
        for (int num : nums) {
            freq.put(num, freq.getOrDefault(num, 0) + 1);
        }

        // Step 2: Min heap of size k — keeps k most frequent
        // WHY: Min heap (not max) so we can efficiently remove least frequent
        // When heap size exceeds k, the least frequent element gets popped
        PriorityQueue<Integer> minHeap = new PriorityQueue<>(
            (a, b) -> freq.get(a) - freq.get(b)
        );

        for (int num : freq.keySet()) {
            minHeap.offer(num);
            // INTERVIEW TIP: Maintain heap size at k
            // This keeps time at O(N log K) instead of O(N log N)
            if (minHeap.size() > k) {
                minHeap.poll(); // Remove least frequent
            }
        }

        // Step 3: Extract results from heap
        int[] result = new int[k];
        for (int i = 0; i < k; i++) {
            result[i] = minHeap.poll();
        }
        return result;
    }

    public static void main(String[] args) {
        // Test Case 1: Standard case
        int[] nums1 = {1, 1, 1, 2, 2, 3};
        System.out.println("Test 1 (Bucket): " + Arrays.toString(topKFrequentBucket(nums1, 2)));
        System.out.println("Test 1 (Heap):   " + Arrays.toString(topKFrequentHeap(nums1, 2)));
        // Expected: [1, 2] (order may vary)

        // Test Case 2: k = 1
        int[] nums2 = {1};
        System.out.println("Test 2: " + Arrays.toString(topKFrequentBucket(nums2, 1)));
        // Expected: [1]

        // Test Case 3: All same frequency
        int[] nums3 = {1, 2, 3};
        System.out.println("Test 3: " + Arrays.toString(topKFrequentBucket(nums3, 2)));
        // Expected: any 2 of [1, 2, 3]

        // Test Case 4: Negative numbers
        int[] nums4 = {-1, -1, -1, 2, 2, 3, 3, 3, 3};
        System.out.println("Test 4: " + Arrays.toString(topKFrequentBucket(nums4, 2)));
        // Expected: [3, -1] (order may vary)

        // Verify brute force
        System.out.println("Brute:  " + Arrays.toString(topKFrequentBrute(nums1, 2)));
    }
}
