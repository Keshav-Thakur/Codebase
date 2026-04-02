import java.util.*;

/**
 * ============================================================
 * WORD LADDER SOLVER (BFS)
 * ============================================================
 *
 * CONCEPT: Given two words and a dictionary, find the shortest
 * transformation sequence from beginWord to endWord, changing
 * one letter at a time, where each intermediate word must exist
 * in the dictionary.
 *
 * LeetCode #127: Word Ladder
 * LeetCode #126: Word Ladder II (find ALL shortest paths)
 *
 * EXAMPLE:
 *   "hit" → "hot" → "dot" → "dog" → "cog"
 *   (Each step changes exactly one letter)
 *
 * KEY INTERVIEW TOPICS:
 * - BFS for shortest path in unweighted graph
 * - Implicit graph (nodes = words, edges = 1-letter difference)
 * - Word pattern matching: "*ot" → "hot", "dot", "got", "lot"
 * - Bidirectional BFS for optimization
 * - Path reconstruction
 *
 * COMPLEXITY:
 * ┌────────────────────────────────────────────────────────┐
 * │ BFS approach:                                         │
 * │   Time:  O(M² × N) — M = word length, N = dict size  │
 * │   Space: O(M × N) for the queue and visited set       │
 * │                                                       │
 * │ Optimization with wildcard patterns:                  │
 * │   Time:  O(M × N) — preprocess patterns               │
 * │   Space: O(M × N)                                     │
 * │                                                       │
 * │ Bidirectional BFS:                                    │
 * │   Time:  O(M × N) but much faster in practice         │
 * └────────────────────────────────────────────────────────┘
 * ============================================================
 */
public class WordLadder {

    // ==================== APPROACH 1: BASIC BFS ====================

    /**
     * WORD LADDER — BFS Shortest Transformation
     *
     * INTERVIEW WALKTHROUGH:
     * 1. Think of words as nodes in an implicit graph
     * 2. Two words have an edge if they differ by exactly 1 letter
     * 3. BFS from beginWord → finds shortest path (unweighted)
     *
     * Optimization: Instead of comparing every pair of words O(N²),
     * use wildcard patterns. "hot" → "*ot", "h*t", "ho*"
     * Group words by pattern so we can find neighbors in O(M) time.
     */
    public int ladderLength(String beginWord, String endWord, List<String> wordList) {
        Set<String> wordSet = new HashSet<>(wordList);
        if (!wordSet.contains(endWord)) return 0;

        // BFS
        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();
        queue.offer(beginWord);
        visited.add(beginWord);
        int level = 1;

        while (!queue.isEmpty()) {
            int size = queue.size();
            // Process all words at current level
            for (int i = 0; i < size; i++) {
                String word = queue.poll();

                // Try changing each character to 'a'-'z'
                char[] chars = word.toCharArray();
                for (int j = 0; j < chars.length; j++) {
                    char original = chars[j];
                    for (char c = 'a'; c <= 'z'; c++) {
                        if (c == original) continue;
                        chars[j] = c;
                        String newWord = new String(chars);

                        if (newWord.equals(endWord)) return level + 1;

                        if (wordSet.contains(newWord) && !visited.contains(newWord)) {
                            visited.add(newWord);
                            queue.offer(newWord);
                        }
                    }
                    chars[j] = original; // Restore
                }
            }
            level++;
        }
        return 0; // No transformation possible
    }

    // ==================== APPROACH 2: BFS WITH PATH ====================

    /**
     * FIND PATH — BFS with parent tracking for path reconstruction
     * Returns the actual transformation sequence, not just length.
     */
    public List<String> findPath(String beginWord, String endWord, List<String> wordList) {
        Set<String> wordSet = new HashSet<>(wordList);
        if (!wordSet.contains(endWord)) return Collections.emptyList();

        Queue<String> queue = new LinkedList<>();
        Map<String, String> parent = new HashMap<>(); // word → previous word
        Set<String> visited = new HashSet<>();

        queue.offer(beginWord);
        visited.add(beginWord);

        while (!queue.isEmpty()) {
            String word = queue.poll();
            char[] chars = word.toCharArray();

            for (int j = 0; j < chars.length; j++) {
                char original = chars[j];
                for (char c = 'a'; c <= 'z'; c++) {
                    if (c == original) continue;
                    chars[j] = c;
                    String newWord = new String(chars);

                    if (wordSet.contains(newWord) && !visited.contains(newWord)) {
                        parent.put(newWord, word);
                        if (newWord.equals(endWord)) {
                            return reconstructPath(parent, beginWord, endWord);
                        }
                        visited.add(newWord);
                        queue.offer(newWord);
                    }
                }
                chars[j] = original;
            }
        }
        return Collections.emptyList();
    }

