import java.util.*;

/**
 * ============================================================
 * EXPRESSION EVALUATOR (Infix → Postfix → Evaluate)
 * ============================================================
 *
 * CONCEPT: Evaluates mathematical expressions like "3 + 4 * 2"
 * using the Shunting Yard algorithm to convert infix notation
 * to postfix (Reverse Polish Notation), then evaluates the
 * postfix expression using a stack.
 *
 * KEY INTERVIEW TOPICS:
 * - Stack-based expression evaluation
 * - Shunting Yard algorithm (Dijkstra, 1961)
 * - Operator precedence and associativity
 * - Infix, Prefix, Postfix notation conversions
 * - Parentheses handling
 *
 * THREE NOTATIONS:
 * ┌───────────┬──────────────┬──────────────────────┐
 * │ Notation  │ Example      │ Notes                │
 * ├───────────┼──────────────┼──────────────────────┤
 * │ Infix     │ 3 + 4 * 2   │ Human readable       │
 * │ Postfix   │ 3 4 2 * +   │ No parens needed,    │
 * │ (RPN)     │              │ left→right eval      │
 * │ Prefix    │ + 3 * 4 2   │ Functional style     │
 * └───────────┴──────────────┴──────────────────────┘
 *
 * SHUNTING YARD ALGORITHM:
 * 1. Read tokens left to right
 * 2. Numbers → output queue
 * 3. Operators → push to stack, but first pop higher-precedence ops
 * 4. '(' → push to stack
 * 5. ')' → pop to output until '(' found
 * 6. At end, pop remaining operators to output
 *
 * COMPLEXITY:
 * - Infix → Postfix: O(n) — each token pushed/popped at most once
 * - Evaluate postfix: O(n) — single pass with stack
 * - Total: O(n) time, O(n) space
 * ============================================================
 */
public class ExpressionEvaluator {

    // ==================== OPERATOR TABLE ====================

    /**
     * OPERATOR PRECEDENCE & ASSOCIATIVITY
     * INTERVIEW: Higher number = higher precedence.
     * Left-associative: 3 - 2 - 1 = (3-2)-1 = 0
     * Right-associative: 2^3^2 = 2^(3^2) = 512
     */
    private static final Map<String, int[]> OPERATORS = new HashMap<>();
    // Format: {precedence, associativity} where 0=left, 1=right
    static {
        OPERATORS.put("+", new int[]{1, 0});  // + is left-assoc, prec 1
        OPERATORS.put("-", new int[]{1, 0});
        OPERATORS.put("*", new int[]{2, 0});
        OPERATORS.put("/", new int[]{2, 0});
        OPERATORS.put("%", new int[]{2, 0});
        OPERATORS.put("^", new int[]{3, 1});  // ^ is right-assoc, prec 3
    }

    private static int precedence(String op) {
        return OPERATORS.containsKey(op) ? OPERATORS.get(op)[0] : 0;
    }

    private static boolean isLeftAssociative(String op) {
        return OPERATORS.containsKey(op) && OPERATORS.get(op)[1] == 0;
    }

    private static boolean isOperator(String token) {
        return OPERATORS.containsKey(token);
    }

    // ==================== TOKENIZER ====================

    /**
     * TOKENIZE — Split expression into tokens
     * Handles: multi-digit numbers, decimals, negative numbers,
     *          operators, parentheses
     *
     * INTERVIEW: Edge cases to watch:
     * - Negative numbers: "-3 + 4" → ["-3", "+", "4"]
     * - Implicit multiplication: "2(3+4)" (not handled here)
     * - Unary minus vs subtraction
     */
    public static List<String> tokenize(String expression) {
        List<String> tokens = new ArrayList<>();
        int i = 0;
        expression = expression.replaceAll("\\s+", ""); // Remove spaces

        while (i < expression.length()) {
            char c = expression.charAt(i);

            // Number (possibly negative at start or after operator/paren)
            if (Character.isDigit(c) || c == '.' ||
                (c == '-' && (tokens.isEmpty() || tokens.get(tokens.size()-1).equals("(")
                 || isOperator(tokens.get(tokens.size()-1))))) {

                StringBuilder num = new StringBuilder();
                if (c == '-') { num.append('-'); i++; }
                while (i < expression.length() &&
                       (Character.isDigit(expression.charAt(i)) || expression.charAt(i) == '.')) {
                    num.append(expression.charAt(i++));
                }
                tokens.add(num.toString());
            }
            // Operator or parenthesis
            else if (isOperator(String.valueOf(c)) || c == '(' || c == ')') {
                tokens.add(String.valueOf(c));
                i++;
            } else {
                i++; // Skip unknown characters
            }
        }
        return tokens;
    }

    // ==================== INFIX → POSTFIX (SHUNTING YARD) ====================

