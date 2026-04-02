import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * ============================================================
 * AUTOCOMPLETE SYSTEM USING TRIE (Prefix Tree)
 * ============================================================
 *
 * CONCEPT: A Trie stores strings character-by-character in a tree.
 * Each path from root to a marked node represents a stored word.
 * Enables O(k) prefix search (k = prefix length) regardless
 * of how many words are stored.
 *
 * TRIE STRUCTURE:
 *        (root)
 *        / | \
 *       a  b  c
 *      /       \
 *     p         a
 *    / \         \
 *   p   e        r   ← "car" ends here
 *   |
 *   l
 *   |
 *   e   ← "apple" ends here
 *
 * KEY INTERVIEW TOPICS:
 * - Trie node: array of 26 children (for lowercase a-z)
 * - Insert: O(L) where L = word length
 * - Search exact: O(L)
 * - Search prefix: O(L + n) where n = number of results
 * - Delete: O(L) — may need to remove unused nodes
 * - Space: O(ALPHABET_SIZE × L × N) — can be large!
 *
 * TRIE vs HASHMAP FOR AUTOCOMPLETE:
 * | Feature          | Trie               | HashMap            |
 * |-----------------|--------------------|--------------------|
 * | Prefix search   | O(prefix + results)| O(n) scan all keys |
 * | Exact lookup    | O(L)               | O(1) avg           |
 * | Space           | Higher             | Lower              |
 * | Sorted results  | Natural (DFS)      | Need sorting       |
 * | Best for        | Prefix queries     | Exact key lookups  |
 *
 * APPLICATIONS: Search engines, IDE autocomplete, spell check,
 *               IP routing (longest prefix match), phone T9
 * ============================================================
 */
public class AutocompleteSystem {

    /**
     * TRIE NODE — Each node has 26 children (one per letter)
     * INTERVIEW: Can also use HashMap<Character, TrieNode> for
     * arbitrary character sets (Unicode, case-sensitive, etc.)
     */
    static class TrieNode {
        TrieNode[] children;
        boolean isEndOfWord;   // Marks end of a valid word
        int frequency;         // Search frequency for ranking
        String word;           // Store full word at end node for easy retrieval

        TrieNode() {
            children = new TrieNode[26]; // a-z
            isEndOfWord = false;
            frequency = 0;
            word = null;
        }
    }

    private TrieNode root;

    public AutocompleteSystem() {
        root = new TrieNode();
    }

    /**
     * INSERT — Add word to trie: O(L)
     * INTERVIEW: Create nodes as needed along the path.
     */
    public void insert(String word) {
        TrieNode current = root;
        String lowerWord = word.toLowerCase();

        for (char ch : lowerWord.toCharArray()) {
            int index = ch - 'a'; // Convert char to 0-25 index

            // Create child node if it doesn't exist
            if (current.children[index] == null) {
                current.children[index] = new TrieNode();
            }
            current = current.children[index]; // Move down
        }

        // Mark the last node as end of word
        current.isEndOfWord = true;
        current.word = lowerWord;
        current.frequency++; // Track how often this word was inserted/searched
    }

    /**
     * SEARCH EXACT — Check if exact word exists: O(L)
     */
    public boolean search(String word) {
        TrieNode node = findNode(word.toLowerCase());
        return node != null && node.isEndOfWord;
    }

    /**
     * STARTS WITH — Check if any word has this prefix: O(L)
     * INTERVIEW: Same as search, but don't require isEndOfWord
     */
    public boolean startsWith(String prefix) {
        return findNode(prefix.toLowerCase()) != null;
    }

    /**
     * AUTOCOMPLETE — Find all words with given prefix: O(L + n)
     *
     * INTERVIEW WALKTHROUGH:
     * 1. Navigate to the prefix node: O(L)
     * 2. DFS from that node to collect all words: O(n)
     * 3. Return collected words sorted by frequency
     */
    public List<String> autocomplete(String prefix, int maxResults) {
        List<String> results = new ArrayList<>();
        TrieNode prefixNode = findNode(prefix.toLowerCase());

        if (prefixNode == null) {
            return results; // No words with this prefix
        }

        // DFS to collect all words under this prefix node
        collectWords(prefixNode, results, maxResults);

        // Sort by frequency (most searched first)
        results.sort((a, b) -> {
            TrieNode nodeA = findNode(a);
            TrieNode nodeB = findNode(b);
            return (nodeB != null ? nodeB.frequency : 0) - (nodeA != null ? nodeA.frequency : 0);
        });

        return results.subList(0, Math.min(results.size(), maxResults));
    }

