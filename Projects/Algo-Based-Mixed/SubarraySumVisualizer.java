import java.util.*;

/**
 * ============================================================
 * SUBARRAY SUM VISUALIZER — Prefix Sum + HashMap
 * ============================================================
 *
 * CONCEPT: Find subarrays with a given sum using prefix sum
 * technique. Classic LeetCode 560: Subarray Sum Equals K.
 *
 * KEY INSIGHT (Prefix Sum):
 *   prefixSum[i] = arr[0] + arr[1] + ... + arr[i-1]
 *   sum(arr[i..j]) = prefixSum[j+1] - prefixSum[i]
 *
 *   If prefixSum[j] - prefixSum[i] == K, then subarray [i, j) sums to K.
 *   So for each j, we need: prefixSum[j] - K existed before?
 *   → HashMap stores prefix sum frequencies!
 *
 * BRUTE FORCE vs OPTIMAL:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Brute force (2 loops)│ O(N²) — check all subarrays     │
 * │ Prefix Sum + HashMap │ O(N) — single pass!              │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * INTERVIEW VARIATIONS:
 * - Subarray sum equals K (count)
 * - Subarray sum equals K (find all)
 * - Subarray with sum divisible by K
 * - Maximum subarray sum (Kadane's)
 * - Minimum size subarray with sum ≥ K
 * ============================================================
 */
public class SubarraySumVisualizer {

    // ==================== COUNT SUBARRAYS WITH SUM K ====================
    /**
     * Count subarrays with sum exactly K.
     *
     * INTERVIEW CORE: prefix sum + HashMap in ONE pass.
     * Map: prefixSum → count of times this prefix sum occurred.
     *
     * For each index j with prefixSum[j]:
     *   If (prefixSum[j] - K) exists in map → found subarrays!
     *
     * Time: O(N), Space: O(N)
     */
    public static int countSubarraySumK(int[] nums, int k) {
        Map<Integer, Integer> prefixCount = new HashMap<>();
        prefixCount.put(0, 1); // Empty prefix sum = 0 (handles subarrays from index 0)

        int prefixSum = 0, count = 0;

        for (int num : nums) {
            prefixSum += num;

            // If (prefixSum - K) seen before → those many subarrays end here with sum K
            count += prefixCount.getOrDefault(prefixSum - k, 0);

            // Record this prefix sum
            prefixCount.merge(prefixSum, 1, Integer::sum);
        }
        return count;
    }

    // ==================== FIND ALL SUBARRAYS WITH SUM K ====================
    /**
     * Return all subarrays with sum K (not just count).
     * Stores prefix sum → list of indices for backtracking.
     *
     * Time: O(N * count), Space: O(N)
     */
    public static List<int[]> findSubarraysSumK(int[] nums, int k) {
        Map<Integer, List<Integer>> prefixIndices = new HashMap<>();
        prefixIndices.put(0, new ArrayList<>(Arrays.asList(-1))); // prefix sum 0 at virtual index -1

        int prefixSum = 0;
        List<int[]> results = new ArrayList<>();

        for (int j = 0; j < nums.length; j++) {
            prefixSum += nums[j];

            // Check if (prefixSum - K) was seen before
            int target = prefixSum - k;
            if (prefixIndices.containsKey(target)) {
                for (int i : prefixIndices.get(target)) {
                    results.add(new int[]{i + 1, j}); // subarray [i+1, j]
                }
            }

            prefixIndices.computeIfAbsent(prefixSum, x -> new ArrayList<>()).add(j);
        }
        return results;
    }

    // ==================== VISUALIZE PREFIX SUMS ====================
    /**
     * Print array with prefix sums and highlight matching subarrays.
     */
    public static void visualize(int[] nums, int k) {
        System.out.println("\n  Array:      " + Arrays.toString(nums));
        System.out.print("  Prefix Sum: [");
        int ps = 0;
        for (int i = 0; i < nums.length; i++) {
            ps += nums[i];
            System.out.print(ps + (i < nums.length - 1 ? ", " : ""));
        }
        System.out.println("]");
        System.out.println("  Target sum: " + k);

        List<int[]> subarrays = findSubarraysSumK(nums, k);
        System.out.printf("  Found %d subarrays:%n", subarrays.size());

        for (int[] range : subarrays) {
            int sum = 0;
            StringBuilder sb = new StringBuilder("    [");
            for (int i = range[0]; i <= range[1]; i++) {
                sum += nums[i];
                sb.append(nums[i]);
                if (i < range[1]) sb.append(" + ");
            }
            sb.append(String.format("] = %d  (indices %d to %d)", sum, range[0], range[1]));
            System.out.println(sb);
        }

        // Visual bar
        System.out.print("\n  Index: ");
        for (int i = 0; i < nums.length; i++) System.out.printf("%3d", i);
        System.out.print("\n  Value: ");
        for (int num : nums) System.out.printf("%3d", num);
        System.out.println();

        for (int[] range : subarrays) {
            System.out.print("         ");
            for (int i = 0; i < nums.length; i++) {
                if (i >= range[0] && i <= range[1]) System.out.print("  ■");
                else System.out.print("  ·");
            }
            System.out.printf("  sum=%d%n", k);
        }
    }

