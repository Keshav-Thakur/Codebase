# 🔤 Strings — Quick Reference

## What Is It?
An **immutable sequence of characters** in Java. Once created, cannot be changed — any "modification" creates a new String object.

## Key Classes

| Class | Mutability | Thread-Safe | Use When |
|-------|-----------|-------------|----------|
| `String` | **Immutable** | Yes | Default choice, comparisons |
| `StringBuilder` | **Mutable** | No | Building strings in loops |
| `StringBuffer` | **Mutable** | Yes | Multi-threaded string building |

## Operations & Complexity

| Operation | Complexity | Method |
|-----------|-----------|--------|
| Access char at index | **O(1)** | `s.charAt(i)` |
| Length | **O(1)** | `s.length()` |
| Substring | **O(N)** | `s.substring(start, end)` |
| Concatenation (+) | **O(N)** | `s1 + s2` (creates new object!) |
| StringBuilder append | **O(1)** amortized | `sb.append(c)` |
| Contains | **O(N×M)** | `s.contains(target)` |
| Compare | **O(N)** | `s.equals(other)` |
| Search | **O(N)** | `s.indexOf(target)` |

## Essential Methods
```java
s.charAt(i);                  // char at index → O(1)
s.length();                   // length → O(1)
s.substring(start, end);      // [start, end) → O(N)
s.equals(other);              // content comparison → O(N)
s.compareTo(other);           // lexicographic → O(N)
s.toCharArray();              // to char[] → O(N)
s.toLowerCase();              // new lowercase string → O(N)
s.trim();                     // remove leading/trailing spaces
s.split(regex);               // split by regex → O(N)
s.replace(old, new);          // replace all occurrences
s.indexOf(target);            // first occurrence index
String.valueOf(123);          // int → String
Integer.parseInt("123");      // String → int
```

## ⚠️ CRITICAL: String Comparison
```java
// WRONG — compares references, not content
if (s1 == s2) { }

// CORRECT — compares content
if (s1.equals(s2)) { }

// Case-insensitive
if (s1.equalsIgnoreCase(s2)) { }
```

## StringBuilder (Use for String Building)
```java
StringBuilder sb = new StringBuilder();
sb.append("hello");       // add to end → O(1) amortized
sb.insert(0, "x");        // insert at index → O(N)
sb.delete(0, 3);           // delete range → O(N)
sb.reverse();              // reverse in place → O(N)
sb.toString();             // convert back to String
sb.setCharAt(i, 'x');     // modify character → O(1)
```

## Common String Patterns

### Character Frequency Count
```java
int[] freq = new int[26]; // lowercase only
for (char c : s.toCharArray())
    freq[c - 'a']++;
// Or use HashMap<Character, Integer> for unicode
```

### Palindrome Check (Two Pointers)
```java
int l = 0, r = s.length() - 1;
while (l < r) {
    if (s.charAt(l++) != s.charAt(r--)) return false;
}
return true;
```

### Anagram Check
```java
// Two strings are anagrams if they have same character frequencies
Arrays.sort(s1.toCharArray()).equals(Arrays.sort(s2.toCharArray()));
// Or: compare frequency arrays
```

### String to Integer (Manual)
```java
int result = 0;
for (char c : s.toCharArray()) {
    result = result * 10 + (c - '0');
}
```

## Interview Gotchas
- **Immutability** — `s + "x"` in a loop is O(N²) total → use StringBuilder
- **== vs .equals()** — NEVER use `==` for string content comparison
- **Null checks** — `s.equals("x")` crashes if s is null → use `"x".equals(s)`
- **Encoding** — Java chars are UTF-16, most problems assume ASCII (128 chars)
- **Empty vs null** — `""` (empty string) is NOT the same as `null`
