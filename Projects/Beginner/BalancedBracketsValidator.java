import java.util.Scanner;
import java.util.Stack;

/**
 * ============================================================
 * BALANCED BRACKETS VALIDATOR
 * ============================================================
 * 
 * CONCEPT: Classic stack problem! Check if brackets in an expression
 * are properly matched and nested.
 * 
 * ALGORITHM:
 * 1. Scan left to right
 * 2. If opening bracket → push to stack
 * 3. If closing bracket → pop from stack and check if it matches
 * 4. At end, stack should be empty
 * 
 * MATCHED PAIRS: ( ) , [ ] , { }
 * 
 * EXAMPLES:
 *   "{[()]}"   → VALID   (properly nested)
 *   "{[(])}"   → INVALID (interleaved brackets)
 *   "((("      → INVALID (unclosed brackets)
 *   ")))"      → INVALID (no opening brackets)
 *   ""         → VALID   (empty string is valid)
 * 
 * KEY INTERVIEW TOPICS:
 * - Stack is the natural choice for matching nested structures
 * - Edge cases: empty string, single bracket, only one type
 * - This pattern extends to: HTML tag matching, compiler parsing
 * 
 * TIME COMPLEXITY: O(n) — single pass through string
 * SPACE COMPLEXITY: O(n) — stack can hold all characters in worst case
 * 
 * THIS IS ONE OF THE MOST COMMON INTERVIEW QUESTIONS!
 * LeetCode #20: Valid Parentheses
 * ============================================================
 */
public class BalancedBracketsValidator {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // Test cases to understand the pattern
        System.out.println("===== Balanced Brackets Validator =====\n");

        String[] testCases = {
            "{[()]}",        // Valid — properly nested
            "({[]})",        // Valid — properly nested
            "{[(])}",        // Invalid — mismatched
            "((()))",        // Valid — all parentheses
            "((",            // Invalid — unclosed
            "))",            // Invalid — no opening
            "",              // Valid — empty string
            "a + (b * [c - {d / e}])", // Valid — with other characters
            "((a + b) * [c]",          // Invalid — missing closing
        };

        for (String test : testCases) {
            boolean result = isBalanced(test);
            System.out.printf("%-30s → %s%n", "\"" + test + "\"", result ? "VALID ✓" : "INVALID ✗");
        }

        // Interactive mode
        System.out.println("\n--- Interactive Mode ---");
        System.out.println("Enter expressions to validate (type 'exit' to quit):");
        while (true) {
            System.out.print("\nExpression: ");
            String input = scanner.nextLine();
            if (input.equalsIgnoreCase("exit")) break;

            boolean result = isBalanced(input);
            System.out.println(result ? "VALID ✓" : "INVALID ✗");

            // Show detailed step-by-step for learning
            System.out.print("See step-by-step? (y/n): ");
            if (scanner.nextLine().equalsIgnoreCase("y")) {
                isBalancedVerbose(input);
            }
        }
        scanner.close();
    }

    /**
     * MAIN VALIDATION LOGIC — O(n) time, O(n) space
     * 
     * INTERVIEW APPROACH:
     * 1. Use a stack to track opening brackets
     * 2. For each character:
     *    - Opening bracket? Push it.
     *    - Closing bracket? Pop and verify match.
     * 3. At the end, stack must be empty.
     */
    static boolean isBalanced(String expression) {
        Stack<Character> stack = new Stack<>();

        for (char ch : expression.toCharArray()) {

            // STEP 1: If opening bracket, push to stack
            if (ch == '(' || ch == '[' || ch == '{') {
                stack.push(ch);
            }
            // STEP 2: If closing bracket, check for match
            else if (ch == ')' || ch == ']' || ch == '}') {

                // Edge case: closing bracket with empty stack
                // Means there's no matching opening bracket
                if (stack.isEmpty()) {
                    return false;
                }

                // Pop the top and check if it matches
                char top = stack.pop();

                // INTERVIEW: This matching logic is crucial!
                if (!isMatchingPair(top, ch)) {
                    return false; // Mismatched brackets
                }
            }
            // Non-bracket characters are ignored
        }

        // STEP 3: Stack must be empty at the end
        // If not empty → there are unclosed opening brackets
        return stack.isEmpty();
    }

    /**
     * HELPER — Check if opening and closing brackets match
     * 
     * INTERVIEW ALTERNATIVE: You can also use a HashMap:
     *   Map<Character, Character> map = Map.of(')', '(', ']', '[', '}', '{');
     *   Then: map.get(closing) == opening
     */
    static boolean isMatchingPair(char open, char close) {
        return (open == '(' && close == ')') ||
               (open == '[' && close == ']') ||
               (open == '{' && close == '}');
    }

    /**
     * VERBOSE VERSION — Shows step-by-step stack operations
     * Great for understanding and explaining in interviews!
     */
    static void isBalancedVerbose(String expression) {
        Stack<Character> stack = new Stack<>();
        System.out.println("\nStep-by-step:");
        System.out.printf("%-8s %-12s %-20s %-15s%n", "Index", "Character", "Action", "Stack");
        System.out.println("-".repeat(55));

        for (int i = 0; i < expression.length(); i++) {
            char ch = expression.charAt(i);

            if (ch == '(' || ch == '[' || ch == '{') {
                stack.push(ch);
                System.out.printf("%-8d %-12c %-20s %-15s%n", i, ch, "PUSH", stack);
            } else if (ch == ')' || ch == ']' || ch == '}') {
                if (stack.isEmpty()) {
                    System.out.printf("%-8d %-12c %-20s %-15s%n", i, ch, "NO MATCH (empty)", stack);
                    System.out.println("Result: INVALID — unmatched closing bracket");
                    return;
                }
                char top = stack.pop();
                if (!isMatchingPair(top, ch)) {
                    System.out.printf("%-8d %-12c %-20s %-15s%n", i, ch,
                        "MISMATCH '" + top + "' vs '" + ch + "'", stack);
                    System.out.println("Result: INVALID — bracket mismatch");
                    return;
                }
                System.out.printf("%-8d %-12c %-20s %-15s%n", i, ch, "POP '" + top + "' ✓", stack);
            } else {
                System.out.printf("%-8d %-12c %-20s %-15s%n", i, ch, "SKIP", stack);
            }
        }

        if (stack.isEmpty()) {
            System.out.println("Result: VALID — all brackets matched!");
        } else {
            System.out.println("Result: INVALID — unclosed brackets: " + stack);
        }
    }
}
