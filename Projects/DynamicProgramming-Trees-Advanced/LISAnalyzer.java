import java.util.*;

/**
 * ============================================================
 * LONGEST INCREASING SUBSEQUENCE ANALYZER — DP + Binary Search
 * ============================================================
 *
 * CONCEPT: Find the longest strictly increasing subsequence.
 * One of the most classic DP problems. LeetCode 300.
 *
 * APPROACHES:
 * ┌──────────────────┬──────────┬─────────┬──────────────────────┐
 * │ Method           │ Time     │ Space   │ Notes                │
 * ├──────────────────┼──────────┼─────────┼──────────────────────┤
 * │ Brute Force      │ O(2^N)   │ O(N)    │ Try all subsequences │
 * │ DP               │ O(N²)    │ O(N)    │ dp[i] = LIS ending i │
 * │ DP + Binary Srch │ O(NlogN) │ O(N)    │ Patience sorting     │
 * └──────────────────┴──────────┴─────────┴──────────────────────┘
 *
 * INTERVIEW TIP: The O(N log N) approach uses a "tails" array:
 * tails[i] = smallest tail element of all increasing subseqs
 * of length i+1. Binary search to find insertion point.
 *
 * Example: [10, 9, 2, 5, 3, 7, 101, 18]
 * LIS = [2, 3, 7, 18] or [2, 5, 7, 18] → length 4
 * ============================================================
 */
public class LISAnalyzer {

    // ==================== O(N²) DP APPROACH ====================
    /**
     * dp[i] = length of LIS ending at index i
     * For each j < i: if arr[j] < arr[i], dp[i] = max(dp[i], dp[j] + 1)
     *
     * INTERVIEW: Most commonly expected solution. Easy to extend
     * to reconstruct the actual subsequence.
     *
     * Time: O(N²), Space: O(N)
     */
    public static int lisDP(int[] arr) {
        int n = arr.length;
        if (n == 0) return 0;

        int[] dp = new int[n];
        Arrays.fill(dp, 1); // Each element is a subsequence of length 1

        int maxLen = 1;
        for (int i = 1; i < n; i++) {
            for (int j = 0; j < i; j++) {
                if (arr[j] < arr[i]) {
                    dp[i] = Math.max(dp[i], dp[j] + 1);
                }
            }
            maxLen = Math.max(maxLen, dp[i]);
        }
        return maxLen;
    }

    /**
     * Reconstruct actual LIS using DP approach.
     * Track parent pointers to rebuild path.
     */
    public static List<Integer> lisDPWithPath(int[] arr) {
        int n = arr.length;
        if (n == 0) return new ArrayList<>();

        int[] dp = new int[n];
        int[] parent = new int[n];
        Arrays.fill(dp, 1);
        Arrays.fill(parent, -1);

        int maxLen = 1, maxIdx = 0;
        for (int i = 1; i < n; i++) {
            for (int j = 0; j < i; j++) {
                if (arr[j] < arr[i] && dp[j] + 1 > dp[i]) {
                    dp[i] = dp[j] + 1;
                    parent[i] = j;
                }
            }
            if (dp[i] > maxLen) { maxLen = dp[i]; maxIdx = i; }
        }

        // Reconstruct
        LinkedList<Integer> result = new LinkedList<>();
        for (int i = maxIdx; i != -1; i = parent[i]) {
            result.addFirst(arr[i]);
        }
        return result;
    }

    // ==================== O(N log N) PATIENCE SORTING ====================
    /**
     * tails[i] = smallest tail element for IS of length i+1.
     * For each element, binary search in tails:
     *   - If larger than all tails → extend
     *   - Otherwise → replace the first tail >= element
     *
     * INTERVIEW: This is the optimal solution. The tails array
     * is always sorted, enabling binary search.
     *
     * NOTE: tails array does NOT contain the actual LIS!
     * It's used only for computing the length.
     *
     * Time: O(N log N), Space: O(N)
     */
    public static int lisBinarySearch(int[] arr) {
        List<Integer> tails = new ArrayList<>();

        for (int num : arr) {
            int pos = Collections.binarySearch(tails, num);
            if (pos < 0) pos = -(pos + 1);

            if (pos == tails.size()) {
                tails.add(num);
            } else {
                tails.set(pos, num);
            }
        }
        return tails.size();
    }

    /**
     * O(N log N) with path reconstruction.
     * Uses an auxiliary array to track predecessors.
     */
    public static List<Integer> lisBinarySearchWithPath(int[] arr) {
        int n = arr.length;
        if (n == 0) return new ArrayList<>();

        int[] tails = new int[n];   // tails[i] = index of smallest tail for length i+1
        int[] parent = new int[n];
        Arrays.fill(parent, -1);
        int length = 0;

        for (int i = 0; i < n; i++) {
            int lo = 0, hi = length;
            while (lo < hi) {
                int mid = lo + (hi - lo) / 2;
                if (arr[tails[mid]] < arr[i]) lo = mid + 1;
                else hi = mid;
            }

            tails[lo] = i;
            if (lo > 0) parent[i] = tails[lo - 1];
            if (lo == length) length++;
        }

        LinkedList<Integer> result = new LinkedList<>();
        for (int i = tails[length - 1]; i != -1; i = parent[i])
            result.addFirst(arr[i]);
        return result;
    }

