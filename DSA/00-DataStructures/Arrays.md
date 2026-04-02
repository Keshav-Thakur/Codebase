# 📊 Arrays — Quick Reference

## What Is It?
A **contiguous block of memory** storing elements of the same type. Fixed size (in Java: `int[]`), or dynamic (`ArrayList`).

## Operations & Complexity

| Operation | Array | ArrayList |
|-----------|-------|-----------|
| Access by index | **O(1)** | **O(1)** |
| Search (unsorted) | O(N) | O(N) |
| Search (sorted) | **O(log N)** | **O(log N)** |
| Insert at end | O(1)* | **O(1)** amortized |
| Insert at index | **O(N)** | **O(N)** |
| Delete at index | **O(N)** | **O(N)** |
| Delete at end | O(1) | **O(1)** |

## Java Declaration
```java
int[] arr = new int[10];              // fixed size
int[] arr = {1, 2, 3, 4, 5};         // with values
List<Integer> list = new ArrayList<>();// dynamic
int[][] grid = new int[rows][cols];   // 2D array
```

## Key Methods (ArrayList)
```java
list.add(val);            // append → O(1) amortized
list.add(index, val);     // insert at index → O(N)
list.get(index);          // access → O(1)
list.set(index, val);     // update → O(1)
list.remove(index);       // remove by index → O(N)
list.size();              // length → O(1)
list.contains(val);       // search → O(N)
list.indexOf(val);        // first occurrence → O(N)
Collections.sort(list);   // sort → O(N log N)
Arrays.sort(arr);         // sort primitive array → O(N log N)
Arrays.fill(arr, 0);      // fill with value → O(N)
Arrays.copyOf(arr, len);  // copy → O(N)
```

## When to Use Arrays
✅ Need **O(1) random access** by index  
✅ Know the size in advance (or dynamic with ArrayList)  
✅ Iterating through elements sequentially  
✅ As building blocks for other structures (stacks, queues, heaps)  

## When NOT to Use
❌ Frequent insertions/deletions in the middle → use LinkedList  
❌ Need key-value lookups → use HashMap  
❌ Need unique elements → use HashSet  

## Common Array Patterns

### Two Pointers (sorted array)
```java
int left = 0, right = arr.length - 1;
while (left < right) {
    // process arr[left] and arr[right]
}
```

### Prefix Sum
```java
int[] prefix = new int[n + 1];
for (int i = 0; i < n; i++)
    prefix[i + 1] = prefix[i] + arr[i];
// sum of [l..r] = prefix[r+1] - prefix[l]
```

### Sliding Window
```java
int windowSum = 0;
for (int i = 0; i < k; i++) windowSum += arr[i];
for (int i = k; i < n; i++) {
    windowSum += arr[i] - arr[i - k]; // slide
}
```

### In-place Swap
```java
int temp = arr[i];
arr[i] = arr[j];
arr[j] = temp;
// Or: arr[i] ^= arr[j]; arr[j] ^= arr[i]; arr[i] ^= arr[j];
```

## Interview Gotchas
- **Array index out of bounds** — always validate index before access
- **Off-by-one errors** — `arr.length` vs `arr.length - 1`
- **Modifying while iterating** — can cause skips; iterate backwards for deletions
- **int overflow** — `(left + right) / 2` can overflow → use `left + (right - left) / 2`
- **Default values**: `int[]` → 0, `boolean[]` → false, `Object[]` → null
