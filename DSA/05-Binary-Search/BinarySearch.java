/**
 * ============================================================
 * BINARY SEARCH (LeetCode #704) — Easy
 * ============================================================
 *
 * PROBLEM:
 *   Given a sorted array of integers nums and a target value,
 *   return the index of target if found, otherwise return -1.
 *   You must write an algorithm with O(log N) runtime.
 *
 * BRUTE FORCE:
 *   Linear scan through the array checking each element.
 *   Time: O(N) | Space: O(1)
 *
 * OPTIMAL APPROACH (Binary Search — Iterative):
 *   1. Initialize left = 0, right = nums.length - 1.
 *   2. While left <= right:
 *      a. Compute mid = left + (right - left) / 2.
 *      b. If nums[mid] == target → return mid.
 *      c. If nums[mid] < target → target is in the right half → left = mid + 1.
 *      d. If nums[mid] > target → target is in the left half → right = mid - 1.
 *   3. If loop ends, target not found → return -1.
 *
 * OPTIMAL APPROACH (Binary Search — Recursive):
 *   Same logic, but pass left/right as parameters and recurse on the half.
 *   Base case: left > right → return -1.
 *
 * DRY RUN:  nums = [-1, 0, 3, 5, 9, 12], target = 9
 *   left=0, right=5  → mid=2 → nums[2]=3 < 9  → left=3
 *   left=3, right=5  → mid=4 → nums[4]=9 == 9  → return 4 ✓
 *
 * DRY RUN:  nums = [-1, 0, 3, 5, 9, 12], target = 2
 *   left=0, right=5  → mid=2 → nums[2]=3 > 2  → right=1
 *   left=0, right=1  → mid=0 → nums[0]=-1 < 2 → left=1
 *   left=1, right=1  → mid=1 → nums[1]=0 < 2  → left=2
 *   left=2, right=1  → left > right → return -1 ✓
 *
 * EDGE CASES:
 *   - Array of size 1 → check the single element
 *   - Target smaller than all elements → return -1
 *   - Target larger than all elements → return -1
 *   - Target at very first or last index
 *
 * INTERVIEW TIPS:
 *   - This is THE foundational binary search — nail it perfectly.
 *   - Always use mid = left + (right - left) / 2 to avoid overflow.
 *   - Know both iterative (preferred) and recursive versions.
 *   - Iterative avoids O(log N) stack space overhead.
 *   - Common follow-up: "Find first/last occurrence" → modified binary search.
 *   - Off-by-one errors are the #1 bug — be precise with left <= right
 *     vs left < right, and mid+1 / mid-1.
 *
 * ============================================================
 */

public class BinarySearch {

    // ─── BRUTE FORCE: Linear scan ───
    // Time: O(N) | Space: O(1)
    public static int searchBrute(int[] nums, int target) {
        for (int i = 0; i < nums.length; i++) {
            if (nums[i] == target) return i;
        }
        return -1;
    }

    // ─── OPTIMAL: Iterative Binary Search ───
    // Time: O(log N) | Space: O(1)
    public static int search(int[] nums, int target) {
        int left = 0, right = nums.length - 1;

        // WHY: left <= right, not <, because a single-element range [x, x] is valid
        while (left <= right) {
            // WHY: left + (right - left) / 2 avoids integer overflow
            // (left + right) could exceed Integer.MAX_VALUE
            int mid = left + (right - left) / 2;

            if (nums[mid] == target) {
                return mid;
            } else if (nums[mid] < target) {
                // WHY: nums[mid] is too small — target must be to the right
                left = mid + 1;
            } else {
                // WHY: nums[mid] is too large — target must be to the left
                right = mid - 1;
            }
        }

        // INTERVIEW TIP: If we exit the loop, target doesn't exist in the array
        return -1;
    }

    // ─── ALTERNATIVE: Recursive Binary Search ───
    // Time: O(log N) | Space: O(log N) — recursion stack
    public static int searchRecursive(int[] nums, int target) {
        return binarySearchHelper(nums, target, 0, nums.length - 1);
    }

    private static int binarySearchHelper(int[] nums, int target, int left, int right) {
        // WHY: Base case — search space exhausted
        if (left > right) return -1;

        int mid = left + (right - left) / 2;

        if (nums[mid] == target) {
            return mid;
        } else if (nums[mid] < target) {
            // INTERVIEW TIP: Only one recursive call → tail-recursion friendly
            return binarySearchHelper(nums, target, mid + 1, right);
        } else {
            return binarySearchHelper(nums, target, left, mid - 1);
        }
    }

    public static void main(String[] args) {
        // Test 1: Target in the middle
        int[] nums1 = {-1, 0, 3, 5, 9, 12};
        System.out.println("Test 1 (Iterative): " + search(nums1, 9));           // Expected: 4
        System.out.println("Test 1 (Recursive): " + searchRecursive(nums1, 9));  // Expected: 4
        System.out.println("Test 1 (Brute):     " + searchBrute(nums1, 9));      // Expected: 4

        // Test 2: Target not found
        System.out.println("Test 2: " + search(nums1, 2));           // Expected: -1

        // Test 3: Target at first index
        System.out.println("Test 3: " + search(nums1, -1));          // Expected: 0

        // Test 4: Target at last index
        System.out.println("Test 4: " + search(nums1, 12));          // Expected: 5

        // Test 5: Single element — found
        int[] nums2 = {5};
        System.out.println("Test 5: " + search(nums2, 5));           // Expected: 0

        // Test 6: Single element — not found
        System.out.println("Test 6: " + search(nums2, 3));           // Expected: -1

        // Test 7: Two elements
        int[] nums3 = {2, 5};
        System.out.println("Test 7: " + search(nums3, 5));           // Expected: 1
    }
}