    // ==================== LONGEST NON-DECREASING SUBSEQUENCE ====================
    /**
     * Variation: allow equal elements (non-decreasing).
     * Change binary search to find first element STRICTLY greater.
     */
    public static int longestNonDecreasing(int[] arr) {
        List<Integer> tails = new ArrayList<>();
        for (int num : arr) {
            int lo = 0, hi = tails.size();
            while (lo < hi) {
                int mid = lo + (hi - lo) / 2;
                if (tails.get(mid) <= num) lo = mid + 1;
                else hi = mid;
            }
            if (lo == tails.size()) tails.add(num);
            else tails.set(lo, num);
        }
        return tails.size();
    }

    // ==================== NUMBER OF LIS ====================
    /**
     * LeetCode 673: Count the number of LIS.
     *
     * dp[i] = length of LIS ending at i
     * cnt[i] = number of LIS ending at i
     *
     * Time: O(N²), Space: O(N)
     */
    public static int countLIS(int[] arr) {
        int n = arr.length;
        int[] dp = new int[n], cnt = new int[n];
        Arrays.fill(dp, 1);
        Arrays.fill(cnt, 1);

        int maxLen = 1;
        for (int i = 1; i < n; i++) {
            for (int j = 0; j < i; j++) {
                if (arr[j] < arr[i]) {
                    if (dp[j] + 1 > dp[i]) {
                        dp[i] = dp[j] + 1;
                        cnt[i] = cnt[j];
                    } else if (dp[j] + 1 == dp[i]) {
                        cnt[i] += cnt[j];
                    }
                }
            }
            maxLen = Math.max(maxLen, dp[i]);
        }

        int total = 0;
        for (int i = 0; i < n; i++)
            if (dp[i] == maxLen) total += cnt[i];
        return total;
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(int[] arr) {
        System.out.println("\n  Input: " + Arrays.toString(arr));

        List<Integer> lisDP = lisDPWithPath(arr);
        List<Integer> lisBin = lisBinarySearchWithPath(arr);
        int count = countLIS(arr);

        System.out.println("  LIS (DP):      " + lisDP + " (length " + lisDP.size() + ")");
        System.out.println("  LIS (BinSrch): " + lisBin + " (length " + lisBin.size() + ")");
        System.out.println("  Count of LIS:  " + count);

        // Visual: show which elements are in LIS
        Set<Integer> lisSet = new HashSet<>();
        for (int i = 0, li = 0; i < arr.length && li < lisDP.size(); i++) {
            if (arr[i] == lisDP.get(li)) { lisSet.add(i); li++; }
        }
        System.out.print("  Visual:        ");
        for (int i = 0; i < arr.length; i++) {
            System.out.printf(lisSet.contains(i) ? "[%d]" : " %d ", arr[i]);
        }
        System.out.println("  ([] = in LIS)");
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== LIS Analyzer (DP + Binary Search) =====\n");

        // Classic examples
        System.out.println("--- Classic Examples ---");
        visualize(new int[]{10, 9, 2, 5, 3, 7, 101, 18});
        visualize(new int[]{0, 1, 0, 3, 2, 3});
        visualize(new int[]{7, 7, 7, 7, 7});

        // Non-decreasing
        System.out.println("\n--- Non-Decreasing Subsequence ---");
        int[] nd = {3, 1, 2, 2, 3, 1, 4};
        System.out.println("  Input: " + Arrays.toString(nd));
        System.out.println("  Longest non-decreasing: " + longestNonDecreasing(nd));

        // Performance comparison
        System.out.println("\n--- Performance (N=5000) ---");
        int[] big = new int[5000];
        Random rand = new Random(42);
        for (int i = 0; i < big.length; i++) big[i] = rand.nextInt(10000);

        long t1 = System.nanoTime();
        int r1 = lisDP(big);
        long dpTime = System.nanoTime() - t1;

        long t2 = System.nanoTime();
        int r2 = lisBinarySearch(big);
        long bsTime = System.nanoTime() - t2;

        System.out.printf("  DP O(N²):       LIS=%d, Time=%.2fms%n", r1, dpTime / 1e6);
        System.out.printf("  BinSrch O(NlogN): LIS=%d, Time=%.2fms%n", r2, bsTime / 1e6);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. LIS analysis  2. Count LIS  3. Non-decreasing  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Enter numbers (space-separated): ");
                    scanner.nextLine();
                    int[] a = Arrays.stream(scanner.nextLine().split("\\s+"))
                                    .mapToInt(Integer::parseInt).toArray();
                    visualize(a); break;
                case 2:
                    System.out.print("  Enter numbers: ");
                    scanner.nextLine();
                    int[] b = Arrays.stream(scanner.nextLine().split("\\s+"))
                                    .mapToInt(Integer::parseInt).toArray();
                    System.out.println("  Count: " + countLIS(b)); break;
                case 3:
                    System.out.print("  Enter numbers: ");
                    scanner.nextLine();
                    int[] d = Arrays.stream(scanner.nextLine().split("\\s+"))
                                    .mapToInt(Integer::parseInt).toArray();
                    System.out.println("  Longest non-decreasing: " + longestNonDecreasing(d)); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
