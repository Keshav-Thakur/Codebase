/**
 * ============================================================
 * FIND MINIMUM IN ROTATED SORTED ARRAY (LeetCode #153) — Medium
 * ============================================================
 *
 * PROBLEM:
 *   Given a sorted array of unique elements that has been rotated
 *   between 1 and n times, find the minimum element.
 *   You must write an algorithm that runs in O(log N) time.
 *   Example: [4,5,6,7,0,1,2] → min is 0
 *
 * BRUTE FORCE:
 *   Scan the entire array to find the minimum.
 *   Time: O(N) | Space: O(1)
 *
 * OPTIMAL APPROACH (Binary Search):
 *   Key insight: In a rotated sorted array, the minimum element is
 *   the "inflection point" where the order breaks.
 *
 *   1. Initialize left = 0, right = nums.length - 1.
 *   2. While left < right:
 *      a. Compute mid = left + (right - left) / 2.
 *      b. If nums[mid] > nums[right]:
 *         → The minimum is in the RIGHT half (the rotation broke the order here).
 *         → left = mid + 1.
 *      c. Else (nums[mid] <= nums[right]):
 *         → mid could be the minimum, or min is to the left.
 *         → right = mid (don't skip mid — it might be the answer).
 *   3. When left == right, that's the minimum.
 *
 * DRY RUN:  nums = [3, 4, 5, 1, 2]
 *   left=0, right=4 → mid=2 → nums[2]=5 > nums[4]=2 → left=3
 *   left=3, right=4 → mid=3 → nums[3]=1 ≤ nums[4]=2 → right=3
 *   left=3, right=3 → exit → nums[3] = 1 ✓
 *
 * DRY RUN:  nums = [1, 2, 3, 4, 5] (not rotated, or rotated n times)
 *   left=0, right=4 → mid=2 → nums[2]=3 ≤ nums[4]=5 → right=2
 *   left=0, right=2 → mid=1 → nums[1]=2 ≤ nums[2]=3 → right=1
 *   left=0, right=1 → mid=0 → nums[0]=1 ≤ nums[1]=2 → right=0
 *   left=0, right=0 → exit → nums[0] = 1 ✓
 *
 * EDGE CASES:
 *   - Array not rotated (already sorted) → first element is min
 *   - Array of size 1 → that element is the min
 *   - Array of size 2 → one comparison determines min
 *   - Rotation by exactly 1 position → min is last element moved to front
 *
 * INTERVIEW TIPS:
 *   - Use left < right (NOT left <= right) — we converge to one element.
 *   - Compare nums[mid] with nums[right], NOT nums[left].
 *     Using nums[left] doesn't reliably tell you which half has the min.
 *   - right = mid (not mid-1) because mid itself could be the minimum.
 *   - Follow-up: What if duplicates exist? (LC #154) → worst case O(N)
 *     because you can't distinguish which half to eliminate.
 *   - This problem is the "find pivot" building block for Search in Rotated
 *     Sorted Array (LC #33).
 *
 * ============================================================
 */

public class FindMinRotatedSortedArray {

    // ─── BRUTE FORCE: Linear scan ───
    // Time: O(N) | Space: O(1)
    public static int findMinBrute(int[] nums) {
        int min = nums[0];
        for (int num : nums) {
            min = Math.min(min, num);
        }
        return min;
    }

    // ─── OPTIMAL: Binary search ───
    // Time: O(log N) | Space: O(1)
    public static int findMin(int[] nums) {
        int left = 0, right = nums.length - 1;

        // WHY: left < right, not <=, because we converge left and right
        // to the SAME index (the minimum)
        while (left < right) {
            int mid = left + (right - left) / 2;

            if (nums[mid] > nums[right]) {
                // WHY: If mid > right, the array wraps around between mid and right.
                // The minimum MUST be in (mid, right] — so skip mid.
                left = mid + 1;
            } else {
                // WHY: If mid <= right, this half is properly sorted.
                // The minimum is at mid or to its left.
                // DON'T do right = mid - 1 because mid could be the minimum!
                right = mid;
            }
        }

        // INTERVIEW TIP: When left == right, both point to the minimum
        return nums[left];
    }

    // ─── ALTERNATIVE: Find the pivot point, then return nums[pivot] ───
    // Time: O(log N) | Space: O(1)
    public static int findMinPivot(int[] nums) {
        // WHY: If array is already sorted (no rotation), return first element
        if (nums[0] <= nums[nums.length - 1]) {
            return nums[0];
        }

        int left = 0, right = nums.length - 1;

        while (left <= right) {
            int mid = left + (right - left) / 2;

            // WHY: If nums[mid] > nums[mid+1], then mid+1 is the pivot (minimum)
            if (mid < nums.length - 1 && nums[mid] > nums[mid + 1]) {
                return nums[mid + 1];
            }
            // WHY: If nums[mid-1] > nums[mid], then mid is the pivot
            if (mid > 0 && nums[mid - 1] > nums[mid]) {
                return nums[mid];
            }

            if (nums[mid] >= nums[0]) {
                // WHY: Left side is sorted → pivot is to the right
                left = mid + 1;
            } else {
                right = mid - 1;
            }
        }

        return nums[0];
    }

    public static void main(String[] args) {
        // Test 1: Standard rotated array
        int[] nums1 = {3, 4, 5, 1, 2};
        System.out.println("Test 1: " + findMin(nums1));       // Expected: 1
        System.out.println("Brute:  " + findMinBrute(nums1));  // Expected: 1

        // Test 2: Rotated at different point
        int[] nums2 = {4, 5, 6, 7, 0, 1, 2};
        System.out.println("Test 2: " + findMin(nums2));       // Expected: 0

        // Test 3: Not rotated (sorted)
        int[] nums3 = {1, 2, 3, 4, 5};
        System.out.println("Test 3: " + findMin(nums3));       // Expected: 1

        // Test 4: Rotated once
        int[] nums4 = {2, 1};
        System.out.println("Test 4: " + findMin(nums4));       // Expected: 1

        // Test 5: Single element
        int[] nums5 = {1};
        System.out.println("Test 5: " + findMin(nums5));       // Expected: 1

        // Test 6: Minimum at the end
        int[] nums6 = {2, 3, 4, 5, 1};
        System.out.println("Test 6: " + findMin(nums6));       // Expected: 1

        // Test 7: Pivot approach
        System.out.println("Test 7 (Pivot): " + findMinPivot(nums2)); // Expected: 0
    }
}
