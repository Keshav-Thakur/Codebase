import java.util.*;

/**
 * ============================================================
 * PERMUTATION GENERATOR TOOL — Recursion + Backtracking
 * ============================================================
 *
 * CONCEPT: Generate all permutations of a given set. Fundamental
 * backtracking pattern used in countless interview problems.
 *
 * PERMUTATION COUNT: n! (factorial)
 * n=3 → 6, n=4 → 24, n=5 → 120, n=10 → 3,628,800
 *
 * BACKTRACKING TEMPLATE:
 *   base case: if complete → add to results
 *   for each choice:
 *     make choice
 *     recurse
 *     undo choice (backtrack)
 *
 * VARIATIONS:
 * ┌──────────────────────────┬──────────────────────────────┐
 * │ Permutations (no dups)   │ LeetCode 46, swap-based     │
 * │ Permutations (with dups) │ LeetCode 47, sort + skip    │
 * │ Next permutation         │ LeetCode 31, O(N)           │
 * │ K-th permutation         │ LeetCode 60, factorial math │
 * └──────────────────────────┴──────────────────────────────┘
 * ============================================================
 */
public class PermutationGenerator {

    // ==================== APPROACH 1: USED[] ARRAY ====================
    /**
     * Generate permutations using used[] boolean array.
     *
     * INTERVIEW: Most intuitive approach.
     * Maintain "used" set + current permutation.
     *
     * Time: O(N * N!), Space: O(N) for recursion
     */
    public static List<List<Integer>> permuteWithUsed(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        boolean[] used = new boolean[nums.length];
        backtrackUsed(nums, used, new ArrayList<>(), result);
        return result;
    }

    private static void backtrackUsed(int[] nums, boolean[] used,
                                       List<Integer> current, List<List<Integer>> result) {
        if (current.size() == nums.length) {
            result.add(new ArrayList<>(current)); // Deep copy!
            return;
        }

        for (int i = 0; i < nums.length; i++) {
            if (used[i]) continue; // Skip used elements

            used[i] = true;
            current.add(nums[i]);

            backtrackUsed(nums, used, current, result);

            current.remove(current.size() - 1); // Backtrack
            used[i] = false;
        }
    }

    // ==================== APPROACH 2: SWAP-BASED ====================
    /**
     * Generate permutations by swapping.
     *
     * INTERVIEW: More efficient — no extra data structures.
     * Fix element at position idx by swapping with each element.
     *
     * Time: O(N * N!), Space: O(N) recursion only
     */
    public static List<List<Integer>> permuteSwap(int[] nums) {
        List<List<Integer>> result = new ArrayList<>();
        backtrackSwap(nums, 0, result);
        return result;
    }

    private static void backtrackSwap(int[] nums, int idx, List<List<Integer>> result) {
        if (idx == nums.length) {
            List<Integer> perm = new ArrayList<>();
            for (int n : nums) perm.add(n);
            result.add(perm);
            return;
        }

        for (int i = idx; i < nums.length; i++) {
            swap(nums, idx, i);          // Choose
            backtrackSwap(nums, idx + 1, result);  // Explore
            swap(nums, idx, i);          // Undo (backtrack)
        }
    }

    private static void swap(int[] arr, int i, int j) {
        int tmp = arr[i]; arr[i] = arr[j]; arr[j] = tmp;
    }

    // ==================== PERMUTATIONS WITH DUPLICATES ====================
    /**
     * LeetCode 47: Permutations II — array may contain duplicates.
     *
     * INTERVIEW: Sort first, then skip duplicates.
     * Skip condition: if current == previous AND previous not used,
     * skip (to avoid duplicate branches).
     */
    public static List<List<Integer>> permuteUnique(int[] nums) {
        Arrays.sort(nums); // MUST sort for duplicate detection
        List<List<Integer>> result = new ArrayList<>();
        boolean[] used = new boolean[nums.length];
        backtrackUnique(nums, used, new ArrayList<>(), result);
        return result;
    }

    private static void backtrackUnique(int[] nums, boolean[] used,
                                         List<Integer> current, List<List<Integer>> result) {
        if (current.size() == nums.length) {
            result.add(new ArrayList<>(current));
            return;
        }

        for (int i = 0; i < nums.length; i++) {
            if (used[i]) continue;

            // SKIP DUPLICATES: if same as previous and previous not used
            if (i > 0 && nums[i] == nums[i-1] && !used[i-1]) continue;

            used[i] = true;
            current.add(nums[i]);
            backtrackUnique(nums, used, current, result);
            current.remove(current.size() - 1);
            used[i] = false;
        }
    }

