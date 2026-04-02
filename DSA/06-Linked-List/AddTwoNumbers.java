/*
 * PROBLEM: Add Two Numbers (LeetCode #2, Medium)
 * Two non-empty linked lists represent two non-negative integers.
 * Digits are stored in REVERSE order. Each node contains a single digit.
 * Add the two numbers and return the sum as a linked list (also reversed).
 *
 * Input:  l1 = 2->4->3 (represents 342)
 *         l2 = 5->6->4 (represents 465)
 * Output: 7->0->8 (represents 807, since 342 + 465 = 807)
 *
 * BRUTE FORCE:
 * - Convert both lists to integers, add them, convert back to a list
 * - Problem: Integer overflow for very long numbers!
 * - Time: O(N+M), Space: O(max(N,M))
 *
 * OPTIMAL APPROACH:
 * - Simulate grade-school addition digit by digit
 * - Maintain a carry variable
 * - For each position: sum = l1.val + l2.val + carry
 *   digit = sum % 10, carry = sum / 10
 * - Continue until both lists exhausted AND carry is 0
 * - Time: O(max(N,M)), Space: O(max(N,M)) for the result
 *
 * DRY RUN:
 * l1: 2->4->3, l2: 5->6->4, carry=0
 *
 * Pos 0: 2+5+0=7, digit=7, carry=0 → result: 7
 * Pos 1: 4+6+0=10, digit=0, carry=1 → result: 7->0
 * Pos 2: 3+4+1=8, digit=8, carry=0  → result: 7->0->8
 * Both null, carry=0 → done!
 *
 * DRY RUN (with final carry):
 * l1: 9->9, l2: 1, carry=0
 * Pos 0: 9+1+0=10, digit=0, carry=1 → result: 0
 * Pos 1: 9+0+1=10, digit=0, carry=1 → result: 0->0
 * Both null, carry=1 → add 1       → result: 0->0->1 (represents 100)
 *
 * EDGE CASES:
 * - Different lengths: 1->2 + 3->4->5 (treat missing digits as 0)
 * - Final carry: 9 + 1 = 10 → must not forget the extra node
 * - One list is just [0]: 0 + 123 = 123
 * - Both lists are [0]: 0 + 0 = 0
 * - Very long numbers that overflow int/long — linked list handles this naturally
 *
 * INTERVIEW TIPS:
 * - Don't convert to integer — it overflows for large numbers
 * - Dummy node simplifies building the result list
 * - The most common bug: forgetting the final carry
 * - Numbers being stored in reverse actually HELPS — we add from least significant digit
 */

public class AddTwoNumbers {

    static class ListNode {
        int val;
        ListNode next;
        ListNode(int val) { this.val = val; }
    }

    public static ListNode addTwoNumbers(ListNode l1, ListNode l2) {
        // INTERVIEW TIP: Dummy node to avoid special-casing the first digit
        ListNode dummy = new ListNode(0);
        ListNode curr = dummy;
        int carry = 0;

        // WHY: Continue while ANY of the three have value
        // — either list has digits OR there's a carry to process
        while (l1 != null || l2 != null || carry != 0) {
            int sum = carry;

            if (l1 != null) {
                sum += l1.val;   // WHY: Add l1's digit if available
                l1 = l1.next;
            }
            if (l2 != null) {
                sum += l2.val;   // WHY: Add l2's digit if available
                l2 = l2.next;
            }

            carry = sum / 10;              // WHY: Carry for next position
            curr.next = new ListNode(sum % 10); // WHY: Current digit is sum mod 10
            curr = curr.next;
        }
        // INTERVIEW TIP: The carry condition in the while loop handles the final carry
        // — no separate check needed after the loop

        return dummy.next;
    }

    // ---- Helper methods ----

    private static ListNode buildList(int[] vals) {
        ListNode dummy = new ListNode(0);
        ListNode curr = dummy;
        for (int v : vals) {
            curr.next = new ListNode(v);
            curr = curr.next;
        }
        return dummy.next;
    }

    private static String listToString(ListNode head) {
        StringBuilder sb = new StringBuilder();
        while (head != null) {
            sb.append(head.val);
            if (head.next != null) sb.append(" -> ");
            head = head.next;
        }
        return sb.length() == 0 ? "null" : sb.toString();
    }

    public static void main(String[] args) {
        // Test 1: 342 + 465 = 807
        ListNode l1 = buildList(new int[]{2, 4, 3});
        ListNode l2 = buildList(new int[]{5, 6, 4});
        ListNode result = addTwoNumbers(l1, l2);
        System.out.println("342 + 465 = 807");
        System.out.println("Result: " + listToString(result));
        System.out.println("Expect: 7 -> 0 -> 8\n");

        // Test 2: Different lengths — 99 + 1 = 100
        l1 = buildList(new int[]{9, 9});
        l2 = buildList(new int[]{1});
        result = addTwoNumbers(l1, l2);
        System.out.println("99 + 1 = 100");
        System.out.println("Result: " + listToString(result));
        System.out.println("Expect: 0 -> 0 -> 1\n");

        // Test 3: 0 + 0 = 0
        l1 = buildList(new int[]{0});
        l2 = buildList(new int[]{0});
        result = addTwoNumbers(l1, l2);
        System.out.println("0 + 0 = 0");
        System.out.println("Result: " + listToString(result));
        System.out.println("Expect: 0\n");

        // Test 4: Large carry chain — 999 + 1 = 1000
        l1 = buildList(new int[]{9, 9, 9});
        l2 = buildList(new int[]{1});
        result = addTwoNumbers(l1, l2);
        System.out.println("999 + 1 = 1000");
        System.out.println("Result: " + listToString(result));
        System.out.println("Expect: 0 -> 0 -> 0 -> 1\n");

        // Test 5: Same length with carry — 999 + 999 = 1998
        l1 = buildList(new int[]{9, 9, 9});
        l2 = buildList(new int[]{9, 9, 9});
        result = addTwoNumbers(l1, l2);
        System.out.println("999 + 999 = 1998");
        System.out.println("Result: " + listToString(result));
        System.out.println("Expect: 8 -> 9 -> 9 -> 1");
    }
}
