import java.util.*;

/**
 * ============================================================
 * RANGE MINIMUM QUERY — Segment Tree + Sparse Table
 * ============================================================
 *
 * CONCEPT: Answer "what is the minimum in range [l, r]?"
 * queries efficiently. Fundamental building block.
 *
 * APPROACHES:
 * ┌──────────────────┬─────────┬─────────┬──────────┬─────────┐
 * │ Method           │ Build   │ Query   │ Update   │ Space   │
 * ├──────────────────┼─────────┼─────────┼──────────┼─────────┤
 * │ Brute Force      │ O(1)    │ O(N)    │ O(1)     │ O(1)    │
 * │ Segment Tree     │ O(N)    │ O(logN) │ O(logN)  │ O(N)    │
 * │ Sparse Table     │ O(NlogN)│ O(1)    │ N/A      │ O(NlogN)│
 * │ Sqrt Decomp      │ O(N)    │ O(√N)  │ O(√N)   │ O(√N)  │
 * └──────────────────┴─────────┴─────────┴──────────┴─────────┘
 *
 * INTERVIEW TIP: Sparse table → O(1) query, no updates.
 * Segment tree → O(log N) both, supports updates.
 * Know BOTH for interviews!
 *
 * Sparse Table uses: table[i][j] = min of 2^j elements from i
 * ============================================================
 */
public class RangeMinimumQuery {

    // ==================== SPARSE TABLE (O(1) query) ====================
    /**
     * Precompute ranges of power-of-2 lengths.
     * table[i][j] = min(arr[i], arr[i+1], ..., arr[i + 2^j - 1])
     *
     * Build: table[i][j] = min(table[i][j-1], table[i + 2^(j-1)][j-1])
     *
     * Query [l,r]: overlap two precomputed ranges that fully cover [l,r]
     *   k = floor(log2(r - l + 1))
     *   answer = min(table[l][k], table[r - 2^k + 1][k])
     *
     * INTERVIEW: Works because min is an idempotent operation
     * (overlapping doesn't change result).
     *
     * Build: O(N log N), Query: O(1), Space: O(N log N)
     */
    static class SparseTable {
        int[][] table;
        int[] log;
        int n;

        SparseTable(int[] arr) {
            n = arr.length;
            int maxLog = (int) (Math.log(n) / Math.log(2)) + 1;

            // Precompute logarithms
            log = new int[n + 1];
            for (int i = 2; i <= n; i++) log[i] = log[i / 2] + 1;

            // Build table
            table = new int[n][maxLog + 1];
            for (int i = 0; i < n; i++) table[i][0] = arr[i];

            for (int j = 1; j <= maxLog; j++) {
                for (int i = 0; i + (1 << j) - 1 < n; i++) {
                    table[i][j] = Math.min(table[i][j - 1],
                                           table[i + (1 << (j - 1))][j - 1]);
                }
            }
        }

        /** O(1) range minimum query */
        int query(int l, int r) {
            int k = log[r - l + 1];
            return Math.min(table[l][k], table[r - (1 << k) + 1][k]);
        }
    }

    // ==================== SQRT DECOMPOSITION ====================
    /**
     * Divide array into blocks of size √N.
     * Precompute min for each block.
     *
     * Query: Handle partial blocks + complete blocks.
     * Update: Update block minimum.
     *
     * INTERVIEW: Simple, good for explaining the concept.
     *
     * Build: O(N), Query: O(√N), Update: O(√N), Space: O(√N)
     */
    static class SqrtDecomp {
        int[] arr, blocks;
        int blockSize, n;

        SqrtDecomp(int[] input) {
            n = input.length;
            arr = input.clone();
            blockSize = (int) Math.ceil(Math.sqrt(n));
            int numBlocks = (n + blockSize - 1) / blockSize;
            blocks = new int[numBlocks];
            Arrays.fill(blocks, Integer.MAX_VALUE);

            for (int i = 0; i < n; i++)
                blocks[i / blockSize] = Math.min(blocks[i / blockSize], arr[i]);
        }

        int query(int l, int r) {
            int min = Integer.MAX_VALUE;
            int startBlock = l / blockSize, endBlock = r / blockSize;

            if (startBlock == endBlock) {
                for (int i = l; i <= r; i++) min = Math.min(min, arr[i]);
                return min;
            }

            // Partial first block
            for (int i = l; i < (startBlock + 1) * blockSize; i++)
                min = Math.min(min, arr[i]);

            // Complete middle blocks
            for (int b = startBlock + 1; b < endBlock; b++)
                min = Math.min(min, blocks[b]);

            // Partial last block
            for (int i = endBlock * blockSize; i <= r; i++)
                min = Math.min(min, arr[i]);

            return min;
        }

        void update(int i, int val) {
            arr[i] = val;
            int b = i / blockSize;
            blocks[b] = Integer.MAX_VALUE;
            int start = b * blockSize;
            int end = Math.min(start + blockSize, n);
            for (int j = start; j < end; j++)
                blocks[b] = Math.min(blocks[b], arr[j]);
        }
    }

    // ==================== SEGMENT TREE (for comparison) ====================
    static class MinSegTree {
        int[] tree;
        int n;

