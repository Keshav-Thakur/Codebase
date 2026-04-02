/**
 * ============================================================
 * MEDIAN OF TWO SORTED ARRAYS (LeetCode #4) — Hard
 * ============================================================
 *
 * PROBLEM:
 *   Given two sorted arrays nums1 and nums2 of size m and n,
 *   return the median of the two sorted arrays.
 *   Overall run time complexity must be O(log(m+n)).
 *
 * BRUTE FORCE:
 *   Merge both arrays into one sorted array, then pick the median.
 *   Time: O(M + N) | Space: O(M + N)
 *
 * OPTIMAL APPROACH (Binary Search on Partition):
 *   Goal: Partition both arrays into left and right halves such that:
 *     - left half has exactly (m+n+1)/2 elements total
 *     - every element on the left ≤ every element on the right
 *
 *   1. Always binary search on the SMALLER array (for efficiency).
 *   2. Let i = partition index in nums1, j = partition index in nums2.
 *      j = (m + n + 1) / 2 - i
 *   3. We need:  nums1[i-1] ≤ nums2[j]  AND  nums2[j-1] ≤ nums1[i]
 *      - If nums1[i-1] > nums2[j] → i is too big → move left.
 *      - If nums2[j-1] > nums1[i] → i is too small → move right.
 *   4. Once correct partition found:
 *      - leftMax  = max(nums1[i-1], nums2[j-1])
 *      - rightMin = min(nums1[i], nums2[j])
 *      - If (m+n) is odd → median = leftMax
 *      - If (m+n) is even → median = (leftMax + rightMin) / 2.0
 *
 * DRY RUN:  nums1 = [1, 3], nums2 = [2]
 *   m=2, n=1, total=3, half=(3+1)/2=2
 *   Binary search on nums1 (smaller): left=0, right=2
 *   mid: i=1, j=2-1=1
 *     left1=nums1[0]=1, left2=nums2[0]=2, right1=nums1[1]=3, right2=∞
 *     left1(1) ≤ right2(∞) ✓ AND left2(2) ≤ right1(3) ✓ → found!
 *     Odd total → median = max(left1, left2) = max(1, 2) = 2 ✓
 *
 * DRY RUN:  nums1 = [1, 2], nums2 = [3, 4]
 *   m=2, n=2, total=4, half=(4+1)/2=2
 *   i=1, j=2-1=1
 *     left1=1, left2=3, right1=2, right2=4
 *     left1(1) ≤ right2(4) ✓ BUT left2(3) > right1(2) → i too small → left=2
 *   i=2, j=2-2=0
 *     left1=2, left2=-∞, right1=∞, right2=3
 *     left1(2) ≤ right2(3) ✓ AND left2(-∞) ≤ right1(∞) ✓ → found!
 *     Even total → median = (max(2,-∞) + min(∞,3)) / 2 = (2+3)/2 = 2.5 ✓
 *
 * EDGE CASES:
 *   - One array is empty → median of the other array
 *   - Arrays of different lengths → binary search on the shorter one
 *   - All elements in one array smaller than all in the other
 *   - Single element arrays → direct calculation
 *   - Arrays with same elements
 *
 * INTERVIEW TIPS:
 *   - This is one of the HARDEST binary search problems. Practice heavily.
 *   - Always binary search on the SMALLER array → O(log(min(m,n))).
 *   - Use -∞ and +∞ as sentinels for out-of-bounds partition edges.
 *   - The concept: "partitioning into left-half and right-half of the
 *     combined sorted array WITHOUT actually merging."
 *   - If you forget the formula, think: "I want half the elements on
 *     the left side. If I take i from nums1, I need (half - i) from nums2."
 *   - Explain the invariant: leftMax ≤ rightMin across both arrays.
 *
 * ============================================================
 */

public class MedianOfTwoSortedArrays {

    // ─── BRUTE FORCE: Merge and find median ───
    // Time: O(M + N) | Space: O(M + N)
    public static double findMedianBrute(int[] nums1, int[] nums2) {
        int m = nums1.length, n = nums2.length;
        int[] merged = new int[m + n];

        // WHY: Standard merge sort merge step
        int i = 0, j = 0, k = 0;
        while (i < m && j < n) {
            if (nums1[i] <= nums2[j]) {
                merged[k++] = nums1[i++];
            } else {
                merged[k++] = nums2[j++];
            }
        }
        while (i < m) merged[k++] = nums1[i++];
        while (j < n) merged[k++] = nums2[j++];

        int total = m + n;
        if (total % 2 == 1) {
            return merged[total / 2];
        } else {
            return (merged[total / 2 - 1] + merged[total / 2]) / 2.0;
        }
    }

