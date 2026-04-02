/*
 * PROBLEM: Gas Station (LeetCode #134) — Medium
 * There are N gas stations in a circle. gas[i] = fuel at station i,
 * cost[i] = fuel needed to travel from station i to i+1.
 * Return the starting station index if you can travel around the circuit once clockwise.
 * If no solution, return -1. Guaranteed at most one unique solution.
 *
 * BRUTE FORCE:
 *   Try each station as a starting point. Simulate the trip: maintain a tank,
 *   add gas[i], subtract cost[i]. If tank < 0 at any point, this start fails.
 *   Time: O(N²) — try N starts × N stations each
 *   Space: O(1)
 *
 * OPTIMAL APPROACH — Greedy (Total + Running Surplus):
 *   Two key observations:
 *
 *   1. IF total gas >= total cost → a valid starting station MUST exist.
 *      (Proof: the surplus has to be non-negative somewhere on the circle.)
 *
 *   2. IF running surplus drops below 0 at station i, then NONE of the stations
 *      from the current start to i can be the answer → reset start to i+1.
 *      (Proof: if start..k has surplus >= 0 but start..i < 0, then k+1..i < 0
 *       for any k in [start, i]. So no station in [start, i] works.)
 *
 *   Algorithm:
 *     totalSurplus = 0, currentSurplus = 0, start = 0
 *     for i = 0 to N-1:
 *       diff = gas[i] - cost[i]
 *       totalSurplus += diff
 *       currentSurplus += diff
 *       if currentSurplus < 0:
 *         start = i + 1       ← reset: this start and all before it fail
 *         currentSurplus = 0  ← reset running surplus
 *     return totalSurplus >= 0 ? start : -1
 *
 *   Time: O(N) — single pass
 *   Space: O(1) — three variables
 *
 * DRY RUN:
 *   gas  = [1, 2, 3, 4, 5]
 *   cost = [3, 4, 5, 1, 2]
 *   diff = [-2,-2,-2, 3, 3]   totalSurplus = 0 → solution exists
 *
 *   i=0: current = -2 < 0 → start=1, current=0
 *   i=1: current = -2 < 0 → start=2, current=0
 *   i=2: current = -2 < 0 → start=3, current=0
 *   i=3: current = 3 >= 0 ✓
 *   i=4: current = 6 >= 0 ✓
 *
 *   totalSurplus = 0 >= 0 → return start = 3 ✓
 *
 *   Verify: start at 3 → tank: 0+4-1=3, 3+5-2=6, 6+1-3=4, 4+2-4=2, 2+3-5=0 ✓
 *
 * EDGE CASES:
 *   - Total gas < total cost → -1 (impossible to complete circuit)
 *   - Single station, gas[0] >= cost[0] → return 0
 *   - Single station, gas[0] < cost[0] → return -1
 *   - All stations have gas[i] == cost[i] → return 0 (exact break-even everywhere)
 *   - Answer is the last station → algorithm handles it (start = N-1)
 *
 * INTERVIEW TIPS:
 *   - Explain both observations separately — total check + reset logic.
 *   - The "reset" insight is the hard part. Walk through why [start..i] all fail.
 *   - Uniqueness guarantee simplifies things — no need to check multiple candidates.
 *   - This is a classic "greedy with proof" problem — interviewers want the WHY.
 */

public class GasStation {

    public static int canCompleteCircuit(int[] gas, int[] cost) {
        int totalSurplus = 0;    // WHY: tracks if a solution exists at all
        int currentSurplus = 0;  // WHY: tracks running surplus from current start
        int start = 0;           // WHY: candidate starting station

        for (int i = 0; i < gas.length; i++) {
            int diff = gas[i] - cost[i];
            totalSurplus += diff;
            currentSurplus += diff;

            // WHY: if surplus drops below 0, stations [start..i] all fail
            // because any sub-range ending at i has negative net fuel
            if (currentSurplus < 0) {
                // INTERVIEW TIP: reset to i+1, not i — station i itself fails
                start = i + 1;
                currentSurplus = 0;
            }
        }

        // WHY: totalSurplus >= 0 guarantees a valid start exists
        // and our greedy 'start' is the only candidate left
        return totalSurplus >= 0 ? start : -1;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case — start at index 3
        int[] gas1 = {1, 2, 3, 4, 5};
        int[] cost1 = {3, 4, 5, 1, 2};
        System.out.println("gas=[1,2,3,4,5] cost=[3,4,5,1,2]: "
                + canCompleteCircuit(gas1, cost1));  // 3

        // Test 2: Impossible — total gas < total cost
        int[] gas2 = {2, 3, 4};
        int[] cost2 = {3, 4, 3};
        System.out.println("gas=[2,3,4] cost=[3,4,3]: "
                + canCompleteCircuit(gas2, cost2));  // -1

        // Test 3: Single station, enough gas
        int[] gas3 = {5};
        int[] cost3 = {3};
        System.out.println("gas=[5] cost=[3]: "
                + canCompleteCircuit(gas3, cost3));  // 0

        // Test 4: Single station, not enough gas
        int[] gas4 = {1};
        int[] cost4 = {5};
        System.out.println("gas=[1] cost=[5]: "
                + canCompleteCircuit(gas4, cost4));  // -1

        // Test 5: All equal — start at 0
        int[] gas5 = {3, 3, 3};
        int[] cost5 = {3, 3, 3};
        System.out.println("gas=[3,3,3] cost=[3,3,3]: "
                + canCompleteCircuit(gas5, cost5));  // 0

        // Test 6: Start at last index
        int[] gas6 = {1, 2, 3, 4, 5};
        int[] cost6 = {2, 3, 4, 5, 1};
        System.out.println("gas=[1,2,3,4,5] cost=[2,3,4,5,1]: "
                + canCompleteCircuit(gas6, cost6));  // 4

        // Test 7: Start at index 0
        int[] gas7 = {5, 1, 2, 3, 4};
        int[] cost7 = {4, 4, 1, 5, 1};
        System.out.println("gas=[5,1,2,3,4] cost=[4,4,1,5,1]: "
                + canCompleteCircuit(gas7, cost7));  // 4
    }
}
