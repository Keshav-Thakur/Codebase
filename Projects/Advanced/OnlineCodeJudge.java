import java.util.*;

/**
 * ============================================================
 * ONLINE CODE JUDGE SYSTEM
 * ============================================================
 *
 * CONCEPT: An online judge like LeetCode/HackerRank that accepts
 * code submissions, runs them against test cases, and scores them.
 * Supports multiple problems, verdict types, and user rankings.
 *
 * SYSTEM DESIGN INTERVIEW — "Design an Online Judge":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Components:                                              │
 * │ 1. Problem Service — store problems + test cases        │
 * │ 2. Submission Service — receive & queue submissions     │
 * │ 3. Judge Worker — sandboxed execution + comparison      │
 * │ 4. Queue (Redis/Kafka) — decouple submission & judging  │
 * │ 5. Scoreboard — ranking with penalty time               │
 * │                                                          │
 * │ Security: Sandboxed execution (Docker/seccomp/chroot)   │
 * │ - Time limit enforcement                                │
 * │ - Memory limit enforcement                              │
 * │ - No network access / filesystem restrictions           │
 * └──────────────────────────────────────────────────────────┘
 *
 * VERDICT TYPES:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ AC                   │ Accepted (all tests pass)        │
 * │ WA                   │ Wrong Answer                     │
 * │ TLE                  │ Time Limit Exceeded              │
 * │ MLE                  │ Memory Limit Exceeded            │
 * │ RE                   │ Runtime Error                    │
 * │ CE                   │ Compilation Error                │
 * │ PE                   │ Presentation Error (formatting)  │
 * └──────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class OnlineCodeJudge {

    // ==================== DATA MODELS ====================

    enum Difficulty { EASY, MEDIUM, HARD }
    enum Verdict { ACCEPTED, WRONG_ANSWER, TIME_LIMIT, MEMORY_LIMIT, RUNTIME_ERROR, COMPILATION_ERROR }

    static class TestCase {
        String input, expectedOutput;
        boolean isHidden;

        TestCase(String input, String expectedOutput, boolean isHidden) {
            this.input = input; this.expectedOutput = expectedOutput;
            this.isHidden = isHidden;
        }
    }

    static class Problem {
        int id;
        String title, description;
        Difficulty difficulty;
        int timeLimitMs, memoryLimitKB;
        List<TestCase> testCases = new ArrayList<>();
        int totalSubmissions, acceptedSubmissions;
        Set<String> tags = new HashSet<>();

        Problem(int id, String title, String description, Difficulty difficulty,
                int timeLimitMs, int memoryLimitKB) {
            this.id = id; this.title = title; this.description = description;
            this.difficulty = difficulty; this.timeLimitMs = timeLimitMs;
            this.memoryLimitKB = memoryLimitKB;
        }

        double acceptanceRate() {
            return totalSubmissions == 0 ? 0 : (double) acceptedSubmissions / totalSubmissions * 100;
        }
    }

    static class Submission {
        String id, userId, code, language;
        int problemId;
        Verdict verdict;
        int passedTests, totalTests;
        long executionTimeMs, memoryUsedKB;
        long submittedAt;
        String errorMessage;

        Submission(String id, String userId, int problemId, String code, String language) {
            this.id = id; this.userId = userId; this.problemId = problemId;
            this.code = code; this.language = language;
            this.submittedAt = System.currentTimeMillis();
        }
    }

    static class UserStats {
        String userId;
        int solved, attempted, totalSubmissions;
        Set<Integer> solvedProblems = new HashSet<>();
        Map<Difficulty, Integer> solvedByDifficulty = new EnumMap<>(Difficulty.class);
        int contestRating;
        long penaltyTime; // For contests

        UserStats(String userId) {
            this.userId = userId; this.contestRating = 1200;
            for (Difficulty d : Difficulty.values()) solvedByDifficulty.put(d, 0);
        }
    }

    // ==================== CORE SYSTEM ====================

    private Map<Integer, Problem> problems = new LinkedHashMap<>();
    private Map<String, UserStats> userStats = new LinkedHashMap<>();
    private List<Submission> submissions = new ArrayList<>();
    private int submissionCounter = 0;
    private int problemCounter = 0;

    // ==================== PROBLEM MANAGEMENT ====================

    public Problem addProblem(String title, String description, Difficulty difficulty,
                              int timeLimitMs, int memoryLimitKB, String... tags) {
        int id = ++problemCounter;
        Problem problem = new Problem(id, title, description, difficulty, timeLimitMs, memoryLimitKB);
        problem.tags.addAll(Arrays.asList(tags));
        problems.put(id, problem);
        System.out.printf("  [PROBLEM] #%d: %s (%s)%n", id, title, difficulty);
        return problem;
    }

    public void addTestCase(int problemId, String input, String expectedOutput, boolean hidden) {
        Problem p = problems.get(problemId);
        if (p != null) p.testCases.add(new TestCase(input, expectedOutput, hidden));
    }

    // ==================== JUDGE ENGINE ====================

    /**
     * SUBMIT AND JUDGE — Core judging logic
     *
     * INTERVIEW: Judging pipeline:
     * 1. Compile code (catch CE)
     * 2. For each test case:
     *    a. Run with input, enforce time/memory limits
     *    b. Compare output with expected
     * 3. Determine final verdict
     *
     * Real system: Docker container per submission
     * - seccomp for syscall filtering
     * - cgroups for resource limits
     * - tmpfs for filesystem isolation
     */
    public Submission submit(String userId, int problemId, String code, String language) {
        Problem problem = problems.get(problemId);
        if (problem == null) { System.out.println("  Problem not found!"); return null; }

        UserStats stats = userStats.computeIfAbsent(userId, k -> new UserStats(userId));
        stats.totalSubmissions++;
        problem.totalSubmissions++;

        String subId = "sub-" + (++submissionCounter);
        Submission submission = new Submission(subId, userId, problemId, code, language);

        System.out.printf("\n  [JUDGE] %s submitted to problem #%d (%s)%n", userId, problemId, problem.title);

        // Simulate compilation
        if (code.contains("SYNTAX_ERROR")) {
            submission.verdict = Verdict.COMPILATION_ERROR;
            submission.errorMessage = "Compilation failed: syntax error at line 5";
            System.out.printf("  [CE] Compilation Error%n");
            submissions.add(submission);
            return submission;
        }

        // Run test cases
        int passed = 0;
        int total = problem.testCases.size();
        Verdict finalVerdict = Verdict.ACCEPTED;

        for (int i = 0; i < total; i++) {
            TestCase tc = problem.testCases.get(i);
            String testLabel = tc.isHidden ? "Hidden Test #" + (i + 1) : "Test #" + (i + 1);

            // Simulate execution
            ExecutionResult result = simulateExecution(code, tc, problem);

            if (result.verdict == Verdict.ACCEPTED) {
                passed++;
                System.out.printf("  [✓] %s: PASS (%dms)%n", testLabel, result.timeMs);
            } else {
                finalVerdict = result.verdict;
                System.out.printf("  [✗] %s: %s", testLabel, result.verdict);
                if (result.verdict == Verdict.WRONG_ANSWER && !tc.isHidden) {
                    System.out.printf(" (expected='%s', got='%s')", tc.expectedOutput, result.output);
                }
                System.out.println();
                if (result.verdict == Verdict.TIME_LIMIT || result.verdict == Verdict.RUNTIME_ERROR) break;
            }
        }

        submission.passedTests = passed;
        submission.totalTests = total;
        submission.verdict = (passed == total) ? Verdict.ACCEPTED : finalVerdict;

        System.out.printf("  [RESULT] %s: %d/%d tests passed → %s%n",
            subId, passed, total, submission.verdict);

        // Update user stats
        if (submission.verdict == Verdict.ACCEPTED) {
            if (stats.solvedProblems.add(problemId)) {
                stats.solved++;
                stats.solvedByDifficulty.merge(problem.difficulty, 1, Integer::sum);
                // Rating change
                int delta = problem.difficulty == Difficulty.EASY ? 10 :
                           problem.difficulty == Difficulty.MEDIUM ? 20 : 40;
                stats.contestRating += delta;
                problem.acceptedSubmissions++;
            }
        }
        stats.attempted = stats.solvedProblems.size() +
            (int) submissions.stream().filter(s -> s.userId.equals(userId) &&
                s.verdict != Verdict.ACCEPTED).map(s -> s.problemId).distinct().count();

        submissions.add(submission);
        return submission;
    }

    /**
     * SIMULATE EXECUTION — Mimics running code against test case
     *
     * INTERVIEW: In real systems, this happens in a sandboxed container.
     * The simulation uses the code string to determine behavior:
     * - "CORRECT" → produces expected output
     * - "SLOW" → exceeds time limit
     * - "WRONG" → produces incorrect output
     * - "CRASH" → runtime error
     */
    static class ExecutionResult {
        Verdict verdict;
        String output;
        long timeMs;
        long memoryKB;

        ExecutionResult(Verdict v, String output, long timeMs, long memKB) {
            this.verdict = v; this.output = output; this.timeMs = timeMs; this.memoryKB = memKB;
        }
    }

    private ExecutionResult simulateExecution(String code, TestCase tc, Problem problem) {
        Random rand = new Random(code.hashCode() + tc.input.hashCode());
        long execTime = 10 + rand.nextInt(problem.timeLimitMs);
        long memUsed = 1000 + rand.nextInt(problem.memoryLimitKB);

        if (code.contains("TLE") || code.contains("SLOW")) {
            return new ExecutionResult(Verdict.TIME_LIMIT, "", problem.timeLimitMs + 1, memUsed);
        }
        if (code.contains("MLE")) {
            return new ExecutionResult(Verdict.MEMORY_LIMIT, "", execTime, problem.memoryLimitKB + 1);
        }
        if (code.contains("CRASH") || code.contains("ERROR")) {
            return new ExecutionResult(Verdict.RUNTIME_ERROR, "", execTime, memUsed);
        }
        if (code.contains("WRONG") || code.contains("INCORRECT")) {
            return new ExecutionResult(Verdict.WRONG_ANSWER, "wrong_output", execTime, memUsed);
        }

        // Default: correct solution
        return new ExecutionResult(Verdict.ACCEPTED, tc.expectedOutput, execTime, memUsed);
    }

    // ==================== DISPLAY ====================

    public void showProblems() {
        System.out.println("\n  ╔══════════════════════════════════════════════════════════╗");
        System.out.println("  ║                    Problem List                          ║");
        System.out.println("  ╠══════════════════════════════════════════════════════════╣");
        System.out.printf("  ║  %-3s  %-30s  %-8s  %7s  ║%n", "ID", "Title", "Level", "AC Rate");
        System.out.println("  ╠══════════════════════════════════════════════════════════╣");
        for (Problem p : problems.values()) {
            String color = p.difficulty == Difficulty.EASY ? "🟢" :
                          p.difficulty == Difficulty.MEDIUM ? "🟡" : "🔴";
            System.out.printf("  ║  %-3d  %-30s  %s%-6s  %5.1f%%  ║%n",
                p.id, p.title, color, p.difficulty, p.acceptanceRate());
        }
        System.out.println("  ╚══════════════════════════════════════════════════════════╝");
    }

    public void showUserProfile(String userId) {
        UserStats s = userStats.get(userId);
        if (s == null) { System.out.println("  User not found!"); return; }

        System.out.printf("\n  User: %s | Rating: %d%n", s.userId, s.contestRating);
        System.out.printf("  Solved: %d | Attempted: %d | Submissions: %d%n",
            s.solved, s.attempted, s.totalSubmissions);
        System.out.printf("  Easy: %d | Medium: %d | Hard: %d%n",
            s.solvedByDifficulty.get(Difficulty.EASY),
            s.solvedByDifficulty.get(Difficulty.MEDIUM),
            s.solvedByDifficulty.get(Difficulty.HARD));
    }

    public void showLeaderboard() {
        System.out.println("\n  Leaderboard:");
        List<UserStats> ranked = new ArrayList<>(userStats.values());
        ranked.sort((a, b) -> Integer.compare(b.contestRating, a.contestRating));
        int rank = 1;
        for (UserStats s : ranked) {
            System.out.printf("  %2d. %-15s Rating: %d  Solved: %d%n",
                rank++, s.userId, s.contestRating, s.solved);
        }
    }

    public void showSubmissionHistory(String userId) {
        System.out.println("\n  Submission History for " + userId + ":");
        for (Submission s : submissions) {
            if (s.userId.equals(userId)) {
                Problem p = problems.get(s.problemId);
                System.out.printf("  [%s] %s → %s (%d/%d tests)%n",
                    s.id, p != null ? p.title : "?", s.verdict, s.passedTests, s.totalTests);
            }
        }
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Online Code Judge System =====\n");

        OnlineCodeJudge judge = new OnlineCodeJudge();

        // Create problems
        Problem p1 = judge.addProblem("Two Sum", "Find two numbers that add up to target",
            Difficulty.EASY, 1000, 65536, "array", "hash-table");
        judge.addTestCase(p1.id, "nums=[2,7,11,15] target=9", "[0,1]", false);
        judge.addTestCase(p1.id, "nums=[3,2,4] target=6", "[1,2]", false);
        judge.addTestCase(p1.id, "nums=[3,3] target=6", "[0,1]", true);

        Problem p2 = judge.addProblem("Longest Substring", "Longest substring without repeating chars",
            Difficulty.MEDIUM, 2000, 65536, "string", "sliding-window");
        judge.addTestCase(p2.id, "s=abcabcbb", "3", false);
        judge.addTestCase(p2.id, "s=bbbbb", "1", false);
        judge.addTestCase(p2.id, "s=pwwkew", "3", true);
        judge.addTestCase(p2.id, "s=", "0", true);

        Problem p3 = judge.addProblem("Merge K Sorted Lists", "Merge k sorted linked lists",
            Difficulty.HARD, 3000, 131072, "linked-list", "heap");
        judge.addTestCase(p3.id, "lists=[[1,4,5],[1,3,4],[2,6]]", "[1,1,2,3,4,4,5,6]", false);
        judge.addTestCase(p3.id, "lists=[]", "[]", false);
        judge.addTestCase(p3.id, "lists=[[]]", "[]", true);

        // Simulate submissions
        System.out.println("\n--- Submissions ---");
        judge.submit("alice", p1.id, "CORRECT two sum solution", "Java");
        judge.submit("bob", p1.id, "WRONG answer for two sum", "Python");
        judge.submit("bob", p1.id, "CORRECT two sum retry", "Python");
        judge.submit("alice", p2.id, "CORRECT sliding window", "Java");
        judge.submit("charlie", p2.id, "TLE brute force approach", "C++");
        judge.submit("charlie", p2.id, "CORRECT optimized solution", "C++");
        judge.submit("alice", p3.id, "CORRECT merge k lists", "Java");
        judge.submit("diana", p1.id, "CORRECT solution", "Go");
        judge.submit("diana", p3.id, "CRASH null pointer", "Go");

        // Display
        judge.showProblems();
        judge.showLeaderboard();
        judge.showUserProfile("alice");
        judge.showSubmissionHistory("bob");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Problems  2. Submit  3. Profile  4. Leaderboard  5. History  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1: judge.showProblems(); break;
                case 2:
                    System.out.print("User ID: "); String uid = scanner.nextLine();
                    System.out.print("Problem ID: "); int pid = scanner.nextInt(); scanner.nextLine();
                    System.out.print("Code (CORRECT/WRONG/TLE/CRASH): "); String code = scanner.nextLine();
                    judge.submit(uid, pid, code, "Java"); break;
                case 3: System.out.print("User ID: "); judge.showUserProfile(scanner.nextLine()); break;
                case 4: judge.showLeaderboard(); break;
                case 5: System.out.print("User ID: "); judge.showSubmissionHistory(scanner.nextLine()); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
