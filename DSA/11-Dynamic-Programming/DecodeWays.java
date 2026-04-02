/*
 * PROBLEM: 91. Decode Ways (Medium)
 * https://leetcode.com/problems/decode-ways/
 *
 * A message containing letters A-Z is encoded: 'A'→1, 'B'→2, ..., 'Z'→26.
 * Given a string of digits, return the number of ways to decode it.
 *
 * BRUTE FORCE — Recursion
 * At each position, try decoding 1 digit or 2 digits (if valid).
 * Time: O(2^N) — binary branching
 *
 * OPTIMAL APPROACH — Bottom-Up DP
 * Step 1: Define state → dp[i] = number of ways to decode s[0..i-1]
 * Step 2: Transition  →
 *   If s[i-1] != '0': dp[i] += dp[i-1]
 *     (single digit 1-9 is valid mapping)
 *   If s[i-2..i-1] forms 10-26: dp[i] += dp[i-2]
 *     (two digit 10-26 is valid mapping)
 * Step 3: Base case  → dp[0] = 1 (empty prefix = 1 way)
 * Step 4: Answer     → dp[n]
 *
 * DRY RUN (s = "226"):
 * dp[0] = 1 (base)
 * dp[1] = 1 (s[0]='2' → valid single digit → dp[0] = 1)
 * dp[2] = dp[1] + dp[0] = 2
 *   s[1]='2' valid single → dp[1]=1
 *   "22" = 22 ≤ 26 valid pair → dp[0]=1
 * dp[3] = dp[2] + dp[1] = 3
 *   s[2]='6' valid single → dp[2]=2
 *   "26" = 26 ≤ 26 valid pair → dp[1]=1
 * Answer: 3 → "2|2|6", "22|6", "2|26"
 *
 * DRY RUN (s = "206"):
 * dp[0] = 1
 * dp[1] = 1 (s[0]='2' valid)
 * dp[2]: s[1]='0' → single NOT valid (0 alone invalid)
 *        "20" = 20, valid pair → dp[0]=1 → dp[2] = 1
 * dp[3]: s[2]='6' valid → dp[2]=1.  "06"=6 but leading zero → NOT valid pair
 *        dp[3] = 1
 * Answer: 1 → "20|6"
 *
 * EDGE CASES:
 * - Starts with '0' → return 0 (no valid decoding)
 * - Contains "00" → return 0
 * - "10", "20" → valid (J, T), but "30"-"90" → invalid
 * - All '1's → Fibonacci-like growth
 *
 * INTERVIEW TIPS:
 * - The tricky part is handling '0' — it's ONLY valid as part of 10 or 20
 * - This is similar to Climbing Stairs but with validity constraints
 * - Common mistake: forgetting that '0' alone is not a valid character
 * - Optimize to O(1) space with two variables
 */

public class DecodeWays {

    // WHY: O(1) space — only need two previous values
    public int numDecodings(String s) {
        if (s.charAt(0) == '0') return 0; // WHY: leading zero = no valid decoding

        int prev2 = 1; // WHY: dp[0] — empty prefix has 1 way
        int prev1 = 1; // WHY: dp[1] — first char is non-zero, so 1 way

        for (int i = 2; i <= s.length(); i++) {
            int current = 0;

            // WHY: single digit decoding (1-9 are valid)
            if (s.charAt(i - 1) != '0') {
                current += prev1;
            }

            // WHY: two digit decoding (10-26 are valid)
            int twoDigit = Integer.parseInt(s.substring(i - 2, i));
            if (twoDigit >= 10 && twoDigit <= 26) {
                current += prev2;
            }

            prev2 = prev1;
            prev1 = current;
        }
        return prev1;
    }

    // INTERVIEW TIP: DP array version for clarity
    public int numDecodingsDP(String s) {
        int n = s.length();
        if (s.charAt(0) == '0') return 0;

        int[] dp = new int[n + 1];
        dp[0] = 1; // WHY: empty prefix base case
        dp[1] = 1; // WHY: first char is non-zero (checked above)

        for (int i = 2; i <= n; i++) {
            // WHY: check if single digit decode is valid
            if (s.charAt(i - 1) != '0') {
                dp[i] += dp[i - 1];
            }
            // WHY: check if two digit decode is valid (10-26)
            int twoDigit = Integer.parseInt(s.substring(i - 2, i));
            if (twoDigit >= 10 && twoDigit <= 26) {
                dp[i] += dp[i - 2];
            }
        }
        return dp[n];
    }

    // Recursive with memoization
    public int numDecodingsMemo(String s) {
        int[] memo = new int[s.length()];
        java.util.Arrays.fill(memo, -1);
        return decode(s, 0, memo);
    }

    private int decode(String s, int i, int[] memo) {
        if (i == s.length()) return 1; // WHY: successfully decoded entire string
        if (s.charAt(i) == '0') return 0; // WHY: can't start with 0
        if (memo[i] != -1) return memo[i];

        int ways = decode(s, i + 1, memo); // WHY: decode single digit
        if (i + 1 < s.length()) {
            int twoDigit = Integer.parseInt(s.substring(i, i + 2));
            if (twoDigit <= 26) {
                ways += decode(s, i + 2, memo); // WHY: decode two digits
            }
        }
        memo[i] = ways;
        return ways;
    }

    public static void main(String[] args) {
        DecodeWays sol = new DecodeWays();

        // Test 1: Multiple decodings
        assert sol.numDecodings("226") == 3 : "Test 1 failed";
        System.out.println("Test 1 passed: \"226\" → " + sol.numDecodings("226"));

        // Test 2: Contains zero
        assert sol.numDecodings("206") == 1 : "Test 2 failed";
        System.out.println("Test 2 passed: \"206\" → " + sol.numDecodings("206"));

        // Test 3: Leading zero
        assert sol.numDecodings("06") == 0 : "Test 3 failed";
        System.out.println("Test 3 passed: \"06\" → 0");

        // Test 4: Single digit
        assert sol.numDecodings("1") == 1 : "Test 4 failed";
        System.out.println("Test 4 passed: \"1\" → 1");

        // Test 5: "10"
        assert sol.numDecodings("10") == 1 : "Test 5 failed";
        System.out.println("Test 5 passed: \"10\" → 1");

        // Test 6: "12" has 2 ways (1,2 or 12)
        assert sol.numDecodings("12") == 2 : "Test 6 failed";
        System.out.println("Test 6 passed: \"12\" → 2");

        // Test 7: All approaches agree
        String[] cases = {"226", "12", "123", "1111", "27", "10", "2101"};
        for (String c : cases) {
            int a = sol.numDecodings(c);
            int b = sol.numDecodingsDP(c);
            int d = sol.numDecodingsMemo(c);
            assert a == b && b == d : "Mismatch at " + c;
        }
        System.out.println("Test 7 passed: all approaches agree");

        // Test 8: "27" — 2 can pair with... 27 > 26 so only 1 way
        assert sol.numDecodings("27") == 1 : "Test 8 failed";
        System.out.println("Test 8 passed: \"27\" → 1");

        System.out.println("\nAll tests passed!");
    }
}
