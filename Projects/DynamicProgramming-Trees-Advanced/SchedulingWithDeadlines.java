import java.util.*;

/**
 * ============================================================
 * SCHEDULING WITH DEADLINES — Greedy + Heap
 * ============================================================
 *
 * CONCEPT: Schedule jobs with deadlines and profits to
 * maximize total profit. Classic greedy scheduling problem.
 *
 * VARIANTS:
 * ┌───────────────────────────┬──────────────────────────────────┐
 * │ Problem                   │ Approach                         │
 * ├───────────────────────────┼──────────────────────────────────┤
 * │ Job Sequencing           │ Sort by profit, assign latest slot│
 * │ Weighted Job Scheduling  │ DP + Binary Search               │
 * │ Single Machine Weighted  │ Sort by deadline, min-heap       │
 * │ Task Scheduler (LC 621)  │ Greedy with cooldown             │
 * │ Two Machines             │ Johnson's algorithm              │
 * └───────────────────────────┴──────────────────────────────────┘
 *
 * JOB SEQUENCING:
 * 1. Sort jobs by profit (descending)
 * 2. For each job, assign to latest available slot ≤ deadline
 * 3. Use Union-Find for O(N * α(N)) or simple array for O(N²)
 *
 * Time: O(N log N) with Union-Find, O(N²) simple
 * ============================================================
 */
public class SchedulingWithDeadlines {

    // ==================== JOB CLASS ====================
    static class Job {
        String id;
        int deadline, profit;
        Job(String id, int deadline, int profit) {
            this.id = id; this.deadline = deadline; this.profit = profit;
        }
        @Override
        public String toString() { return id + "(d=" + deadline + ",p=" + profit + ")"; }
    }

    // ==================== JOB SEQUENCING (SIMPLE) ====================
    /**
     * Sort by profit desc. Assign each job to latest available slot.
     *
     * INTERVIEW: Classic greedy. Key insight: assign to LATEST
     * free slot before deadline (not earliest).
     *
     * Time: O(N² ) with simple array, O(N log N) with Union-Find
     */
    public static List<Job> jobSequencing(Job[] jobs) {
        Arrays.sort(jobs, (a, b) -> b.profit - a.profit);

        int maxDeadline = 0;
        for (Job j : jobs) maxDeadline = Math.max(maxDeadline, j.deadline);

        boolean[] slots = new boolean[maxDeadline + 1]; // 1-indexed
        List<Job> scheduled = new ArrayList<>();

        for (Job job : jobs) {
            // Try latest available slot
            for (int t = job.deadline; t >= 1; t--) {
                if (!slots[t]) {
                    slots[t] = true;
                    scheduled.add(job);
                    break;
                }
            }
        }
        return scheduled;
    }

    // ==================== WEIGHTED JOB SCHEDULING (DP) ====================
    /**
     * Jobs with weights (profits) and intervals. Select non-overlapping
     * jobs to maximize profit.
     *
     * DP + Binary Search:
     * 1. Sort by end time
     * 2. dp[i] = max profit considering jobs 0..i
     * 3. For each job, binary search for latest non-conflicting job
     * 4. dp[i] = max(dp[i-1], profit[i] + dp[latestNonConflicting])
     *
     * INTERVIEW: Combines DP with binary search. Very common.
     *
     * Time: O(N log N), Space: O(N)
     */
    public static int weightedJobScheduling(int[][] jobs) {
        // jobs[i] = {start, end, profit}
        int n = jobs.length;
        Arrays.sort(jobs, Comparator.comparingInt(a -> a[1]));

        int[] dp = new int[n];
        dp[0] = jobs[0][2];

        for (int i = 1; i < n; i++) {
            int includeProfit = jobs[i][2];

            // Binary search for latest job that doesn't conflict
            int latest = latestNonConflict(jobs, i);
            if (latest != -1) includeProfit += dp[latest];

            dp[i] = Math.max(dp[i - 1], includeProfit);
        }
        return dp[n - 1];
    }

