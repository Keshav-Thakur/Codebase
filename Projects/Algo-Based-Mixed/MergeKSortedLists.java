import java.util.*;

/**
 * ============================================================
 * MERGE K SORTED LISTS ENGINE — Min-Heap + Linked List
 * ============================================================
 *
 * CONCEPT: Merge K sorted linked lists into one sorted list.
 * Classic LeetCode 23. Core technique for external merge sort,
 * K-way merge in databases, and distributed system data merging.
 *
 * APPROACHES:
 * ┌──────────────────────────┬──────────┬────────────────────┐
 * │ Approach                 │ Time     │ Space              │
 * ├──────────────────────────┼──────────┼────────────────────┤
 * │ Merge one by one         │ O(NK)    │ O(1)               │
 * │ Min-Heap (optimal)       │ O(N logK)│ O(K) for heap      │
 * │ Divide & Conquer         │ O(N logK)│ O(logK) recursion  │
 * └──────────────────────────┴──────────┴────────────────────┘
 * N = total elements across all lists, K = number of lists
 *
 * MIN-HEAP APPROACH:
 *   1. Put head of each list into min-heap → O(K log K)
 *   2. Poll minimum, add to result
 *   3. Push polled node's next into heap
 *   4. Repeat until heap empty → O(N log K)
 *
 * INTERVIEW TIP: This is a template for any K-way merge:
 * K sorted arrays, K sorted streams, external sort, etc.
 * ============================================================
 */
public class MergeKSortedLists {

    // ==================== LINKED LIST NODE ====================
    static class ListNode {
        int val;
        ListNode next;
        int listIndex; // Track which list this node came from

        ListNode(int val) { this.val = val; }

        ListNode(int val, int listIndex) {
            this.val = val; this.listIndex = listIndex;
        }
    }

    // ==================== APPROACH 1: MIN-HEAP (Optimal) ====================
    /**
     * Merge K sorted lists using Min-Heap.
     *
     * INTERVIEW: Key insight — heap always has at most K elements.
     * Each insert/poll is O(log K). Total N elements → O(N log K).
     *
     * Time: O(N log K), Space: O(K) for heap
     */
    public static ListNode mergeKListsHeap(ListNode[] lists) {
        // Min-heap ordered by node value
        PriorityQueue<ListNode> heap = new PriorityQueue<>(
            Comparator.comparingInt(a -> a.val));

        // Step 1: Add head of each list to heap
        for (ListNode head : lists) {
            if (head != null) heap.offer(head);
        }

        // Dummy head for result
        ListNode dummy = new ListNode(0);
        ListNode current = dummy;

        // Step 2: Process heap
        while (!heap.isEmpty()) {
            ListNode smallest = heap.poll();  // O(log K)
            current.next = smallest;
            current = current.next;

            // Step 3: If this node has a next, push it into heap
            if (smallest.next != null) {
                heap.offer(smallest.next);  // O(log K)
            }
        }

        return dummy.next;
    }

    // ==================== APPROACH 2: DIVIDE & CONQUER ====================
    /**
     * Merge K sorted lists using Divide and Conquer.
     *
     * INTERVIEW: Similar to merge sort.
     * Pair up lists, merge each pair → K/2 lists
     * Repeat → log K rounds, each round O(N) work.
     *
     * Time: O(N log K), Space: O(log K) recursion stack
     */
    public static ListNode mergeKListsDC(ListNode[] lists) {
        if (lists.length == 0) return null;
        return divideConquer(lists, 0, lists.length - 1);
    }

    private static ListNode divideConquer(ListNode[] lists, int lo, int hi) {
        if (lo == hi) return lists[lo];
        int mid = lo + (hi - lo) / 2;
        ListNode left = divideConquer(lists, lo, mid);
        ListNode right = divideConquer(lists, mid + 1, hi);
        return mergeTwoLists(left, right);
    }

    /** Merge two sorted lists — standard merge (LeetCode 21) */
    private static ListNode mergeTwoLists(ListNode l1, ListNode l2) {
        ListNode dummy = new ListNode(0), curr = dummy;
        while (l1 != null && l2 != null) {
            if (l1.val <= l2.val) { curr.next = l1; l1 = l1.next; }
            else { curr.next = l2; l2 = l2.next; }
            curr = curr.next;
        }
        curr.next = (l1 != null) ? l1 : l2;
        return dummy.next;
    }

