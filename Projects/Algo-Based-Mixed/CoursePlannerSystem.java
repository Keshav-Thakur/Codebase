import java.util.*;

/**
 * ============================================================
 * COURSE PLANNER SYSTEM — Graph + BFS/DFS
 * ============================================================
 *
 * CONCEPT: Model course prerequisites as a directed graph.
 * Determine if a course schedule is possible (no cycles),
 * find valid orderings, and plan graduation paths.
 * LeetCode 207 (Can Finish) + 210 (Course Schedule II).
 *
 * EXAMPLE:
 *   Courses: 0=Math, 1=Physics, 2=CS101, 3=DataStructures
 *   Prerequisites: Physics→Math, CS101→Math, DS→CS101
 *   Graph: 1→0, 2→0, 3→2
 *   Valid order: [0, 1, 2, 3] or [0, 2, 1, 3]
 *
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Can finish courses?  │ Check if graph is a DAG          │
 * │ Course order         │ Topological sort                 │
 * │ Min semesters        │ Longest path in DAG              │
 * │ All prerequisites    │ DFS/BFS from target              │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * Time: O(V + E) for all operations
 * ============================================================
 */
public class CoursePlannerSystem {

    static class Course {
        int id;
        String name;
        int credits;
        List<Integer> prerequisites = new ArrayList<>();

        Course(int id, String name, int credits) {
            this.id = id; this.name = name; this.credits = credits;
        }
    }

    private Map<Integer, Course> courses = new LinkedHashMap<>();
    private Map<Integer, List<Integer>> graph = new HashMap<>(); // prereq → courses that need it
    private int nextId = 0;

    public int addCourse(String name, int credits, int... prereqs) {
        int id = nextId++;
        Course course = new Course(id, name, credits);
        courses.put(id, course);
        graph.putIfAbsent(id, new ArrayList<>());

        for (int prereq : prereqs) {
            course.prerequisites.add(prereq);
            graph.computeIfAbsent(prereq, k -> new ArrayList<>()).add(id);
        }
        return id;
    }

    // ==================== CAN FINISH? (BFS - Kahn's) ====================
    /**
     * LeetCode 207: Can all courses be finished?
     * → Is the prerequisite graph a DAG?
     *
     * INTERVIEW: Use Kahn's topological sort.
     * If topological sort includes all courses → yes.
     * If some are left (cycle) → no.
     */
    public boolean canFinish() {
        int n = courses.size();
        int[] inDegree = new int[n];

        for (Course c : courses.values())
            for (int prereq : c.prerequisites)
                inDegree[c.id]++;

        Queue<Integer> queue = new LinkedList<>();
        for (int i = 0; i < n; i++)
            if (inDegree[i] == 0) queue.add(i);

        int processed = 0;
        while (!queue.isEmpty()) {
            int curr = queue.poll();
            processed++;
            for (int next : graph.getOrDefault(curr, Collections.emptyList()))
                if (--inDegree[next] == 0) queue.add(next);
        }
        return processed == n;
    }

    // ==================== COURSE ORDER (BFS) ====================
    /**
     * LeetCode 210: Find a valid course order.
     * Topological sort via BFS (Kahn's algorithm).
     */
    public List<Integer> findOrder() {
        int n = courses.size();
        int[] inDegree = new int[n];
        for (Course c : courses.values())
            inDegree[c.id] = c.prerequisites.size();

        Queue<Integer> queue = new LinkedList<>();
        for (int i = 0; i < n; i++)
            if (inDegree[i] == 0) queue.add(i);

        List<Integer> order = new ArrayList<>();
        while (!queue.isEmpty()) {
            int curr = queue.poll();
            order.add(curr);
            for (int next : graph.getOrDefault(curr, Collections.emptyList()))
                if (--inDegree[next] == 0) queue.add(next);
        }
        return order.size() == n ? order : Collections.emptyList();
    }

