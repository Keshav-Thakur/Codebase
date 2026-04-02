# Bit Manipulation

## Core Concepts — XOR Properties, Bit Masking, Counting Bits

### XOR Properties (Most Important for Interviews)

```
a ^ a = 0        ← Any number XOR itself = 0
a ^ 0 = a        ← Any number XOR 0 = itself
a ^ b = b ^ a    ← Commutative
(a ^ b) ^ c = a ^ (b ^ c)  ← Associative
```

XOR is the star of bit manipulation interviews. It lets you find the "odd one out" in O(1) space.

### Common Bit Tricks Table

| Trick | Operation | Why It Works |
|-------|-----------|-------------|
| Check if bit i is set | `n & (1 << i)` | Mask isolates bit i |
| Set bit i | `n \| (1 << i)` | OR with 1 forces bit to 1 |
| Clear bit i | `n & ~(1 << i)` | AND with 0 clears that bit |
| Toggle bit i | `n ^ (1 << i)` | XOR flips the bit |
| Remove lowest set bit | `n & (n - 1)` | n-1 flips lowest set bit and below |
| Isolate lowest set bit | `n & (-n)` | Two's complement trick |
| Check power of 2 | `n > 0 && (n & (n-1)) == 0` | Powers of 2 have exactly one set bit |
| Get last bit | `n & 1` | Mask with 1 gives LSB |
| Divide by 2 | `n >> 1` | Right shift = floor division by 2 |
| Multiply by 2 | `n << 1` | Left shift = multiply by 2 |

### When to Use Bit Manipulation

| Signal | Example |
|--------|---------|
| "Without using +/-" | Sum of Two Integers |
| "Find the single/missing" | Single Number, Missing Number |
| "Count bits" | Number of 1 Bits, Counting Bits |
| "O(1) space, no extra DS" | XOR-based problems |
| "Manipulate binary representation" | Reverse Bits |
| Powers of 2, masks, flags | Bit masking problems |

### Two's Complement (32-bit integers)

```
Positive:  5 = 00000000 00000000 00000000 00000101
Negative: -5 = 11111111 11111111 11111111 11111011  (flip bits + 1)
```

Java uses 32-bit signed integers. `>>>` is unsigned right shift (fills with 0), `>>` is signed (fills with sign bit).

## Complexity Patterns

| Problem | Time | Space |
|---------|------|-------|
| Single Number | O(N) | O(1) |
| Number of 1 Bits | O(k), k = set bits | O(1) |
| Counting Bits | O(N) | O(N) |
| Reverse Bits | O(1) — 32 iterations | O(1) |
| Missing Number | O(N) | O(1) |
| Sum of Two Integers | O(1) — max 32 iterations | O(1) |

---

## Problems

| # | Problem | Difficulty | Key Technique |
|---|---------|-----------|---------------|
| 1 | [Single Number](SingleNumber.java) | Easy | XOR all elements — duplicates cancel |
| 2 | [Number of 1 Bits](NumberOf1Bits.java) | Easy | n & (n-1) removes lowest set bit |
| 3 | [Counting Bits](CountingBits.java) | Easy | DP: dp[i] = dp[i >> 1] + (i & 1) |
| 4 | [Reverse Bits](ReverseBits.java) | Easy | Shift result left, add LSB of n |
| 5 | [Missing Number](MissingNumber.java) | Easy | XOR 0..n with all elements |
| 6 | [Sum of Two Integers](SumOfTwoIntegers.java) | Medium | XOR for sum, AND+shift for carry |

---

## Interview Tips

- **Know your XOR** — `a^a=0` and `a^0=a` solve half of bit problems. Always mention these properties.
- **n & (n-1)** — This is the second most important trick. It removes the lowest set bit. Powers of 2, counting bits — it's everywhere.
- **Unsigned shift in Java** — Use `>>>` not `>>` when dealing with negative numbers or treating input as unsigned (e.g., Reverse Bits).
- **Think binary** — When stuck, write out the binary representation. Many patterns become obvious visually.
- **XOR for "find the different one"** — Whenever pairs cancel out and you need the leftover, XOR is your tool.
- **Bit DP** — `dp[i] = dp[i >> 1] + (i & 1)` is a classic. Right shift gives you a previously solved subproblem.
