/*
 * PROBLEM: Linked List Cycle (LeetCode #141, Easy)
 * Given head, determine if the linked list has a cycle.
 * A cycle exists if some node can be reached again by following next pointers.
 *
 * FOLLOW-UP: Linked List Cycle II (LeetCode #142, Medium)
 * Return the node where the cycle begins, or null if no cycle.
 *
 * BRUTE FORCE:
 * - Use a HashSet to store visited nodes
 * - If we see a node again → cycle; if we reach null → no cycle
 * - Time: O(N), Space: O(N)
 *
 * OPTIMAL APPROACH (Floyd's Cycle Detection):
 * - Two pointers: slow (1 step), fast (2 steps)
 * - If fast meets slow → cycle exists
 * - If fast reaches null → no cycle
 * - Time: O(N), Space: O(1)
 *
 * FOLLOW-UP (Find Cycle Start — #142):
 * - After detecting cycle (slow == fast), reset one pointer to head
 * - Move both at speed 1 — they meet at the cycle start
 * - WHY this works: Mathematical proof based on distances
 *   Let a = distance from head to cycle start
 *   Let b = distance from cycle start to meeting point
 *   Let c = cycle length
 *   Slow travels: a + b
 *   Fast travels: a + b + c (one full cycle extra)
 *   Since fast = 2 * slow: a + b + c = 2(a + b) → c = a + b → a = c - b
 *   So distance from head to cycle start = distance from meeting point to cycle start
 *
 * DRY RUN:
 * List: 1 -> 2 -> 3 -> 4 -> 5 -> 3 (cycle back to node 3)
 * Step 1: slow=1, fast=1
 * Step 2: slow=2, fast=3
 * Step 3: slow=3, fast=5
 * Step 4: slow=4, fast=4  ← they meet! Cycle detected.
 *
 * Find cycle start:
 * Reset one to head: p1=1, p2=4 (meeting point)
 * Step 1: p1=2, p2=5
 * Step 2: p1=3, p2=3  ← they meet at node 3 = cycle start!
 *
 * EDGE CASES:
 * - Empty list → no cycle
 * - Single node, no cycle → return false
 * - Single node pointing to itself → cycle
 * - Cycle at head vs cycle in middle
 *
 * INTERVIEW TIPS:
 * - Floyd's algorithm is THE answer — memorize it
 * - Know the mathematical proof for why cycle start detection works
 * - Fast must check both fast != null AND fast.next != null
 */

public class LinkedListCycle {

    static class ListNode {
        int val;
        ListNode next;
        ListNode(int val) { this.val = val; }
    }

    // WHY: Floyd's — O(N) time O(1) space, the gold standard for cycle detection
    public static boolean hasCycle(ListNode head) {
        ListNode slow = head;
        ListNode fast = head;

        // WHY: Check fast AND fast.next — fast moves 2 steps so both must be non-null
        while (fast != null && fast.next != null) {
            slow = slow.next;        // WHY: Slow moves 1 step
            fast = fast.next.next;   // WHY: Fast moves 2 steps
            if (slow == fast) {
                // INTERVIEW TIP: Compare references, not values — two nodes can have same val
                return true;
            }
        }

        // WHY: Fast reached null → no cycle possible
        return false;
    }

    // FOLLOW-UP: LeetCode #142 — find where the cycle starts
    public static ListNode detectCycleStart(ListNode head) {
        ListNode slow = head;
        ListNode fast = head;

        // Phase 1: Detect if cycle exists
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;

            if (slow == fast) {
                // Phase 2: Find cycle start
                // WHY: Reset one pointer to head, move both at speed 1
                // They will meet at the cycle start (proven mathematically above)
                ListNode p1 = head;
                ListNode p2 = slow;
                while (p1 != p2) {
                    p1 = p1.next;
                    p2 = p2.next;
                }
                return p1; // WHY: This is the cycle start node
            }
        }

        return null; // WHY: No cycle found
    }

    // ---- Helper methods ----

    private static ListNode buildListWithCycle(int[] vals, int cycleIndex) {
        if (vals.length == 0) return null;
        ListNode[] nodes = new ListNode[vals.length];
        for (int i = 0; i < vals.length; i++) {
            nodes[i] = new ListNode(vals[i]);
            if (i > 0) nodes[i - 1].next = nodes[i];
        }
        // Create cycle: last node points to node at cycleIndex
        if (cycleIndex >= 0 && cycleIndex < vals.length) {
            nodes[vals.length - 1].next = nodes[cycleIndex];
        }
        return nodes[0];
    }

    public static void main(String[] args) {
        // Test 1: List with cycle at index 1
        ListNode list1 = buildListWithCycle(new int[]{3, 2, 0, -4}, 1);
        System.out.println("Has cycle (3->2->0->-4->cycle@2): " + hasCycle(list1));

        // Test 2: No cycle
        ListNode list2 = buildListWithCycle(new int[]{1, 2, 3, 4, 5}, -1);
        System.out.println("Has cycle (1->2->3->4->5):        " + hasCycle(list2));

        // Test 3: Single node, no cycle
        ListNode list3 = buildListWithCycle(new int[]{1}, -1);
        System.out.println("Has cycle (single node):          " + hasCycle(list3));

        // Test 4: Single node with self-loop
        ListNode list4 = buildListWithCycle(new int[]{1}, 0);
        System.out.println("Has cycle (self-loop):            " + hasCycle(list4));

        // Test 5: Empty list
        System.out.println("Has cycle (empty):                " + hasCycle(null));

        // Test 6: Find cycle start
        ListNode list6 = buildListWithCycle(new int[]{3, 2, 0, -4}, 1);
        ListNode cycleStart = detectCycleStart(list6);
        System.out.println("Cycle starts at val:              " +
                (cycleStart != null ? cycleStart.val : "no cycle"));

        // Test 7: No cycle → cycle start is null
        ListNode list7 = buildListWithCycle(new int[]{1, 2, 3}, -1);
        ListNode noCycleStart = detectCycleStart(list7);
        System.out.println("Cycle start (no cycle):           " +
                (noCycleStart != null ? noCycleStart.val : "no cycle"));
    }
}
