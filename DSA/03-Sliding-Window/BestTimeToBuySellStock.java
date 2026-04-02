/**
 * ============================================================
 * BEST TIME TO BUY AND SELL STOCK (LeetCode #121) — Easy
 * ============================================================
 *
 * PROBLEM:
 *   Given an array prices[] where prices[i] is the stock price on day i,
 *   find the maximum profit from ONE buy-sell transaction.
 *   You must buy before you sell. If no profit possible, return 0.
 *
 * BRUTE FORCE:
 *   Try every pair (i, j) where i < j.
 *   Compute prices[j] - prices[i] for all pairs, track the max.
 *   Time: O(N²) | Space: O(1)
 *
 * OPTIMAL APPROACH (Sliding Window / One-Pass):
 *   1. Track the minimum price seen so far (this is our "buy" day).
 *   2. At each day, compute profit = currentPrice - minPrice.
 *   3. Update maxProfit if this profit is higher.
 *   4. Update minPrice if currentPrice is lower.
 *
 *   WHY this works: If we always buy at the cheapest price so far,
 *   we maximize the potential profit at every future selling point.
 *
 * DRY RUN:  prices = [7, 1, 5, 3, 6, 4]
 *   Day 0: price=7, minPrice=7, profit=0,  maxProfit=0
 *   Day 1: price=1, minPrice=1, profit=0,  maxProfit=0
 *   Day 2: price=5, minPrice=1, profit=4,  maxProfit=4
 *   Day 3: price=3, minPrice=1, profit=2,  maxProfit=4
 *   Day 4: price=6, minPrice=1, profit=5,  maxProfit=5 ✓
 *   Day 5: price=4, minPrice=1, profit=3,  maxProfit=5
 *   Answer: 5
 *
 * EDGE CASES:
 *   - Prices always decreasing → return 0
 *   - Array of length 1 → return 0
 *   - All prices equal → return 0
 *   - Minimum at last element → profit is 0 from that element
 *
 * INTERVIEW TIPS:
 *   - Interviewer expects O(N) time, O(1) space immediately for Easy.
 *   - Mention this is a "track running minimum" pattern.
 *   - Follow-up: What if you can do multiple transactions? (LC #122 — Greedy)
 *   - Follow-up: What if at most k transactions? (LC #188 — DP)
 *   - Variation: Can also think of it as Kadane's algorithm on price differences.
 *
 * ============================================================
 */

public class BestTimeToBuySellStock {

    /**
     * BRUTE FORCE: Check all (buy, sell) pairs.
     * Time: O(N²) | Space: O(1)
     */
    public static int maxProfitBrute(int[] prices) {
        int maxProfit = 0;

        for (int i = 0; i < prices.length; i++) {
            for (int j = i + 1; j < prices.length; j++) {
                // WHY: i is buy day, j is sell day — j must come after i
                int profit = prices[j] - prices[i];
                maxProfit = Math.max(maxProfit, profit);
            }
        }

        return maxProfit;
    }

    /**
     * OPTIMAL: Track min price seen so far, compute profit at each step.
     * Time: O(N) | Space: O(1)
     */
    public static int maxProfit(int[] prices) {
        // WHY: Start with highest possible min so any price will be lower
        int minPrice = Integer.MAX_VALUE;
        int maxProfit = 0;

        for (int price : prices) {
            if (price < minPrice) {
                // WHY: Found a cheaper buy point — all future sells benefit from this
                minPrice = price;
            } else {
                // WHY: Check if selling today gives better profit than our best so far
                maxProfit = Math.max(maxProfit, price - minPrice);
            }
        }

        // INTERVIEW TIP: If no profit is possible, maxProfit stays 0 (we never go negative)
        return maxProfit;
    }

    /**
     * ALTERNATIVE: Kadane's approach on daily price changes.
     * Treat it as max subarray sum on the differences array.
     */
    public static int maxProfitKadane(int[] prices) {
        int maxProfit = 0;
        int currentProfit = 0;

        for (int i = 1; i < prices.length; i++) {
            // WHY: price change today = prices[i] - prices[i-1]
            // If running sum goes negative, reset (equivalent to buying today)
            currentProfit += prices[i] - prices[i - 1];
            if (currentProfit < 0) {
                currentProfit = 0;
            }
            maxProfit = Math.max(maxProfit, currentProfit);
        }

        return maxProfit;
    }

    public static void main(String[] args) {
        // Test 1: Normal case
        int[] prices1 = {7, 1, 5, 3, 6, 4};
        System.out.println("Test 1: " + maxProfit(prices1));       // Expected: 5
        System.out.println("Brute:  " + maxProfitBrute(prices1));  // Expected: 5

        // Test 2: Decreasing prices — no profit
        int[] prices2 = {7, 6, 4, 3, 1};
        System.out.println("Test 2: " + maxProfit(prices2));       // Expected: 0

        // Test 3: Single element
        int[] prices3 = {5};
        System.out.println("Test 3: " + maxProfit(prices3));       // Expected: 0

        // Test 4: Min at beginning, max at end
        int[] prices4 = {1, 2, 3, 4, 5};
        System.out.println("Test 4: " + maxProfit(prices4));       // Expected: 4

        // Test 5: All same prices
        int[] prices5 = {3, 3, 3, 3};
        System.out.println("Test 5: " + maxProfit(prices5));       // Expected: 0

        // Verify Kadane approach
        System.out.println("Kadane: " + maxProfitKadane(prices1)); // Expected: 5
    }
}
