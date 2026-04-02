# Math & Geometry

## Core Patterns

### 1. Matrix Manipulation (In-Place Transforms)
Perform operations on 2D matrices without extra space. Common tricks: **transpose + reverse** for rotation, **use first row/col as markers** for zeroing.
- **Time:** O(M×N)
- **Space:** O(1) with in-place tricks
- **When to use:** "Rotate image", "set matrix zeroes", "spiral traversal"

### 2. Boundary Simulation
Track **four boundaries** (top, bottom, left, right) and shrink them after processing each direction. Useful for traversing a matrix in spiral or layer order.
- **Time:** O(M×N)
- **Space:** O(1) excluding output
- **When to use:** "Spiral order", "layer-by-layer rotation", "onion peeling"

### 3. Number Theory / Digit Manipulation
Repeatedly extract digits (using `% 10` and `/ 10`), detect cycles with **Floyd's algorithm** or **HashSet**, and leverage mathematical properties of numbers.
- **Time:** O(log N) per iteration
- **Space:** O(1) with Floyd's, O(log N) with HashSet
- **When to use:** "Happy number", "palindrome number", "digit sum"

### 4. Fast Exponentiation (Binary Exponentiation)
Compute x^n in O(log N) by squaring the base and halving the exponent each step. If n is odd, multiply result by x. Handle **negative exponents** by inverting x.
- **Time:** O(log N)
- **Space:** O(1) iterative, O(log N) recursive
- **When to use:** "Pow(x, n)", "modular exponentiation", "matrix exponentiation"

---

## Problems

| # | Problem | Pattern | Difficulty | File |
|---|---------|---------|------------|------|
| 1 | Rotate Image (#48) | Matrix Manipulation | Medium | `RotateImage.java` |
| 2 | Spiral Matrix (#54) | Boundary Simulation | Medium | `SpiralMatrix.java` |
| 3 | Set Matrix Zeroes (#73) | Matrix Manipulation | Medium | `SetMatrixZeroes.java` |
| 4 | Happy Number (#202) | Number Theory / Cycle Detection | Easy | `HappyNumber.java` |
| 5 | Pow(x, n) (#50) | Fast Exponentiation | Medium | `PowXN.java` |

---

## Interview Tips

- **Matrix rotation shortcut:** 90° clockwise = transpose + reverse each row. 90° counter-clockwise = transpose + reverse each column. 180° = reverse each row then reverse each column.
- **In-place markers:** When you need O(1) space for matrix problems, use the matrix itself (first row/col) to store metadata. Track collisions with a separate boolean.
- **Spiral traversal:** Always check boundary conditions after each direction change — rectangles (non-square) need extra `if` guards to avoid double-counting.
- **Cycle detection:** Floyd's tortoise-and-hare works anywhere you'd use a HashSet to detect cycles — and it uses O(1) space.
- **Integer overflow trap:** `n = Integer.MIN_VALUE` cannot be negated to `Integer.MAX_VALUE + 1`. Cast to `long` first.
- **Modular arithmetic:** When computing large powers, take mod at each multiplication step to prevent overflow.