    // ─── OPTIMAL: Binary search on partition ───
    // Time: O(log(min(M, N))) | Space: O(1)
    public static double findMedianSortedArrays(int[] nums1, int[] nums2) {
        // WHY: Always binary search on the smaller array for O(log(min(m,n)))
        if (nums1.length > nums2.length) {
            return findMedianSortedArrays(nums2, nums1);
        }

        int m = nums1.length;
        int n = nums2.length;
        int half = (m + n + 1) / 2;

        int left = 0, right = m;

        while (left <= right) {
            // WHY: i = how many elements we take from nums1 into the left partition
            int i = left + (right - left) / 2;
            // WHY: j = remaining elements needed from nums2 to fill left partition
            int j = half - i;

            // WHY: Use -∞ and +∞ for out-of-bounds to handle edge partitions
            int left1  = (i > 0) ? nums1[i - 1] : Integer.MIN_VALUE;
            int right1 = (i < m) ? nums1[i]     : Integer.MAX_VALUE;
            int left2  = (j > 0) ? nums2[j - 1] : Integer.MIN_VALUE;
            int right2 = (j < n) ? nums2[j]     : Integer.MAX_VALUE;

            // WHY: Correct partition found when all left elements ≤ all right elements
            if (left1 <= right2 && left2 <= right1) {
                // INTERVIEW TIP: Odd vs even total determines the formula
                if ((m + n) % 2 == 1) {
                    // WHY: Odd total → median is the max of the left partition
                    return Math.max(left1, left2);
                } else {
                    // WHY: Even total → median is average of left-max and right-min
                    return (Math.max(left1, left2) + Math.min(right1, right2)) / 2.0;
                }
            } else if (left1 > right2) {
                // WHY: Too many elements from nums1 → move partition left
                right = i - 1;
            } else {
                // WHY: Too few elements from nums1 → move partition right
                left = i + 1;
            }
        }

        // INTERVIEW TIP: Should never reach here if inputs are valid sorted arrays
        return -1;
    }

    // ─── ALTERNATIVE: O(M+N) without full merge — count to median position ───
    // Time: O(M + N) | Space: O(1)
    public static double findMedianCountUp(int[] nums1, int[] nums2) {
        int total = nums1.length + nums2.length;
        int medIdx1 = (total - 1) / 2;
        int medIdx2 = total / 2;

        int i = 0, j = 0, count = 0;
        int val1 = 0, val2 = 0;

        while (i < nums1.length || j < nums2.length) {
            int current;
            if (i < nums1.length && (j >= nums2.length || nums1[i] <= nums2[j])) {
                current = nums1[i++];
            } else {
                current = nums2[j++];
            }

            if (count == medIdx1) val1 = current;
            if (count == medIdx2) val2 = current;
            count++;

            // WHY: Early exit once we've passed both median positions
            if (count > medIdx2) break;
        }

        return (val1 + val2) / 2.0;
    }

    public static void main(String[] args) {
        // Test 1: Odd total length
        int[] a1 = {1, 3}, b1 = {2};
        System.out.println("Test 1: " + findMedianSortedArrays(a1, b1));  // Expected: 2.0
        System.out.println("Brute:  " + findMedianBrute(a1, b1));         // Expected: 2.0

        // Test 2: Even total length
        int[] a2 = {1, 2}, b2 = {3, 4};
        System.out.println("Test 2: " + findMedianSortedArrays(a2, b2));  // Expected: 2.5

        // Test 3: One empty array
        int[] a3 = {}, b3 = {1};
        System.out.println("Test 3: " + findMedianSortedArrays(a3, b3));  // Expected: 1.0

        // Test 4: One empty, even other
        int[] a4 = {}, b4 = {1, 2, 3, 4};
        System.out.println("Test 4: " + findMedianSortedArrays(a4, b4));  // Expected: 2.5

        // Test 5: Non-overlapping ranges
        int[] a5 = {1, 2}, b5 = {3, 4, 5, 6};
        System.out.println("Test 5: " + findMedianSortedArrays(a5, b5));  // Expected: 3.5

        // Test 6: Interleaved elements
        int[] a6 = {1, 3, 5}, b6 = {2, 4, 6};
        System.out.println("Test 6: " + findMedianSortedArrays(a6, b6));  // Expected: 3.5

        // Test 7: Same elements
        int[] a7 = {1, 1, 1}, b7 = {1, 1, 1};
        System.out.println("Test 7: " + findMedianSortedArrays(a7, b7));  // Expected: 1.0

        // Test 8: Count-up approach
        System.out.println("Test 8 (CountUp): " + findMedianCountUp(a2, b2)); // Expected: 2.5
    }
}
