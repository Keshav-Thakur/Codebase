/*
 * PROBLEM: Implement Trie / Prefix Tree (LeetCode #208) — Medium
 * Implement a Trie with these operations:
 *   - insert(word)    — Inserts the string word into the trie.
 *   - search(word)    — Returns true if the string word is in the trie.
 *   - startsWith(prefix) — Returns true if any word starts with the given prefix.
 *
 * BRUTE FORCE — HashSet:
 *   Store words in a HashSet. insert/search are O(L). But startsWith requires
 *   iterating all words to check prefixes → O(N×L) per call.
 *   Works for exact match, fails for prefix queries at scale.
 *
 * OPTIMAL APPROACH — Trie (Prefix Tree):
 *   Build a tree where each node has 26 children (one per lowercase letter).
 *   Each edge represents a character. Walking root → leaf spells out a word.
 *
 *   TrieNode:
 *     children[26] — child nodes for 'a' through 'z'
 *     isWord       — true if this node marks the end of a complete word
 *
 *   insert("apple"):
 *     root → a → p → p → l → e (mark isWord = true)
 *
 *   search("app"):
 *     root → a → p → p (exists but isWord = false) → return false
 *
 *   startsWith("app"):
 *     root → a → p → p (exists) → return true
 *
 *   Time: O(L) per operation, where L = word length
 *   Space: O(N × L) for N words of average length L
 *
 * DRY RUN:
 *   insert("apple"), insert("app")
 *
 *   Trie after both inserts:
 *     root
 *      └─ a
 *          └─ p
 *              └─ p (isWord=true ← "app")
 *                  └─ l
 *                      └─ e (isWord=true ← "apple")
 *
 *   search("apple") → a✓ p✓ p✓ l✓ e✓ isWord=true  → true
 *   search("app")   → a✓ p✓ p✓ isWord=true         → true
 *   search("ap")    → a✓ p✓ isWord=false            → false
 *   startsWith("ap")→ a✓ p✓ (node exists)           → true
 *   search("b")     → children['b'-'a'] == null      → false
 *
 * EDGE CASES:
 *   - Insert same word twice → idempotent, isWord already true
 *   - Search empty string → depends on implementation (root.isWord)
 *   - Prefix of existing word not inserted → search returns false, startsWith true
 *   - Completely unrelated word → returns false at first missing character
 *
 * INTERVIEW TIPS:
 *   - Mention HashMap<Character, TrieNode> alternative for Unicode support.
 *   - children[26] is faster due to direct array indexing — preferred in interviews.
 *   - Key insight: search and startsWith share traversal logic — only differ
 *     in the final check (isWord vs node existence).
 *   - This is a building block — mastering this unlocks #211 and #212.
 */

import java.util.*;

public class ImplementTrie {

    // WHY: Inner class keeps TrieNode as an implementation detail
    static class TrieNode {
        TrieNode[] children = new TrieNode[26];
        boolean isWord = false;
    }

    private final TrieNode root;

    public ImplementTrie() {
        // WHY: Root is always an empty node — it doesn't represent any character
        root = new TrieNode();
    }

    public void insert(String word) {
        TrieNode node = root;
        for (char c : word.toCharArray()) {
            int index = c - 'a';
            // WHY: Create node only when needed — lazy initialization saves space
            if (node.children[index] == null) {
                node.children[index] = new TrieNode();
            }
            node = node.children[index];
        }
        // WHY: Mark the terminal node — "app" and "apple" share path but
        // only the correct endpoints are marked as words
        node.isWord = true;
    }

    public boolean search(String word) {
        // INTERVIEW TIP: Reuse traversal helper — search just adds isWord check
        TrieNode node = traverse(word);
        return node != null && node.isWord;
    }

    public boolean startsWith(String prefix) {
        // WHY: Unlike search, we only need the node to exist — don't care about isWord
        return traverse(prefix) != null;
    }

    // WHY: Helper to avoid duplicating traversal logic between search and startsWith
    private TrieNode traverse(String s) {
        TrieNode node = root;
        for (char c : s.toCharArray()) {
            int index = c - 'a';
            if (node.children[index] == null) {
                return null;  // path doesn't exist
            }
            node = node.children[index];
        }
        return node;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        ImplementTrie trie = new ImplementTrie();

        // Test 1: Basic insert and search
        trie.insert("apple");
        System.out.println("search apple: " + trie.search("apple"));       // true
        System.out.println("search app: " + trie.search("app"));           // false
        System.out.println("startsWith app: " + trie.startsWith("app"));   // true

        // Test 2: Insert prefix of existing word
        trie.insert("app");
        System.out.println("search app (after insert): " + trie.search("app")); // true

        // Test 3: Word not in trie
        System.out.println("search banana: " + trie.search("banana"));     // false
        System.out.println("startsWith ban: " + trie.startsWith("ban"));   // false

        // Test 4: Multiple words sharing prefix
        trie.insert("ape");
        trie.insert("apex");
        System.out.println("search ape: " + trie.search("ape"));           // true
        System.out.println("search apex: " + trie.search("apex"));         // true
        System.out.println("startsWith ap: " + trie.startsWith("ap"));     // true

        // Test 5: Single character
        trie.insert("a");
        System.out.println("search a: " + trie.search("a"));               // true
        System.out.println("startsWith a: " + trie.startsWith("a"));       // true

        // Test 6: Duplicate insert is idempotent
        trie.insert("apple");
        System.out.println("search apple (dup insert): " + trie.search("apple")); // true

        // Test 7: Prefix exists but not as word
        System.out.println("search appl: " + trie.search("appl"));         // false
        System.out.println("startsWith appl: " + trie.startsWith("appl")); // true
    }
}
