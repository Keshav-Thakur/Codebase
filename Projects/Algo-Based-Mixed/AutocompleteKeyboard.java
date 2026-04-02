import java.util.*;

/**
 * ============================================================
 * AUTOCOMPLETE KEYBOARD — Trie + DFS
 * ============================================================
 *
 * CONCEPT: Build a Trie of words, then use DFS to suggest
 * completions for a given prefix — exactly how phone keyboards,
 * search bars, and IDEs work.
 *
 * TRIE STRUCTURE (prefix tree):
 *         (root)
 *        /      \
 *       a        b
 *      / \        \
 *     p   n       a
 *    /     \       \
 *   p      d       t
 *  /                 
 * l → "apple"    "bat"
 *  \
 *   e → "apple"
 *
 * INTERVIEW PATTERN:
 * ┌─────────────────────────┬─────────────────────────────────┐
 * │ Operation               │ Time Complexity                 │
 * ├─────────────────────────┼─────────────────────────────────┤
 * │ Insert word              │ O(L) where L = word length     │
 * │ Search prefix            │ O(L)                           │
 * │ Autocomplete (all words) │ O(L + N) N = matching words    │
 * │ Space                    │ O(ALPHABET * L * N)            │
 * └─────────────────────────┴─────────────────────────────────┘
 *
 * INTERVIEW TIP: Trie vs HashMap for autocomplete:
 * - Trie supports prefix search natively
 * - HashMap requires iterating ALL keys for prefix match
 * - Trie can be compressed (Patricia/Radix tree) for space
 *
 * FOLLOW-UP QUESTIONS:
 * - "How to rank suggestions?" → frequency count per node
 * - "How to limit results?" → DFS with counter
 * - "How to handle typos?" → edit distance + fuzzy matching
 * ============================================================
 */
public class AutocompleteKeyboard {

    // ==================== TRIE NODE ====================
    static class TrieNode {
        Map<Character, TrieNode> children = new HashMap<>();
        boolean isEndOfWord = false;
        String word = null;       // Store full word at leaf
        int frequency = 0;        // For ranking suggestions

        // INTERVIEW: Using HashMap vs array[26] trade-off:
        // HashMap → flexible, handles unicode, less memory for sparse nodes
        // array[26] → faster access, fixed memory per node
    }

    private TrieNode root = new TrieNode();
    private int totalWords = 0;

    // ==================== INSERT ====================
    /**
     * INSERT a word into the Trie.
     * Time: O(L) where L = word length
     * Space: O(L) for new nodes
     */
    public void insert(String word) {
        TrieNode current = root;
        for (char c : word.toLowerCase().toCharArray()) {
            current.children.putIfAbsent(c, new TrieNode());
            current = current.children.get(c);
        }
        if (!current.isEndOfWord) totalWords++;
        current.isEndOfWord = true;
        current.word = word.toLowerCase();
        current.frequency++;
    }

    // ==================== SEARCH ====================
    /**
     * SEARCH — Check if exact word exists.
     * Time: O(L)
     */
    public boolean search(String word) {
        TrieNode node = findNode(word.toLowerCase());
        return node != null && node.isEndOfWord;
    }

    /**
     * STARTS WITH — Check if any word starts with prefix.
     * Time: O(L)
     */
    public boolean startsWith(String prefix) {
        return findNode(prefix.toLowerCase()) != null;
    }

    /** Navigate to node at end of prefix */
    private TrieNode findNode(String prefix) {
        TrieNode current = root;
        for (char c : prefix.toCharArray()) {
            if (!current.children.containsKey(c)) return null;
            current = current.children.get(c);
        }
        return current;
    }

    // ==================== AUTOCOMPLETE (DFS) ====================
    /**
     * AUTOCOMPLETE — Find all words with given prefix using DFS.
     *
     * INTERVIEW: This is the core question. Two steps:
     * 1. Navigate to prefix node → O(L)
     * 2. DFS from that node to find all words → O(N)
     *
     * Time: O(L + N) where N = number of matching words
     */
    public List<String> autocomplete(String prefix, int maxResults) {
        List<String> results = new ArrayList<>();
        TrieNode prefixNode = findNode(prefix.toLowerCase());
        if (prefixNode == null) return results;

        // DFS to collect all words under this prefix
        dfs(prefixNode, results, maxResults);
        return results;
    }

    private void dfs(TrieNode node, List<String> results, int maxResults) {
        if (results.size() >= maxResults) return;  // Limit results

        if (node.isEndOfWord) {
            results.add(node.word);
        }

        // INTERVIEW: Sorting children gives lexicographic order
        List<Character> sortedKeys = new ArrayList<>(node.children.keySet());
        Collections.sort(sortedKeys);

        for (char c : sortedKeys) {
            dfs(node.children.get(c), results, maxResults);
            if (results.size() >= maxResults) return;
        }
    }

    // ==================== RANKED AUTOCOMPLETE ====================
    /**
     * RANKED SUGGESTIONS — Sort by frequency (most typed first).
     *
     * INTERVIEW: Google search uses this + personalization + trending.
     * Use a min-heap of size K for top-K by frequency.
     */
    public List<String> autocompleteRanked(String prefix, int maxResults) {
        TrieNode prefixNode = findNode(prefix.toLowerCase());
        if (prefixNode == null) return Collections.emptyList();

        // Min-heap by frequency to keep top K
        PriorityQueue<String[]> heap = new PriorityQueue<>(
            Comparator.comparingInt(a -> Integer.parseInt(a[1])));

        collectWithFrequency(prefixNode, heap, maxResults);

        List<String> results = new ArrayList<>();
        while (!heap.isEmpty()) results.add(heap.poll()[0]);
        Collections.reverse(results); // Highest frequency first
        return results;
    }