    /**
     * FIND NODE — Navigate to node at end of prefix: O(L)
     * Returns null if prefix doesn't exist in trie.
     */
    private TrieNode findNode(String prefix) {
        TrieNode current = root;
        for (char ch : prefix.toCharArray()) {
            int index = ch - 'a';
            if (current.children[index] == null) {
                return null; // Prefix not in trie
            }
            current = current.children[index];
        }
        return current;
    }

    /**
     * COLLECT WORDS — DFS traversal to find all words under a node
     *
     * INTERVIEW: This is a recursive DFS (pre-order).
     * Visit current node → recurse on all children
     *
     * Why DFS and not BFS?
     * Both work. DFS is simpler to implement recursively and
     * naturally produces alphabetical order.
     */
    private void collectWords(TrieNode node, List<String> results, int maxResults) {
        if (results.size() >= maxResults) return; // Limit results

        if (node.isEndOfWord) {
            results.add(node.word);
        }

        // Explore children a-z (gives alphabetical order)
        for (int i = 0; i < 26; i++) {
            if (node.children[i] != null) {
                collectWords(node.children[i], results, maxResults);
            }
        }
    }

    /**
     * DELETE — Remove word from trie: O(L)
     * INTERVIEW: Tricky because we must remove unused nodes.
     * Return true if the parent should delete this child node.
     */
    public boolean delete(String word) {
        return deleteHelper(root, word.toLowerCase(), 0);
    }

    private boolean deleteHelper(TrieNode node, String word, int depth) {
        if (node == null) return false;

        // Base case: reached end of word
        if (depth == word.length()) {
            if (!node.isEndOfWord) return false; // Word doesn't exist
            node.isEndOfWord = false;
            node.word = null;
            // Delete this node if it has no children
            return hasNoChildren(node);
        }

        int index = word.charAt(depth) - 'a';
        boolean shouldDeleteChild = deleteHelper(node.children[index], word, depth + 1);

        if (shouldDeleteChild) {
            node.children[index] = null;
            // This node can be deleted if it's not end of another word
            // and has no other children
            return !node.isEndOfWord && hasNoChildren(node);
        }
        return false;
    }

    private boolean hasNoChildren(TrieNode node) {
        for (TrieNode child : node.children) {
            if (child != null) return false;
        }
        return true;
    }

    /**
     * COUNT WORDS — Count total words in trie: O(n)
     */
    public int countWords() {
        return countWordsHelper(root);
    }

    private int countWordsHelper(TrieNode node) {
        if (node == null) return 0;
        int count = node.isEndOfWord ? 1 : 0;
        for (TrieNode child : node.children) {
            count += countWordsHelper(child);
        }
        return count;
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Autocomplete System (Trie) =====\n");

        AutocompleteSystem ac = new AutocompleteSystem();

        // Load words
        String[] words = {
            "apple", "application", "apply", "app", "appreciate",
            "banana", "band", "bank", "bat", "bath",
            "car", "card", "care", "carpet", "carry",
            "data", "database", "date", "day",
            "java", "javascript", "jar",
            "python", "program", "project", "process",
            "stack", "string", "structure", "stream",
            "tree", "trie", "traverse", "track"
        };

        for (String w : words) ac.insert(w);
        System.out.println("Loaded " + ac.countWords() + " words.\n");

        // Demo autocomplete
        String[] prefixes = {"app", "ba", "car", "da", "ja", "st", "tr"};
        for (String prefix : prefixes) {
            List<String> results = ac.autocomplete(prefix, 5);
            System.out.printf("Prefix \"%s\" → %s%n", prefix, results);
        }

        // Demo search
        System.out.println("\nSearch \"apple\": " + ac.search("apple"));
        System.out.println("Search \"appx\": " + ac.search("appx"));
        System.out.println("Starts with \"app\": " + ac.startsWith("app"));

        // Demo delete
        System.out.println("\nDelete \"apple\": " + ac.delete("apple"));
        System.out.println("Search \"apple\" after delete: " + ac.search("apple"));
        System.out.println("Search \"app\" still exists: " + ac.search("app"));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Autocomplete  2. Insert  3. Search  4. Delete  5. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt();
            scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Prefix: ");
                    String prefix = scanner.nextLine();
                    System.out.println("Suggestions: " + ac.autocomplete(prefix, 10));
                    break;
                case 2:
                    System.out.print("Word to insert: ");
                    ac.insert(scanner.nextLine());
                    System.out.println("Inserted! Total words: " + ac.countWords());
                    break;
                case 3:
                    System.out.print("Word to search: ");
                    System.out.println("Found: " + ac.search(scanner.nextLine()));
                    break;
                case 4:
                    System.out.print("Word to delete: ");
                    System.out.println("Deleted: " + ac.delete(scanner.nextLine()));
                    break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
