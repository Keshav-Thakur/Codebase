/*
 * PROBLEM: Task Scheduler (LeetCode #621) — Medium
 * Given a char array tasks (each char = task type) and an integer n (cooldown),
 * return the minimum number of intervals the CPU needs to finish all tasks.
 * The CPU can be idle during cooldown periods.
 *
 * BRUTE FORCE: Simulate each time unit — pick the most frequent available task,
 * track cooldowns with a map. O(totalTime * 26) time.
 *
 * OPTIMAL APPROACH — Max-Heap + Cooldown Queue:
 *   1. Count frequency of each task.
 *   2. Push all frequencies into a max-heap.
 *   3. Each time unit: pop from heap, decrement, push to cooldown queue with
 *      the time it becomes available again (currentTime + n + 1).
 *   4. When a task in the queue reaches its available time, push it back to heap.
 *   5. Continue until both heap and queue are empty.
 *   Time: O(N * log 26) ≈ O(N), Space: O(26) ≈ O(1)
 *
 * MATH APPROACH (Formula):
 *   - maxFreq = highest frequency, maxCount = how many tasks have maxFreq.
 *   - idleSlots = (maxFreq - 1) * (n + 1) + maxCount
 *   - Answer = max(tasks.length, idleSlots)
 *   Time: O(N), Space: O(1)
 *
 * DRY RUN (Heap approach):
 *   tasks = [A,A,A,B,B,B], n = 2
 *   freqs: A=3, B=3 → maxHeap: [3, 3]
 *   t=0: pop 3→2, schedule A, queue: [(2, t=3)], heap: [3]
 *   t=1: pop 3→2, schedule B, queue: [(2,3),(2,4)], heap: []
 *   t=2: heap empty, queue not ready → IDLE
 *   t=3: queue releases 2 → heap: [2,2] → pop 2→1, schedule A
 *   t=4: queue releases 2 → pop 2→1, schedule B
 *   t=5: IDLE
 *   t=6: pop 1→0, schedule A
 *   t=7: pop 1→0, schedule B
 *   Total = 8 ✓  (A B _ A B _ A B)
 *
 * EDGE CASES:
 *   - n = 0 → no cooldown, answer = tasks.length
 *   - All tasks are the same → lots of idle time
 *   - All tasks are unique → no idle time, answer = tasks.length
 *
 * INTERVIEW TIPS:
 *   - Explain the greedy idea: always schedule the most frequent task first.
 *   - Mention the math formula as a follow-up for O(N) with O(1) space.
 *   - Clarify: 26 possible task types means heap operations are O(log 26) = O(1).
 */

import java.util.*;

public class TaskScheduler {

    // ======================== APPROACH 1: Max-Heap + Queue ========================
    public static int leastInterval(char[] tasks, int n) {
        int[] freq = new int[26];
        for (char task : tasks) {
            freq[task - 'A']++;
        }

        // WHY: Max-heap to always pick the task with highest remaining frequency
        PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Collections.reverseOrder());
        for (int f : freq) {
            if (f > 0) maxHeap.offer(f);
        }

        // WHY: Queue stores [remainingCount, timeAvailable] for tasks in cooldown
        Queue<int[]> cooldownQueue = new LinkedList<>();
        int time = 0;

        while (!maxHeap.isEmpty() || !cooldownQueue.isEmpty()) {
            time++;

            if (!maxHeap.isEmpty()) {
                int count = maxHeap.poll() - 1;
                // WHY: Only re-queue if task has remaining executions
                if (count > 0) {
                    // INTERVIEW TIP: Task available again at time + n (n intervals of cooldown)
                    cooldownQueue.offer(new int[]{count, time + n});
                }
            }

            // WHY: Check if the front of queue is ready — it was added earliest
            if (!cooldownQueue.isEmpty() && cooldownQueue.peek()[1] == time) {
                maxHeap.offer(cooldownQueue.poll()[0]);
            }
        }

        return time;
    }

    // ======================== APPROACH 2: Math Formula ========================
    public static int leastIntervalMath(char[] tasks, int n) {
        int[] freq = new int[26];
        for (char task : tasks) {
            freq[task - 'A']++;
        }

        // WHY: The most frequent task dictates the minimum frame structure
        int maxFreq = 0;
        for (int f : freq) maxFreq = Math.max(maxFreq, f);

        // WHY: Count how many tasks share the max frequency — they fill the last chunk
        int maxCount = 0;
        for (int f : freq) {
            if (f == maxFreq) maxCount++;
        }

        // INTERVIEW TIP: (maxFreq-1) chunks of size (n+1), plus maxCount for the last partial chunk
        int formulaResult = (maxFreq - 1) * (n + 1) + maxCount;

        // WHY: Answer is at least tasks.length (when no idle needed)
        return Math.max(tasks.length, formulaResult);
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case with cooldown
        char[] t1 = {'A','A','A','B','B','B'};
        System.out.println("Heap — [A,A,A,B,B,B] n=2: " + leastInterval(t1, 2));          // 8
        System.out.println("Math — [A,A,A,B,B,B] n=2: " + leastIntervalMath(t1, 2));      // 8

        // Test 2: No cooldown
        char[] t2 = {'A','A','A','B','B','B'};
        System.out.println("Heap — n=0: " + leastInterval(t2, 0));                         // 6
        System.out.println("Math — n=0: " + leastIntervalMath(t2, 0));                     // 6

        // Test 3: All same tasks
        char[] t3 = {'A','A','A','A'};
        System.out.println("Heap — [A,A,A,A] n=3: " + leastInterval(t3, 3));              // 13
        System.out.println("Math — [A,A,A,A] n=3: " + leastIntervalMath(t3, 3));          // 13

        // Test 4: All unique tasks
        char[] t4 = {'A','B','C','D','E','F'};
        System.out.println("Heap — all unique n=2: " + leastInterval(t4, 2));              // 6
        System.out.println("Math — all unique n=2: " + leastIntervalMath(t4, 2));          // 6

        // Test 5: Single task
        char[] t5 = {'A'};
        System.out.println("Heap — single task n=5: " + leastInterval(t5, 5));             // 1
        System.out.println("Math — single task n=5: " + leastIntervalMath(t5, 5));         // 1

        // Test 6: Mixed frequencies
        char[] t6 = {'A','A','A','B','B','C'};
        System.out.println("Heap — mixed n=2: " + leastInterval(t6, 2));                   // 7
        System.out.println("Math — mixed n=2: " + leastIntervalMath(t6, 2));               // 7
    }
}
