# 🔤 Trie (Prefix Tree) — Quick Reference

## What Is It?
A **tree-like data structure** for storing strings where each node represents a character. Shared prefixes share the same path, making prefix searches extremely efficient.

```
Root
├── a
│   ├── p
│   │   ├── p (isWord)     → "app"
│   │   └── l
│   │       └── e (isWord) → "apple"
│   └── n
│       └── d (isWord)     → "and"
└── b
    └── e
        └── e (isWord)     → "bee"
```

## Operations & Complexity

| Operation | Complexity | Comparison |
|-----------|-----------|-----------|
| Insert word | **O(L)** | HashMap: O(L) for hashing |
| Search word | **O(L)** | HashSet: O(L) for hashing |
| Prefix search | **O(L)** | HashMap: O(N × L) scan all! |
| Delete word | **O(L)** | — |
| Autocomplete | **O(L + K)** | K = results to collect |

L = length of word

## Java Implementation
```java
class TrieNode {
    TrieNode[] children = new TrieNode[26]; // lowercase letters
    boolean isWord = false;
}

class Trie {
    TrieNode root = new TrieNode();

    // INSERT — O(L)
    void insert(String word) {
        TrieNode node = root;
        for (char c : word.toCharArray()) {
            int idx = c - 'a';
            if (node.children[idx] == null)
                node.children[idx] = new TrieNode();
            node = node.children[idx];
        }
        node.isWord = true;
    }

    // SEARCH — O(L)
    boolean search(String word) {
        TrieNode node = findNode(word);
        return node != null && node.isWord;
    }

    // STARTS WITH (prefix search) — O(L)
    boolean startsWith(String prefix) {
        return findNode(prefix) != null;
    }

    private TrieNode findNode(String s) {
        TrieNode node = root;
        for (char c : s.toCharArray()) {
            int idx = c - 'a';
            if (node.children[idx] == null) return null;
            node = node.children[idx];
        }
        return node;
    }
}
```

## When to Use Trie
✅ **Prefix search** — autocomplete, search suggestions  
✅ **Word dictionary** — fast insert + lookup  
✅ **Word search in grid** — prune paths early  
✅ **Spell checking** — find words within edit distance  
✅ **IP routing** — longest prefix matching  

## Trie vs HashMap

| Feature | Trie | HashMap |
|---------|------|---------|
| Prefix search | **O(L)** ✅ | O(N×L) ❌ |
| Exact search | O(L) | **O(L)** (hashing) |
| Space | More (26 pointers/node) | Less |
| Ordered iteration | Yes (alphabetical) | No |
| Autocomplete | **Natural** ✅ | Requires filtering |

## Common Patterns

### Autocomplete (DFS from prefix node)
```java
List<String> autocomplete(String prefix) {
    TrieNode node = findNode(prefix);
    if (node == null) return Collections.emptyList();
    List<String> results = new ArrayList<>();
    dfs(node, new StringBuilder(prefix), results);
    return results;
}

void dfs(TrieNode node, StringBuilder sb, List<String> results) {
    if (node.isWord) results.add(sb.toString());
    for (int i = 0; i < 26; i++) {
        if (node.children[i] != null) {
            sb.append((char)('a' + i));
            dfs(node.children[i], sb, results);
            sb.deleteCharAt(sb.length() - 1); // backtrack
        }
    }
}
```

### Wildcard Search (. matches any char)
```java
boolean searchWithWildcard(TrieNode node, String word, int index) {
    if (index == word.length()) return node.isWord;
    char c = word.charAt(index);
    if (c == '.') {
        for (TrieNode child : node.children)
            if (child != null && searchWithWildcard(child, word, index + 1))
                return true;
        return false;
    }
    TrieNode next = node.children[c - 'a'];
    return next != null && searchWithWildcard(next, word, index + 1);
}
```

## Interview Gotchas
- **Space**: 26 children per node (for lowercase). Use HashMap if charset is large
- **isWord flag**: Don't forget — "app" might exist as a prefix but not a word
- **Delete is tricky**: Need to check if node has children before removing
- **Common LeetCode**: #208 (Implement Trie), #211 (Word Dictionary), #212 (Word Search II)
