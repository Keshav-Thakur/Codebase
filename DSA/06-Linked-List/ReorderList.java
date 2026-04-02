/*
 * PROBLEM: Reorder List (LeetCode #143, Medium)
 * Given: L0 → L1 → ... → Ln-1 → Ln
 * Reorder to: L0 → Ln → L1 → Ln-1 → L2 → Ln-2 → ...
 * Do it in-place. Do not modify node values.
 *
 * Example: 1 -> 2 -> 3 -> 4 -> 5 becomes 1 -> 5 -> 2 -> 4 -> 3
 *
 * BRUTE FORCE:
 * - Store all nodes in an array, then relink using two pointers from ends
 * - Time: O(N), Space: O(N)
 *
 * OPTIMAL APPROACH (3 Steps):
 * Step 1: Find the middle using fast/slow pointers
 * Step 2: Reverse the second half of the list
 * Step 3: Merge the two halves by alternating nodes
 * - Time: O(N), Space: O(1)
 *
 * DRY RUN:
 * Input: 1 -> 2 -> 3 -> 4 -> 5
 *
 * Step 1 (Find middle): slow=3, fast=5
 *   First half: 1 -> 2 -> 3
 *   Second half: 4 -> 5
 *
 * Step 2 (Reverse second half): 5 -> 4
 *
 * Step 3 (Merge alternating):
 *   Take 1 from first, 5 from second → 1 -> 5
 *   Take 2 from first, 4 from second → 1 -> 5 -> 2 -> 4
 *   Take 3 from first (remaining)    → 1 -> 5 -> 2 -> 4 -> 3
 *
 * EDGE CASES:
 * - Empty list or single node → no change
 * - Two nodes → no change (already in correct order)
 * - Even length list: 1->2->3->4 becomes 1->4->2->3
 * - Odd length list: 1->2->3->4->5 becomes 1->5->2->4->3
 *
 * INTERVIEW TIPS:
 * - This combines THREE linked list patterns — great problem to show mastery
 * - Break it into clear steps; don't try to do it all in one pass
 * - Practice the merge step carefully — pointer juggling is tricky
 */

public class ReorderList {

    static class ListNode {
        int val;
        ListNode next;
        ListNode(int val) { this.val = val; }
    }

    public static void reorderList(ListNode head) {
        if (head == null || head.next == null) return;

        // STEP 1: Find the middle using fast/slow pointers
        // WHY: We need to split the list into two halves
        ListNode slow = head, fast = head;
        while (fast.next != null && fast.next.next != null) {
            slow = slow.next;
            fast = fast.next.next;
        }
        // WHY: slow is now at the end of the first half
        // For odd length: slow is the exact middle
        // For even length: slow is the last node of the first half

        // STEP 2: Reverse the second half
        // WHY: We need last elements first to interleave
        ListNode secondHalf = reverse(slow.next);
        slow.next = null; // WHY: Cut the first half from the second

        // STEP 3: Merge the two halves alternating
        // WHY: Take one from first, one from second, repeat
        ListNode first = head;
        ListNode second = secondHalf;
        while (second != null) {
            // INTERVIEW TIP: Save next pointers BEFORE rewiring
            ListNode tmp1 = first.next;
            ListNode tmp2 = second.next;

            first.next = second;    // WHY: Link first half node to second half node
            second.next = tmp1;     // WHY: Link second half node to next first half node

            first = tmp1;           // WHY: Advance to next pair
            second = tmp2;
        }
    }

    // WHY: Standard iterative reverse — reused from ReverseLinkedList
    private static ListNode reverse(ListNode head) {
        ListNode prev = null;
        ListNode curr = head;
        while (curr != null) {
            ListNode next = curr.next;
            curr.next = prev;
            prev = curr;
            curr = next;
        }
        return prev;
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
        // Test 1: Odd length
        ListNode list1 = buildList(new int[]{1, 2, 3, 4, 5});
        System.out.println("Before: " + listToString(list1));
        reorderList(list1);
        System.out.println("After:  " + listToString(list1));
        System.out.println("Expect: 1 -> 5 -> 2 -> 4 -> 3\n");

        // Test 2: Even length
        ListNode list2 = buildList(new int[]{1, 2, 3, 4});
        System.out.println("Before: " + listToString(list2));
        reorderList(list2);
        System.out.println("After:  " + listToString(list2));
        System.out.println("Expect: 1 -> 4 -> 2 -> 3\n");

        // Test 3: Two nodes
        ListNode list3 = buildList(new int[]{1, 2});
        System.out.println("Before: " + listToString(list3));
        reorderList(list3);
        System.out.println("After:  " + listToString(list3));
        System.out.println("Expect: 1 -> 2\n");

        // Test 4: Single node
        ListNode list4 = buildList(new int[]{1});
        reorderList(list4);
        System.out.println("Single: " + listToString(list4));

        // Test 5: Longer list
        ListNode list5 = buildList(new int[]{1, 2, 3, 4, 5, 6, 7});
        reorderList(list5);
        System.out.println("Long:   " + listToString(list5));
        System.out.println("Expect: 1 -> 7 -> 2 -> 6 -> 3 -> 5 -> 4");
    }
}
