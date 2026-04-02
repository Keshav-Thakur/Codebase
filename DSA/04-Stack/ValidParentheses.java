/**
 * ============================================================
 * VALID PARENTHESES (LeetCode #20) — Easy
 * ============================================================
 * PROBLEM:
 *   Given a string s containing just the characters '(', ')',
 *   '{', '}', '[' and ']', determine if the input string is valid.
 *   A string is valid if:
 *     - Open brackets are closed by the same type of brackets.
 *     - Open brackets are closed in the correct order.
 *     - Every close bracket has a corresponding open bracket.
 *
 * BRUTE FORCE:
 *   Repeatedly scan the string and remove innermost valid pairs
 *   like "()", "[]", "{}". If the string becomes empty, it's valid.
 *   Time: O(N²) — each pass removes at most one pair
 *   Space: O(N)  — creating new strings
 *
 * OPTIMAL APPROACH (Stack):
 *   1. Iterate through each character in the string.
 *   2. If it's an OPENING bracket → push onto stack.
 *   3. If it's a CLOSING bracket → check if stack is non-empty
 *      AND the top of stack is the matching opening bracket.
 *      - If yes → pop the stack.
 *      - If no  → return false immediately.
 *   4. At the end, return true only if the stack is empty.
 *   Time: O(N) — single pass
 *   Space: O(N) — stack can hold all opening brackets
 *
 * DRY RUN:  s = "({[]})"
 *   '(' → push → stack: ['(']
 *   '{' → push → stack: ['(', '{']
 *   '[' → push → stack: ['(', '{', '[']
 *   ']' → top='[' matches → pop → stack: ['(', '{']
 *   '}' → top='{' matches → pop → stack: ['(']
 *   ')' → top='(' matches → pop → stack: []
 *   Stack empty → return true ✓
 *
 * EDGE CASES:
 *   - Empty string → true (vacuously valid)
 *   - Single character → false (no matching pair)
 *   - Closing bracket first → false (stack is empty when we try to pop)
 *   - Only opening brackets → false (stack non-empty at end)
 *
 * INTERVIEW TIPS:
 *   - Interviewer expects O(N) stack solution immediately for this Easy.
 *   - Common follow-up: "What if the string has other characters too?"
 *     → Just skip non-bracket characters.
 *   - Variation: "Minimum number of parentheses to add to make it valid"
 *     → Track unmatched open and close counts.
 *   - This is foundational — if you can't do this quickly, monotonic
 *     stack problems will be out of reach.
 * ============================================================
 */

import java.util.Stack;
import java.util.Map;

public class ValidParentheses {

    // ─── BRUTE FORCE: Repeated string replacement ───
    // Time: O(N²) | Space: O(N)
    public static boolean isValidBrute(String s) {
        // WHY: Keep removing valid pairs until nothing changes
        String prev = s;
        while (true) {
            s = s.replace("()", "").replace("[]", "").replace("{}", "");
            if (s.equals(prev)) break; // no more pairs removed
            prev = s;
        }
        return s.isEmpty();
    }

    // ─── OPTIMAL: Stack-based matching ───
    // Time: O(N) | Space: O(N)
    public static boolean isValid(String s) {
        Stack<Character> stack = new Stack<>();

        // WHY: Map closing→opening so we can check matches in O(1)
        Map<Character, Character> map = Map.of(
            ')', '(',
            ']', '[',
            '}', '{'
        );

        for (char c : s.toCharArray()) {
            if (map.containsValue(c)) {
                // INTERVIEW TIP: Opening bracket → always push
                stack.push(c);
            } else if (map.containsKey(c)) {
                // WHY: Must check empty FIRST to avoid EmptyStackException
                if (stack.isEmpty() || stack.peek() != map.get(c)) {
                    return false;
                }
                stack.pop();
            }
        }

        // INTERVIEW TIP: Don't forget this check — "((" would pass otherwise
        return stack.isEmpty();
    }

    public static void main(String[] args) {
        // ─── Test Cases ───
        String[] tests = {"()", "()[]{}", "(]", "([)]", "{[]}", "", "(", "((()))"};
        boolean[] expected = {true, true, false, false, true, true, false, true};

        System.out.println("=== Valid Parentheses ===");
        for (int i = 0; i < tests.length; i++) {
            boolean result = isValid(tests[i]);
            boolean brute = isValidBrute(tests[i]);
            String status = (result == expected[i] && brute == expected[i]) ? "PASS" : "FAIL";
            System.out.printf("[%s] Input: \"%s\" → Optimal: %b, Brute: %b (expected: %b)%n",
                    status, tests[i], result, brute, expected[i]);
        }
    }
}
