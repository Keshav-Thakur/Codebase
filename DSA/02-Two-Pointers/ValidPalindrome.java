/**
 * ============================================================
 * VALID PALINDROME (LeetCode #125) — Easy
 * ============================================================
 * PROBLEM:
 * Given a string s, return true if it is a palindrome after
 * converting to lowercase and removing all non-alphanumeric characters.
 * "A man, a plan, a canal: Panama" → true
 * "race a car" → false
 *
 * BRUTE FORCE:
 * Filter out non-alphanumeric chars, build a clean string,
 * reverse it, and compare.
 * Time: O(N) | Space: O(N) — extra string storage
 *
 * OPTIMAL APPROACH (Two Pointers):
 * 1. Place left pointer at index 0, right pointer at end.
 * 2. Skip non-alphanumeric characters from both sides.
 * 3. Compare characters (case-insensitive).
 * 4. If mismatch → not a palindrome. If pointers cross → palindrome.
 *
 * DRY RUN: s = "A man, a plan, a canal: Panama"
 *   left=0('A') right=28('a') → match (case-insensitive)
 *   left=1(' ') → skip → left=2('m')
 *   right=27('m') → match
 *   ... pointers keep moving inward, all match → true
 *
 * EDGE CASES:
 * - Empty string → true (no chars to violate palindrome)
 * - Single character → true
 * - All non-alphanumeric: ",.!" → true (empty after filtering)
 * - Numbers in string: "0P" → false
 *
 * INTERVIEW TIPS:
 * - Clarify: Unicode or ASCII only? Usually ASCII.
 * - Show you know Character.isLetterOrDigit() in Java.
 * - Follow-up: What if we can remove at most one character? (LC #680)
 * - Variation: Check palindrome for linked list (LC #234)
 * ============================================================
 */

public class ValidPalindrome {

    // ==================== BRUTE FORCE ====================
    // Build a filtered string, reverse it, compare.
    // Time: O(N) | Space: O(N)
    public static boolean isPalindromeBrute(String s) {
        // WHY: StringBuilder to collect only valid characters
        StringBuilder filtered = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                filtered.append(Character.toLowerCase(c));
            }
        }

        // WHY: reverse and compare — simple but uses extra space
        String clean = filtered.toString();
        String reversed = filtered.reverse().toString();
        return clean.equals(reversed);
    }

    // ==================== OPTIMAL: Two Pointers ====================
    // No extra string needed. Compare in-place from both ends.
    // Time: O(N) | Space: O(1)
    public static boolean isPalindromeOptimal(String s) {
        int left = 0;
        int right = s.length() - 1;

        while (left < right) {
            // WHY: skip non-alphanumeric from the left side
            // INTERVIEW TIP: Always check left < right inside skip loops
            // to avoid out-of-bounds on strings like ",.!?"
            while (left < right && !Character.isLetterOrDigit(s.charAt(left))) {
                left++;
            }

            // WHY: skip non-alphanumeric from the right side
            while (left < right && !Character.isLetterOrDigit(s.charAt(right))) {
                right--;
            }

            // WHY: case-insensitive comparison — problem says ignore case
            if (Character.toLowerCase(s.charAt(left)) != Character.toLowerCase(s.charAt(right))) {
                return false; // mismatch found
            }

            left++;
            right--;
        }

        // INTERVIEW TIP: If pointers crossed without mismatch, it's a palindrome
        return true;
    }

    // ==================== TEST CASES ====================
    public static void main(String[] args) {
        // Test 1: Classic palindrome with spaces and punctuation
        System.out.println("Test 1: " + isPalindromeOptimal("A man, a plan, a canal: Panama"));
        // Expected: true

        // Test 2: Not a palindrome
        System.out.println("Test 2: " + isPalindromeOptimal("race a car"));
        // Expected: false

        // Test 3: Empty string
        System.out.println("Test 3: " + isPalindromeOptimal(" "));
        // Expected: true

        // Test 4: Single character
        System.out.println("Test 4: " + isPalindromeOptimal("a"));
        // Expected: true

        // Test 5: Only non-alphanumeric
        System.out.println("Test 5: " + isPalindromeOptimal(".,"));
        // Expected: true

        // Test 6: Numbers
        System.out.println("Test 6: " + isPalindromeOptimal("0P"));
        // Expected: false

        // Verify brute force matches
        System.out.println("\n--- Brute Force Verification ---");
        System.out.println("Test 1 brute: " + isPalindromeBrute("A man, a plan, a canal: Panama"));
        System.out.println("Test 2 brute: " + isPalindromeBrute("race a car"));
    }
}
