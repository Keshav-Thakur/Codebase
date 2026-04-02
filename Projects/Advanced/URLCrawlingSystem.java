import java.util.*;
import java.util.concurrent.*;
import java.net.*;
import java.security.*;

/**
 * ============================================================
 * SCALABLE URL CRAWLING SYSTEM
 * ============================================================
 *
 * CONCEPT: Simulates a web crawler that discovers, fetches, and
 * indexes URLs in breadth-first order. Handles URL frontier,
 * deduplication, politeness (rate limiting per domain), and
 * content extraction.
 *
 * SYSTEM DESIGN — "Design a Web Crawler":
 * ┌──────────────────────────────────────────────────────────┐
 * │ COMPONENTS:                                              │
 * │ 1. URL Frontier (priority queue of URLs to visit)        │
 * │ 2. Deduplication (seen URLs + content fingerprints)      │
 * │ 3. DNS Resolver (cache DNS lookups)                      │
 * │ 4. Fetcher (HTTP client, respects robots.txt)            │
 * │ 5. Parser (extract links from HTML)                      │
 * │ 6. Content Store (save crawled content)                  │
 * │ 7. Politeness: Rate limit per domain (back-off queue)    │
 * │                                                          │
 * │ SCALING: Multiple crawler threads, each with own frontier│
 * │ partition (by domain hash). Kafka/SQS for URL queue.     │
 * └──────────────────────────────────────────────────────────┘
 *
 * DATA STRUCTURES:
 * ┌─────────────────────┬──────────────────────────────────┐
 * │ PriorityQueue       │ URL frontier (priority by depth) │
 * │ HashSet             │ Visited URL deduplication         │
 * │ HashMap             │ DNS cache, domain timestamps     │
 * │ BlockingQueue       │ Thread-safe URL handoff           │
 * │ ConcurrentHashMap   │ Content fingerprint store         │
 * └─────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class URLCrawlingSystem {

    // ==================== CRAWL ITEM ====================

    static class CrawlItem implements Comparable<CrawlItem> {
        String url;
        int depth;
        String parentUrl;
        int priority; // Lower = higher priority

        CrawlItem(String url, int depth, String parentUrl) {
            this.url = url;
            this.depth = depth;
            this.parentUrl = parentUrl;
            this.priority = depth; // BFS: priority by depth
        }

        @Override
        public int compareTo(CrawlItem other) { return Integer.compare(this.priority, other.priority); }
    }

    /** Crawled page content */
    static class CrawledPage {
        String url;
        String domain;
        String title;
        String contentSnippet;
        String contentHash;
        int linkCount;
        long crawlTime;
        int depth;

        CrawledPage(String url, String title, String content, int linkCount, int depth) {
            this.url = url;
            this.domain = extractDomain(url);
            this.title = title;
            this.contentSnippet = content.length() > 100 ? content.substring(0, 100) + "..." : content;
            this.contentHash = hash(content);
            this.linkCount = linkCount;
            this.crawlTime = System.currentTimeMillis();
            this.depth = depth;
        }
    }

    // ==================== CORE DATA STRUCTURES ====================

    /**
     * URL FRONTIER — Priority queue of URLs to crawl
     * INTERVIEW: BFS order using priority queue.
     * Real crawlers use multi-queue: one per domain for politeness.
     */
    private PriorityQueue<CrawlItem> frontier = new PriorityQueue<>();

    /**
     * VISITED SET — Deduplication via URL normalization
     * INTERVIEW: Must normalize URLs before checking:
     * - Remove trailing slashes
     * - Lowercase domain
     * - Remove fragment (#anchor)
     * - Sort query parameters
     */
    private Set<String> visitedUrls = ConcurrentHashMap.newKeySet();

    /**
     * CONTENT FINGERPRINTS — Detect duplicate content at different URLs
     * INTERVIEW: Same page at multiple URLs? Use content hash (MD5/SHA).
     */
    private Set<String> contentFingerprints = ConcurrentHashMap.newKeySet();

    /** DNS Cache — Avoid repeated DNS lookups */
    private Map<String, String> dnsCache = new ConcurrentHashMap<>();

    /** Domain politeness: domain → last crawl timestamp */
    private Map<String, Long> domainLastAccess = new ConcurrentHashMap<>();
    private long politenessDelayMs = 1000; // 1 second between requests to same domain

    /** Crawled pages store */
    private List<CrawledPage> crawledPages = new ArrayList<>();

    /** Stats */
    private int totalFetched = 0, totalDuplicates = 0, totalErrors = 0;

    // Configuration
    private int maxDepth;
    private int maxPages;

    // Simulated web graph
    private Map<String, String[]> webGraph = new HashMap<>();
    private Map<String, String> pageContent = new HashMap<>();

    public URLCrawlingSystem(int maxDepth, int maxPages) {
        this.maxDepth = maxDepth;
        this.maxPages = maxPages;
    }

    // ==================== URL PROCESSING ====================

    /**
     * NORMALIZE URL — Canonical form for deduplication
     * INTERVIEW: Critical for avoiding recrawling the same page.
     */
    public static String normalizeUrl(String url) {
        url = url.trim().toLowerCase();
        // Remove trailing slash
        if (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        // Remove fragment
        int hashIdx = url.indexOf('#');
        if (hashIdx > 0) url = url.substring(0, hashIdx);
        // Remove www. prefix
        url = url.replace("://www.", "://");
        return url;
    }

    /** Extract domain from URL */
    public static String extractDomain(String url) {
        url = url.replace("https://", "").replace("http://", "");
        int slashIdx = url.indexOf('/');
        return slashIdx > 0 ? url.substring(0, slashIdx) : url;
    }

    // ==================== POLITENESS ====================

    /**
     * CHECK POLITENESS — Rate limit per domain
     * INTERVIEW: Web crawlers MUST be polite. robots.txt defines
     * rules. Crawl-delay specifies minimum time between requests.
     * Without politeness → IP ban, legal issues, server overload.
     */
    private boolean canCrawlDomain(String domain) {
        Long lastAccess = domainLastAccess.get(domain);
        if (lastAccess == null) return true;
        return (System.currentTimeMillis() - lastAccess) >= politenessDelayMs;
    }

    private void markDomainAccessed(String domain) {
        domainLastAccess.put(domain, System.currentTimeMillis());
    }

    // ==================== CRAWLING ENGINE ====================

    /**
     * CRAWL — BFS traversal of the web graph
     *
     * INTERVIEW WALKTHROUGH:
     * 1. Add seed URLs to frontier
     * 2. While frontier not empty and under page limit:
     *    a. Pop highest-priority URL
     *    b. Check: visited? depth limit? politeness?
     *    c. Fetch page (simulate HTTP GET)
     *    d. Check content duplication (fingerprint)
     *    e. Extract links → add new URLs to frontier
     *    f. Store crawled content
     */
    public void crawl(List<String> seedUrls) {
        System.out.println("  Starting crawl with " + seedUrls.size() + " seed URLs...");
        System.out.println("  Max depth: " + maxDepth + " | Max pages: " + maxPages);
        System.out.println("  " + "-".repeat(55));

        // Add seeds to frontier
        for (String url : seedUrls) {
            String normalized = normalizeUrl(url);
            frontier.offer(new CrawlItem(normalized, 0, null));
        }

        while (!frontier.isEmpty() && totalFetched < maxPages) {
            CrawlItem item = frontier.poll();
            String normalized = normalizeUrl(item.url);

            // Skip if already visited
            if (visitedUrls.contains(normalized)) continue;
            // Skip if too deep
            if (item.depth > maxDepth) continue;
            // Check politeness
            String domain = extractDomain(normalized);
            if (!canCrawlDomain(domain)) {
                frontier.offer(item); // Re-queue
                continue;
            }

            // Mark as visited BEFORE fetching (prevent duplicates in queue)
            visitedUrls.add(normalized);
            markDomainAccessed(domain);

            // Fetch page (simulated)
            CrawledPage page = fetchPage(item);
            if (page == null) { totalErrors++; continue; }

            // Content deduplication
            if (contentFingerprints.contains(page.contentHash)) {
                totalDuplicates++;
                System.out.printf("  [DUP]  depth=%d  %s%n", item.depth, normalized);
                continue;
            }
            contentFingerprints.add(page.contentHash);

            // Store crawled page
            crawledPages.add(page);
            totalFetched++;

            System.out.printf("  [%3d]  depth=%d  links=%d  %s%n",
                totalFetched, item.depth, page.linkCount, normalized);

            // Extract and enqueue outgoing links
            String[] outLinks = webGraph.getOrDefault(normalized, new String[0]);
            for (String link : outLinks) {
                String normLink = normalizeUrl(link);
                if (!visitedUrls.contains(normLink)) {
                    frontier.offer(new CrawlItem(normLink, item.depth + 1, normalized));
                }
            }
        }

        System.out.println("\n  Crawl complete!");
    }

    /** SIMULATE FETCHING — In real system this would be HTTP GET */
    private CrawledPage fetchPage(CrawlItem item) {
        String content = pageContent.getOrDefault(item.url, "Default page content for " + item.url);
        String title = "Page: " + item.url;
        String[] links = webGraph.getOrDefault(item.url, new String[0]);
        return new CrawledPage(item.url, title, content, links.length, item.depth);
    }

    // ==================== CONTENT FINGERPRINTING ====================

    /**
     * HASH — Generate content fingerprint
     * INTERVIEW: Use MD5/SHA-256 for content deduplication.
     * Two different URLs serving identical content → skip the duplicate.
     * Real systems use SimHash for near-duplicate detection.
     */
    private static String hash(String content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(content.getBytes());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(8, digest.length); i++) {
                sb.append(String.format("%02x", digest[i]));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return String.valueOf(content.hashCode());
        }
    }

    // ==================== SIMULATED WEB GRAPH ====================

    /** Build a simulated website structure for demo */
    public void addPage(String url, String content, String... outLinks) {
        String normalized = normalizeUrl(url);
        pageContent.put(normalized, content);
        String[] normalizedLinks = new String[outLinks.length];
        for (int i = 0; i < outLinks.length; i++) normalizedLinks[i] = normalizeUrl(outLinks[i]);
        webGraph.put(normalized, normalizedLinks);
    }

    // ==================== ANALYTICS ====================

    public void showCrawlReport() {
        System.out.println("\n  ╔══════════════════════════════════════════════╗");
        System.out.println("  ║           WEB CRAWLER REPORT                 ║");
        System.out.println("  ╠══════════════════════════════════════════════╣");
        System.out.printf("  ║  Pages fetched:     %-25d ║%n", totalFetched);
        System.out.printf("  ║  Duplicates skipped: %-24d ║%n", totalDuplicates);
        System.out.printf("  ║  Errors:            %-25d ║%n", totalErrors);
        System.out.printf("  ║  URLs in frontier:  %-25d ║%n", frontier.size());
        System.out.printf("  ║  Unique domains:    %-25d ║%n", domainLastAccess.size());
        System.out.println("  ╚══════════════════════════════════════════════╝");

        // Depth distribution
        Map<Integer, Integer> depthDist = new TreeMap<>();
        for (CrawledPage p : crawledPages) depthDist.merge(p.depth, 1, Integer::sum);
        System.out.println("\n  Pages by depth:");
        for (var e : depthDist.entrySet())
            System.out.printf("    Depth %d: %d pages%n", e.getKey(), e.getValue());

        // Domain distribution
        Map<String, Integer> domainDist = new HashMap<>();
        for (CrawledPage p : crawledPages) domainDist.merge(p.domain, 1, Integer::sum);
        System.out.println("\n  Pages by domain:");
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(domainDist.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        for (var e : sorted) System.out.printf("    %-30s  %d pages%n", e.getKey(), e.getValue());

        // Show crawled URLs
        System.out.println("\n  Crawled URLs:");
        for (CrawledPage p : crawledPages) {
            System.out.printf("    [depth=%d] %s  (%d links)%n", p.depth, p.url, p.linkCount);
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Scalable URL Crawling System =====\n");

        URLCrawlingSystem crawler = new URLCrawlingSystem(3, 50);

        // Build simulated web — a network of pages with links
        // Site: example.com
        crawler.addPage("https://example.com",
            "Homepage of Example.com - Learn programming",
            "https://example.com/about", "https://example.com/courses",
            "https://example.com/blog", "https://docs.example.com");

        crawler.addPage("https://example.com/about",
            "About Example.com - Founded in 2020",
            "https://example.com", "https://example.com/team");

        crawler.addPage("https://example.com/courses",
            "Courses: Java, Python, System Design",
            "https://example.com/courses/java", "https://example.com/courses/python",
            "https://example.com/courses/system-design");

        crawler.addPage("https://example.com/courses/java",
            "Java course: Collections, Streams, Concurrency",
            "https://example.com/courses", "https://example.com/courses/java/collections");

        crawler.addPage("https://example.com/courses/python",
            "Python course: Flask, Django, Data Science",
            "https://example.com/courses");

        crawler.addPage("https://example.com/courses/system-design",
            "System Design: Load Balancing, Caching, Databases",
            "https://example.com/courses", "https://blog.example.com/system-design-tips");

        crawler.addPage("https://example.com/courses/java/collections",
            "Java Collections deep dive",
            "https://example.com/courses/java");

        crawler.addPage("https://example.com/blog",
            "Blog: Latest articles on tech",
            "https://example.com/blog/redis-internals",
            "https://example.com/blog/uber-system-design");

        crawler.addPage("https://example.com/blog/redis-internals",
            "How Redis works internally - data structures and persistence",
            "https://example.com/blog");

        crawler.addPage("https://example.com/blog/uber-system-design",
            "Designing Uber: matching, surge pricing, geospatial",
            "https://example.com/blog");

        crawler.addPage("https://example.com/team",
            "Our team of engineers", "https://example.com/about");

        // Site: docs.example.com
        crawler.addPage("https://docs.example.com",
            "Documentation portal",
            "https://docs.example.com/api", "https://docs.example.com/guide");

        crawler.addPage("https://docs.example.com/api",
            "API Reference documentation", "https://docs.example.com");

        crawler.addPage("https://docs.example.com/guide",
            "Getting started guide", "https://docs.example.com");

        // Site: blog.example.com
        crawler.addPage("https://blog.example.com/system-design-tips",
            "10 System Design tips for interviews",
            "https://example.com");

        // Start crawling from seed URL
        System.out.println("--- Starting BFS Crawl ---\n");
        crawler.crawl(Arrays.asList("https://example.com"));

        // Show report
        crawler.showCrawlReport();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Crawl new seed  2. Show report  3. Show visited  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Seed URL: ");
                    crawler.crawl(Arrays.asList(scanner.nextLine())); break;
                case 2: crawler.showCrawlReport(); break;
                case 3:
                    System.out.println("Visited URLs: " + crawler.visitedUrls.size());
                    for (String u : crawler.visitedUrls) System.out.println("  " + u); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
