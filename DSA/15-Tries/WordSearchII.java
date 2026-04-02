/*
 * PROBLEM: Word Search II (LeetCode #212) — Hard
 * Given an m×n board of characters and a list of words, return all words that
 * can be found in the board. Each word must be constructed from sequentially
 * adjacent cells (up/down/left/right). Each cell used at most once per word.
 *
 * BRUTE FORCE — Run Word Search (#79) for Each Word:
 *   For each word in the list, run the standard backtracking grid search.
 *   Time: O(W × M × N × 4^L) — W words, each searched independently.
 *   Problem: Redundant — if "apple" and "app" are both in the list, we traverse
 *   the "app" path twice. No sharing of work between searches.
 *
 * OPTIMAL APPROACH — Trie + Grid DFS:
 *   Key insight: Build a Trie from ALL dictionary words, then DFS from each cell
 *   using the Trie to guide and prune the search. One traversal finds all words.
 *
 *   1. BUILD TRIE from words[] — store the full word string at terminal nodes
 *   2. DFS from each cell (r, c):
 *      - If current TrieNode has no child for board[r][c] → prune (stop)
 *      - If node.word != null → found a word, add to result
 *      - Mark cell visited, recurse in 4 directions, unmark cell
 *   3. OPTIMIZATION: After finding a word, set node.word = null to avoid duplicates
 *      and prune empty branches from Trie to speed up future searches.
 *
 *   Time: O(M × N × 4^L) where L = max word length
 *   Space: O(W × L) for Trie + O(L) recursion stack
 *
 * DRY RUN:
 *   board = [['o','a','a','n'],    words = ["oath","pea","eat","rain"]
 *            ['e','t','a','e'],
 *            ['i','h','k','r'],
 *            ['i','f','l','v']]
 *
 *   Trie built from words:
 *     root → o → a → t → h (word="oath")
 *          → p → e → a (word="pea")
 *          → e → a → t (word="eat")
 *          → r → a → i → n (word="rain")
 *
 *   DFS from (0,0) 'o': root has child 'o' ✓
 *     → (1,0) 'e': o_node has NO child 'e' → prune ✗
 *     → (0,1) 'a': o_node has child 'a' ✓
 *       → (1,1) 't': a_node has child 't' ✓
 *         → (2,1) 'h': t_node has child 'h' ✓ → h_node.word = "oath" → FOUND!
 *           Set h_node.word = null (avoid duplicate)
 *
 *   DFS from (1,0) 'e': root has child 'e' ✓
 *     → (0,0) 'o': e_node has NO child 'o' → prune ✗
 *     → (1,1) 't': ... eventually no "eat" path from this start
 *   ... (continue from other cells)
 *
 *   DFS from (1,2) 'a': root has NO child 'a' → skip entirely
 *   ... Eventually finds "eat" starting from (1,0) or (1,3)
 *
 *   Result: ["oath", "eat"]
 *
 * EDGE CASES:
 *   - No words found → return empty list
 *   - Single cell board with single char word → check match
 *   - Overlapping words in Trie ("app","apple") → both found independently
 *   - Duplicate words in input → Trie deduplicates naturally
 *   - Word longer than board cells → Trie handles (path doesn't exist)
 *
 * INTERVIEW TIPS:
 *   - Start by explaining why brute force (run #79 per word) is wasteful.
 *   - Draw the Trie and show how it guides + prunes the grid DFS.
 *   - Store the word string in terminal nodes to avoid reconstructing it.
 *   - The "remove word after found" optimization is what separates good from great.
 *   - Mention: you could also prune empty Trie branches (if a node has no children
 *     and no word, remove it) — this prevents re-exploring dead paths.
 */

import java.util.*;

public class WordSearchII {

    // WHY: Store word string at terminal node — avoids reconstructing from path
    static class TrieNode {
        TrieNode[] children = new TrieNode[26];
        String word = null;  // INTERVIEW TIP: store full word instead of boolean isWord
    }

    public static List<String> findWords(char[][] board, String[] words) {
        List<String> result = new ArrayList<>();
        TrieNode root = buildTrie(words);

        // WHY: Start DFS from every cell — Trie handles pruning
        for (int r = 0; r < board.length; r++) {
            for (int c = 0; c < board[0].length; c++) {
                dfs(board, r, c, root, result);
            }
        }
        return result;
    }

    private static TrieNode buildTrie(String[] words) {
        TrieNode root = new TrieNode();
        for (String word : words) {
            TrieNode node = root;
            for (char c : word.toCharArray()) {
                int index = c - 'a';
                if (node.children[index] == null) {
                    node.children[index] = new TrieNode();
                }
                node = node.children[index];
            }
            // WHY: Store the word itself so we can add it to result directly
            node.word = word;
        }
        return root;
    }

    private static void dfs(char[][] board, int r, int c, TrieNode node, List<String> result) {
        // WHY: Boundary check and visited check ('*' marks visited)
        if (r < 0 || r >= board.length || c < 0 || c >= board[0].length
                || board[r][c] == '*') {
            return;
        }

        char ch = board[r][c];
        TrieNode child = node.children[ch - 'a'];

        // WHY: Trie pruning — if no Trie path for this character, stop exploring
        // This is the key advantage over brute force: one check prunes ALL words
        if (child == null) return;

        // WHY: Found a complete word — add to result
        if (child.word != null) {
            result.add(child.word);
            // INTERVIEW TIP: Set to null to avoid finding same word again
            // from a different starting cell
            child.word = null;
        }

        // CHOOSE: Mark cell as visited
        board[r][c] = '*';

        // EXPLORE: Try all 4 directions, guided by Trie
        dfs(board, r + 1, c, child, result);
        dfs(board, r - 1, c, child, result);
        dfs(board, r, c + 1, child, result);
        dfs(board, r, c - 1, child, result);

        // UNCHOOSE: Restore original character
        board[r][c] = ch;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case from LeetCode
        char[][] b1 = {
            {'o','a','a','n'},
            {'e','t','a','e'},
            {'i','h','k','r'},
            {'i','f','l','v'}
        };
        String[] words1 = {"oath", "pea", "eat", "rain"};
        List<String> r1 = findWords(b1, words1);
        System.out.println("Test 1: " + r1);  // [oath, eat] (order may vary)

        // Test 2: Single cell
        char[][] b2 = {{'a'}};
        String[] words2 = {"a"};
        System.out.println("Test 2 (single): " + findWords(b2, words2));  // [a]

        // Test 3: No words found
        char[][] b3 = {
            {'a','b'},
            {'c','d'}
        };
        String[] words3 = {"xyz", "mnop"};
        System.out.println("Test 3 (none): " + findWords(b3, words3));    // []

        // Test 4: Overlapping words (shared prefix)
        char[][] b4 = {
            {'a','p','p'},
            {'l','e','x'}
        };
        String[] words4 = {"app", "apple", "ape"};
        System.out.println("Test 4 (overlap): " + findWords(b4, words4)); // [app]

        // Test 5: Words sharing the same path
        char[][] b5 = {
            {'a','b','c'},
            {'d','e','f'},
            {'g','h','i'}
        };
        String[] words5 = {"abc", "abed", "abef"};
        System.out.println("Test 5 (shared path): " + findWords(b5, words5));

        // Test 6: Duplicate words in input — Trie deduplicates
        char[][] b6 = {{'a','b'},{'c','d'}};
        String[] words6 = {"ab", "ab", "ab"};
        System.out.println("Test 6 (dedup): " + findWords(b6, words6));   // [ab]
    }
}
