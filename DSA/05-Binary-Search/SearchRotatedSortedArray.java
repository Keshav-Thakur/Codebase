/**
 * ============================================================
 * SEARCH IN ROTATED SORTED ARRAY (LeetCode #33) — Medium
 * ============================================================
 *
 * PROBLEM:
 *   Given a rotated sorted array of unique integers and a target,
 *   return the index of target, or -1 if not found.
 *   You must write an algorithm with O(log N) runtime.
 *   Example: [4,5,6,7,0,1,2], target=0 → return 4
 *
 * BRUTE FORCE:
 *   Linear scan the array for the target.
 *   Time: O(N) | Space: O(1)
 *
 * OPTIMAL APPROACH (Modified Binary Search):
 *   Key insight: Even though the array is rotated, at least ONE HALF
 *   (left or right of mid) is always sorted.
 *
 *   1. Initialize left = 0, right = nums.length - 1.
 *   2. While left <= right:
 *      a. Compute mid = left + (right - left) / 2.
 *      b. If nums[mid] == target → return mid.
 *      c. Determine which half is sorted:
 *         - If nums[left] <= nums[mid] → LEFT half is sorted.
 *           • If target is in [nums[left], nums[mid]) → search left: right = mid - 1.
 *           • Else → search right: left = mid + 1.
 *         - Else → RIGHT half is sorted.
 *           • If target is in (nums[mid], nums[right]] → search right: left = mid + 1.
 *           • Else → search left: right = mid - 1.
 *   3. Return -1 if not found.
 *
 * DRY RUN:  nums = [4, 5, 6, 7, 0, 1, 2], target = 0
 *   left=0, right=6 → mid=3 → nums[3]=7 ≠ 0
 *     nums[0]=4 ≤ nums[3]=7 → left half [4,5,6,7] sorted
 *     target 0 NOT in [4, 7] → search right → left=4
 *   left=4, right=6 → mid=5 → nums[5]=1 ≠ 0
 *     nums[4]=0 ≤ nums[5]=1 → left half [0,1] sorted
 *     target 0 in [0, 1] → search left → right=4
 *   left=4, right=4 → mid=4 → nums[4]=0 == 0 → return 4 ✓
 *
 * DRY RUN:  nums = [4, 5, 6, 7, 0, 1, 2], target = 3
 *   left=0, right=6 → mid=3 → 7 ≠ 3, left sorted, 3 NOT in [4,7] → left=4
 *   left=4, right=6 → mid=5 → 1 ≠ 3, left sorted [0,1], 3 NOT in [0,1] → left=6
 *   left=6, right=6 → mid=6 → 2 ≠ 3 → left=7
 *   left=7 > right=6 → exit → return -1 ✓
 *
 * EDGE CASES:
 *   - Array not rotated → works like normal binary search
 *   - Target at rotation point → handled by sorted-half check
 *   - Single element array → direct comparison
 *   - Target not in array → returns -1
 *   - Two elements rotated → careful with which half is "sorted"
 *
 * INTERVIEW TIPS:
 *   - The key decision: "which half is sorted?" — then ask "is target there?"
 *   - Use nums[left] <= nums[mid] (with <=) to handle the case where
 *     left == mid (e.g., two-element subarray).
 *   - This is one of the most commonly asked binary search problems.
 *   - Follow-up: What if duplicates? (LC #81) → worst case O(N)
 *     because nums[left] == nums[mid] == nums[right] is ambiguous.
 *   - Clearly explain: "I check which half is sorted, then whether
 *     the target falls in that sorted half."
 *
 * ============================================================
 */

public class SearchRotatedSortedArray {

    // ─── BRUTE FORCE: Linear scan ───
    // Time: O(N) | Space: O(1)
    public static int searchBrute(int[] nums, int target) {
        for (int i = 0; i < nums.length; i++) {
            if (nums[i] == target) return i;
        }
        return -1;
    }

    // ─── OPTIMAL: Modified binary search ───
    // Time: O(log N) | Space: O(1)
    public static int search(int[] nums, int target) {
        int left = 0, right = nums.length - 1;

        while (left <= right) {
            int mid = left + (right - left) / 2;

            if (nums[mid] == target) {
                return mid;
            }

            // WHY: Determine which half is sorted.
            // At least one half is ALWAYS properly sorted in a rotated array.
            if (nums[left] <= nums[mid]) {
                // LEFT half [left..mid] is sorted
                if (target >= nums[left] && target < nums[mid]) {
                    // WHY: Target falls within the sorted left half
                    right = mid - 1;
                } else {
                    // WHY: Target is NOT in the sorted left half → must be right
                    left = mid + 1;
                }
            } else {
                // RIGHT half [mid..right] is sorted
                if (target > nums[mid] && target <= nums[right]) {
                    // WHY: Target falls within the sorted right half
                    left = mid + 1;
                } else {
                    // WHY: Target is NOT in the sorted right half → must be left
                    right = mid - 1;
                }
            }
        }

        // INTERVIEW TIP: All elements checked, target not found
        return -1;
    }

    // ─── ALTERNATIVE: Find pivot first, then binary search ───
    // Time: O(log N) | Space: O(1)
    public static int searchWithPivot(int[] nums, int target) {
        int pivot = findPivot(nums);
        int n = nums.length;

        // WHY: Use pivot to determine which half to search
        if (target >= nums[pivot] && target <= nums[n - 1]) {
            return binarySearch(nums, target, pivot, n - 1);
        } else {
            return binarySearch(nums, target, 0, pivot - 1);
        }
    }

    private static int findPivot(int[] nums) {
        int left = 0, right = nums.length - 1;
        while (left < right) {
            int mid = left + (right - left) / 2;
            if (nums[mid] > nums[right]) {
                left = mid + 1;
            } else {
                right = mid;
            }
        }
        return left;
    }

    private static int binarySearch(int[] nums, int target, int left, int right) {
        while (left <= right) {
            int mid = left + (right - left) / 2;
            if (nums[mid] == target) return mid;
            else if (nums[mid] < target) left = mid + 1;
            else right = mid - 1;
        }
        return -1;
    }

    public static void main(String[] args) {
        // Test 1: Target in right half
        int[] nums1 = {4, 5, 6, 7, 0, 1, 2};
        System.out.println("Test 1: " + search(nums1, 0));       // Expected: 4
        System.out.println("Brute:  " + searchBrute(nums1, 0));  // Expected: 4

        // Test 2: Target not found
        System.out.println("Test 2: " + search(nums1, 3));       // Expected: -1

        // Test 3: Target in left half
        System.out.println("Test 3: " + search(nums1, 5));       // Expected: 1

        // Test 4: Not rotated
        int[] nums2 = {1, 2, 3, 4, 5};
        System.out.println("Test 4: " + search(nums2, 3));       // Expected: 2

        // Test 5: Single element — found
        int[] nums3 = {1};
        System.out.println("Test 5: " + search(nums3, 1));       // Expected: 0

        // Test 6: Single element — not found
        System.out.println("Test 6: " + search(nums3, 0));       // Expected: -1

        // Test 7: Two elements rotated
        int[] nums4 = {3, 1};
        System.out.println("Test 7: " + search(nums4, 1));       // Expected: 1

        // Test 8: Pivot approach
        System.out.println("Test 8 (Pivot): " + searchWithPivot(nums1, 0)); // Expected: 4
    }
}
