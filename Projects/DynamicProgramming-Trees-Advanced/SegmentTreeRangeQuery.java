import java.util.*;

/**
 * ============================================================
 * SEGMENT TREE RANGE QUERY — Advanced Data Structure
 * ============================================================
 *
 * CONCEPT: A tree data structure for efficient range queries
 * and point/range updates on arrays.
 *
 * COMPARISON:
 * ┌──────────────────────┬──────────┬──────────┬──────────────┐
 * │ Operation            │ Array    │ Prefix   │ Segment Tree │
 * ├──────────────────────┼──────────┼──────────┼──────────────┤
 * │ Build                │ O(1)     │ O(N)     │ O(N)         │
 * │ Point Update         │ O(1)     │ O(N)     │ O(log N)     │
 * │ Range Query          │ O(N)     │ O(1)     │ O(log N)     │
 * │ Range Update         │ O(N)     │ O(N)     │ O(log N)*    │
 * └──────────────────────┴──────────┴──────────┴──────────────┘
 * * With lazy propagation
 *
 * INTERVIEW TIP: Segment trees handle BOTH updates and queries
 * in O(log N). Perfect when array is mutable.
 *
 * Tree stored in array: node i → children at 2i+1, 2i+2
 * ============================================================
 */
public class SegmentTreeRangeQuery {

    // ==================== SUM SEGMENT TREE ====================
    static class SumSegTree {
        int[] tree;
        int n;

        /**
         * Build segment tree from array.
         * tree[i] stores the sum of a range.
         * Size: 4*N to handle all cases.
         *
         * Time: O(N)
         */
        SumSegTree(int[] arr) {
            n = arr.length;
            tree = new int[4 * n];
            build(arr, 0, 0, n - 1);
        }

        private void build(int[] arr, int node, int start, int end) {
            if (start == end) {
                tree[node] = arr[start];
                return;
            }
            int mid = (start + end) / 2;
            build(arr, 2 * node + 1, start, mid);
            build(arr, 2 * node + 2, mid + 1, end);
            tree[node] = tree[2 * node + 1] + tree[2 * node + 2];
        }

        /**
         * Point update: set arr[idx] = val
         * Time: O(log N)
         */
        void update(int idx, int val) {
            update(0, 0, n - 1, idx, val);
        }

        private void update(int node, int start, int end, int idx, int val) {
            if (start == end) {
                tree[node] = val;
                return;
            }
            int mid = (start + end) / 2;
            if (idx <= mid) update(2 * node + 1, start, mid, idx, val);
            else update(2 * node + 2, mid + 1, end, idx, val);
            tree[node] = tree[2 * node + 1] + tree[2 * node + 2];
        }

        /**
         * Range sum query: sum of arr[l..r]
         * Time: O(log N)
         */
        int query(int l, int r) {
            return query(0, 0, n - 1, l, r);
        }

        private int query(int node, int start, int end, int l, int r) {
            if (r < start || end < l) return 0; // Out of range
            if (l <= start && end <= r) return tree[node]; // Fully in range
            int mid = (start + end) / 2;
            return query(2 * node + 1, start, mid, l, r)
                 + query(2 * node + 2, mid + 1, end, l, r);
        }
    }

    // ==================== MIN SEGMENT TREE ====================
    static class MinSegTree {
        int[] tree;
        int n;

        MinSegTree(int[] arr) {
            n = arr.length;
            tree = new int[4 * n];
            Arrays.fill(tree, Integer.MAX_VALUE);
            build(arr, 0, 0, n - 1);
        }

        private void build(int[] arr, int node, int start, int end) {
            if (start == end) { tree[node] = arr[start]; return; }
            int mid = (start + end) / 2;
            build(arr, 2 * node + 1, start, mid);
            build(arr, 2 * node + 2, mid + 1, end);
            tree[node] = Math.min(tree[2 * node + 1], tree[2 * node + 2]);
        }

        void update(int idx, int val) { update(0, 0, n - 1, idx, val); }

        private void update(int node, int start, int end, int idx, int val) {
            if (start == end) { tree[node] = val; return; }
            int mid = (start + end) / 2;
            if (idx <= mid) update(2 * node + 1, start, mid, idx, val);
            else update(2 * node + 2, mid + 1, end, idx, val);
            tree[node] = Math.min(tree[2 * node + 1], tree[2 * node + 2]);
        }

        int query(int l, int r) { return query(0, 0, n - 1, l, r); }

        private int query(int node, int start, int end, int l, int r) {
            if (r < start || end < l) return Integer.MAX_VALUE;
            if (l <= start && end <= r) return tree[node];
            int mid = (start + end) / 2;
            return Math.min(query(2 * node + 1, start, mid, l, r),
                            query(2 * node + 2, mid + 1, end, l, r));
        }
    }

    // ==================== LAZY PROPAGATION SEGMENT TREE ====================
    /**
     * Supports range updates in O(log N) using lazy propagation.
     *
     * INTERVIEW: Lazy = "defer updates until needed."
     * When updating a range, mark nodes as "lazy" and propagate
     * only when their children are accessed.
     */
    static class LazySegTree {
        long[] tree, lazy;
        int n;