    // ==================== NEXT PERMUTATION ====================
    /**
     * LeetCode 31: Next Permutation — find next lexicographic permutation.
     *
     * INTERVIEW: Three steps:
     * 1. Find largest i where nums[i] < nums[i+1] (rightmost ascent)
     * 2. Find largest j > i where nums[j] > nums[i]
     * 3. Swap nums[i] and nums[j], then reverse suffix after i
     *
     * Time: O(N), Space: O(1)
     */
    public static boolean nextPermutation(int[] nums) {
        int n = nums.length;

        // Step 1: Find rightmost ascent
        int i = n - 2;
        while (i >= 0 && nums[i] >= nums[i + 1]) i--;

        if (i < 0) return false; // Already largest permutation

        // Step 2: Find rightmost element larger than nums[i]
        int j = n - 1;
        while (nums[j] <= nums[i]) j--;

        // Step 3: Swap and reverse suffix
        swap(nums, i, j);
        reverse(nums, i + 1, n - 1);
        return true;
    }

    private static void reverse(int[] nums, int lo, int hi) {
        while (lo < hi) { swap(nums, lo++, hi--); }
    }

    // ==================== STRING PERMUTATIONS ====================
    public static List<String> permuteString(String s) {
        List<String> result = new ArrayList<>();
        char[] chars = s.toCharArray();
        Arrays.sort(chars); // For unique permutations
        boolean[] used = new boolean[chars.length];
        permuteStringHelper(chars, used, new StringBuilder(), result);
        return result;
    }

    private static void permuteStringHelper(char[] chars, boolean[] used,
                                             StringBuilder sb, List<String> result) {
        if (sb.length() == chars.length) {
            result.add(sb.toString());
            return;
        }
        for (int i = 0; i < chars.length; i++) {
            if (used[i]) continue;
            if (i > 0 && chars[i] == chars[i-1] && !used[i-1]) continue;
            used[i] = true;
            sb.append(chars[i]);
            permuteStringHelper(chars, used, sb, result);
            sb.deleteCharAt(sb.length() - 1);
            used[i] = false;
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Permutation Generator (Recursion + Backtracking) =====\n");

        // Basic permutations
        int[] nums = {1, 2, 3};
        System.out.println("--- Permutations of " + Arrays.toString(nums) + " ---");
        List<List<Integer>> perms = permuteWithUsed(nums);
        System.out.printf("  Count: %d (expected: %d! = %d)%n", perms.size(), nums.length, factorial(nums.length));
        perms.forEach(p -> System.out.println("  " + p));

        // Swap-based
        System.out.println("\n--- Swap-based (same result) ---");
        permuteSwap(new int[]{1,2,3}).forEach(p -> System.out.println("  " + p));

        // With duplicates
        System.out.println("\n--- Permutations with duplicates [1,1,2] ---");
        List<List<Integer>> unique = permuteUnique(new int[]{1, 1, 2});
        unique.forEach(p -> System.out.println("  " + p));

        // Next permutation
        System.out.println("\n--- Next Permutation ---");
        int[] seq = {1, 2, 3};
        System.out.print("  ");
        System.out.print(Arrays.toString(seq));
        while (nextPermutation(seq)) {
            System.out.print(" → " + Arrays.toString(seq));
        }
        System.out.println();

        // String permutations
        System.out.println("\n--- String Permutations of 'abc' ---");
        permuteString("abc").forEach(s -> System.out.print("  " + s));
        System.out.println();

        System.out.println("\n--- String Permutations of 'aab' (with dups) ---");
        permuteString("aab").forEach(s -> System.out.print("  " + s));
        System.out.println();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Permute numbers  2. Permute string  3. Next permutation  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Numbers (space-separated): ");
                    int[] input = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    permuteUnique(input).forEach(p -> System.out.println("  " + p)); break;
                case 2:
                    System.out.print("  String: "); String str = scanner.nextLine();
                    List<String> sp = permuteString(str);
                    System.out.printf("  %d permutations:%n", sp.size());
                    sp.forEach(s -> System.out.println("  " + s)); break;
                case 3:
                    System.out.print("  Numbers: ");
                    int[] np = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    if (nextPermutation(np)) System.out.println("  Next: " + Arrays.toString(np));
                    else System.out.println("  Already last permutation!"); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }

    private static int factorial(int n) { return n <= 1 ? 1 : n * factorial(n - 1); }
}
