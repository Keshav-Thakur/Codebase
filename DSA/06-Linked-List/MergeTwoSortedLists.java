/*
 * PROBLEM: Merge Two Sorted Lists (LeetCode #21, Easy)
 * Merge two sorted linked lists into one sorted list.
 * Input: 1->2->4, 1->3->4
 * Output: 1->1->2->3->4->4
 *
 * BRUTE FORCE:
 * - Collect all values into an array, sort, rebuild list
 * - Time: O((N+M) log(N+M)), Space: O(N+M)
 *
 * OPTIMAL APPROACH (Iterative with Dummy Node):
 * - Create a dummy node as the start of the merged list
 * - Compare heads of both lists, attach the smaller one
 * - When one list is exhausted, attach the remaining list
 * - Time: O(N+M), Space: O(1)
 *
 * OPTIMAL APPROACH (Recursive):
 * - Base case: if either list is null, return the other
 * - Compare heads: pick smaller, recurse with its next and the other list
 * - Time: O(N+M), Space: O(N+M) call stack
 *
 * DRY RUN (Iterative):
 * l1: 1->2->4, l2: 1->3->4
 * dummy->[]
 * Step 1: 1<=1, pick l1(1), l1=2       → dummy->1
 * Step 2: 2>1, pick l2(1), l2=3        → dummy->1->1
 * Step 3: 2<=3, pick l1(2), l1=4       → dummy->1->1->2
 * Step 4: 4>3, pick l2(3), l2=4        → dummy->1->1->2->3
 * Step 5: 4<=4, pick l1(4), l1=null    → dummy->1->1->2->3->4
 * Attach remaining l2: 4               → dummy->1->1->2->3->4->4
 *
 * EDGE CASES:
 * - Both lists empty → return null
 * - One list empty → return the other
 * - Lists of different lengths
 * - All elements of one list smaller than the other
 *
 * INTERVIEW TIPS:
 * - Dummy node eliminates the "which head is smaller?" edge case
 * - Know both iterative and recursive — interviewer may ask for both
 * - This is a building block for Merge K Sorted Lists
 */

public class MergeTwoSortedLists {

    static class ListNode {
        int val;
        ListNode next;
        ListNode(int val) { this.val = val; }
    }

    // WHY: Dummy node avoids special-casing the first node selection
    public static ListNode mergeIterative(ListNode l1, ListNode l2) {
        // INTERVIEW TIP: Dummy node pattern — always return dummy.next
        ListNode dummy = new ListNode(0);
        ListNode tail = dummy;

        while (l1 != null && l2 != null) {
            if (l1.val <= l2.val) {
                tail.next = l1;  // WHY: l1 is smaller, attach it
                l1 = l1.next;
            } else {
                tail.next = l2;  // WHY: l2 is smaller, attach it
                l2 = l2.next;
            }
            tail = tail.next;
        }

        // WHY: One list may still have remaining nodes — attach them all at once
        // INTERVIEW TIP: No need to loop — just point to the remaining list
        tail.next = (l1 != null) ? l1 : l2;

        return dummy.next;
    }

    // WHY: Recursive approach — clean and elegant, but O(N+M) stack space
    public static ListNode mergeRecursive(ListNode l1, ListNode l2) {
        // WHY: Base cases — if one list is empty, return the other
        if (l1 == null) return l2;
        if (l2 == null) return l1;

        if (l1.val <= l2.val) {
            // WHY: l1 head is smaller, so it stays; recurse to merge rest
            l1.next = mergeRecursive(l1.next, l2);
            return l1;
        } else {
            // WHY: l2 head is smaller, so it stays; recurse to merge rest
            l2.next = mergeRecursive(l1, l2.next);
            return l2;
        }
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
        // Test 1: Normal merge
        ListNode l1 = buildList(new int[]{1, 2, 4});
        ListNode l2 = buildList(new int[]{1, 3, 4});
        System.out.println("Merged (iterative): " + listToString(mergeIterative(l1, l2)));

        // Test 2: Recursive merge
        l1 = buildList(new int[]{1, 2, 4});
        l2 = buildList(new int[]{1, 3, 4});
        System.out.println("Merged (recursive): " + listToString(mergeRecursive(l1, l2)));

        // Test 3: One empty list
        l1 = buildList(new int[]{1, 2, 3});
        System.out.println("One empty:          " + listToString(mergeIterative(l1, null)));

        // Test 4: Both empty
        System.out.println("Both empty:         " + listToString(mergeIterative(null, null)));

        // Test 5: Different lengths
        l1 = buildList(new int[]{1});
        l2 = buildList(new int[]{2, 3, 4, 5});
        System.out.println("Diff lengths:       " + listToString(mergeIterative(l1, l2)));
    }
}
