# Tries (Prefix Trees)

## Core Structure — TrieNode

```
class TrieNode {
    TrieNode[] children = new TrieNode[26];   // one slot per lowercase letter
    boolean isWord = false;                    // marks end of a complete word
}
```

A Trie is a tree where each edge represents a character. The path from root to any node
spells out a prefix. Nodes marked `isWord = true` represent complete words.

## Why Trie Beats HashMap

| Operation | HashMap | Trie |
|-----------|---------|------|
| Exact lookup | O(L) | O(L) |
| Prefix search ("all words starting with…") | O(N×L) scan all keys | O(L) walk to prefix node |
| Wildcard search ("ca." matches "cat","car") | O(N×L) scan all keys | O(26^dots × L) via DFS |
| Autocomplete | Not built for it | Natural — DFS from prefix node |
| Memory for shared prefixes | Duplicate storage | Shared — "cat","car","card" share "ca" |

**Rule of thumb**: If the problem involves **prefixes**, **wildcards**, or **dictionary pruning** → Trie.
If it's just exact key-value lookup → HashMap.

## Trie Operations Cheat Sheet

| Operation | How | Time |
|-----------|-----|------|
| **Insert** | Walk down creating nodes, mark last as `isWord` | O(L) |
| **Search** | Walk down, return `node.isWord` at end | O(L) |
| **StartsWith** | Walk down, return `true` if all chars found | O(L) |
| **Wildcard search** | DFS — branch to all 26 children on '.' | O(26^M) worst |
| **Delete** | Walk down, unmark `isWord`, prune empty branches | O(L) |

*L = word length, M = number of wildcard characters*

## Trie + DFS Pattern (Word Search II)

When you need to find multiple words in a grid:
1. **Build Trie** from all dictionary words
2. **DFS from each cell** — use Trie to prune branches (if no child, stop)
3. **Remove found words** from Trie to avoid duplicates and speed up search

This is dramatically faster than running individual word searches because the Trie
prunes the search space — you explore each grid path only once.

## Complexity Patterns

| Problem | Time | Space |
|---------|------|-------|
| Implement Trie | O(L) per operation | O(N×L) all words stored |
| Wildcard Search | O(26^M × L) worst case | O(N×L) Trie storage |
| Word Search II | O(M×N×4^L) | O(W×L) Trie + O(L) recursion |

*L = word length, M = dot count, N = word count, W = dictionary size*

---

## Problems

| # | Problem | Difficulty | Key Technique |
|---|---------|-----------|---------------|
| 1 | [Implement Trie](ImplementTrie.java) | Medium | TrieNode with children[26] + isWord |
| 2 | [Design Add and Search Words](DesignAddSearchWordsDataStructure.java) | Medium | Trie + DFS backtracking on '.' wildcard |
| 3 | [Word Search II](WordSearchII.java) | Hard | Trie + grid DFS + prune after found |

---

## Interview Tips

- **Always draw the Trie** — Show how "apple", "app", "ape" share the "ap" prefix. Interviewers want to see you understand the structure.
- **children[26] vs HashMap<Character, TrieNode>** — Array is faster (direct index), HashMap handles Unicode. Mention both, use array for interviews.
- **isWord vs storing the word** — For Word Search II, store the actual word string in the terminal node so you don't need to reconstruct it.
- **Trie pruning** — In Word Search II, removing found words from the Trie is the key optimization. Without it, you re-find the same word from different starting cells.
- **When interviewer says "prefix"** — Your brain should immediately say "Trie". It's the canonical prefix data structure.