    private List<String> reconstructPath(Map<String, String> parent, String begin, String end) {
        List<String> path = new ArrayList<>();
        String current = end;
        while (current != null) {
            path.add(current);
            if (current.equals(begin)) break;
            current = parent.get(current);
        }
        Collections.reverse(path);
        return path;
    }

    // ==================== APPROACH 3: OPTIMIZED WITH PATTERNS ====================

    /**
     * PATTERN-BASED BFS — Preprocess words into wildcard groups
     *
     * INTERVIEW: Instead of trying all 26 characters for each position,
     * precompute which words match each pattern.
     *
     * "hot" → patterns: "*ot", "h*t", "ho*"
     * "dot" → patterns: "*ot", "d*t", "do*"
     *
     * "*ot" group: ["hot", "dot", "got", "lot"]
     * These words are all 1 edit away from each other!
     */
    public int ladderLengthOptimized(String beginWord, String endWord, List<String> wordList) {
        if (!wordList.contains(endWord)) return 0;

        int wordLen = beginWord.length();

        // Build pattern → words mapping
        // INTERVIEW: This preprocessing avoids O(26 × M) per word per BFS step
        Map<String, List<String>> patternMap = new HashMap<>();
        for (String word : wordList) {
            for (int i = 0; i < wordLen; i++) {
                String pattern = word.substring(0, i) + "*" + word.substring(i + 1);
                patternMap.computeIfAbsent(pattern, k -> new ArrayList<>()).add(word);
            }
        }

        // BFS using patterns
        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();
        queue.offer(beginWord);
        visited.add(beginWord);
        int level = 1;

        while (!queue.isEmpty()) {
            int size = queue.size();
            for (int i = 0; i < size; i++) {
                String word = queue.poll();
                for (int j = 0; j < wordLen; j++) {
                    String pattern = word.substring(0, j) + "*" + word.substring(j + 1);
                    List<String> neighbors = patternMap.getOrDefault(pattern, Collections.emptyList());
                    for (String neighbor : neighbors) {
                        if (neighbor.equals(endWord)) return level + 1;
                        if (!visited.contains(neighbor)) {
                            visited.add(neighbor);
                            queue.offer(neighbor);
                        }
                    }
                }
            }
            level++;
        }
        return 0;
    }

    // ==================== APPROACH 4: BIDIRECTIONAL BFS ====================

    /**
     * BIDIRECTIONAL BFS — Search from both ends simultaneously
     *
     * INTERVIEW: Much faster in practice!
     * Instead of BFS exploring outward from start (exponential growth),
     * search from BOTH start and end. When the two searches MEET,
     * we've found the shortest path.
     *
     * Why faster?
     * - Normal BFS: explores O(b^d) nodes (b = branching factor, d = depth)
     * - Bidirectional: explores O(2 × b^(d/2)) = O(b^(d/2)) nodes
     * - For b=26, d=10: 26^10 vs 2×26^5 = MASSIVE difference
     */
    public int ladderLengthBidirectional(String beginWord, String endWord, List<String> wordList) {
        Set<String> wordSet = new HashSet<>(wordList);
        if (!wordSet.contains(endWord)) return 0;

        // Two frontiers — expand the SMALLER one each step
        Set<String> frontStart = new HashSet<>();
        Set<String> frontEnd = new HashSet<>();
        Set<String> visited = new HashSet<>();

        frontStart.add(beginWord);
        frontEnd.add(endWord);
        int level = 1;

        while (!frontStart.isEmpty() && !frontEnd.isEmpty()) {
            // OPTIMIZATION: Always expand the smaller frontier
            if (frontStart.size() > frontEnd.size()) {
                Set<String> temp = frontStart;
                frontStart = frontEnd;
                frontEnd = temp;
            }

            Set<String> nextFront = new HashSet<>();
            for (String word : frontStart) {
                char[] chars = word.toCharArray();
                for (int j = 0; j < chars.length; j++) {
                    char original = chars[j];
                    for (char c = 'a'; c <= 'z'; c++) {
                        if (c == original) continue;
                        chars[j] = c;
                        String newWord = new String(chars);

                        // If other frontier contains this word, we've MET!
                        if (frontEnd.contains(newWord)) return level + 1;

                        if (wordSet.contains(newWord) && !visited.contains(newWord)) {
                            nextFront.add(newWord);
                            visited.add(newWord);
                        }
                    }
                    chars[j] = original;
                }
            }
            frontStart = nextFront;
            level++;
        }
        return 0;
    }