        LazySegTree(int[] arr) {
            n = arr.length;
            tree = new long[4 * n];
            lazy = new long[4 * n];
            build(arr, 0, 0, n - 1);
        }

        private void build(int[] arr, int node, int start, int end) {
            if (start == end) { tree[node] = arr[start]; return; }
            int mid = (start + end) / 2;
            build(arr, 2 * node + 1, start, mid);
            build(arr, 2 * node + 2, mid + 1, end);
            tree[node] = tree[2 * node + 1] + tree[2 * node + 2];
        }

        private void pushDown(int node, int start, int end) {
            if (lazy[node] != 0) {
                int mid = (start + end) / 2;
                apply(2 * node + 1, start, mid, lazy[node]);
                apply(2 * node + 2, mid + 1, end, lazy[node]);
                lazy[node] = 0;
            }
        }

        private void apply(int node, int start, int end, long val) {
            tree[node] += val * (end - start + 1);
            lazy[node] += val;
        }

        /**
         * Range update: add val to all elements in [l, r]
         * Time: O(log N)
         */
        void rangeUpdate(int l, int r, long val) {
            rangeUpdate(0, 0, n - 1, l, r, val);
        }

        private void rangeUpdate(int node, int start, int end, int l, int r, long val) {
            if (r < start || end < l) return;
            if (l <= start && end <= r) {
                apply(node, start, end, val);
                return;
            }
            pushDown(node, start, end);
            int mid = (start + end) / 2;
            rangeUpdate(2 * node + 1, start, mid, l, r, val);
            rangeUpdate(2 * node + 2, mid + 1, end, l, r, val);
            tree[node] = tree[2 * node + 1] + tree[2 * node + 2];
        }

        long query(int l, int r) { return query(0, 0, n - 1, l, r); }

        private long query(int node, int start, int end, int l, int r) {
            if (r < start || end < l) return 0;
            if (l <= start && end <= r) return tree[node];
            pushDown(node, start, end);
            int mid = (start + end) / 2;
            return query(2 * node + 1, start, mid, l, r)
                 + query(2 * node + 2, mid + 1, end, l, r);
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Segment Tree Range Query =====\n");

        int[] arr = {1, 3, 5, 7, 9, 11};
        System.out.println("  Array: " + Arrays.toString(arr));

        // Sum segment tree
        System.out.println("\n--- Sum Segment Tree ---");
        SumSegTree sumST = new SumSegTree(arr);
        System.out.println("  sum(0,5) = " + sumST.query(0, 5));
        System.out.println("  sum(1,3) = " + sumST.query(1, 3));
        System.out.println("  sum(2,4) = " + sumST.query(2, 4));

        sumST.update(3, 10); // arr[3] = 10
        System.out.println("  After update arr[3]=10:");
        System.out.println("  sum(0,5) = " + sumST.query(0, 5));
        System.out.println("  sum(1,3) = " + sumST.query(1, 3));

        // Min segment tree
        System.out.println("\n--- Min Segment Tree ---");
        MinSegTree minST = new MinSegTree(arr);
        System.out.println("  min(0,5) = " + minST.query(0, 5));
        System.out.println("  min(2,4) = " + minST.query(2, 4));
        System.out.println("  min(0,2) = " + minST.query(0, 2));

        // Lazy propagation
        System.out.println("\n--- Lazy Segment Tree (Range Update) ---");
        int[] arr2 = {1, 2, 3, 4, 5};
        LazySegTree lazyST = new LazySegTree(arr2);
        System.out.println("  Array: " + Arrays.toString(arr2));
        System.out.println("  sum(0,4) = " + lazyST.query(0, 4));

        lazyST.rangeUpdate(1, 3, 5); // Add 5 to [1,3]
        System.out.println("  After adding 5 to [1,3]:");
        System.out.println("  sum(0,4) = " + lazyST.query(0, 4));
        System.out.println("  sum(1,3) = " + lazyST.query(1, 3));
        System.out.println("  sum(0,0) = " + lazyST.query(0, 0));

        lazyST.rangeUpdate(0, 4, 2); // Add 2 to all
        System.out.println("  After adding 2 to all:");
        System.out.println("  sum(0,4) = " + lazyST.query(0, 4));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        System.out.print("\n  Enter array (space-separated): ");
        int[] input = Arrays.stream(scanner.nextLine().split("\\s+"))
                            .mapToInt(Integer::parseInt).toArray();
        SumSegTree st = new SumSegTree(input);
        System.out.println("  Built segment tree for: " + Arrays.toString(input));

        boolean running = true;
        while (running) {
            System.out.println("\n1. Sum query  2. Point update  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  L R: "); int l = scanner.nextInt(); int r = scanner.nextInt();
                    System.out.println("  sum(" + l + "," + r + ") = " + st.query(l, r)); break;
                case 2:
                    System.out.print("  Index Value: "); int idx = scanner.nextInt(); int val = scanner.nextInt();
                    st.update(idx, val);
                    System.out.println("  Updated."); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
