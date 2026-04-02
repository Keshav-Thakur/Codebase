/*
 * PROBLEM: Remove Nth Node From End of List (LeetCode #19, Medium)
 * Given the head of a linked list, remove the nth node from the end
 * and return the head.
 * Input: 1->2->3->4->5, n=2
 * Output: 1->2->3->5 (removed node 4, which is 2nd from end)
 *
 * BRUTE FORCE:
 * - First pass: count the length L
 * - Second pass: remove the (L - n + 1)th node from the start
 * - Time: O(N) two passes, Space: O(1)
 *
 * OPTIMAL APPROACH (Two Pointers with Gap):
 * - Use a dummy node (head might be removed!)
 * - Advance fast pointer n+1 steps ahead of slow
 * - Move both until fast reaches null
 * - Slow is now just before the node to remove → skip it
 * - Time: O(N) one pass, Space: O(1)
 *
 * DRY RUN:
 * List: 1 -> 2 -> 3 -> 4 -> 5, n=2
 * dummy -> 1 -> 2 -> 3 -> 4 -> 5
 * slow=dummy, fast=dummy
 *
 * Move fast n+1=3 steps: fast=3
 * Now move both:
 *   slow=1, fast=4
 *   slow=2, fast=5
 *   slow=3, fast=null ← stop
 *
 * slow.next = slow.next.next → skip node 4
 * Result: 1 -> 2 -> 3 -> 5
 *
 * EDGE CASES:
 * - Remove head (n = list length): dummy node handles this
 * - Single node, n=1: remove the only node → return null
 * - n=1: remove last node
 * - n = length: remove first node
 *
 * INTERVIEW TIPS:
 * - ALWAYS use dummy node — the head itself might be removed
 * - The gap is n+1 (not n) because slow needs to be BEFORE the target
 * - Ask: "Is n always valid?" (LeetCode guarantees it, but ask in interview)
 */

public class RemoveNthFromEnd {

    static class ListNode {
        int val;
        ListNode next;
        ListNode(int val) { this.val = val; }
    }

    public static ListNode removeNthFromEnd(ListNode head, int n) {
        // INTERVIEW TIP: Dummy node is critical — head itself might be the target
        ListNode dummy = new ListNode(0);
        dummy.next = head;

        ListNode slow = dummy;
        ListNode fast = dummy;

        // WHY: Move fast n+1 steps ahead so that when fast reaches null,
        // slow is one node BEFORE the target (we need the node before to skip)
        for (int i = 0; i <= n; i++) {
            fast = fast.next;
        }

        // WHY: Move both at same speed — the gap stays constant
        while (fast != null) {
            slow = slow.next;
            fast = fast.next;
        }

        // WHY: slow is now just before the node to remove
        // INTERVIEW TIP: This is why we used n+1 gap — slow.next is the target
        slow.next = slow.next.next;

        // WHY: Return dummy.next, not head — head might have been the removed node
        return dummy.next;
    }

    // Alternative: Two-pass approach (for comparison)
    public static ListNode removeNthFromEndTwoPass(ListNode head, int n) {
        // WHY: First pass to count length
        int length = 0;
        ListNode curr = head;
        while (curr != null) {
            length++;
            curr = curr.next;
        }

        // WHY: If removing head node
        if (n == length) return head.next;

        // WHY: Second pass — find the node before the target
        curr = head;
        for (int i = 1; i < length - n; i++) {
            curr = curr.next;
        }
        curr.next = curr.next.next;
        return head;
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
        // Test 1: Remove 2nd from end
        ListNode list1 = buildList(new int[]{1, 2, 3, 4, 5});
        System.out.println("Before:         " + listToString(list1));
        list1 = removeNthFromEnd(list1, 2);
        System.out.println("Remove 2nd end: " + listToString(list1));
        System.out.println("Expect:         1 -> 2 -> 3 -> 5\n");

        // Test 2: Remove last node (n=1)
        ListNode list2 = buildList(new int[]{1, 2, 3});
        list2 = removeNthFromEnd(list2, 1);
        System.out.println("Remove last:    " + listToString(list2));
        System.out.println("Expect:         1 -> 2\n");

        // Test 3: Remove first node (n = length)
        ListNode list3 = buildList(new int[]{1, 2, 3});
        list3 = removeNthFromEnd(list3, 3);
        System.out.println("Remove first:   " + listToString(list3));
        System.out.println("Expect:         2 -> 3\n");

        // Test 4: Single node, remove it
        ListNode list4 = buildList(new int[]{1});
        list4 = removeNthFromEnd(list4, 1);
        System.out.println("Single removed: " + listToString(list4));
        System.out.println("Expect:         null\n");

        // Test 5: Two nodes, remove first
        ListNode list5 = buildList(new int[]{1, 2});
        list5 = removeNthFromEnd(list5, 2);
        System.out.println("Two, rm first:  " + listToString(list5));
        System.out.println("Expect:         2");
    }
}
