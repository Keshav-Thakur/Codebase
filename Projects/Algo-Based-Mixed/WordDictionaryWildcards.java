import java.util.*;

/**
 * ============================================================
 * WORD DICTIONARY WITH WILDCARDS — Trie + Backtracking
 * ============================================================
 *
 * CONCEPT: Build a dictionary that supports exact search AND
 * wildcard search where '.' matches any single character.
 * Classic LeetCode 211: Design Add and Search Words Data Structure.
 *
 * EXAMPLE:
 *   addWord("bad"), addWord("dad"), addWord("mad")
 *   search("pad") → false
 *   search("bad") → true
 *   search(".ad") → true  (matches bad, dad, mad)
 *   search("b..") → true  (matches bad)
 *
 * KEY INSIGHT: When we encounter '.', we must try ALL children
 * at that level → this is backtracking / DFS branching.
 *
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Operation            │ Complexity                       │
 * ├──────────────────────┼──────────────────────────────────┤
 * │ addWord              │ O(L)                             │
 * │ search (no wildcard) │ O(L)                             │
 * │ search (with '.')    │ O(26^D * L) worst case           │
 * │                      │ D = number of dots               │
 * │ Space                │ O(N * L) N words, L avg length   │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * INTERVIEW TIP: The wildcard makes this a *backtracking* problem.
 * Without wildcards, Trie search is O(L). With '.' at every position,
 * worst case is exploring all branches → exponential.
 * ============================================================
 */
public class WordDictionaryWildcards {

    // ==================== TRIE NODE ====================
    static class TrieNode {
        TrieNode[] children = new TrieNode[26]; // a-z
        boolean isEnd = false;

        // INTERVIEW: Using array[26] for lowercase-only dictionary
        // is faster and simpler than HashMap for this problem.
    }

    private TrieNode root = new TrieNode();
    private int wordCount = 0;
    private Set<String> allWords = new TreeSet<>(); // For display

    // ==================== ADD WORD ====================
    /**
     * Add word to dictionary.
     * Time: O(L), Space: O(L) for new nodes
     */
    public void addWord(String word) {
        TrieNode node = root;
        for (char c : word.toLowerCase().toCharArray()) {
            int idx = c - 'a';
            if (node.children[idx] == null)
                node.children[idx] = new TrieNode();
            node = node.children[idx];
        }
        if (!node.isEnd) wordCount++;
        node.isEnd = true;
        allWords.add(word.toLowerCase());
    }

    // ==================== SEARCH WITH WILDCARDS ====================
    /**
     * Search for word. '.' matches any single character.
     *
     * INTERVIEW: The key insight is handling '.':
     * - Normal char → follow single path in Trie
     * - '.' → try ALL 26 children (backtracking)
     * - If ANY branch returns true → word found
     *
     * Time: O(L) without dots, O(26^D * L) with D dots worst case
     */
    public boolean search(String word) {
        return searchHelper(root, word.toLowerCase(), 0);
    }

    private boolean searchHelper(TrieNode node, String word, int index) {
        // Base case: reached end of word
        if (index == word.length()) {
            return node.isEnd;  // INTERVIEW: Must check isEnd, not just node != null
        }

        char c = word.charAt(index);

        if (c == '.') {
            // WILDCARD: Try every child — this is the backtracking part
            for (int i = 0; i < 26; i++) {
                if (node.children[i] != null) {
                    if (searchHelper(node.children[i], word, index + 1)) {
                        return true; // Short-circuit on first match
                    }
                }
            }
            return false; // No child matched
        } else {
            // Normal character: follow single path
            int idx = c - 'a';
            if (node.children[idx] == null) return false;
            return searchHelper(node.children[idx], word, index + 1);
        }
    }

    // ==================== FIND ALL MATCHES ====================
    /**
     * Return ALL words matching the pattern (not just true/false).
     * Useful for crossword solvers, regex-like matching.
     */
    public List<String> findAllMatches(String pattern) {
        List<String> matches = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        findAllHelper(root, pattern.toLowerCase(), 0, current, matches);
        return matches;
    }

