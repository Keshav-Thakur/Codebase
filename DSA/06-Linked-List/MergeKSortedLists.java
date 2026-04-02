/*
 * PROBLEM: Merge K Sorted Lists (LeetCode #23, Hard)
 * Given an array of k linked lists, each sorted in ascending order,
 * merge all into one sorted linked list.
 *
 * Input: [[1,4,5], [1,3,4], [2,6]]
 * Output: 1->1->2->3->4->4->5->6
 *
 * BRUTE FORCE:
 * - Collect all values into a list, sort, build new linked list
 * - Time: O(N log N) where N = total nodes, Space: O(N)
 *
 * APPROACH 1: Min-Heap (Priority Queue)
 * - Add the head of each list to a min-heap
 * - Pop the smallest, add its next to the heap
 * - Repeat until heap is empty
 * - Time: O(N log K) — each insert/remove is O(log K), done N times
 * - Space: O(K) for the heap
 *
 * APPROACH 2: Divide and Conquer
 * - Pair up lists and merge each pair (using merge two sorted lists)
 * - Repeat until one list remains
 * - Like merge sort structure: log K rounds, each round processes N nodes
 * - Time: O(N log K), Space: O(1) if merging in-place (O(log K) for recursion)
 *
 * DRY RUN (Min-Heap):
 * Lists: [1,4,5], [1,3,4], [2,6]
 * Heap: [1(list0), 1(list1), 2(list2)]
 * Pop 1(list0) → result: 1, heap: [1(list1), 2(list2), 4(list0)]
 * Pop 1(list1) → result: 1->1, heap: [2(list2), 3(list1), 4(list0)]
 * Pop 2(list2) → result: 1->1->2, heap: [3(list1), 4(list0), 6(list2)]
 * ...continues until heap empty
 *
 * DRY RUN (Divide & Conquer):
 * Round 1: merge(list0, list1) = [1,1,3,4,4,5], list2 = [2,6]
 * Round 2: merge(merged01, list2) = [1,1,2,3,4,4,5,6]
 *
 * EDGE CASES:
 * - Empty array of lists → return null
 * - Array with some null lists → skip them
 * - All lists empty → return null
 * - Single list → return it as-is
 * - K = 2 → reduces to merge two sorted lists
 *
 * INTERVIEW TIPS:
 * - Know BOTH approaches — interviewer may ask for comparison
 * - Min-heap is easier to code; D&C is more space-efficient
 * - Both achieve O(N log K) — explain WHY log K factor
 * - In Java, PriorityQueue needs a custom Comparator for ListNode
 * - This problem tests: heap knowledge + merge pattern + divide & conquer
 */

import java.util.PriorityQueue;

public class MergeKSortedLists {

    static class ListNode {
        int val;
        ListNode next;
        ListNode(int val) { this.val = val; }
    }

    // ===== APPROACH 1: Min-Heap =====
    // WHY: Always pick the globally smallest node — heap gives us this in O(log K)
    public static ListNode mergeKListsHeap(ListNode[] lists) {
        if (lists == null || lists.length == 0) return null;

        // INTERVIEW TIP: PriorityQueue in Java is a min-heap by default
        // WHY: Compare by node value to always extract the smallest
        PriorityQueue<ListNode> heap = new PriorityQueue<>(
            (a, b) -> a.val - b.val
        );

        // WHY: Seed the heap with the head of each non-null list
        for (ListNode list : lists) {
            if (list != null) {
                heap.offer(list);
            }
        }

        ListNode dummy = new ListNode(0);
        ListNode tail = dummy;

        while (!heap.isEmpty()) {
            ListNode smallest = heap.poll(); // WHY: O(log K) to extract min
            tail.next = smallest;
            tail = tail.next;

            // WHY: If this node has a next, add it to the heap
            // The heap maintains the invariant: always contains at most K nodes
            if (smallest.next != null) {
                heap.offer(smallest.next); // WHY: O(log K) to insert
            }
        }

        return dummy.next;
    }

    // ===== APPROACH 2: Divide and Conquer =====
    // WHY: Merge pairs of lists, halving the count each round — O(log K) rounds
    public static ListNode mergeKListsDC(ListNode[] lists) {
        if (lists == null || lists.length == 0) return null;
        return divideAndConquer(lists, 0, lists.length - 1);
    }

    private static ListNode divideAndConquer(ListNode[] lists, int left, int right) {
        // WHY: Base case — single list, just return it
        if (left == right) return lists[left];

        int mid = left + (right - left) / 2;
        // WHY: Recursively merge left half and right half
        ListNode leftMerged = divideAndConquer(lists, left, mid);
        ListNode rightMerged = divideAndConquer(lists, mid + 1, right);

        // WHY: Combine the two merged halves using standard merge-two-lists
        return mergeTwoLists(leftMerged, rightMerged);
    }

    // WHY: Building block — same as LeetCode #21
    private static ListNode mergeTwoLists(ListNode l1, ListNode l2) {
        ListNode dummy = new ListNode(0);
        ListNode tail = dummy;

        while (l1 != null && l2 != null) {
            if (l1.val <= l2.val) {
                tail.next = l1;
                l1 = l1.next;
            } else {
                tail.next = l2;
                l2 = l2.next;
            }
            tail = tail.next;
        }
        tail.next = (l1 != null) ? l1 : l2;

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
        // Test 1: Min-Heap approach
        ListNode[] lists1 = {
            buildList(new int[]{1, 4, 5}),
            buildList(new int[]{1, 3, 4}),
            buildList(new int[]{2, 6})
        };
        System.out.println("Heap approach:  " + listToString(mergeKListsHeap(lists1)));
        System.out.println("Expect:         1 -> 1 -> 2 -> 3 -> 4 -> 4 -> 5 -> 6\n");

        // Test 2: Divide & Conquer approach
        ListNode[] lists2 = {
            buildList(new int[]{1, 4, 5}),
            buildList(new int[]{1, 3, 4}),
            buildList(new int[]{2, 6})
        };
        System.out.println("D&C approach:   " + listToString(mergeKListsDC(lists2)));
        System.out.println("Expect:         1 -> 1 -> 2 -> 3 -> 4 -> 4 -> 5 -> 6\n");

        // Test 3: Empty input
        System.out.println("Empty input:    " + listToString(mergeKListsHeap(new ListNode[]{})));
        System.out.println("Expect:         null\n");

        // Test 4: Some null lists
        ListNode[] lists4 = {
            null,
            buildList(new int[]{1, 3}),
            null,
            buildList(new int[]{2, 4})
        };
        System.out.println("With nulls:     " + listToString(mergeKListsHeap(lists4)));
        System.out.println("Expect:         1 -> 2 -> 3 -> 4\n");

        // Test 5: Single list
        ListNode[] lists5 = { buildList(new int[]{1, 2, 3}) };
        System.out.println("Single list:    " + listToString(mergeKListsDC(lists5)));
        System.out.println("Expect:         1 -> 2 -> 3\n");

        // Test 6: Two lists (reduces to merge two)
        ListNode[] lists6 = {
            buildList(new int[]{1, 3, 5}),
            buildList(new int[]{2, 4, 6})
        };
        System.out.println("Two lists:      " + listToString(mergeKListsHeap(lists6)));
        System.out.println("Expect:         1 -> 2 -> 3 -> 4 -> 5 -> 6");
    }
}
