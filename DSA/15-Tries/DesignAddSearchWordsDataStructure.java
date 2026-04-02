/*
 * PROBLEM: Design Add and Search Words Data Structure (LeetCode #211) — Medium
 * Design a data structure that supports:
 *   - addWord(word)    — Adds word to the data structure.
 *   - search(word)     — Returns true if any word matches. A '.' matches any letter.
 *
 * Examples: search("b.d") matches "bad","bed","bid", etc.
 *           search("...") matches any 3-letter word.
 *
 * BRUTE FORCE — List of Words:
 *   Store all words in a list. For search, iterate all words and check each
 *   character-by-character, treating '.' as wildcard.
 *   Time: O(N × L) per search — must scan entire list.
 *
 * OPTIMAL APPROACH — Trie + DFS Backtracking:
 *   Build a standard Trie for addWord (identical to #208).
 *   For search, walk the Trie character by character:
 *     - Regular char: follow the specific child (like normal Trie search)
 *     - '.' wildcard: try ALL 26 children via DFS — if any path matches, return true
 *
 *   dfs(node, word, index):
 *       if index == word.length: return node.isWord
 *       char c = word[index]
 *       if c == '.':
 *           for each child in node.children:
 *               if child != null && dfs(child, word, index+1): return true
 *           return false
 *       else:
 *           child = node.children[c - 'a']
 *           return child != null && dfs(child, word, index+1)
 *
 *   Time: O(L) for addWord
 *          O(26^M × L) worst case for search, M = number of dots
 *          In practice much faster — most branches are null
 *   Space: O(N × L) for Trie storage
 *
 * DRY RUN:
 *   addWord("bad"), addWord("dad"), addWord("mad")
 *
 *   Trie:
 *     root
 *      ├─ b → a → d (isWord)
 *      ├─ d → a → d (isWord)
 *      └─ m → a → d (isWord)
 *
 *   search(".ad"):
 *     index 0: '.' → try all children of root
 *       child 'b': dfs(b_node, ".ad", 1)
 *         index 1: 'a' → b_node.children['a'] exists → continue
 *           index 2: 'd' → a_node.children['d'] exists → continue
 *             index 3: end → node.isWord = true → return TRUE ✓
 *       (short-circuit: first branch succeeded, no need to try 'd' or 'm')
 *
 *   search("b.."):
 *     index 0: 'b' → root.children['b'] exists → continue
 *       index 1: '.' → try all children of b_node
 *         child 'a': dfs(a_node, "b..", 2)
 *           index 2: '.' → try all children of a_node
 *             child 'd': dfs(d_node, "b..", 3)
 *               index 3: end → node.isWord = true → return TRUE ✓
 *
 * EDGE CASES:
 *   - All dots "..." → matches any word of length 3
 *   - No dots → behaves like standard Trie search
 *   - Dot at end "ba." → matches "bad", "bae", etc.
 *   - Word not found even with dots → return false
 *   - Single character "." → matches any single-letter word
 *
 * INTERVIEW TIPS:
 *   - Start by explaining it's a Trie (same as #208) with modified search.
 *   - The '.' handling is pure DFS/backtracking — connect it to that pattern.
 *   - Worst case 26^M is theoretical — in practice, null children prune heavily.
 *   - Mention: could group words by length in a HashMap for quick length-based
 *     filtering, but Trie + DFS is the expected interview answer.
 */

import java.util.*;

public class DesignAddSearchWordsDataStructure {

    static class TrieNode {
        TrieNode[] children = new TrieNode[26];
        boolean isWord = false;
    }

    private final TrieNode root;

    public DesignAddSearchWordsDataStructure() {
        root = new TrieNode();
    }

    // WHY: Identical to standard Trie insert — nothing changes for addWord
    public void addWord(String word) {
        TrieNode node = root;
        for (char c : word.toCharArray()) {
            int index = c - 'a';
            if (node.children[index] == null) {
                node.children[index] = new TrieNode();
            }
            node = node.children[index];
        }
        node.isWord = true;
    }

    public boolean search(String word) {
        return dfs(root, word, 0);
    }

    private boolean dfs(TrieNode node, String word, int index) {
        // WHY: We've matched all characters — check if this node is a word end
        if (index == word.length()) {
            return node.isWord;
        }

        char c = word.charAt(index);

        if (c == '.') {
            // WHY: '.' matches any character — try all 26 possible children
            // INTERVIEW TIP: This is the backtracking part — enumarate all branches
            for (TrieNode child : node.children) {
                if (child != null && dfs(child, word, index + 1)) {
                    return true;  // WHY: Short-circuit — one match is enough
                }
            }
            return false;
        } else {
            // WHY: Regular character — follow the specific child like standard Trie
            TrieNode child = node.children[c - 'a'];
            return child != null && dfs(child, word, index + 1);
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        DesignAddSearchWordsDataStructure dict = new DesignAddSearchWordsDataStructure();

        // Test 1: Basic operations
        dict.addWord("bad");
        dict.addWord("dad");
        dict.addWord("mad");
        System.out.println("search bad: " + dict.search("bad"));   // true
        System.out.println("search dad: " + dict.search("dad"));   // true
        System.out.println("search mad: " + dict.search("mad"));   // true

        // Test 2: Wildcard at start
        System.out.println("search .ad: " + dict.search(".ad"));   // true (bad/dad/mad)

        // Test 3: Wildcard at end
        System.out.println("search ba.: " + dict.search("ba."));   // true (bad)

        // Test 4: Wildcard in middle
        System.out.println("search b.d: " + dict.search("b.d"));   // true (bad)

        // Test 5: All wildcards
        System.out.println("search ...: " + dict.search("..."));   // true (3-letter words exist)

        // Test 6: Multiple wildcards
        System.out.println("search b..: " + dict.search("b.."));   // true (bad)

        // Test 7: No match
        System.out.println("search xyz: " + dict.search("xyz"));   // false
        System.out.println("search .az: " + dict.search(".az"));   // false

        // Test 8: Wrong length
        System.out.println("search ..: " + dict.search(".."));     // false (no 2-letter words)
        System.out.println("search ....: " + dict.search("...."));   // false (no 4-letter words)

        // Test 9: Exact prefix not a word
        dict.addWord("madly");
        System.out.println("search madl: " + dict.search("madl")); // false
        System.out.println("search madly: " + dict.search("madly")); // true

        // Test 10: Single character
        dict.addWord("a");
        System.out.println("search .: " + dict.search("."));       // true
        System.out.println("search a: " + dict.search("a"));       // true
    }
}
