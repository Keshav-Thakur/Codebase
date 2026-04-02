/**
 * ============================================================
 * EVALUATE REVERSE POLISH NOTATION (LeetCode #150) — Medium
 * ============================================================
 * PROBLEM:
 *   Evaluate the value of an arithmetic expression in Reverse
 *   Polish Notation (postfix). Valid operators are +, -, *, /.
 *   Each operand may be an integer or another expression.
 *   Division truncates toward zero.
 *
 * BRUTE FORCE:
 *   Convert RPN to infix using string manipulation, then evaluate
 *   the infix expression (requires handling precedence, parentheses).
 *   Time: O(N²) — string building and parsing
 *   Space: O(N)
 *   → Overly complex. Nobody does this in interviews.
 *
 * OPTIMAL APPROACH (Stack):
 *   1. Iterate through each token.
 *   2. If it's a NUMBER → push onto stack.
 *   3. If it's an OPERATOR → pop two operands (b first, then a),
 *      compute (a OP b), push result back.
 *   4. After processing all tokens, the answer is the sole element
 *      remaining on the stack.
 *
 *   WHY: RPN was literally designed to be evaluated with a stack.
 *   The stack naturally handles operator precedence and associativity.
 *
 *   Time: O(N) — process each token once
 *   Space: O(N) — stack holds at most N/2 operands
 *
 * DRY RUN:  tokens = ["2","1","+","3","*"]
 *   "2" → push → stack: [2]
 *   "1" → push → stack: [2, 1]
 *   "+" → pop b=1, a=2, compute 2+1=3, push → stack: [3]
 *   "3" → push → stack: [3, 3]
 *   "*" → pop b=3, a=3, compute 3*3=9, push → stack: [9]
 *   Return 9 ✓
 *
 *   tokens = ["4","13","5","/","+"]
 *   "4"  → stack: [4]
 *   "13" → stack: [4, 13]
 *   "5"  → stack: [4, 13, 5]
 *   "/"  → pop b=5, a=13, 13/5=2 (truncate) → stack: [4, 2]
 *   "+"  → pop b=2, a=4, 4+2=6 → stack: [6]
 *   Return 6 ✓
 *
 * EDGE CASES:
 *   - Single number: ["18"] → return 18
 *   - Negative numbers in input: ["-3","2","+"] → -1
 *   - Division truncation toward zero: 6/(-132) = 0, not -1
 *   - Large intermediate values (use int, problem guarantees no overflow)
 *
 * INTERVIEW TIPS:
 *   - Interviewer expects the stack solution immediately.
 *   - KEY GOTCHA: Pop order matters! b = pop first, a = pop second.
 *     So the operation is (a OP b), NOT (b OP a).
 *     This matters for subtraction and division.
 *   - Follow-up: "What if we allow parentheses?" → Shunting Yard algorithm
 *     to convert infix to postfix first.
 *   - Follow-up: "Evaluate infix expression" — much harder, needs
 *     two stacks (operators + operands) with precedence handling.
 * ============================================================
 */

import java.util.Stack;

public class EvaluateRPN {

    // ─── OPTIMAL: Stack-based evaluation ───
    // Time: O(N) | Space: O(N)
    public static int evalRPN(String[] tokens) {
        Stack<Integer> stack = new Stack<>();

        for (String token : tokens) {
            if (isOperator(token)) {
                // WHY: b is popped FIRST (it's the second operand in "a OP b")
                // INTERVIEW TIP: Getting the pop order wrong is the #1 bug here
                int b = stack.pop();
                int a = stack.pop();

                int result = applyOperator(a, b, token);
                stack.push(result);
            } else {
                // It's a number — push it
                stack.push(Integer.parseInt(token));
            }
        }

        // WHY: After processing all tokens, exactly one value remains
        return stack.pop();
    }

    private static boolean isOperator(String token) {
        return token.equals("+") || token.equals("-") ||
               token.equals("*") || token.equals("/");
    }

    private static int applyOperator(int a, int b, String op) {
        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "*": return a * b;
            case "/": return a / b; // WHY: Java int division already truncates toward zero
            default: throw new IllegalArgumentException("Unknown operator: " + op);
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Evaluate Reverse Polish Notation ===\n");

        // Test 1: Basic arithmetic
        String[] t1 = {"2", "1", "+", "3", "*"};
        // ((2 + 1) * 3) = 9
        System.out.printf("Test 1: %d (expected 9) %s%n",
                evalRPN(t1), evalRPN(t1) == 9 ? "PASS" : "FAIL");

        // Test 2: Division with truncation
        String[] t2 = {"4", "13", "5", "/", "+"};
        // (4 + (13 / 5)) = 4 + 2 = 6
        System.out.printf("Test 2: %d (expected 6) %s%n",
                evalRPN(t2), evalRPN(t2) == 6 ? "PASS" : "FAIL");

        // Test 3: Complex expression
        String[] t3 = {"10", "6", "9", "3", "+", "-11", "*", "/", "*", "17", "+", "5", "+"};
        // 22
        System.out.printf("Test 3: %d (expected 22) %s%n",
                evalRPN(t3), evalRPN(t3) == 22 ? "PASS" : "FAIL");

        // Test 4: Single number
        String[] t4 = {"18"};
        System.out.printf("Test 4: %d (expected 18) %s%n",
                evalRPN(t4), evalRPN(t4) == 18 ? "PASS" : "FAIL");

        // Test 5: Negative numbers
        String[] t5 = {"-3", "2", "+"};
        System.out.printf("Test 5: %d (expected -1) %s%n",
                evalRPN(t5), evalRPN(t5) == -1 ? "PASS" : "FAIL");

        // Test 6: Subtraction order matters
        String[] t6 = {"5", "3", "-"};
        // 5 - 3 = 2 (NOT 3 - 5 = -2)
        // INTERVIEW TIP: This is why pop order matters!
        System.out.printf("Test 6: %d (expected 2) %s%n",
                evalRPN(t6), evalRPN(t6) == 2 ? "PASS" : "FAIL");
    }
}
