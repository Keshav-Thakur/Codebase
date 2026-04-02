/*
 * PROBLEM: Kth Largest Element in an Array (LeetCode #215) — Medium
 * Given an integer array nums and an integer k, return the kth largest element.
 * Note: it is the kth largest in sorted order, not the kth distinct element.
 *
 * BRUTE FORCE: Sort the array descending, return nums[k-1]. O(N log N) time, O(1) space.
 *
 * OPTIMAL APPROACH 1 — Min-Heap of size K:
 *   - Maintain a min-heap of size K.
 *   - For each element, push it onto the heap. If heap size > K, pop the smallest.
 *   - After processing all elements, the root of the heap = Kth largest.
 *   - Time: O(N log K), Space: O(K)
 *
 * OPTIMAL APPROACH 2 — QuickSelect (Lomuto partition):
 *   - Partition around a random pivot. If pivot lands at index N-K, that's the answer.
 *   - If pivot index < N-K, recurse on right half. If > N-K, recurse on left half.
 *   - Time: O(N) average, O(N²) worst case. Space: O(1).
 *
 * DRY RUN (Heap approach, K=2):
 *   nums = [3,2,1,5,6,4]
 *   Process 3 → heap: [3]
 *   Process 2 → heap: [2,3]
 *   Process 1 → heap: [1,2,3] → size > 2, pop 1 → heap: [2,3]
 *   Process 5 → heap: [2,3,5] → pop 2 → heap: [3,5]
 *   Process 6 → heap: [3,5,6] → pop 3 → heap: [5,6]
 *   Process 4 → heap: [4,5,6] → pop 4 → heap: [5,6]
 *   Root = 5 → 2nd largest ✓
 *
 * EDGE CASES:
 *   - k = 1 → return the maximum element
 *   - k = nums.length → return the minimum element
 *   - All elements are the same → return that element
 *   - Array has negative numbers → works the same way
 *
 * INTERVIEW TIPS:
 *   - Start with the heap approach — it's clean and easy to explain.
 *   - Mention QuickSelect for O(N) average — shows depth of knowledge.
 *   - If asked about worst case, mention randomized pivot for QuickSelect.
 *   - Heap approach works for streaming data; QuickSelect needs all data upfront.
 */

import java.util.PriorityQueue;
import java.util.Random;

public class KthLargestElement {

    // ======================== APPROACH 1: Min-Heap ========================
    public static int findKthLargestHeap(int[] nums, int k) {
        // WHY: Min-heap of size K — the root is always the Kth largest among elements seen
        PriorityQueue<Integer> minHeap = new PriorityQueue<>();

        for (int num : nums) {
            minHeap.offer(num);
            // WHY: Once heap exceeds size K, remove the smallest — it can't be in top K
            if (minHeap.size() > k) {
                minHeap.poll();
            }
        }

        // INTERVIEW TIP: Root of min-heap of size K = Kth largest element
        return minHeap.peek();
    }

    // ======================== APPROACH 2: QuickSelect ========================
    public static int findKthLargestQuickSelect(int[] nums, int k) {
        // WHY: Kth largest = element at index (n - k) in sorted order
        int targetIndex = nums.length - k;
        return quickSelect(nums, 0, nums.length - 1, targetIndex);
    }

    private static int quickSelect(int[] nums, int left, int right, int targetIndex) {
        if (left == right) return nums[left];

        // WHY: Random pivot avoids O(N²) on sorted/nearly-sorted input
        Random rand = new Random();
        int pivotIdx = left + rand.nextInt(right - left + 1);
        pivotIdx = partition(nums, left, right, pivotIdx);

        if (pivotIdx == targetIndex) {
            return nums[pivotIdx];
        } else if (pivotIdx < targetIndex) {
            // INTERVIEW TIP: Only recurse on one side — this is why average is O(N)
            return quickSelect(nums, pivotIdx + 1, right, targetIndex);
        } else {
            return quickSelect(nums, left, pivotIdx - 1, targetIndex);
        }
    }

    private static int partition(int[] nums, int left, int right, int pivotIdx) {
        int pivotVal = nums[pivotIdx];
        // WHY: Move pivot to end so it doesn't interfere with partitioning
        swap(nums, pivotIdx, right);
        int storeIdx = left;

        for (int i = left; i < right; i++) {
            if (nums[i] < pivotVal) {
                swap(nums, i, storeIdx);
                storeIdx++;
            }
        }
        // WHY: Place pivot at its final sorted position
        swap(nums, storeIdx, right);
        return storeIdx;
    }

    private static void swap(int[] nums, int i, int j) {
        int temp = nums[i];
        nums[i] = nums[j];
        nums[j] = temp;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[] nums1 = {3, 2, 1, 5, 6, 4};
        System.out.println("Heap  — Kth largest (k=2): " + findKthLargestHeap(nums1, 2));          // 5
        System.out.println("QSelect — Kth largest (k=2): " + findKthLargestQuickSelect(new int[]{3,2,1,5,6,4}, 2)); // 5

        // Test 2: k = 1 (maximum)
        int[] nums2 = {3, 2, 3, 1, 2, 4, 5, 5, 6};
        System.out.println("Heap  — Kth largest (k=1): " + findKthLargestHeap(nums2, 1));           // 6

        // Test 3: k = length (minimum)
        int[] nums3 = {7, 10, 4, 3, 20, 15};
        System.out.println("Heap  — Kth largest (k=6): " + findKthLargestHeap(nums3, 6));           // 3

        // Test 4: All same elements
        int[] nums4 = {5, 5, 5, 5};
        System.out.println("Heap  — All same (k=2): " + findKthLargestHeap(nums4, 2));              // 5

        // Test 5: Negative numbers
        int[] nums5 = {-1, -3, -2, -5, -4};
        System.out.println("Heap  — Negatives (k=2): " + findKthLargestHeap(nums5, 2));             // -2

        // Test 6: Single element
        int[] nums6 = {42};
        System.out.println("Heap  — Single (k=1): " + findKthLargestHeap(nums6, 1));                // 42
    }
}