    // ==================== COURSE ORDER (DFS) ====================
    /**
     * DFS-based topological sort.
     * Post-order DFS → reverse = valid order.
     */
    public List<Integer> findOrderDFS() {
        int n = courses.size();
        int[] state = new int[n]; // 0=unvisited, 1=in-progress, 2=done
        Deque<Integer> stack = new ArrayDeque<>();
        boolean[] hasCycle = {false};

        for (int i = 0; i < n; i++) {
            if (state[i] == 0) dfs(i, state, stack, hasCycle);
            if (hasCycle[0]) return Collections.emptyList();
        }

        List<Integer> order = new ArrayList<>();
        while (!stack.isEmpty()) order.add(stack.pop());
        return order;
    }

    private void dfs(int node, int[] state, Deque<Integer> stack, boolean[] hasCycle) {
        if (hasCycle[0] || state[node] == 2) return;
        if (state[node] == 1) { hasCycle[0] = true; return; }

        state[node] = 1;
        for (int next : graph.getOrDefault(node, Collections.emptyList()))
            dfs(next, state, stack, hasCycle);
        state[node] = 2;
        stack.push(node);
    }

    // ==================== MINIMUM SEMESTERS ====================
    /**
     * Minimum number of semesters to complete all courses.
     *
     * INTERVIEW: This is the longest path in DAG problem.
     * = number of levels in BFS topological sort.
     *
     * Each level = one semester (parallel courses).
     */
    public int minSemesters() {
        int n = courses.size();
        int[] inDegree = new int[n];
        for (Course c : courses.values()) inDegree[c.id] = c.prerequisites.size();

        Queue<Integer> queue = new LinkedList<>();
        for (int i = 0; i < n; i++)
            if (inDegree[i] == 0) queue.add(i);

        int semesters = 0, processed = 0;
        while (!queue.isEmpty()) {
            int size = queue.size();
            semesters++;
            for (int i = 0; i < size; i++) {
                int curr = queue.poll();
                processed++;
                for (int next : graph.getOrDefault(curr, Collections.emptyList()))
                    if (--inDegree[next] == 0) queue.add(next);
            }
        }
        return processed == n ? semesters : -1;
    }

    // ==================== SEMESTER PLAN ====================
    /**
     * Plan courses by semester, respecting max credits per semester.
     */
    public List<List<Integer>> semesterPlan(int maxCreditsPerSemester) {
        int n = courses.size();
        int[] inDegree = new int[n];
        for (Course c : courses.values()) inDegree[c.id] = c.prerequisites.size();

        Queue<Integer> available = new LinkedList<>();
        for (int i = 0; i < n; i++)
            if (inDegree[i] == 0) available.add(i);

        List<List<Integer>> plan = new ArrayList<>();

        while (!available.isEmpty()) {
            List<Integer> semester = new ArrayList<>();
            Queue<Integer> nextAvailable = new LinkedList<>();
            int credits = 0;

            Queue<Integer> overflow = new LinkedList<>();
            while (!available.isEmpty()) {
                int curr = available.poll();
                if (credits + courses.get(curr).credits <= maxCreditsPerSemester) {
                    semester.add(curr);
                    credits += courses.get(curr).credits;
                } else {
                    overflow.add(curr);
                }
            }

            for (int curr : semester) {
                for (int next : graph.getOrDefault(curr, Collections.emptyList()))
                    if (--inDegree[next] == 0) nextAvailable.add(next);
            }

            plan.add(semester);
            nextAvailable.addAll(overflow);
            available = nextAvailable;
        }
        return plan;
    }

    // ==================== ALL PREREQUISITES FOR A COURSE ====================
    /**
     * Find ALL prerequisites (transitive) for a given course.
     * Uses BFS backwards through the dependency graph.
     */
    public Set<Integer> allPrerequisites(int courseId) {
        Set<Integer> prereqs = new LinkedHashSet<>();
        Queue<Integer> queue = new LinkedList<>();
        queue.add(courseId);

        while (!queue.isEmpty()) {
            int curr = queue.poll();
            for (int dep : courses.get(curr).prerequisites) {
                if (prereqs.add(dep)) queue.add(dep);
            }
        }
        return prereqs;
    }

