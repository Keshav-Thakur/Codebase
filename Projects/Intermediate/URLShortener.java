import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * ============================================================
 * URL SHORTENER (like TinyURL / bit.ly)
 * ============================================================
 *
 * CONCEPT: Convert long URLs to short codes and resolve them back.
 * Uses Base62 encoding (a-z, A-Z, 0-9) and HashMap for bidirectional mapping.
 *
 * SYSTEM DESIGN (Interview favorite):
 * - Encode: long URL → unique short code
 * - Decode: short code → original long URL
 * - Handle collisions (same URL → same short code)
 *
 * ENCODING STRATEGY:
 * - Auto-increment counter → Base62 conversion
 * - Base62 chars: 0-9, a-z, A-Z (62 chars)
 * - 6-char code = 62^6 = ~56 billion unique URLs
 * - 7-char code = 62^7 = ~3.5 trillion unique URLs
 *
 * DATA STRUCTURES:
 * - HashMap<String, String> urlToCode  (long → short, for dedup)
 * - HashMap<String, String> codeToUrl  (short → long, for lookup)
 *
 * TIME COMPLEXITY: O(1) for encode and decode (HashMap)
 *
 * INTERVIEW FOLLOW-UPS:
 * - How to handle distributed systems? (Zookeeper for counter ranges)
 * - How to handle expiration? (TTL with scheduled cleanup)
 * - How to handle analytics? (Click counter per short URL)
 * - What if counter overflows? (Use multiple servers with ID ranges)
 * ============================================================
 */
public class URLShortener {

    // Base62 characters for encoding
    private static final String BASE62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String BASE_URL = "https://short.url/";

    // Auto-increment counter — each new URL gets the next number
    // INTERVIEW: In distributed systems, use a distributed counter
    // (e.g., Snowflake ID, Zookeeper, or database auto-increment)
    private long counter = 100000; // Start from a larger number for 3+ char codes

    // Bidirectional mapping for O(1) in both directions
    private Map<String, String> urlToCode = new HashMap<>(); // long URL → short code
    private Map<String, String> codeToUrl = new HashMap<>(); // short code → long URL

    // Analytics: track click counts per short URL
    private Map<String, Integer> clickCounts = new HashMap<>();

    /**
     * ENCODE — Convert long URL to short URL: O(1)
     *
     * INTERVIEW WALKTHROUGH:
     * 1. Check if URL already shortened (deduplication)
     * 2. If new → increment counter, convert to Base62
     * 3. Store mappings in both HashMaps
     */
    public String encode(String longUrl) {
        // Dedup: if URL already shortened, return existing code
        if (urlToCode.containsKey(longUrl)) {
            return BASE_URL + urlToCode.get(longUrl);
        }

        // Generate new short code using Base62 encoding of counter
        counter++;
        String shortCode = toBase62(counter);

        // Store bidirectional mapping
        urlToCode.put(longUrl, shortCode);
        codeToUrl.put(shortCode, longUrl);
        clickCounts.put(shortCode, 0);

        return BASE_URL + shortCode;
    }

    /**
     * DECODE — Resolve short URL to original: O(1)
     *
     * INTERVIEW: In production, also log analytics here
     * (timestamp, IP, user-agent, referrer)
     */
    public String decode(String shortUrl) {
        String code = shortUrl.replace(BASE_URL, "");
        String longUrl = codeToUrl.get(code);

        if (longUrl != null) {
            // Track click analytics
            clickCounts.merge(code, 1, Integer::sum);
        }
        return longUrl;
    }

    /**
     * BASE62 ENCODING — Convert a number to Base62 string
     *
     * INTERVIEW: Same concept as converting decimal to any base.
     * Repeatedly divide by 62 and use remainder as index into charset.
     *
     * Example: 100001 in Base62:
     *   100001 % 62 = 53 → 'R'
     *   100001 / 62 = 1612
     *   1612 % 62 = 0 → '0'
     *   1612 / 62 = 26
     *   26 % 62 = 26 → 'q'
     *   Result: "q0R"
     */
    private String toBase62(long num) {
        StringBuilder sb = new StringBuilder();
        while (num > 0) {
            int remainder = (int) (num % 62);
            sb.append(BASE62.charAt(remainder));
            num /= 62;
        }
        // Reverse because we built it backwards (least significant first)
        return sb.reverse().toString();
    }

    /**
     * BASE62 DECODING — Convert Base62 string back to number
     * INTERVIEW: Reverse of encoding — multiply and accumulate.
     */
    private long fromBase62(String code) {
        long result = 0;
        for (char ch : code.toCharArray()) {
            result = result * 62 + BASE62.indexOf(ch);
        }
        return result;
    }

    public int getClickCount(String shortCode) {
        return clickCounts.getOrDefault(shortCode, 0);
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== URL Shortener =====\n");

        URLShortener shortener = new URLShortener();

        // Demo
        String[] urls = {
            "https://www.google.com/search?q=data+structures+tutorial",
            "https://leetcode.com/problems/lru-cache/",
            "https://github.com/user/repository/blob/main/README.md",
            "https://www.google.com/search?q=data+structures+tutorial" // Duplicate
        };

        System.out.println("--- Encoding ---");
        for (String url : urls) {
            String shortUrl = shortener.encode(url);
            System.out.println("Long:  " + url);
            System.out.println("Short: " + shortUrl);
            System.out.println();
        }

        System.out.println("--- Decoding ---");
        String testShort = shortener.encode("https://leetcode.com/problems/lru-cache/");
        System.out.println("Decoding: " + testShort);
        System.out.println("Result:   " + shortener.decode(testShort));

        // Simulate clicks
        shortener.decode(testShort);
        shortener.decode(testShort);
        String code = testShort.replace("https://short.url/", "");
        System.out.println("Click count: " + shortener.getClickCount(code));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Shorten URL  2. Resolve URL  3. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt();
            scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Enter long URL: ");
                    String longUrl = scanner.nextLine();
                    System.out.println("Short URL: " + shortener.encode(longUrl));
                    break;
                case 2:
                    System.out.print("Enter short URL: ");
                    String shortU = scanner.nextLine();
                    String result = shortener.decode(shortU);
                    System.out.println(result != null ? "Original: " + result : "Not found!");
                    break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