    /**
     * SHUNTING YARD ALGORITHM — Convert infix to postfix (RPN)
     *
     * INTERVIEW: This is the core algorithm. Trace through an example:
     *
     * Input: "3 + 4 * 2 / ( 1 - 5 ) ^ 2"
     *
     * Token | Output Queue      | Operator Stack | Action
     * ------+-------------------+----------------+------------------
     *   3   | [3]               | []             | number → output
     *   +   | [3]               | [+]            | push operator
     *   4   | [3, 4]            | [+]            | number → output
     *   *   | [3, 4]            | [+, *]         | * > +, push
     *   2   | [3, 4, 2]         | [+, *]         | number → output
     *   /   | [3, 4, 2, *]      | [+, /]         | pop *, push /
     *   (   | [3, 4, 2, *]      | [+, /, (]      | push (
     *   1   | [3, 4, 2, *, 1]   | [+, /, (]      | number → output
     *   -   | [3, 4, 2, *, 1]   | [+, /, (, -]   | push -
     *   5   | [3, 4, 2, *, 1, 5]| [+, /, (, -]   | number → output
     *   )   | [3,4,2,*,1,5,-]   | [+, /]         | pop until (
     *   ^   | [3,4,2,*,1,5,-]   | [+, /, ^]      | push ^
     *   2   | [3,4,2,*,1,5,-,2] | [+, /, ^]      | number → output
     * END   | [3,4,2,*,1,5,-,2,^,/,+]            | pop all
     */
    public static List<String> infixToPostfix(List<String> tokens) {
        List<String> output = new ArrayList<>();
        Deque<String> stack = new ArrayDeque<>();

        for (String token : tokens) {
            if (isNumber(token)) {
                // RULE: Numbers go directly to output
                output.add(token);
            }
            else if (isOperator(token)) {
                // RULE: Pop operators with higher (or equal for left-assoc) precedence
                while (!stack.isEmpty() && isOperator(stack.peek()) &&
                       ((isLeftAssociative(token) && precedence(token) <= precedence(stack.peek())) ||
                        (!isLeftAssociative(token) && precedence(token) < precedence(stack.peek())))) {
                    output.add(stack.pop());
                }
                stack.push(token);
            }
            else if (token.equals("(")) {
                // RULE: Left parenthesis always pushed
                stack.push(token);
            }
            else if (token.equals(")")) {
                // RULE: Pop until matching left parenthesis
                while (!stack.isEmpty() && !stack.peek().equals("(")) {
                    output.add(stack.pop());
                }
                if (!stack.isEmpty()) stack.pop(); // Remove '('
            }
        }

        // Pop remaining operators
        while (!stack.isEmpty()) {
            output.add(stack.pop());
        }

        return output;
    }

    private static boolean isNumber(String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // ==================== EVALUATE POSTFIX ====================

    /**
     * EVALUATE POSTFIX — Using a stack
     *
     * INTERVIEW: Simple and elegant:
     * 1. Read tokens left to right
     * 2. Number → push to stack
     * 3. Operator → pop 2 operands, apply, push result
     * 4. Final value on stack = answer
     *
     * Example: 3 4 2 * +
     * Stack: [3] → [3,4] → [3,4,2] → [3,8] (4*2) → [11] (3+8)
     */
    public static double evaluatePostfix(List<String> postfix) {
        Deque<Double> stack = new ArrayDeque<>();

        for (String token : postfix) {
            if (isNumber(token)) {
                stack.push(Double.parseDouble(token));
            } else if (isOperator(token)) {
                // INTERVIEW: Order matters! b is popped first, a second.
                // For "3 4 -" → a=3, b=4, result = 3-4 = -1
                double b = stack.pop(); // Second operand
                double a = stack.pop(); // First operand
                double result = applyOperator(token, a, b);
                stack.push(result);
            }
        }

        return stack.pop();
    }

    private static double applyOperator(String op, double a, double b) {
        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "*": return a * b;
            case "/":
                if (b == 0) throw new ArithmeticException("Division by zero");
                return a / b;
            case "%": return a % b;
            case "^": return Math.pow(a, b);
            default: throw new IllegalArgumentException("Unknown operator: " + op);
        }
    }

    // ==================== INFIX → PREFIX ====================

    /**
     * INFIX TO PREFIX — Reverse, swap parens, convert, reverse
     *
     * INTERVIEW: Prefix = function-style notation
     * "3 + 4" → "+ 3 4"
     *
     * Algorithm:
     * 1. Reverse the tokens
     * 2. Swap '(' and ')'
     * 3. Apply shunting yard (modified for right-assoc)
     * 4. Reverse the result
     */
    public static List<String> infixToPrefix(List<String> tokens) {
        List<String> reversed = new ArrayList<>(tokens);
        Collections.reverse(reversed);

        // Swap parentheses
        for (int i = 0; i < reversed.size(); i++) {
            if (reversed.get(i).equals("(")) reversed.set(i, ")");
            else if (reversed.get(i).equals(")")) reversed.set(i, "(");
        }

        List<String> postfix = infixToPostfix(reversed);
        Collections.reverse(postfix);
        return postfix;
    }

