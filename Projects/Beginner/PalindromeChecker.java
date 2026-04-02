import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Scanner;

/**
 * ============================================================
 * PALINDROME CHECKER USING DEQUE
 * ============================================================
 * 
 * CONCEPT: A Deque (Double-Ended Queue) allows insertion and
 * removal from BOTH ends. Perfect for palindrome checking:
 * compare characters from front and back simultaneously.
 * 
 * WHAT IS A PALINDROME?
 * A string that reads the same forward and backward.
 * Examples: "racecar", "madam", "level", "12321"
 * 
 * ALGORITHM:
 * 1. Add all characters to a deque
 * 2. Remove from front and back simultaneously
 * 3. Compare the removed characters
 * 4. If all pairs match → palindrome
 * 
 * KEY INTERVIEW TOPICS:
 * - Deque operations: offerFirst, offerLast, pollFirst, pollLast
 * - ArrayDeque vs LinkedList as Deque implementations
 * - Alternative approaches: two pointers, stack, recursion
 * - Case sensitivity and special character handling
 * 
 * DEQUE OPERATIONS:
 *   offerFirst(e) / offerLast(e)  → add to front/back
 *   pollFirst() / pollLast()       → remove from front/back
 *   peekFirst() / peekLast()       → view front/back
 * 
 * TIME COMPLEXITY: O(n)
 * SPACE COMPLEXITY: O(n) for deque approach, O(1) for two-pointer
 * 
 * INTERVIEW TIP: The two-pointer approach is more space efficient,
 * but deque approach demonstrates understanding of the data structure.
 * ============================================================
 */
public class PalindromeChecker {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("===== Palindrome Checker using Deque =====\n");

        // Test cases with different approaches
        String[] testCases = {
            "racecar",           // Palindrome
            "hello",             // Not palindrome
            "A man a plan a canal Panama", // Palindrome (ignoring spaces/case)
            "Madam",             // Palindrome (case insensitive)
            "12321",             // Number palindrome
            "",                  // Empty — palindrome by definition
            "a",                 // Single char — palindrome
            "ab",               // Not palindrome
        };

        System.out.println("--- Deque Approach ---");
        for (String test : testCases) {
            System.out.printf("%-35s → %s%n", "\"" + test + "\"",
                isPalindromeDeque(test) ? "PALINDROME ✓" : "NOT PALINDROME ✗");
        }

        System.out.println("\n--- Two Pointer Approach (for comparison) ---");
        for (String test : testCases) {
            System.out.printf("%-35s → %s%n", "\"" + test + "\"",
                isPalindromeTwoPointer(test) ? "PALINDROME ✓" : "NOT PALINDROME ✗");
        }

        // Interactive mode
        System.out.println("\n--- Interactive Mode ---");
        while (true) {
            System.out.print("\nEnter string (or 'exit'): ");
            String input = scanner.nextLine();
            if (input.equalsIgnoreCase("exit")) break;

            System.out.println("Deque approach: " +
                (isPalindromeDeque(input) ? "PALINDROME ✓" : "NOT PALINDROME ✗"));

            System.out.print("See step-by-step? (y/n): ");
            if (scanner.nextLine().equalsIgnoreCase("y")) {
                isPalindromeDequeVerbose(input);
            }
        }
        scanner.close();
    }

    /**
     * PALINDROME CHECK USING DEQUE — O(n) time, O(n) space
     * 
     * INTERVIEW WALKTHROUGH:
     * 1. Clean the string (lowercase, only alphanumeric)
     * 2. Load all chars into deque
     * 3. Compare front and back, shrinking inward
     * 
     * WHY DEQUE?
     * - Efficiently removes from both ends: O(1) each
     * - Natural representation of the "compare from both sides" logic
     */
    static boolean isPalindromeDeque(String str) {
        // STEP 1: Clean the string
        // INTERVIEW: Always clarify — should we ignore spaces? case?
        String cleaned = str.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();

        // STEP 2: Load characters into deque
        // INTERVIEW: ArrayDeque is preferred over LinkedList for Deque
        // ArrayDeque: No null elements, faster (no node allocation overhead)
        // LinkedList: Allows null, implements both List and Deque
        Deque<Character> deque = new ArrayDeque<>();
        for (char ch : cleaned.toCharArray()) {
            deque.offerLast(ch); // Add each character to the back
        }

        // STEP 3: Compare from both sides
        while (deque.size() > 1) {
            char front = deque.pollFirst(); // Remove from front
            char back = deque.pollLast();   // Remove from back

            if (front != back) {
                return false; // Mismatch — not a palindrome
            }
        }

        // If we get here, all pairs matched (or string had 0-1 chars)
        // A single remaining middle character doesn't affect palindrome status
        return true;
    }

    /**
     * PALINDROME CHECK USING TWO POINTERS — O(n) time, O(1) space
     * 
     * INTERVIEW: This is the optimal approach!
     * No extra space needed — just two index pointers moving inward.
     * Interviewers often expect this as a follow-up to the deque approach.
     */
    static boolean isPalindromeTwoPointer(String str) {
        String cleaned = str.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();

        int left = 0;
        int right = cleaned.length() - 1;

        // Move pointers toward center
        while (left < right) {
            if (cleaned.charAt(left) != cleaned.charAt(right)) {
                return false;
            }
            left++;   // Move left pointer right
            right--;  // Move right pointer left
        }
        return true;
    }

    /**
     * VERBOSE DEQUE APPROACH — Step-by-step visualization
     */
    static void isPalindromeDequeVerbose(String str) {
        String cleaned = str.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
        System.out.println("Cleaned string: \"" + cleaned + "\"");

        Deque<Character> deque = new ArrayDeque<>();
        for (char ch : cleaned.toCharArray()) {
            deque.offerLast(ch);
        }
        System.out.println("Deque: " + deque);

        int step = 1;
        while (deque.size() > 1) {
            char front = deque.pollFirst();
            char back = deque.pollLast();

            boolean match = (front == back);
            System.out.printf("Step %d: front='%c' vs back='%c' → %s | Remaining: %s%n",
                step, front, back, match ? "MATCH" : "MISMATCH", deque);

            if (!match) {
                System.out.println("Result: NOT A PALINDROME");
                return;
            }
            step++;
        }

        if (deque.size() == 1) {
            System.out.println("Middle character '" + deque.peek() + "' — no pair needed");
        }
        System.out.println("Result: PALINDROME!");
    }
}