    private void collectWithFrequency(TrieNode node, PriorityQueue<String[]> heap, int k) {
        if (node.isEndOfWord) {
            heap.offer(new String[]{node.word, String.valueOf(node.frequency)});
            if (heap.size() > k) heap.poll();
        }
        for (TrieNode child : node.children.values()) {
            collectWithFrequency(child, heap, k);
        }
    }

    // ==================== DELETE ====================
    /**
     * DELETE word from Trie.
     * Time: O(L)
     *
     * INTERVIEW: Tricky — must not delete shared prefixes.
     * Only unmark isEndOfWord; prune unused nodes bottom-up.
     */
    public boolean delete(String word) {
        return deleteHelper(root, word.toLowerCase(), 0);
    }

    private boolean deleteHelper(TrieNode node, String word, int index) {
        if (index == word.length()) {
            if (!node.isEndOfWord) return false;
            node.isEndOfWord = false;
            node.word = null;
            totalWords--;
            return node.children.isEmpty(); // Can prune if no children
        }

        char c = word.charAt(index);
        TrieNode child = node.children.get(c);
        if (child == null) return false;

        boolean shouldDelete = deleteHelper(child, word, index + 1);
        if (shouldDelete) {
            node.children.remove(c);
            return !node.isEndOfWord && node.children.isEmpty();
        }
        return false;
    }

    // ==================== STATS ====================
    public int countWords() { return totalWords; }

    public int countNodes() { return countNodesHelper(root); }

    private int countNodesHelper(TrieNode node) {
        int count = 1;
        for (TrieNode child : node.children.values())
            count += countNodesHelper(child);
        return count;
    }

    // ==================== DISPLAY ====================
    public void displayTrie() {
        System.out.println("\n  Trie Structure:");
        displayHelper(root, "", true);
    }

    private void displayHelper(TrieNode node, String prefix, boolean isRoot) {
        if (!isRoot && node.isEndOfWord) {
            System.out.printf("  %s [END: \"%s\" freq=%d]%n", prefix, node.word, node.frequency);
        }
        List<Character> keys = new ArrayList<>(node.children.keySet());
        Collections.sort(keys);
        for (int i = 0; i < keys.size(); i++) {
            char c = keys.get(i);
            boolean isLast = (i == keys.size() - 1);
            System.out.printf("  %s%s── %c%n", prefix, isLast ? "└" : "├", c);
            displayHelper(node.children.get(c), prefix + (isLast ? "   " : "│  "), false);
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Autocomplete Keyboard (Trie + DFS) =====\n");

        AutocompleteKeyboard kb = new AutocompleteKeyboard();

        // Load dictionary
        String[] words = {"apple", "app", "application", "apply", "apt", "ape",
                          "banana", "band", "bank", "bat", "bath", "battle",
                          "car", "card", "care", "cart", "cat", "catch",
                          "dog", "done", "door", "double", "down",
                          "hello", "help", "hero", "her", "here"};

        for (String w : words) kb.insert(w);
        // Simulate frequency
        for (int i = 0; i < 10; i++) kb.insert("apple");
        for (int i = 0; i < 7; i++) kb.insert("app");
        for (int i = 0; i < 5; i++) kb.insert("application");

        System.out.printf("  Loaded %d words, %d trie nodes%n", kb.countWords(), kb.countNodes());

        // Demo autocomplete
        System.out.println("\n--- Autocomplete for 'app' ---");
        List<String> suggestions = kb.autocomplete("app", 5);
        suggestions.forEach(s -> System.out.println("  → " + s));

        System.out.println("\n--- Ranked suggestions for 'app' ---");
        List<String> ranked = kb.autocompleteRanked("app", 5);
        ranked.forEach(s -> System.out.println("  ★ " + s));

        System.out.println("\n--- Autocomplete for 'ba' ---");
        kb.autocomplete("ba", 10).forEach(s -> System.out.println("  → " + s));

        System.out.println("\n--- Autocomplete for 'car' ---");
        kb.autocomplete("car", 10).forEach(s -> System.out.println("  → " + s));

        // Delete
        System.out.println("\n--- Deleting 'cart' ---");
        kb.delete("cart");
        System.out.println("  'cart' exists? " + kb.search("cart"));
        System.out.println("  'car' exists? " + kb.search("car"));

        kb.displayTrie();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Type prefix  2. Insert word  3. Delete word  4. Show trie  5. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("  Prefix: ");
                    String prefix = scanner.nextLine();
                    System.out.println("  Suggestions:");
                    kb.autocomplete(prefix, 10).forEach(s -> System.out.println("    → " + s));
                    break;
                case 2:
                    System.out.print("  Word: ");
                    kb.insert(scanner.nextLine());
                    System.out.println("  Inserted!");
                    break;
                case 3:
                    System.out.print("  Word: ");
                    System.out.println(kb.delete(scanner.nextLine()) ? "  Deleted!" : "  Not found.");
                    break;
                case 4: kb.displayTrie(); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