    // ==================== VISUALIZATION ====================

    public void solveLadder(String begin, String end, List<String> wordList) {
        System.out.println("\n  ═══ Word Ladder: \"" + begin + "\" → \"" + end + "\" ═══");
        System.out.println("  Dictionary: " + wordList);

        // Find path
        List<String> path = findPath(begin, end, wordList);

        if (path.isEmpty()) {
            System.out.println("  ✗ No transformation possible!");
        } else {
            System.out.println("  ✓ Length: " + path.size() + " words (" + (path.size() - 1) + " transformations)");
            System.out.println();

            // Visual path
            for (int i = 0; i < path.size(); i++) {
                String word = path.get(i);
                if (i > 0) {
                    String prev = path.get(i - 1);
                    System.out.print("       ↓  (change '");
                    for (int j = 0; j < word.length(); j++) {
                        if (word.charAt(j) != prev.charAt(j)) {
                            System.out.print(prev.charAt(j) + "' → '" + word.charAt(j) + "' at pos " + j);
                        }
                    }
                    System.out.println(")");
                }
                System.out.println("  " + (i + 1) + ". " + highlightDiff(path, i));
            }
        }

        // Compare approaches
        System.out.println("\n  --- Approach Comparison ---");
        long t1 = System.nanoTime();
        int len1 = ladderLength(begin, end, wordList);
        long time1 = System.nanoTime() - t1;

        long t2 = System.nanoTime();
        int len2 = ladderLengthOptimized(begin, end, wordList);
        long time2 = System.nanoTime() - t2;

        long t3 = System.nanoTime();
        int len3 = ladderLengthBidirectional(begin, end, wordList);
        long time3 = System.nanoTime() - t3;

        System.out.printf("  Basic BFS:         len=%d  time=%.3fms%n", len1, time1 / 1e6);
        System.out.printf("  Pattern BFS:       len=%d  time=%.3fms%n", len2, time2 / 1e6);
        System.out.printf("  Bidirectional BFS: len=%d  time=%.3fms%n", len3, time3 / 1e6);
    }

    private String highlightDiff(List<String> path, int index) {
        String word = path.get(index);
        if (index == 0) return "\"" + word + "\"  (start)";
        if (index == path.size() - 1) return "\"" + word + "\"  (end)";
        return "\"" + word + "\"";
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Word Ladder Solver =====\n");

        WordLadder solver = new WordLadder();

        // Classic example
        solver.solveLadder("hit", "cog",
            Arrays.asList("hot", "dot", "dog", "lot", "log", "cog"));

        // Another example
        solver.solveLadder("cold", "warm",
            Arrays.asList("cord", "card", "ward", "warm", "word", "worm",
                          "cold", "cord", "core", "care", "ware"));

        // No solution
        solver.solveLadder("hit", "cog",
            Arrays.asList("hot", "dot", "dog", "lot", "log"));

        // Longer example
        solver.solveLadder("head", "tail",
            Arrays.asList("head", "heal", "teal", "tell", "tall", "tail",
                          "hail", "hall", "hell", "held", "help",
                          "heap", "heat", "hear", "tear", "peal",
                          "meal", "deal", "dead", "lead"));

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Solve word ladder  2. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Start word: "); String begin = scanner.nextLine();
                    System.out.print("End word: "); String end = scanner.nextLine();
                    System.out.print("Dictionary (comma-separated): "); String dict = scanner.nextLine();
                    List<String> words = Arrays.asList(dict.split(",\\s*"));
                    solver.solveLadder(begin, end, words);
                    break;
                case 2: running = false; break;
            }
        }
        scanner.close();
    }
}
