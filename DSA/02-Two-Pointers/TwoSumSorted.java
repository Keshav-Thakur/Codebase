import java.util.Arrays;

/**
 * ============================================================
 * TWO SUM II — INPUT ARRAY IS SORTED (LeetCode #167) — Medium
 * ============================================================
 * PROBLEM:
 * Given a 1-indexed sorted array and a target, find two numbers
 * that add up to target. Return their 1-indexed positions.
 * Guaranteed exactly one solution. Cannot use the same element twice.
 * Example: numbers = [2,7,11,15], target = 9 → [1,2]
 *
 * BRUTE FORCE:
 * Try all pairs (i, j) where i < j.
 * Time: O(N²) | Space: O(1)
 *
 * OPTIMAL APPROACH (Two Pointers):
 * 1. Place left at index 0, right at last index.
 * 2. Compute sum = numbers[left] + numbers[right].
 * 3. If sum == target → found answer.
 * 4. If sum < target → left++ (need a larger number; array is sorted).
 * 5. If sum > target → right-- (need a smaller number).
 * 6. Pointers converge in O(N) time.
 *
 * DRY RUN: numbers = [2, 7, 11, 15], target = 9
 *   left=0(2), right=3(15) → sum=17 > 9 → right--
 *   left=0(2), right=2(11) → sum=13 > 9 → right--
 *   left=0(2), right=1(7)  → sum=9 == 9 → return [1, 2]
 *
 * EDGE CASES:
 * - Two elements exactly equal target: [1, 3], target=4
 * - Negative numbers: [-3, -1, 0, 2, 4], target=1 → [-1, 2]
 * - Large array with answer at the extremes
 *
 * INTERVIEW TIPS:
 * - Emphasize: this only works because the array is SORTED.
 * - If unsorted, you'd use a HashMap (LC #1 Two Sum).
 * - Follow-up: What if multiple solutions exist? Return all pairs.
 * - Variation: Three Sum (LC #15) builds on this with a fixed element.
 * - WHY two pointers work here: sorted order guarantees that moving
 *   left increases the sum, moving right decreases it — monotonic.
 * ============================================================
 */

public class TwoSumSorted {

    // ==================== BRUTE FORCE ====================
    // Check every pair. Works on unsorted arrays too.
    // Time: O(N²) | Space: O(1)
    public static int[] twoSumBrute(int[] numbers, int target) {
        for (int i = 0; i < numbers.length; i++) {
            for (int j = i + 1; j < numbers.length; j++) {
                if (numbers[i] + numbers[j] == target) {
                    // WHY: problem uses 1-indexed, so add 1
                    return new int[]{i + 1, j + 1};
                }
            }
        }
        return new int[]{-1, -1}; // should never reach here per constraints
    }

    // ==================== OPTIMAL: Two Pointers ====================
    // Leverage sorted order to narrow the search window.
    // Time: O(N) | Space: O(1) — constant extra space
    public static int[] twoSumOptimal(int[] numbers, int target) {
        int left = 0;
        int right = numbers.length - 1;

        while (left < right) {
            int sum = numbers[left] + numbers[right];

            if (sum == target) {
                // WHY: 1-indexed as per problem statement
                return new int[]{left + 1, right + 1};
            } else if (sum < target) {
                // WHY: sum is too small. Since array is sorted,
                // moving left pointer right picks a LARGER number.
                // Moving right pointer left would only make sum smaller — useless.
                left++;
            } else {
                // WHY: sum is too large. Moving right pointer left
                // picks a SMALLER number to reduce the sum.
                right--;
            }
        }

        // INTERVIEW TIP: Problem guarantees one solution exists,
        // but always handle the "not found" case gracefully.
        return new int[]{-1, -1};
    }

    // ==================== TEST CASES ====================
    public static void main(String[] args) {
        // Test 1: Standard case
        System.out.println("Test 1: " + Arrays.toString(
            twoSumOptimal(new int[]{2, 7, 11, 15}, 9)));
        // Expected: [1, 2]

        // Test 2: Answer at the ends
        System.out.println("Test 2: " + Arrays.toString(
            twoSumOptimal(new int[]{2, 3, 4}, 6)));
        // Expected: [1, 3]

        // Test 3: Negative numbers
        System.out.println("Test 3: " + Arrays.toString(
            twoSumOptimal(new int[]{-1, 0}, -1)));
        // Expected: [1, 2]

        // Test 4: Larger array
        System.out.println("Test 4: " + Arrays.toString(
            twoSumOptimal(new int[]{1, 2, 3, 4, 4, 9, 56, 90}, 8)));
        // Expected: [4, 5]

        // Test 5: Two elements
        System.out.println("Test 5: " + Arrays.toString(
            twoSumOptimal(new int[]{5, 25}, 30)));
        // Expected: [1, 2]

        // Brute force verification
        System.out.println("\n--- Brute Force Verification ---");
        System.out.println("Test 1 brute: " + Arrays.toString(
            twoSumBrute(new int[]{2, 7, 11, 15}, 9)));
        System.out.println("Test 2 brute: " + Arrays.toString(
            twoSumBrute(new int[]{2, 3, 4}, 6)));
    }
}
