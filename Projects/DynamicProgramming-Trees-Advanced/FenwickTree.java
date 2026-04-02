import java.util.*;

/**
 * ============================================================
 * FENWICK TREE (Binary Indexed Tree) — Advanced Data Structure
 * ============================================================
 *
 * CONCEPT: A compact data structure for prefix sums with
 * efficient point updates. Simpler than Segment Tree.
 *
 * COMPARISON WITH SEGMENT TREE:
 * ┌──────────────────┬────────────────┬────────────────┐
 * │ Feature          │ Fenwick Tree   │ Segment Tree   │
 * ├──────────────────┼────────────────┼────────────────┤
 * │ Space            │ O(N)           │ O(4N)          │
 * │ Implementation   │ ~15 lines      │ ~50 lines      │
 * │ Point update     │ O(log N)       │ O(log N)       │
 * │ Prefix query     │ O(log N)       │ O(log N)       │
 * │ Range update     │ O(log N)*      │ O(log N)       │
 * │ Min/Max query    │ Harder         │ Easy           │
 * └──────────────────┴────────────────┴────────────────┘
 * * With difference technique
 *
 * KEY INSIGHT: Uses binary representation of indices.
 * i & (-i) gives the lowest set bit (LSB).
 * Update: add LSB to move up.  Query: subtract LSB to move down.
 *
 * INTERVIEW TIP: Fenwick is simpler to code than Segment Tree.
 * Use when you only need prefix sums + point updates.
 *
 * 1-indexed array. tree[i] stores partial sum.
 * ============================================================
 */
public class FenwickTree {

    // ==================== BASIC FENWICK TREE ====================
    static class BIT {
        int[] tree;
        int n;

        /**
         * Build Fenwick tree from array.
         * Uses 1-based indexing internally.
         * Time: O(N log N) naive, or O(N) with in-place build
         */
        BIT(int n) {
            this.n = n;
            tree = new int[n + 1]; // 1-indexed
        }

        BIT(int[] arr) {
            this.n = arr.length;
            tree = new int[n + 1];
            // O(N) build
            for (int i = 0; i < n; i++) tree[i + 1] = arr[i];
            for (int i = 1; i <= n; i++) {
                int parent = i + (i & (-i));
                if (parent <= n) tree[parent] += tree[i];
            }
        }

        /**
         * Add delta to index i (0-based externally).
         *
         * INTERVIEW: i & (-i) = lowest set bit.
         * Adding LSB moves to parent in BIT structure.
         *
         * Time: O(log N)
         */
        void update(int i, int delta) {
            i++; // Convert to 1-based
            while (i <= n) {
                tree[i] += delta;
                i += i & (-i); // Add lowest bit
            }
        }

        /**
         * Set index i to value val.
         */
        void set(int i, int val) {
            int current = query(i, i);
            update(i, val - current);
        }

        /**
         * Prefix sum: sum of arr[0..i] (0-based).
         *
         * INTERVIEW: Subtracting LSB moves to next range.
         *
         * Time: O(log N)
         */
        int prefixSum(int i) {
            i++; // Convert to 1-based
            int sum = 0;
            while (i > 0) {
                sum += tree[i];
                i -= i & (-i); // Remove lowest bit
            }
            return sum;
        }

        /**
         * Range sum: sum of arr[l..r] (0-based).
         * Time: O(log N)
         */
        int query(int l, int r) {
            return prefixSum(r) - (l > 0 ? prefixSum(l - 1) : 0);
        }
    }

    // ==================== 2D FENWICK TREE ====================
    /**
     * For 2D prefix sums with updates.
     * Useful for: matrix region sums, 2D counting.
     *
     * Time: O(log M * log N) per update/query
     */
    static class BIT2D {
        int[][] tree;
        int rows, cols;

        BIT2D(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
            tree = new int[rows + 1][cols + 1];
        }

        void update(int r, int c, int delta) {
            r++; c++;
            for (int i = r; i <= rows; i += i & (-i))
                for (int j = c; j <= cols; j += j & (-j))
                    tree[i][j] += delta;
        }

        int prefixSum(int r, int c) {
            r++; c++;
            int sum = 0;
            for (int i = r; i > 0; i -= i & (-i))
                for (int j = c; j > 0; j -= j & (-j))
                    sum += tree[i][j];
            return sum;
        }

        /** Sum of submatrix (r1,c1) to (r2,c2), 0-based */
        int query(int r1, int c1, int r2, int c2) {
            int sum = prefixSum(r2, c2);
            if (r1 > 0) sum -= prefixSum(r1 - 1, c2);
            if (c1 > 0) sum -= prefixSum(r2, c1 - 1);
            if (r1 > 0 && c1 > 0) sum += prefixSum(r1 - 1, c1 - 1);
            return sum;
        }
    }

    // ==================== RANGE UPDATE + POINT QUERY ====================
    /**
     * Using BIT with difference array technique:
     * To add val to range [l,r]: update(l, +val), update(r+1, -val)
     * Point query = prefix sum at that index.
     *
     * INTERVIEW: Clever use of BIT for range updates!
     */
    static class RangeUpdateBIT {
        BIT bit;