        MinSegTree(int[] arr) {
            n = arr.length;
            tree = new int[4 * n];
            build(arr, 0, 0, n - 1);
        }

        private void build(int[] arr, int node, int s, int e) {
            if (s == e) { tree[node] = arr[s]; return; }
            int m = (s + e) / 2;
            build(arr, 2 * node + 1, s, m);
            build(arr, 2 * node + 2, m + 1, e);
            tree[node] = Math.min(tree[2 * node + 1], tree[2 * node + 2]);
        }

        int query(int l, int r) { return query(0, 0, n - 1, l, r); }

        private int query(int node, int s, int e, int l, int r) {
            if (r < s || e < l) return Integer.MAX_VALUE;
            if (l <= s && e <= r) return tree[node];
            int m = (s + e) / 2;
            return Math.min(query(2 * node + 1, s, m, l, r),
                            query(2 * node + 2, m + 1, e, l, r));
        }

        void update(int idx, int val) { update(0, 0, n - 1, idx, val); }

        private void update(int node, int s, int e, int idx, int val) {
            if (s == e) { tree[node] = val; return; }
            int m = (s + e) / 2;
            if (idx <= m) update(2 * node + 1, s, m, idx, val);
            else update(2 * node + 2, m + 1, e, idx, val);
            tree[node] = Math.min(tree[2 * node + 1], tree[2 * node + 2]);
        }
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(int[] arr) {
        System.out.println("\n  Array: " + Arrays.toString(arr));

        SparseTable st = new SparseTable(arr);
        System.out.println("  Sparse Table:");
        int maxJ = (int) (Math.log(arr.length) / Math.log(2));
        System.out.print("  j\\i  ");
        for (int i = 0; i < arr.length; i++) System.out.printf("%4d", i);
        System.out.println();
        for (int j = 0; j <= maxJ; j++) {
            System.out.printf("  2^%d  ", j);
            for (int i = 0; i < arr.length; i++) {
                if (i + (1 << j) - 1 < arr.length)
                    System.out.printf("%4d", st.table[i][j]);
                else
                    System.out.print("   ·");
            }
            System.out.printf("  (ranges of size %d)%n", 1 << j);
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Range Minimum Query =====\n");

        int[] arr = {2, 5, 1, 4, 9, 3};
        visualize(arr);

        // Compare all approaches
        System.out.println("\n--- Query Comparison ---");
        SparseTable sparse = new SparseTable(arr);
        SqrtDecomp sqrt = new SqrtDecomp(arr);
        MinSegTree seg = new MinSegTree(arr);

        int[][] queries = {{0, 5}, {1, 4}, {2, 3}, {0, 2}, {3, 5}};
        System.out.println("  ┌────────┬────────┬────────┬────────┐");
        System.out.println("  │ Query  │ Sparse │ Sqrt   │ SegTree│");
        System.out.println("  ├────────┼────────┼────────┼────────┤");
        for (int[] q : queries) {
            System.out.printf("  │ [%d,%d]  │   %2d   │   %2d   │   %2d   │%n",
                q[0], q[1], sparse.query(q[0], q[1]),
                sqrt.query(q[0], q[1]), seg.query(q[0], q[1]));
        }
        System.out.println("  └────────┴────────┴────────┴────────┘");

        // Performance comparison
        System.out.println("\n--- Performance (N=100000, 100000 queries) ---");
        Random rand = new Random(42);
        int N = 100000;
        int[] big = new int[N];
        for (int i = 0; i < N; i++) big[i] = rand.nextInt(1000000);

        long t1 = System.nanoTime();
        SparseTable sp = new SparseTable(big);
        long buildSparse = System.nanoTime() - t1;

        t1 = System.nanoTime();
        MinSegTree sg = new MinSegTree(big);
        long buildSeg = System.nanoTime() - t1;

        int Q = 100000;
        int[][] qs = new int[Q][2];
        for (int i = 0; i < Q; i++) {
            int a = rand.nextInt(N), b = rand.nextInt(N);
            qs[i][0] = Math.min(a, b); qs[i][1] = Math.max(a, b);
        }

        t1 = System.nanoTime();
        for (int[] q : qs) sp.query(q[0], q[1]);
        long querySparse = System.nanoTime() - t1;

        t1 = System.nanoTime();
        for (int[] q : qs) sg.query(q[0], q[1]);
        long querySeg = System.nanoTime() - t1;

        System.out.printf("  Sparse: build=%.1fms, query=%.1fms%n", buildSparse / 1e6, querySparse / 1e6);
        System.out.printf("  SegTree: build=%.1fms, query=%.1fms%n", buildSeg / 1e6, querySeg / 1e6);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. RMQ query  2. Visualize  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Enter array: "); scanner.nextLine();
                    int[] a = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    SparseTable s = new SparseTable(a);
                    System.out.print("  L R: "); int l = scanner.nextInt(); int r = scanner.nextInt();
                    System.out.println("  min(" + l + "," + r + ") = " + s.query(l, r)); break;
                case 2:
                    System.out.print("  Enter array: "); scanner.nextLine();
                    int[] va = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    visualize(va); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