    // ==================== MAXIMUM SUBARRAY SUM (Kadane's) ====================
    /**
     * Kadane's Algorithm — Maximum subarray sum.
     *
     * INTERVIEW CLASSIC (LeetCode 53):
     * Track current sum. If current sum < 0, reset to 0.
     * Keep track of maximum seen so far.
     *
     * Time: O(N), Space: O(1)
     */
    public static int[] kadanesAlgorithm(int[] nums) {
        int maxSum = Integer.MIN_VALUE, currentSum = 0;
        int start = 0, end = 0, tempStart = 0;

        for (int i = 0; i < nums.length; i++) {
            currentSum += nums[i];
            if (currentSum > maxSum) {
                maxSum = currentSum;
                start = tempStart; end = i;
            }
            if (currentSum < 0) {
                currentSum = 0;
                tempStart = i + 1;
            }
        }
        return new int[]{maxSum, start, end};
    }

    // ==================== SUBARRAY SUM DIVISIBLE BY K ====================
    /**
     * Count subarrays with sum divisible by K (LeetCode 974).
     *
     * INTERVIEW: Use modular arithmetic with prefix sums.
     * If prefixSum[j] % K == prefixSum[i] % K → sum(i+1, j) divisible by K.
     *
     * Time: O(N), Space: O(K)
     */
    public static int countDivisibleByK(int[] nums, int k) {
        Map<Integer, Integer> modCount = new HashMap<>();
        modCount.put(0, 1);

        int prefixSum = 0, count = 0;
        for (int num : nums) {
            prefixSum += num;
            int mod = ((prefixSum % k) + k) % k; // Handle negatives
            count += modCount.getOrDefault(mod, 0);
            modCount.merge(mod, 1, Integer::sum);
        }
        return count;
    }

    // ==================== MINIMUM SIZE SUBARRAY WITH SUM >= K ====================
    /**
     * Smallest subarray with sum >= target (LeetCode 209).
     * Sliding window approach (works for positive numbers).
     *
     * Time: O(N), Space: O(1)
     */
    public static int minSizeSubarraySum(int[] nums, int target) {
        int left = 0, sum = 0, minLen = Integer.MAX_VALUE;

        for (int right = 0; right < nums.length; right++) {
            sum += nums[right];
            while (sum >= target) {
                minLen = Math.min(minLen, right - left + 1);
                sum -= nums[left++]; // Shrink from left
            }
        }
        return minLen == Integer.MAX_VALUE ? -1 : minLen;
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Subarray Sum Visualizer (Prefix Sum + HashMap) =====\n");

        // Demo 1: Count and find subarrays with sum K
        int[] arr1 = {1, 2, 3, -2, 5, -1, 2, 1};
        int k1 = 5;
        System.out.println("--- Subarrays with sum = " + k1 + " ---");
        System.out.println("  Count: " + countSubarraySumK(arr1, k1));
        visualize(arr1, k1);

        // Demo 2: Array with negatives
        int[] arr2 = {3, 4, -7, 1, 3, 3, 1, -4};
        int k2 = 7;
        System.out.println("\n--- Subarrays with sum = " + k2 + " ---");
        System.out.println("  Count: " + countSubarraySumK(arr2, k2));
        visualize(arr2, k2);

        // Demo 3: Kadane's
        int[] arr3 = {-2, 1, -3, 4, -1, 2, 1, -5, 4};
        System.out.println("\n--- Kadane's Maximum Subarray ---");
        System.out.println("  Array: " + Arrays.toString(arr3));
        int[] kadane = kadanesAlgorithm(arr3);
        System.out.printf("  Max sum: %d (indices %d to %d)%n", kadane[0], kadane[1], kadane[2]);
        System.out.print("  Subarray: [");
        for (int i = kadane[1]; i <= kadane[2]; i++)
            System.out.print(arr3[i] + (i < kadane[2] ? ", " : ""));
        System.out.println("]");

        // Demo 4: Divisible by K
        int[] arr4 = {4, 5, 0, -2, -3, 1};
        System.out.println("\n--- Subarrays divisible by 5 ---");
        System.out.println("  Array: " + Arrays.toString(arr4));
        System.out.println("  Count: " + countDivisibleByK(arr4, 5));

        // Demo 5: Min size subarray
        int[] arr5 = {2, 3, 1, 2, 4, 3};
        System.out.println("\n--- Min size subarray with sum >= 7 ---");
        System.out.println("  Array: " + Arrays.toString(arr5));
        System.out.println("  Min length: " + minSizeSubarraySum(arr5, 7));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Find subarrays with sum=K  2. Kadane's max  3. Divisible by K  4. Min size sum>=K  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Array (space-separated): ");
                    int[] a1 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Target sum: "); int t1 = Integer.parseInt(scanner.nextLine());
                    visualize(a1, t1); break;
                case 2:
                    System.out.print("  Array: ");
                    int[] a2 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    int[] kr = kadanesAlgorithm(a2);
                    System.out.printf("  Max sum: %d (%d to %d)%n", kr[0], kr[1], kr[2]); break;
                case 3:
                    System.out.print("  Array: ");
                    int[] a3 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  K: "); int dk = Integer.parseInt(scanner.nextLine());
                    System.out.println("  Count: " + countDivisibleByK(a3, dk)); break;
                case 4:
                    System.out.print("  Array: ");
                    int[] a4 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Target: "); int t4 = Integer.parseInt(scanner.nextLine());
                    System.out.println("  Min length: " + minSizeSubarraySum(a4, t4)); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