        RangeUpdateBIT(int n) { bit = new BIT(n); }

        void rangeAdd(int l, int r, int val) {
            bit.update(l, val);
            if (r + 1 < bit.n) bit.update(r + 1, -val);
        }

        int pointQuery(int i) { return bit.prefixSum(i); }
    }

    // ==================== COUNT INVERSIONS ====================
    /**
     * Count inversions using BIT. Classic application.
     * Inversion: i < j but arr[i] > arr[j].
     *
     * Process right-to-left. For each element, count how many
     * smaller elements we've seen (= prefix sum up to arr[i]-1).
     *
     * Time: O(N log N)
     */
    public static long countInversions(int[] arr) {
        // Coordinate compression
        int[] sorted = arr.clone();
        Arrays.sort(sorted);
        Map<Integer, Integer> rank = new HashMap<>();
        int r = 0;
        for (int v : sorted) if (!rank.containsKey(v)) rank.put(v, r++);

        BIT bit = new BIT(r);
        long inversions = 0;
        for (int i = arr.length - 1; i >= 0; i--) {
            int rk = rank.get(arr[i]);
            if (rk > 0) inversions += bit.prefixSum(rk - 1);
            bit.update(rk, 1);
        }
        return inversions;
    }

    // ==================== VISUALIZATION ====================
    public static void visualizeBIT(int[] arr) {
        System.out.println("\n  Array: " + Arrays.toString(arr));
        BIT bit = new BIT(arr);

        // Show internal tree array
        System.out.print("  BIT:   [");
        for (int i = 1; i <= arr.length; i++) {
            System.out.print(bit.tree[i]);
            if (i < arr.length) System.out.print(", ");
        }
        System.out.println("]");

        // Show responsible ranges
        System.out.println("  Ranges each BIT node covers:");
        for (int i = 1; i <= arr.length; i++) {
            int lsb = i & (-i);
            System.out.printf("    BIT[%d] = %d  covers indices [%d, %d]%n",
                i, bit.tree[i], i - lsb, i - 1);
        }

        // Show prefix sums
        System.out.print("  Prefix sums: ");
        for (int i = 0; i < arr.length; i++)
            System.out.printf("sum[0..%d]=%d  ", i, bit.prefixSum(i));
        System.out.println();
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Fenwick Tree (Binary Indexed Tree) =====\n");

        // Basic operations
        System.out.println("--- Basic Operations ---");
        int[] arr = {3, 2, -1, 6, 5, 4, -3, 3, 7, 2, 3};
        visualizeBIT(arr);

        BIT bit = new BIT(arr);
        System.out.println("  query(0,4) = " + bit.query(0, 4));
        System.out.println("  query(3,7) = " + bit.query(3, 7));

        bit.update(3, 4); // Add 4 to index 3
        System.out.println("  After adding 4 to index 3:");
        System.out.println("  query(0,4) = " + bit.query(0, 4));

        // Count inversions
        System.out.println("\n--- Count Inversions ---");
        int[] inv1 = {2, 4, 1, 3, 5};
        System.out.println("  " + Arrays.toString(inv1) + " → " + countInversions(inv1) + " inversions");
        int[] inv2 = {5, 4, 3, 2, 1};
        System.out.println("  " + Arrays.toString(inv2) + " → " + countInversions(inv2) + " inversions");
        int[] inv3 = {1, 2, 3, 4, 5};
        System.out.println("  " + Arrays.toString(inv3) + " → " + countInversions(inv3) + " inversions");

        // Range update
        System.out.println("\n--- Range Update + Point Query ---");
        RangeUpdateBIT rbit = new RangeUpdateBIT(6);
        rbit.rangeAdd(1, 3, 5); // Add 5 to [1,3]
        rbit.rangeAdd(2, 5, 3); // Add 3 to [2,5]
        System.out.print("  After rangeAdd(1,3,+5) and rangeAdd(2,5,+3): ");
        for (int i = 0; i < 6; i++) System.out.print(rbit.pointQuery(i) + " ");
        System.out.println();

        // 2D BIT
        System.out.println("\n--- 2D Fenwick Tree ---");
        BIT2D bit2d = new BIT2D(3, 3);
        int[][] mat = {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}};
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                bit2d.update(i, j, mat[i][j]);
        System.out.println("  Matrix: [[1,2,3],[4,5,6],[7,8,9]]");
        System.out.println("  sum(0,0)-(2,2) = " + bit2d.query(0, 0, 2, 2));
        System.out.println("  sum(1,1)-(2,2) = " + bit2d.query(1, 1, 2, 2));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Build & query  2. Count inversions  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Enter array: "); scanner.nextLine();
                    int[] a = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    visualizeBIT(a);
                    BIT b = new BIT(a);
                    System.out.print("  Query L R: "); int l = scanner.nextInt(); int ri = scanner.nextInt();
                    System.out.println("  sum(" + l + "," + ri + ") = " + b.query(l, ri)); break;
                case 2:
                    System.out.print("  Enter array: "); scanner.nextLine();
                    int[] ia = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.println("  Inversions: " + countInversions(ia)); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