    // ==================== DISPLAY ====================
    public void showCatalog() {
        System.out.println("\n  Course Catalog:");
        for (Course c : courses.values()) {
            String prereqs = c.prerequisites.isEmpty() ? "none" :
                c.prerequisites.stream().map(id -> courses.get(id).name)
                    .reduce((a, b) -> a + ", " + b).orElse("");
            System.out.printf("  [%d] %-30s %2d cr  prereqs: %s%n",
                c.id, c.name, c.credits, prereqs);
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Course Planner System (Graph + BFS/DFS) =====\n");

        CoursePlannerSystem planner = new CoursePlannerSystem();

        // CS curriculum
        int math    = planner.addCourse("Calculus I", 4);
        int math2   = planner.addCourse("Calculus II", 4, math);
        int physics = planner.addCourse("Physics I", 3, math);
        int cs101   = planner.addCourse("Intro to CS", 3);
        int cs201   = planner.addCourse("Data Structures", 4, cs101);
        int cs202   = planner.addCourse("Algorithms", 4, cs201, math2);
        int cs301   = planner.addCourse("Operating Systems", 3, cs201);
        int cs302   = planner.addCourse("Database Systems", 3, cs201);
        int cs401   = planner.addCourse("Machine Learning", 4, cs202, math2);
        int cs402   = planner.addCourse("Distributed Systems", 4, cs301, cs302);
        int cs499   = planner.addCourse("Senior Capstone", 3, cs401, cs402);

        planner.showCatalog();

        System.out.println("\n--- Can finish all courses? " + planner.canFinish() + " ---");

        System.out.println("\n--- Valid Course Order (BFS) ---");
        List<Integer> orderBFS = planner.findOrder();
        for (int id : orderBFS)
            System.out.printf("  %d. %s%n", id, planner.courses.get(id).name);

        System.out.println("\n--- Valid Course Order (DFS) ---");
        List<Integer> orderDFS = planner.findOrderDFS();
        for (int id : orderDFS)
            System.out.printf("  %d. %s%n", id, planner.courses.get(id).name);

        System.out.println("\n--- Minimum Semesters: " + planner.minSemesters() + " ---");

        System.out.println("\n--- Semester Plan (max 12 credits/semester) ---");
        List<List<Integer>> plan = planner.semesterPlan(12);
        for (int i = 0; i < plan.size(); i++) {
            int totalCr = 0;
            System.out.printf("  Semester %d: ", i + 1);
            for (int id : plan.get(i)) {
                System.out.printf("%s(%dcr) ", planner.courses.get(id).name, planner.courses.get(id).credits);
                totalCr += planner.courses.get(id).credits;
            }
            System.out.printf(" [%d credits]%n", totalCr);
        }

        System.out.println("\n--- All Prerequisites for 'Senior Capstone' ---");
        Set<Integer> prereqs = planner.allPrerequisites(cs499);
        prereqs.forEach(id -> System.out.println("  → " + planner.courses.get(id).name));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Show catalog  2. Course order  3. Semester plan  4. Prerequisites for course  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1: planner.showCatalog(); break;
                case 2:
                    planner.findOrder().forEach(id ->
                        System.out.printf("  %d. %s%n", id, planner.courses.get(id).name)); break;
                case 3:
                    System.out.print("  Max credits/semester: "); int maxCr = Integer.parseInt(scanner.nextLine());
                    List<List<Integer>> p = planner.semesterPlan(maxCr);
                    for (int i = 0; i < p.size(); i++) {
                        System.out.printf("  Semester %d: ", i + 1);
                        p.get(i).forEach(id -> System.out.printf("%s ", planner.courses.get(id).name));
                        System.out.println();
                    } break;
                case 4:
                    System.out.print("  Course ID: "); int cid = Integer.parseInt(scanner.nextLine());
                    planner.allPrerequisites(cid).forEach(id ->
                        System.out.println("  → " + planner.courses.get(id).name)); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