    // ==================== DIRECT EVALUATION (WITHOUT CONVERSION) ====================

    /**
     * DIRECT INFIX EVALUATION — Using two stacks
     *
     * INTERVIEW: Alternative approach without explicit conversion.
     * Uses two stacks: one for values, one for operators.
     * Evaluates on the fly when a higher or equal precedence
     * operator is found.
     */
    public static double evaluateInfixDirect(String expression) {
        List<String> tokens = tokenize(expression);
        Deque<Double> values = new ArrayDeque<>();
        Deque<String> operators = new ArrayDeque<>();

        for (String token : tokens) {
            if (isNumber(token)) {
                values.push(Double.parseDouble(token));
            } else if (token.equals("(")) {
                operators.push(token);
            } else if (token.equals(")")) {
                while (!operators.peek().equals("(")) {
                    values.push(applyFromStacks(values, operators));
                }
                operators.pop(); // Remove '('
            } else if (isOperator(token)) {
                while (!operators.isEmpty() && isOperator(operators.peek()) &&
                       ((isLeftAssociative(token) && precedence(token) <= precedence(operators.peek())) ||
                        (!isLeftAssociative(token) && precedence(token) < precedence(operators.peek())))) {
                    values.push(applyFromStacks(values, operators));
                }
                operators.push(token);
            }
        }

        while (!operators.isEmpty()) {
            values.push(applyFromStacks(values, operators));
        }
        return values.pop();
    }

    private static double applyFromStacks(Deque<Double> values, Deque<String> operators) {
        String op = operators.pop();
        double b = values.pop();
        double a = values.pop();
        return applyOperator(op, a, b);
    }

    // ==================== EVALUATE WITH STEPS ====================

    public static void evaluateWithSteps(String expression) {
        System.out.println("\n  ═══════════════════════════════════════════");
        System.out.println("  Expression: " + expression);
        System.out.println("  ═══════════════════════════════════════════");

        // Step 1: Tokenize
        List<String> tokens = tokenize(expression);
        System.out.println("  1. Tokens:  " + tokens);

        // Step 2: Convert to postfix
        List<String> postfix = infixToPostfix(tokens);
        System.out.println("  2. Postfix: " + postfix);

        // Step 3: Convert to prefix
        List<String> prefix = infixToPrefix(tokens);
        System.out.println("  3. Prefix:  " + prefix);

        // Step 4: Evaluate with stack trace
        System.out.println("  4. Evaluation trace:");
        Deque<Double> stack = new ArrayDeque<>();
        for (String token : postfix) {
            if (isNumber(token)) {
                stack.push(Double.parseDouble(token));
                System.out.printf("     Push %-6s → Stack: %s%n", token, stackToString(stack));
            } else {
                double b = stack.pop();
                double a = stack.pop();
                double result = applyOperator(token, a, b);
                stack.push(result);
                System.out.printf("     %s %s %s = %-6s → Stack: %s%n",
                    formatNum(a), token, formatNum(b), formatNum(result), stackToString(stack));
            }
        }

        double result = stack.pop();
        System.out.println("\n  ✓ Result: " + formatNum(result));

        // Verify with direct evaluation
        double directResult = evaluateInfixDirect(expression);
        System.out.println("  ✓ Direct eval verify: " + formatNum(directResult));
    }

    private static String stackToString(Deque<Double> stack) {
        List<String> items = new ArrayList<>();
        for (Double d : stack) items.add(formatNum(d));
        Collections.reverse(items);
        return items.toString();
    }

    private static String formatNum(double d) {
        if (d == (long) d) return String.valueOf((long) d);
        return String.format("%.2f", d);
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Expression Evaluator (Infix → Postfix → Evaluate) =====\n");

        // Basic examples
        evaluateWithSteps("3 + 4 * 2");
        evaluateWithSteps("(3 + 4) * 2");
        evaluateWithSteps("10 + 2 * 6");
        evaluateWithSteps("100 * 2 + 12");
        evaluateWithSteps("100 * (2 + 12)");
        evaluateWithSteps("100 * (2 + 12) / 14");

        // With exponentiation
        evaluateWithSteps("2 ^ 3 ^ 2");     // Right-assoc: 2^(3^2) = 2^9 = 512
        evaluateWithSteps("(2 ^ 3) ^ 2");   // Left override: 8^2 = 64

        // Complex expression
        evaluateWithSteps("3 + 4 * 2 / (1 - 5) ^ 2");

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Evaluate expression  2. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Enter expression: ");
                    evaluateWithSteps(scanner.nextLine()); break;
                case 2: running = false; break;
            }
        }
        scanner.close();
    }
}
