import java.util.*;

/**
 * ============================================================
 * COMBINATION SUM SOLVER — Backtracking
 * ============================================================
 *
 * CONCEPT: Find all unique combinations of candidates that sum
 * to a target. Classic backtracking family (LeetCode 39/40/216).
 *
 * VARIATIONS:
 * ┌──────────────────────────┬──────────────────────────────┐
 * │ Combination Sum I (39)   │ Unlimited reuse of elements  │
 * │ Combination Sum II (40)  │ Each element used once + dups│
 * │ Combination Sum III (216)│ K numbers from 1-9, sum = N │
 * │ Subsets (78)             │ All subsets (power set)      │
 * │ Subsets II (90)          │ Subsets with duplicates      │
 * └──────────────────────────┴──────────────────────────────┘
 *
 * BACKTRACKING KEY:
 *   - Start from index (avoid duplicates by not going backward)
 *   - Prune when remaining sum < 0 (optimization)
 *   - For "used once": increment index
 *   - For "reuse allowed": keep same index
 * ============================================================
 */
public class CombinationSumSolver {

    // ==================== COMBINATION SUM I (Unlimited reuse) ====================
    /**
     * LeetCode 39: Find combinations that sum to target.
     * Each candidate can be used UNLIMITED times.
     *
     * INTERVIEW: Key insight — allow reuse by NOT incrementing index.
     * Pass 'i' (not i+1) to allow same element again.
     */
    public static List<List<Integer>> combinationSum(int[] candidates, int target) {
        List<List<Integer>> result = new ArrayList<>();
        Arrays.sort(candidates); // Sort for early termination
        backtrack1(candidates, target, 0, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack1(int[] nums, int remain, int start,
                                    List<Integer> current, List<List<Integer>> result) {
        if (remain == 0) {
            result.add(new ArrayList<>(current));
            return;
        }

        for (int i = start; i < nums.length; i++) {
            if (nums[i] > remain) break; // PRUNE: sorted, so all remaining too large

            current.add(nums[i]);
            backtrack1(nums, remain - nums[i], i, current, result); // i, NOT i+1 (allow reuse)
            current.remove(current.size() - 1);
        }
    }

    // ==================== COMBINATION SUM II (Each element once) ====================
    /**
     * LeetCode 40: Each element used at most once, no duplicate combos.
     *
     * INTERVIEW: Two key differences from Sum I:
     * 1. Pass i+1 (use each element once)
     * 2. Skip duplicates: if nums[i] == nums[i-1], skip
     */
    public static List<List<Integer>> combinationSum2(int[] candidates, int target) {
        List<List<Integer>> result = new ArrayList<>();
        Arrays.sort(candidates);
        backtrack2(candidates, target, 0, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack2(int[] nums, int remain, int start,
                                    List<Integer> current, List<List<Integer>> result) {
        if (remain == 0) {
            result.add(new ArrayList<>(current));
            return;
        }

        for (int i = start; i < nums.length; i++) {
            if (nums[i] > remain) break;

            // SKIP DUPLICATES at same level
            if (i > start && nums[i] == nums[i - 1]) continue;

            current.add(nums[i]);
            backtrack2(nums, remain - nums[i], i + 1, current, result); // i+1, not i
            current.remove(current.size() - 1);
        }
    }

    // ==================== COMBINATION SUM III (K numbers 1-9) ====================
    /**
     * LeetCode 216: Find K numbers from 1-9 that sum to N.
     *
     * INTERVIEW: Fixed size K + target sum.
     */
    public static List<List<Integer>> combinationSum3(int k, int n) {
        List<List<Integer>> result = new ArrayList<>();
        backtrack3(k, n, 1, new ArrayList<>(), result);
        return result;
    }

    private static void backtrack3(int k, int remain, int start,
                                    List<Integer> current, List<List<Integer>> result) {
        if (current.size() == k) {
            if (remain == 0) result.add(new ArrayList<>(current));
            return;
        }

        for (int i = start; i <= 9; i++) {
            if (i > remain) break;
            current.add(i);
            backtrack3(k, remain - i, i + 1, current, result);
            current.remove(current.size() - 1);
        }
    }

    // ==================== ALL SUBSETS (Power Set) ====================
    /**
     * LeetCode 78: Generate all subsets (power set).
     *
     * INTERVIEW: At each element, two choices: include or exclude.
     * Result size = 2^N.
     */
    public static List<List<Integer>> subsets(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        subsetsHelper(nums, 0, new ArrayList<>(), result);
        return result;
    }

    private static void subsetsHelper(int[] nums, int start,
                                       List<Integer> current, List<List<Integer>> result) {
        result.add(new ArrayList<>(current)); // Every state is a valid subset

        for (int i = start; i < nums.length; i++) {
            current.add(nums[i]);
            subsetsHelper(nums, i + 1, current, result);
            current.remove(current.size() - 1);
        }
    }

    // ==================== COMBINATIONS (Choose K from N) ====================
    /**
     * LeetCode 77: All combinations of K elements from 1..N.
     * C(N,K) = N! / (K! * (N-K)!)
     */
    public static List<List<Integer>> combine(int n, int k) {
        List<List<Integer>> result = new ArrayList<>();
        combineHelper(n, k, 1, new ArrayList<>(), result);
        return result;
    }

    private static void combineHelper(int n, int k, int start,
                                       List<Integer> current, List<List<Integer>> result) {
        if (current.size() == k) {
            result.add(new ArrayList<>(current));
            return;
        }

        // Pruning: need (k - current.size()) more elements
        for (int i = start; i <= n - (k - current.size()) + 1; i++) {
            current.add(i);
            combineHelper(n, k, i + 1, current, result);
            current.remove(current.size() - 1);
        }
    }

    // ==================== DISPLAY ====================
    private static void printCombinations(String label, List<List<Integer>> combos) {
        System.out.printf("  %s (%d results):%n", label, combos.size());
        for (List<Integer> combo : combos) {
            System.out.println("    " + combo);
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Combination Sum Solver (Backtracking) =====\n");

        // Combination Sum I
        System.out.println("--- Combination Sum I: candidates=[2,3,6,7], target=7 ---");
        printCombinations("Unlimited reuse", combinationSum(new int[]{2,3,6,7}, 7));

        // Combination Sum II
        System.out.println("\n--- Combination Sum II: candidates=[10,1,2,7,6,1,5], target=8 ---");
        printCombinations("Each used once", combinationSum2(new int[]{10,1,2,7,6,1,5}, 8));

        // Combination Sum III
        System.out.println("\n--- Combination Sum III: k=3, n=9 ---");
        printCombinations("3 numbers from 1-9 sum to 9", combinationSum3(3, 9));

        // Subsets
        System.out.println("\n--- All Subsets of [1,2,3] ---");
        printCombinations("Power set", subsets(new int[]{1,2,3}));

        // Combinations C(5,3)
        System.out.println("\n--- C(5,3): Choose 3 from 1..5 ---");
        printCombinations("Combinations", combine(5, 3));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. CombSum (reuse)  2. CombSum (once)  3. CombSum III  4. Subsets  5. C(n,k)  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Candidates: ");
                    int[] c1 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Target: "); int t1 = Integer.parseInt(scanner.nextLine());
                    printCombinations("Result", combinationSum(c1, t1)); break;
                case 2:
                    System.out.print("  Candidates: ");
                    int[] c2 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Target: "); int t2 = Integer.parseInt(scanner.nextLine());
                    printCombinations("Result", combinationSum2(c2, t2)); break;
                case 3:
                    System.out.print("  K: "); int k3 = Integer.parseInt(scanner.nextLine());
                    System.out.print("  N: "); int n3 = Integer.parseInt(scanner.nextLine());
                    printCombinations("Result", combinationSum3(k3, n3)); break;
                case 4:
                    System.out.print("  Elements: ");
                    int[] s4 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    printCombinations("Subsets", subsets(s4)); break;
                case 5:
                    System.out.print("  N: "); int cn = Integer.parseInt(scanner.nextLine());
                    System.out.print("  K: "); int ck = Integer.parseInt(scanner.nextLine());
                    printCombinations("C("+cn+","+ck+")", combine(cn, ck)); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