    // ==================== MERGE K SORTED ARRAYS ====================
    /**
     * Variant: Merge K sorted int arrays using min-heap.
     * Same technique, different data structure.
     */
    public static int[] mergeKSortedArrays(int[][] arrays) {
        // int[]: {value, arrayIndex, elementIndex}
        PriorityQueue<int[]> heap = new PriorityQueue<>(
            Comparator.comparingInt(a -> a[0]));

        int totalSize = 0;
        for (int i = 0; i < arrays.length; i++) {
            if (arrays[i].length > 0) {
                heap.offer(new int[]{arrays[i][0], i, 0});
                totalSize += arrays[i].length;
            }
        }

        int[] result = new int[totalSize];
        int idx = 0;

        while (!heap.isEmpty()) {
            int[] entry = heap.poll();
            result[idx++] = entry[0];

            int arrIdx = entry[1], elemIdx = entry[2];
            if (elemIdx + 1 < arrays[arrIdx].length) {
                heap.offer(new int[]{arrays[arrIdx][elemIdx + 1], arrIdx, elemIdx + 1});
            }
        }
        return result;
    }

    // ==================== HELPERS ====================
    static ListNode createList(int[] arr) {
        ListNode dummy = new ListNode(0), curr = dummy;
        for (int v : arr) { curr.next = new ListNode(v); curr = curr.next; }
        return dummy.next;
    }

    static String listToString(ListNode head) {
        StringBuilder sb = new StringBuilder("[");
        while (head != null) {
            sb.append(head.val);
            if (head.next != null) sb.append(" → ");
            head = head.next;
        }
        return sb.append("]").toString();
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Merge K Sorted Lists Engine (Heap + Linked List) =====\n");

        // Create K sorted lists
        int[][] data = {
            {1, 4, 7, 10},
            {2, 5, 8, 11},
            {3, 6, 9, 12},
            {0, 13, 14, 15}
        };

        System.out.println("--- Input Lists ---");
        ListNode[] lists = new ListNode[data.length];
        for (int i = 0; i < data.length; i++) {
            lists[i] = createList(data[i]);
            System.out.printf("  List %d: %s%n", i, listToString(lists[i]));
        }

        // Heap approach
        System.out.println("\n--- Approach 1: Min-Heap ---");
        ListNode[] lists1 = new ListNode[data.length];
        for (int i = 0; i < data.length; i++) lists1[i] = createList(data[i]);
        ListNode merged1 = mergeKListsHeap(lists1);
        System.out.println("  Merged: " + listToString(merged1));

        // Divide & Conquer approach
        System.out.println("\n--- Approach 2: Divide & Conquer ---");
        ListNode[] lists2 = new ListNode[data.length];
        for (int i = 0; i < data.length; i++) lists2[i] = createList(data[i]);
        ListNode merged2 = mergeKListsDC(lists2);
        System.out.println("  Merged: " + listToString(merged2));

        // K sorted arrays
        System.out.println("\n--- Merge K Sorted Arrays ---");
        int[][] arrays = {{1, 5, 9}, {2, 6, 10}, {3, 7, 11}, {4, 8, 12}};
        for (int i = 0; i < arrays.length; i++)
            System.out.println("  Array " + i + ": " + Arrays.toString(arrays[i]));
        System.out.println("  Merged: " + Arrays.toString(mergeKSortedArrays(arrays)));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Merge custom lists  2. Merge arrays  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  How many lists? "); int k = Integer.parseInt(scanner.nextLine());
                    ListNode[] customLists = new ListNode[k];
                    for (int i = 0; i < k; i++) {
                        System.out.printf("  List %d (sorted, space-separated): ", i);
                        int[] arr = Arrays.stream(scanner.nextLine().split("\\s+"))
                            .mapToInt(Integer::parseInt).toArray();
                        customLists[i] = createList(arr);
                    }
                    System.out.println("  Merged: " + listToString(mergeKListsHeap(customLists)));
                    break;
                case 2:
                    System.out.print("  How many arrays? "); int ka = Integer.parseInt(scanner.nextLine());
                    int[][] customArrays = new int[ka][];
                    for (int i = 0; i < ka; i++) {
                        System.out.printf("  Array %d (sorted, space-separated): ", i);
                        customArrays[i] = Arrays.stream(scanner.nextLine().split("\\s+"))
                            .mapToInt(Integer::parseInt).toArray();
                    }
                    System.out.println("  Merged: " + Arrays.toString(mergeKSortedArrays(customArrays)));
                    break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