    private void findAllHelper(TrieNode node, String pattern, int index,
                                StringBuilder current, List<String> matches) {
        if (index == pattern.length()) {
            if (node.isEnd) matches.add(current.toString());
            return;
        }

        char c = pattern.charAt(index);

        if (c == '.') {
            for (int i = 0; i < 26; i++) {
                if (node.children[i] != null) {
                    current.append((char) ('a' + i));
                    findAllHelper(node.children[i], pattern, index + 1, current, matches);
                    current.deleteCharAt(current.length() - 1); // Backtrack
                }
            }
        } else {
            int idx = c - 'a';
            if (node.children[idx] != null) {
                current.append(c);
                findAllHelper(node.children[idx], pattern, index + 1, current, matches);
                current.deleteCharAt(current.length() - 1);
            }
        }
    }

    // ==================== MULTI-CHARACTER WILDCARD ====================
    /**
     * BONUS: Support '*' to match zero or more characters.
     *
     * INTERVIEW FOLLOW-UP: Much harder! '*' can match:
     * - 0 characters: skip '*', stay at same trie node
     * - 1+ characters: try each child, keep '*' active
     */
    public boolean searchWithStar(String pattern) {
        return starHelper(root, pattern.toLowerCase(), 0);
    }

    private boolean starHelper(TrieNode node, String pattern, int index) {
        if (index == pattern.length()) return node.isEnd;

        char c = pattern.charAt(index);

        if (c == '*') {
            // Match 0 characters → skip '*'
            if (starHelper(node, pattern, index + 1)) return true;

            // Match 1+ characters → try each child, keep '*'
            for (int i = 0; i < 26; i++) {
                if (node.children[i] != null) {
                    if (starHelper(node.children[i], pattern, index)) return true;
                }
            }
            return false;
        } else if (c == '.') {
            for (int i = 0; i < 26; i++) {
                if (node.children[i] != null) {
                    if (starHelper(node.children[i], pattern, index + 1)) return true;
                }
            }
            return false;
        } else {
            int idx = c - 'a';
            if (node.children[idx] == null) return false;
            return starHelper(node.children[idx], pattern, index + 1);
        }
    }

    // ==================== DISPLAY ====================
    public void showDictionary() {
        System.out.printf("\n  Dictionary: %d words%n", wordCount);
        for (String w : allWords) System.out.println("    " + w);
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Word Dictionary with Wildcards (Trie + Backtracking) =====\n");

        WordDictionaryWildcards dict = new WordDictionaryWildcards();

        // Build dictionary
        String[] words = {"bad", "dad", "mad", "pad", "bat", "ban", "bar",
                          "cat", "car", "cap", "can", "cup", "cut",
                          "dog", "dot", "doe", "dig", "dug",
                          "hat", "hit", "hot", "hut", "hen", "her"};

        for (String w : words) dict.addWord(w);

        dict.showDictionary();

        // Demo exact search
        System.out.println("\n--- Exact Search ---");
        System.out.println("  search('bad') = " + dict.search("bad"));
        System.out.println("  search('xyz') = " + dict.search("xyz"));

        // Demo wildcard '.'
        System.out.println("\n--- Wildcard '.' Search ---");
        System.out.println("  search('.ad') = " + dict.search(".ad"));
        System.out.println("  search('b..') = " + dict.search("b.."));
        System.out.println("  search('...') = " + dict.search("..."));
        System.out.println("  search('h.t') = " + dict.search("h.t"));

        // Find all matches
        System.out.println("\n--- Find All Matches ---");
        System.out.println("  '.ad' matches: " + dict.findAllMatches(".ad"));
        System.out.println("  'b..' matches: " + dict.findAllMatches("b.."));
        System.out.println("  'h.t' matches: " + dict.findAllMatches("h.t"));
        System.out.println("  'c..' matches: " + dict.findAllMatches("c.."));

        // Demo '*' wildcard
        System.out.println("\n--- Star '*' Wildcard ---");
        System.out.println("  search('b*d') = " + dict.searchWithStar("b*d"));
        System.out.println("  search('*at') = " + dict.searchWithStar("*at"));
        System.out.println("  search('d*')  = " + dict.searchWithStar("d*"));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Add word  2. Search (. wildcard)  3. Find all matches  4. Search (* wildcard)  5. Show dict  6. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("  Word: "); dict.addWord(scanner.nextLine()); break;
                case 2:
                    System.out.print("  Pattern: ");
                    System.out.println("  Found: " + dict.search(scanner.nextLine())); break;
                case 3:
                    System.out.print("  Pattern: ");
                    System.out.println("  Matches: " + dict.findAllMatches(scanner.nextLine())); break;
                case 4:
                    System.out.print("  Pattern: ");
                    System.out.println("  Found: " + dict.searchWithStar(scanner.nextLine())); break;
                case 5: dict.showDictionary(); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
