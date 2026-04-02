/*
 * PROBLEM: Word Search (LeetCode #79) — Medium
 * Given an m×n grid of characters and a string word, return true if word exists
 * in the grid. The word can be constructed from sequentially adjacent cells
 * (horizontally or vertically). Each cell may be used only once.
 *
 * BRUTE FORCE: Same as optimal — there's no shortcut for this grid search.
 * The backtracking DFS IS the standard approach.
 *
 * OPTIMAL APPROACH — DFS Backtracking from Each Cell:
 *   1. For each cell (r, c), if board[r][c] == word[0], start DFS.
 *   2. DFS: check bounds, match char, mark visited, try 4 directions, unmark.
 *   3. Mark visited by modifying grid to '#' (saves space vs boolean[][]).
 *   4. If all characters matched (index == word.length), return true.
 *
 *   dfs(board, r, c, word, index):
 *       if index == word.length: return true       ← found the whole word
 *       if out of bounds or board[r][c] != word[index]: return false
 *       temp = board[r][c]
 *       board[r][c] = '#'                          ← CHOOSE (mark visited)
 *       found = dfs(up) || dfs(down) || dfs(left) || dfs(right)   ← EXPLORE
 *       board[r][c] = temp                         ← UNCHOOSE (unmark)
 *       return found
 *
 *   Time: O(M × N × 4^L) where L = word length
 *   Space: O(L) recursion depth
 *
 * DRY RUN:
 *   board = [['A','B','C','E'],    word = "ABCCED"
 *            ['S','F','C','S'],
 *            ['A','D','E','E']]
 *
 *   Start at (0,0) 'A' = word[0] ✓
 *   → (0,1) 'B' = word[1] ✓
 *     → (0,2) 'C' = word[2] ✓
 *       → (1,2) 'C' = word[3] ✓
 *         → (2,2) 'E' = word[4] ✓
 *           → (2,1) 'D' = word[5] ✓ → index == 6 == word.length → return TRUE ✓
 *
 *   Path: A(0,0) → B(0,1) → C(0,2) → C(1,2) → E(2,2) → D(2,1) ✓
 *
 * EDGE CASES:
 *   - Single cell matching single char → true
 *   - Word longer than total cells → false (can add early check)
 *   - Word not in grid at all → false
 *   - Same letter needed multiple times but only appears once → correctly handled
 *     by marking visited
 *
 * INTERVIEW TIPS:
 *   - Explain in-place marking vs visited[][] tradeoff — in-place is cleaner.
 *   - Optimization: count character frequencies — if word has more of a char
 *     than the board, return false immediately.
 *   - Short-circuit: use || so we stop exploring once any direction finds the word.
 */

import java.util.*;

public class WordSearch {

    public static boolean exist(char[][] board, String word) {
        int rows = board.length, cols = board[0].length;

        // INTERVIEW TIP: Optional optimization — check char frequencies first
        // If the board doesn't have enough of each character, return false early

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                // WHY: Only start DFS where first character matches
                if (board[r][c] == word.charAt(0) && dfs(board, r, c, word, 0)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean dfs(char[][] board, int r, int c, String word, int index) {
        // WHY: All characters matched — word found
        if (index == word.length()) return true;

        // WHY: Boundary check + character match in one condition
        if (r < 0 || r >= board.length || c < 0 || c >= board[0].length
                || board[r][c] != word.charAt(index)) {
            return false;
        }

        // CHOOSE: Mark current cell as visited by replacing with '#'
        // WHY: Avoids allocating a separate boolean[][] visited array
        char temp = board[r][c];
        board[r][c] = '#';

        // EXPLORE: Try all 4 directions — short-circuit with ||
        boolean found = dfs(board, r + 1, c, word, index + 1)
                     || dfs(board, r - 1, c, word, index + 1)
                     || dfs(board, r, c + 1, word, index + 1)
                     || dfs(board, r, c - 1, word, index + 1);

        // UNCHOOSE: Restore original character (backtrack)
        board[r][c] = temp;

        return found;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Word exists — "ABCCED"
        char[][] b1 = {
            {'A','B','C','E'},
            {'S','F','C','S'},
            {'A','D','E','E'}
        };
        System.out.println("ABCCED: " + exist(b1, "ABCCED"));   // true

        // Test 2: Word exists — "SEE"
        char[][] b2 = {
            {'A','B','C','E'},
            {'S','F','C','S'},
            {'A','D','E','E'}
        };
        System.out.println("SEE: " + exist(b2, "SEE"));         // true

        // Test 3: Word does not exist — "ABCB" (can't reuse B)
        char[][] b3 = {
            {'A','B','C','E'},
            {'S','F','C','S'},
            {'A','D','E','E'}
        };
        System.out.println("ABCB: " + exist(b3, "ABCB"));       // false

        // Test 4: Single cell
        char[][] b4 = {{'A'}};
        System.out.println("Single A find A: " + exist(b4, "A"));   // true
        System.out.println("Single A find B: " + exist(b4, "B"));   // false

        // Test 5: Full grid path
        char[][] b5 = {
            {'A','B'},
            {'C','D'}
        };
        System.out.println("ABDC: " + exist(b5, "ABDC"));       // true
        System.out.println("ABCD: " + exist(b5, "ABCD"));       // false
    }
}
