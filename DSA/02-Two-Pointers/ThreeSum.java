import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ============================================================
 * THREE SUM (LeetCode #15) — Medium
 * ============================================================
 * PROBLEM:
 * Given an integer array nums, find all unique triplets [a, b, c]
 * such that a + b + c = 0. No duplicate triplets in the result.
 * Example: [-1, 0, 1, 2, -1, -4] → [[-1, -1, 2], [-1, 0, 1]]
 *
 * BRUTE FORCE:
 * Three nested loops to try all triplets. Use a Set to avoid duplicates.
 * Time: O(N³) | Space: O(N) for dedup set
 *
 * OPTIMAL APPROACH (Sort + Fix One + Two Pointers):
 * 1. Sort the array.
 * 2. For each element nums[i], treat it as the "fixed" element.
 * 3. Use Two Pointers (left = i+1, right = end) to find pairs
 *    where nums[left] + nums[right] = -nums[i].
 * 4. Skip duplicate values for i, left, and right to avoid
 *    duplicate triplets.
 *
 * DRY RUN: nums = [-1, 0, 1, 2, -1, -4] → sorted: [-4, -1, -1, 0, 1, 2]
 *   i=0 (-4): left=1, right=5 → sum=-4-1+2=-3 < 0 → left++
 *             left=2, right=5 → sum=-4-1+2=-3 < 0 → left++
 *             left=3, right=5 → sum=-4+0+2=-2 < 0 → left++
 *             left=4, right=5 → sum=-4+1+2=-1 < 0 → left++ → left>=right, done
 *   i=1 (-1): left=2, right=5 → sum=-1-1+2=0 ✓ → add [-1,-1,2]
 *             skip dup left → left=3, right=4 → sum=-1+0+1=0 ✓ → add [-1,0,1]
 *             left++ right-- → left>=right, done
 *   i=2 (-1): SKIP — same as nums[1], would produce duplicate triplets
 *   Result: [[-1,-1,2], [-1,0,1]]
 *
 * EDGE CASES:
 * - Less than 3 elements → no triplets possible
 * - All zeros: [0, 0, 0] → [[0, 0, 0]]
 * - All positive or all negative → no triplets
 * - Many duplicates: [-1, -1, -1, 2, 2] → [[-1, -1, 2]]
 *
 * INTERVIEW TIPS:
 * - This is one of the most-asked Medium problems at FAANG.
 * - Interviewers watch closely for correct duplicate skipping.
 * - Follow-up: 4Sum (LC #18) — same pattern with one more outer loop.
 * - Variation: 3Sum Closest (LC #16) — track min difference.
 * - Always sort first — mention this explicitly.
 * ============================================================
 */

public class ThreeSum {

    // ==================== BRUTE FORCE ====================
    // Try all triplets. Use sorting + list check to skip duplicates.
    // Time: O(N³) | Space: O(N) for result storage
    public static List<List<Integer>> threeSumBrute(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        int n = nums.length;
        Arrays.sort(nums); // WHY: sorting helps us skip duplicates easily

        for (int i = 0; i < n - 2; i++) {
            // WHY: skip duplicate values for the first element
            if (i > 0 && nums[i] == nums[i - 1]) continue;

            for (int j = i + 1; j < n - 1; j++) {
                // WHY: skip duplicate values for the second element
                if (j > i + 1 && nums[j] == nums[j - 1]) continue;

                for (int k = j + 1; k < n; k++) {
                    // WHY: skip duplicate values for the third element
                    if (k > j + 1 && nums[k] == nums[k - 1]) continue;

                    if (nums[i] + nums[j] + nums[k] == 0) {
                        result.add(Arrays.asList(nums[i], nums[j], nums[k]));
                    }
                }
            }
        }
        return result;
    }

    // ==================== OPTIMAL: Sort + Two Pointers ====================
    // Fix one element, use two pointers for the remaining two.
    // Time: O(N²) — one loop × two-pointer scan | Space: O(1) extra
    public static List<List<Integer>> threeSumOptimal(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        Arrays.sort(nums); // WHY: two pointers requires sorted input

        for (int i = 0; i < nums.length - 2; i++) {
            // INTERVIEW TIP: Early termination — if nums[i] > 0, no way to sum to 0
            // because everything to the right is also > 0 (sorted).
            if (nums[i] > 0) break;

            // WHY: skip duplicate first elements to avoid duplicate triplets
            // Check i > 0 to prevent index out of bounds
            if (i > 0 && nums[i] == nums[i - 1]) continue;

            int left = i + 1;
            int right = nums.length - 1;
            int target = -nums[i]; // WHY: we need nums[left] + nums[right] = -nums[i]

            while (left < right) {
                int sum = nums[left] + nums[right];

                if (sum == target) {
                    result.add(Arrays.asList(nums[i], nums[left], nums[right]));

                    // WHY: skip duplicates on BOTH sides after finding a valid triplet
                    // This is the trickiest part — forgetting this causes duplicate results
                    while (left < right && nums[left] == nums[left + 1]) left++;
                    while (left < right && nums[right] == nums[right - 1]) right--;

                    // WHY: move both pointers since we processed this pair
                    left++;
                    right--;
                } else if (sum < target) {
                    // WHY: need a larger sum → move left pointer to pick bigger number
                    left++;
                } else {
                    // WHY: need a smaller sum → move right pointer to pick smaller number
                    right--;
                }
            }
        }
        return result;
    }

    // ==================== TEST CASES ====================
    public static void main(String[] args) {
        // Test 1: Standard case
        System.out.println("Test 1: " + threeSumOptimal(new int[]{-1, 0, 1, 2, -1, -4}));
        // Expected: [[-1, -1, 2], [-1, 0, 1]]

        // Test 2: All zeros
        System.out.println("Test 2: " + threeSumOptimal(new int[]{0, 0, 0}));
        // Expected: [[0, 0, 0]]

        // Test 3: No valid triplet
        System.out.println("Test 3: " + threeSumOptimal(new int[]{1, 2, 3}));
        // Expected: []

        // Test 4: Empty / too small
        System.out.println("Test 4: " + threeSumOptimal(new int[]{0}));
        // Expected: []

        // Test 5: Many duplicates
        System.out.println("Test 5: " + threeSumOptimal(new int[]{-1, -1, -1, 2, 2}));
        // Expected: [[-1, -1, 2]]

        // Test 6: Larger input
        System.out.println("Test 6: " + threeSumOptimal(
            new int[]{-4, -2, -2, -1, 0, 1, 2, 2, 3, 3, 4}));
        // Expected: [[-4,0,4],[-4,1,3],[-4,2,2],[-2,-1,3],[-2,0,2],[-1,0,1]]

        // Brute force verification
        System.out.println("\n--- Brute Force Verification ---");
        System.out.println("Test 1 brute: " + threeSumBrute(new int[]{-1, 0, 1, 2, -1, -4}));
        System.out.println("Test 2 brute: " + threeSumBrute(new int[]{0, 0, 0}));
    }
}
