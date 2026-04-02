/**
 * ============================================================
 * LONGEST CONSECUTIVE SEQUENCE (LeetCode #128) — Medium
 * ============================================================
 * PROBLEM:
 * Given an unsorted array of integers nums, return the length of
 * the longest consecutive elements sequence. You must write an
 * algorithm that runs in O(N) time.
 *
 * BRUTE FORCE:
 * Sort the array, then scan for consecutive runs.
 * Time: O(N log N) | Space: O(1) or O(N) depending on sort
 *
 * OPTIMAL APPROACH:
 * 1. Add all numbers to a HashSet for O(1) lookups.
 * 2. For each number, check if it's the START of a sequence:
 *    → It's a start if (num - 1) is NOT in the set.
 * 3. If it IS a start, count consecutive numbers: num, num+1, num+2, ...
 * 4. Track the maximum sequence length.
 *
 * KEY INSIGHT: Only start counting from sequence beginnings!
 * Without this optimization, we'd recount subsequences → O(N²).
 * With it, each number is visited at most twice → O(N).
 *
 * DRY RUN: nums = [100, 4, 200, 1, 3, 2]
 *   Set = {100, 4, 200, 1, 3, 2}
 *   num=100: 99 not in set → START! count 100 → length=1, max=1
 *   num=4:   3 IS in set → SKIP (not a sequence start)
 *   num=200: 199 not in set → START! count 200 → length=1, max=1
 *   num=1:   0 not in set → START! count 1,2,3,4 → length=4, max=4
 *   num=3:   2 IS in set → SKIP
 *   num=2:   1 IS in set → SKIP
 *   Result: 4 ✓ (sequence is [1,2,3,4])
 *
 * EDGE CASES:
 * - Empty array → 0
 * - Single element → 1
 * - All elements are the same → 1
 * - Array with duplicates (HashSet handles deduplication)
 * - Negative numbers (consecutive: -3,-2,-1,0,1)
 * - All elements form one big sequence
 *
 * INTERVIEW TIPS:
 * - The "only start from sequence starts" optimization is THE KEY insight
 * - Without it, interviewer will say "but this could be O(N²)"
 * - Prove O(N): each element is counted at most twice (once in outer loop,
 *   once in while loop) — total work across ALL iterations is O(N)
 * - Follow-up: What if you need to return the actual sequence, not just length?
 * - Follow-up: What if the array is too large to fit in memory? → External sort
 * - Similar: Longest Consecutive Path in Binary Tree
 * ============================================================
 */

import java.util.HashSet;
import java.util.Arrays;
import java.util.Set;

public class LongestConsecutiveSequence {

    /**
     * BRUTE FORCE: Sort then scan
     * Time: O(N log N) | Space: O(1)
     */
    public static int longestConsecutiveBrute(int[] nums) {
        if (nums.length == 0) return 0;

        Arrays.sort(nums);

        int maxLength = 1;
        int currentLength = 1;

        for (int i = 1; i < nums.length; i++) {
            // WHY: Skip duplicates — they don't extend a consecutive sequence
            if (nums[i] == nums[i - 1]) {
                continue;
            }
            if (nums[i] == nums[i - 1] + 1) {
                currentLength++;
                maxLength = Math.max(maxLength, currentLength);
            } else {
                // INTERVIEW TIP: Reset counter when sequence breaks
                currentLength = 1;
            }
        }
        return maxLength;
    }

    /**
     * OPTIMAL: HashSet with smart sequence-start detection
     * Time: O(N) | Space: O(N)
     */
    public static int longestConsecutiveOptimal(int[] nums) {
        if (nums.length == 0) return 0;

        // Step 1: Add all numbers to HashSet for O(1) lookups
        // WHY: HashSet also handles deduplication automatically
        Set<Integer> numSet = new HashSet<>();
        for (int num : nums) {
            numSet.add(num);
        }

        int maxLength = 0;

        // Step 2: For each number, check if it's a sequence START
        for (int num : numSet) {
            // WHY: THIS IS THE KEY OPTIMIZATION
            // Only start counting if (num - 1) is NOT in the set
            // This means 'num' is the beginning of a new sequence
            if (!numSet.contains(num - 1)) {
                // This is a sequence start — count how far it goes
                int currentNum = num;
                int currentLength = 1;

                // INTERVIEW TIP: This while loop may seem like it makes
                // the algorithm O(N²), but across ALL iterations of the
                // outer loop, each number is visited at most twice total
                while (numSet.contains(currentNum + 1)) {
                    currentNum++;
                    currentLength++;
                }

                maxLength = Math.max(maxLength, currentLength);
            }
            // If num-1 exists, skip — this num will be counted
            // when we process the start of its sequence
        }

        return maxLength;
    }

    public static void main(String[] args) {
        // Test Case 1: Standard case
        int[] nums1 = {100, 4, 200, 1, 3, 2};
        System.out.println("Test 1: " + longestConsecutiveOptimal(nums1));
        // Expected: 4 (sequence: [1,2,3,4])

        // Test Case 2: Longer sequence with gaps
        int[] nums2 = {0, 3, 7, 2, 5, 8, 4, 6, 0, 1};
        System.out.println("Test 2: " + longestConsecutiveOptimal(nums2));
        // Expected: 9 (sequence: [0,1,2,3,4,5,6,7,8])

        // Test Case 3: Empty array
        int[] nums3 = {};
        System.out.println("Test 3: " + longestConsecutiveOptimal(nums3));
        // Expected: 0

        // Test Case 4: Single element
        int[] nums4 = {1};
        System.out.println("Test 4: " + longestConsecutiveOptimal(nums4));
        // Expected: 1

        // Test Case 5: Duplicates
        int[] nums5 = {1, 2, 0, 1};
        System.out.println("Test 5: " + longestConsecutiveOptimal(nums5));
        // Expected: 3 (sequence: [0,1,2])

        // Test Case 6: Negative numbers
        int[] nums6 = {-3, -2, -1, 0, 1};
        System.out.println("Test 6: " + longestConsecutiveOptimal(nums6));
        // Expected: 5 (sequence: [-3,-2,-1,0,1])

        // Test Case 7: No consecutive elements
        int[] nums7 = {10, 20, 30};
        System.out.println("Test 7: " + longestConsecutiveOptimal(nums7));
        // Expected: 1

        // Verify brute force
        System.out.println("Brute:  " + longestConsecutiveBrute(new int[]{100, 4, 200, 1, 3, 2}));
        // Expected: 4
    }
}
