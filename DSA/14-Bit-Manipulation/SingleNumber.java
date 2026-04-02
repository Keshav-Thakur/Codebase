/**
 * ============================================================
 * SINGLE NUMBER (LeetCode #136) — Easy
 * ============================================================
 * PROBLEM:
 * Given a non-empty array of integers nums, every element appears
 * twice except for one. Find that single one.
 * You must implement a solution with O(N) time and O(1) space.
 *
 * BRUTE FORCE:
 * Use a HashSet: add if not present, remove if present. The remaining
 * element is the answer.
 * Time: O(N) | Space: O(N) for the HashSet
 *
 * OPTIMAL APPROACH (XOR):
 * 1. XOR has two key properties:
 *    - a ^ a = 0  (any number XOR itself cancels to 0)
 *    - a ^ 0 = a  (any number XOR 0 stays the same)
 * 2. XOR is commutative and associative, so order doesn't matter.
 * 3. XOR all elements together: every duplicate pair cancels to 0,
 *    leaving only the single number.
 *
 * DRY RUN: nums = [4, 1, 2, 1, 2]
 *   result = 0
 *   0 ^ 4 = 100           → result = 4 (binary: 100)
 *   4 ^ 1 = 100 ^ 001     → result = 5 (binary: 101)
 *   5 ^ 2 = 101 ^ 010     → result = 7 (binary: 111)
 *   7 ^ 1 = 111 ^ 001     → result = 6 (binary: 110)
 *   6 ^ 2 = 110 ^ 010     → result = 4 (binary: 100) ✓
 *   The 1s and 2s cancelled out, leaving 4.
 *
 * EDGE CASES:
 * - Array with single element → that element is the answer
 * - Negative numbers → XOR works the same on two's complement
 * - Large array → still O(1) space
 *
 * INTERVIEW TIPS:
 * - Immediately mention XOR properties — shows bit manipulation fluency
 * - Clarify: guaranteed exactly one number appears once? (Yes)
 * - Follow-up: What if TWO numbers appear once? → Partition by a differing bit
 *   (LeetCode #260 — Single Number III)
 * - Follow-up: What if every element appears THREE times except one?
 *   → Track bits modulo 3 (LeetCode #137 — Single Number II)
 * ============================================================
 */

import java.util.HashSet;
import java.util.Set;

public class SingleNumber {

    /**
     * BRUTE FORCE: HashSet — add/remove to find the unpaired element
     * Time: O(N) | Space: O(N)
     */
    public static int singleNumberBrute(int[] nums) {
        Set<Integer> seen = new HashSet<>();
        for (int num : nums) {
            // WHY: If already present, it's a duplicate — remove it
            // If not present, add it. The remaining element is the answer.
            if (!seen.add(num)) {
                seen.remove(num);
            }
        }
        // INTERVIEW TIP: HashSet approach is intuitive but uses O(N) space
        return seen.iterator().next();
    }

    /**
     * OPTIMAL: XOR all elements — duplicates cancel, single remains
     * Time: O(N) | Space: O(1)
     */
    public static int singleNumberOptimal(int[] nums) {
        int result = 0;
        for (int num : nums) {
            // WHY: a ^ a = 0 cancels duplicates, a ^ 0 = a keeps the single number
            // XOR is commutative + associative, so order doesn't matter
            result ^= num;
        }
        // INTERVIEW TIP: This is the textbook XOR trick — mention it immediately
        // to show bit manipulation familiarity
        return result;
    }

    public static void main(String[] args) {
        // Test Case 1: Basic case
        int[] nums1 = {2, 2, 1};
        System.out.println("Test 1: " + singleNumberOptimal(nums1));
        // Expected: 1

        // Test Case 2: Larger array
        int[] nums2 = {4, 1, 2, 1, 2};
        System.out.println("Test 2: " + singleNumberOptimal(nums2));
        // Expected: 4

        // Test Case 3: Single element
        int[] nums3 = {1};
        System.out.println("Test 3: " + singleNumberOptimal(nums3));
        // Expected: 1

        // Test Case 4: Negative numbers
        int[] nums4 = {-1, 3, -1, 3, 7};
        System.out.println("Test 4: " + singleNumberOptimal(nums4));
        // Expected: 7

        // Test Case 5: Zero in array
        int[] nums5 = {0, 5, 0};
        System.out.println("Test 5: " + singleNumberOptimal(nums5));
        // Expected: 5

        // Verify brute force gives same results
        System.out.println("Brute: " + singleNumberBrute(nums2));
        // Expected: 4
    }
}
