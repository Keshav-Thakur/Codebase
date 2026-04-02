/*
 * PROBLEM: Reverse Linked List (LeetCode #206, Easy)
 * Given the head of a singly linked list, reverse the list and return the reversed list.
 * Input: 1 -> 2 -> 3 -> 4 -> 5
 * Output: 5 -> 4 -> 3 -> 2 -> 1
 *
 * BRUTE FORCE:
 * - Store all values in an array/stack, then rebuild the list in reverse
 * - Time: O(N), Space: O(N)
 *
 * OPTIMAL APPROACH (Iterative):
 * - Use three pointers: prev, curr, next
 * - At each step: save next, point curr.next to prev, advance prev and curr
 * - When curr is null, prev is the new head
 * - Time: O(N), Space: O(1)
 *
 * OPTIMAL APPROACH (Recursive):
 * - Base case: head is null or head.next is null → return head
 * - Recurse on head.next to reverse the rest
 * - Set head.next.next = head (reverse the pointer)
 * - Set head.next = null (break old forward link)
 * - Time: O(N), Space: O(N) call stack
 *
 * DRY RUN (Iterative):
 * List: 1 -> 2 -> 3 -> null
 * Step 0: prev=null, curr=1
 * Step 1: next=2, 1->null, prev=1, curr=2
 * Step 2: next=3, 2->1, prev=2, curr=3
 * Step 3: next=null, 3->2, prev=3, curr=null
 * Return prev=3: 3 -> 2 -> 1 -> null
 *
 * EDGE CASES:
 * - Empty list (null) → return null
 * - Single node → return as-is
 * - Two nodes → simple swap
 *
 * INTERVIEW TIPS:
 * - Always save next BEFORE rewiring curr.next
 * - Know both iterative (O(1) space) and recursive (O(N) stack)
 * - Interviewer may ask: "Can you do it in-place?" → iterative approach
 */

public class ReverseLinkedList {

    static class ListNode {
        int val;
        ListNode next;
        ListNode(int val) { this.val = val; }
    }

    // WHY: Iterative is preferred — O(1) space, no stack overflow risk
    public static ListNode reverseIterative(ListNode head) {
        ListNode prev = null;
        ListNode curr = head;

        while (curr != null) {
            ListNode next = curr.next; // WHY: Save next before we break the link
            curr.next = prev;         // WHY: Reverse the pointer
            prev = curr;              // WHY: Advance prev
            curr = next;              // WHY: Advance curr
        }

        // WHY: When curr is null, prev points to the last node — new head
        return prev;
    }

    // WHY: Recursive approach — elegant but uses O(N) call stack space
    public static ListNode reverseRecursive(ListNode head) {
        // INTERVIEW TIP: Base case handles both null and single-node lists
        if (head == null || head.next == null) {
            return head;
        }

        // WHY: Recurse to the end — newHead will be the last node
        ListNode newHead = reverseRecursive(head.next);

        // WHY: head.next is the node after current — point it back to us
        head.next.next = head;
        // WHY: Break the old forward link to avoid cycles
        head.next = null;

        return newHead;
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
        return sb.toString();
    }

    public static void main(String[] args) {
        // Test 1: Normal list
        ListNode list1 = buildList(new int[]{1, 2, 3, 4, 5});
        System.out.println("Original:  " + listToString(list1));
        list1 = reverseIterative(list1);
        System.out.println("Reversed (iterative): " + listToString(list1));

        // Test 2: Recursive
        ListNode list2 = buildList(new int[]{1, 2, 3, 4, 5});
        list2 = reverseRecursive(list2);
        System.out.println("Reversed (recursive): " + listToString(list2));

        // Test 3: Single node
        ListNode list3 = buildList(new int[]{1});
        list3 = reverseIterative(list3);
        System.out.println("Single node reversed: " + listToString(list3));

        // Test 4: Empty list
        ListNode list4 = reverseIterative(null);
        System.out.println("Empty list reversed:  " + listToString(list4));

        // Test 5: Two nodes
        ListNode list5 = buildList(new int[]{1, 2});
        list5 = reverseIterative(list5);
        System.out.println("Two nodes reversed:   " + listToString(list5));
    }
}