    private static int latestNonConflict(int[][] jobs, int i) {
        int lo = 0, hi = i - 1, result = -1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (jobs[mid][1] <= jobs[i][0]) {
                result = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return result;
    }

    // ==================== TASK SCHEDULER (LC 621) ====================
    /**
     * Given tasks with cooldown n. Min intervals to execute all tasks.
     * Same task must wait n intervals before running again.
     *
     * INTERVIEW: Greedy approach. Process most frequent task first.
     * Formula: intervals = max(tasks.length, (maxFreq-1)*(n+1) + countMax)
     *
     * Time: O(N), Space: O(1) — only 26 letters
     */
    public static int taskScheduler(char[] tasks, int cooldown) {
        int[] freq = new int[26];
        for (char t : tasks) freq[t - 'A']++;

        int maxFreq = 0;
        for (int f : freq) maxFreq = Math.max(maxFreq, f);

        int countMax = 0;
        for (int f : freq) if (f == maxFreq) countMax++;

        // Formula: (maxFreq-1) * (cooldown+1) + countMax
        int minSlots = (maxFreq - 1) * (cooldown + 1) + countMax;
        return Math.max(tasks.length, minSlots);
    }

    /**
     * Task scheduler with actual schedule output.
     */
    public static List<Character> taskSchedulerWithOrder(char[] tasks, int cooldown) {
        Map<Character, Integer> freq = new HashMap<>();
        for (char t : tasks) freq.merge(t, 1, Integer::sum);

        PriorityQueue<int[]> heap = new PriorityQueue<>((a, b) -> b[1] - a[1]);
        for (Map.Entry<Character, Integer> e : freq.entrySet())
            heap.offer(new int[]{e.getKey(), e.getValue()});

        List<Character> schedule = new ArrayList<>();
        Queue<int[]> waitQueue = new LinkedList<>(); // {task, count, availableTime}

        int time = 0;
        while (!heap.isEmpty() || !waitQueue.isEmpty()) {
            // Move tasks from wait queue back to heap if ready
            if (!waitQueue.isEmpty() && waitQueue.peek()[2] <= time) {
                int[] ready = waitQueue.poll();
                heap.offer(new int[]{ready[0], ready[1]});
            }

            if (!heap.isEmpty()) {
                int[] task = heap.poll();
                schedule.add((char) task[0]);
                if (task[1] > 1)
                    waitQueue.offer(new int[]{task[0], task[1] - 1, time + cooldown + 1});
            } else {
                schedule.add('_'); // Idle
            }
            time++;
        }
        return schedule;
    }

    // ==================== MINIMIZE LATENESS (Greedy) ====================
    /**
     * Minimize maximum lateness: schedule by earliest deadline first.
     * Lateness = max(0, finishTime - deadline).
     *
     * INTERVIEW: Classic EDF (Earliest Deadline First) greedy.
     *
     * Time: O(N log N)
     */
    public static int minimizeLateness(int[][] jobs) {
        // jobs[i] = {duration, deadline}
        Arrays.sort(jobs, Comparator.comparingInt(a -> a[1]));

        int time = 0, maxLateness = 0;
        for (int[] job : jobs) {
            time += job[0];
            maxLateness = Math.max(maxLateness, time - job[1]);
        }
        return maxLateness;
    }

    // ==================== VISUALIZATION ====================
    public static void visualizeJobSeq(Job[] jobs) {
        System.out.println("\n  Jobs:");
        System.out.println("  ┌──────┬──────────┬────────┐");
        System.out.println("  │ ID   │ Deadline │ Profit │");
        System.out.println("  ├──────┼──────────┼────────┤");
        for (Job j : jobs)
            System.out.printf("  │ %-4s │    %2d    │  %4d  │%n", j.id, j.deadline, j.profit);
        System.out.println("  └──────┴──────────┴────────┘");

        List<Job> scheduled = jobSequencing(jobs.clone());
        int totalProfit = 0;
        System.out.print("  Scheduled: ");
        for (Job j : scheduled) {
            System.out.print(j.id + " ");
            totalProfit += j.profit;
        }
        System.out.printf("%n  Total profit: %d%n", totalProfit);
        System.out.println("  Missed: " + (jobs.length - scheduled.size()) + " jobs");
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Scheduling with Deadlines (Greedy + Heap) =====\n");

        // Job sequencing
        System.out.println("--- Job Sequencing ---");
        Job[] jobs = {
            new Job("J1", 2, 100),
            new Job("J2", 1, 19),
            new Job("J3", 2, 27),
            new Job("J4", 1, 25),
            new Job("J5", 3, 15)
        };
        visualizeJobSeq(jobs);

        Job[] jobs2 = {
            new Job("A", 4, 70), new Job("B", 2, 60),
            new Job("C", 4, 50), new Job("D", 3, 40),
            new Job("E", 1, 30), new Job("F", 4, 20)
        };
        visualizeJobSeq(jobs2);

        // Weighted job scheduling
        System.out.println("\n--- Weighted Job Scheduling (DP) ---");
        int[][] wjobs = {{1,3,5}, {2,5,6}, {4,6,5}, {6,7,4}, {5,8,11}, {7,9,2}};
        System.out.println("  Jobs (start,end,profit): " + Arrays.deepToString(wjobs));
        System.out.println("  Max profit: " + weightedJobScheduling(wjobs));

        // Task scheduler
        System.out.println("\n--- Task Scheduler (LC 621) ---");
        char[] tasks = {'A','A','A','B','B','B'};
        int cooldown = 2;
        System.out.println("  Tasks: " + Arrays.toString(tasks) + ", cooldown=" + cooldown);
        System.out.println("  Min intervals: " + taskScheduler(tasks, cooldown));
        System.out.println("  Schedule: " + taskSchedulerWithOrder(tasks, cooldown));

        char[] tasks2 = {'A','A','A','A','A','A','B','C','D','E','F','G'};
        System.out.println("\n  Tasks: " + Arrays.toString(tasks2) + ", cooldown=2");
        System.out.println("  Min intervals: " + taskScheduler(tasks2, 2));
        System.out.println("  Schedule: " + taskSchedulerWithOrder(tasks2, 2));

        // Minimize lateness
        System.out.println("\n--- Minimize Lateness (EDF) ---");
        int[][] lateJobs = {{3,6}, {2,8}, {1,9}, {4,9}, {3,14}, {2,15}};
        System.out.println("  Jobs (duration, deadline): " + Arrays.deepToString(lateJobs));
        System.out.println("  Max lateness (EDF): " + minimizeLateness(lateJobs));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Job sequencing  2. Task scheduler  3. Weighted jobs  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  # jobs: "); int n = scanner.nextInt(); scanner.nextLine();
                    Job[] j = new Job[n];
                    for (int i = 0; i < n; i++) {
                        System.out.printf("  Job %d (id deadline profit): ", i);
                        String id = scanner.next();
                        int dl = scanner.nextInt(), pr = scanner.nextInt();
                        j[i] = new Job(id, dl, pr);
                    }
                    visualizeJobSeq(j); break;
                case 2:
                    System.out.print("  Tasks (e.g. AAABBB): "); String ts = scanner.nextLine();
                    System.out.print("  Cooldown: "); int cd = scanner.nextInt();
                    char[] ta = ts.toCharArray();
                    System.out.println("  Min intervals: " + taskScheduler(ta, cd));
                    System.out.println("  Schedule: " + taskSchedulerWithOrder(ta, cd)); break;
                case 3:
                    System.out.print("  # jobs: "); int wn = scanner.nextInt();
                    int[][] wj = new int[wn][3];
                    for (int i = 0; i < wn; i++) {
                        System.out.printf("  Job %d (start end profit): ", i);
                        wj[i][0] = scanner.nextInt(); wj[i][1] = scanner.nextInt(); wj[i][2] = scanner.nextInt();
                    }
                    System.out.println("  Max profit: " + weightedJobScheduling(wj)); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
