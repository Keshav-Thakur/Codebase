import java.util.*;

/**
 * ============================================================
 * STOCK PRICE TRACKER
 * ============================================================
 *
 * CONCEPT: Tracks stock prices over time with O(1) or O(log n)
 * operations for common queries: current price, min, max,
 * average, and price-at-time lookups. Combines multiple data
 * structures for optimal query performance.
 *
 * KEY INTERVIEW TOPICS:
 * - LeetCode #2034: Stock Price Fluctuation
 * - TreeMap for ordered values with instant min/max
 * - HashMap for O(1) timestamp → price lookup
 * - Sliding window for moving averages
 * - Design trade-offs: update speed vs query speed
 *
 * DATA STRUCTURES USED:
 * ┌──────────────────┬──────────────────────────────────────┐
 * │ Structure        │ Purpose                              │
 * ├──────────────────┼──────────────────────────────────────┤
 * │ HashMap          │ timestamp → price (O(1) lookup)      │
 * │ TreeMap (prices) │ price → count (O(log n) min/max)     │
 * │ TreeMap (time)   │ sorted timestamps (O(log n) latest)  │
 * │ Deque            │ Sliding window for moving avg         │
 * │ ArrayDeque       │ Monotonic stack for spans             │
 * └──────────────────┴──────────────────────────────────────┘
 *
 * COMPLEXITY:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Operation            │ Time                             │
 * ├──────────────────────┼──────────────────────────────────┤
 * │ Update price         │ O(log n) — TreeMap insert        │
 * │ Get current price    │ O(log n) — TreeMap.lastKey()     │
 * │ Get min/max          │ O(log n) — TreeMap first/last    │
 * │ Get price at time    │ O(1) — HashMap lookup            │
 * │ Moving average       │ O(1) — maintained with window    │
 * │ Stock span           │ O(1) amortized — monotonic stack │
 * └──────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class StockPriceTracker {

    // ==================== CORE DATA STRUCTURES ====================

    /**
     * TIMESTAMP → PRICE mapping
     * INTERVIEW: HashMap for O(1) lookup by timestamp
     */
    private Map<Integer, Double> timestampPrice = new HashMap<>();

    /**
     * PRICE → COUNT (TreeMap)
     * INTERVIEW: TreeMap keeps prices sorted.
     * firstKey() = minimum, lastKey() = maximum
     * The count handles duplicates (multiple timestamps with same price).
     *
     * Why count? When a price is CORRECTED (updated), we decrement
     * the old price's count. If count reaches 0, remove the entry.
     */
    private TreeMap<Double, Integer> priceCount = new TreeMap<>();

    /**
     * SORTED TIMESTAMPS (TreeMap as sorted set)
     * lastKey() = most recent timestamp = current price
     */
    private TreeMap<Integer, Double> timeIndex = new TreeMap<>();

    // For moving average
    private Deque<Double> windowPrices = new ArrayDeque<>();
    private double windowSum = 0;
    private int windowSize;

    // For stock span (monotonic stack)
    private Deque<int[]> spanStack = new ArrayDeque<>(); // [price, span]

    // Price history for display
    private List<double[]> priceHistory = new ArrayList<>(); // [timestamp, price]

    // Stats
    private double totalVolume = 0;
    private int updateCount = 0;

    public StockPriceTracker(int movingAvgWindow) {
        this.windowSize = movingAvgWindow;
    }

    // ==================== UPDATE ====================

    /**
     * UPDATE PRICE — O(log n)
     * INTERVIEW (LeetCode #2034): Handles corrections!
     * If timestamp already exists, old price is corrected to new price.
     *
     * Steps:
     * 1. If correction → decrement old price count in TreeMap
     * 2. Set new timestamp→price in HashMap
     * 3. Increment new price count in TreeMap
     */
    public void update(int timestamp, double price) {
        // Handle correction: remove old price count
        if (timestampPrice.containsKey(timestamp)) {
            double oldPrice = timestampPrice.get(timestamp);
            // Decrement count for old price
            int count = priceCount.get(oldPrice);
            if (count == 1) {
                priceCount.remove(oldPrice);
            } else {
                priceCount.put(oldPrice, count - 1);
            }
        }

        // Set new price
        timestampPrice.put(timestamp, price);
        timeIndex.put(timestamp, price);
        priceCount.merge(price, 1, Integer::sum);

        // Update moving average window
        windowPrices.addLast(price);
        windowSum += price;
        while (windowPrices.size() > windowSize) {
            windowSum -= windowPrices.pollFirst();
        }

        // Update stock span
        int span = 1;
        while (!spanStack.isEmpty() && spanStack.peek()[0] <= (int) price) {
            span += spanStack.pop()[1];
        }
        spanStack.push(new int[]{(int) price, span});

        // Track history
        priceHistory.add(new double[]{timestamp, price});
        updateCount++;
        totalVolume += price;
    }

    // ==================== QUERIES ====================

    /**
     * CURRENT PRICE — Most recent timestamp's price
     * O(log n) — TreeMap.lastEntry()
     */
    public double current() {
        if (timeIndex.isEmpty()) return 0;
        return timeIndex.lastEntry().getValue();
    }

    /**
     * MINIMUM PRICE — Across all (current) timestamps
     * O(log n) — TreeMap.firstKey()
     * INTERVIEW: firstKey() gives smallest key in TreeMap
     */
    public double minimum() {
        return priceCount.isEmpty() ? 0 : priceCount.firstKey();
    }

    /**
     * MAXIMUM PRICE — Across all (current) timestamps
     * O(log n) — TreeMap.lastKey()
     */
    public double maximum() {
        return priceCount.isEmpty() ? 0 : priceCount.lastKey();
    }

    /**
     * PRICE AT TIME — O(1) HashMap lookup
     */
    public double priceAt(int timestamp) {
        return timestampPrice.getOrDefault(timestamp, -1.0);
    }

    /**
     * MOVING AVERAGE — Maintained with sliding window
     * O(1) per query (running sum / window size)
     *
     * INTERVIEW: Sliding window technique.
     * Instead of recalculating sum each time, maintain a running sum.
     * Add new element, subtract element leaving the window.
     */
    public double movingAverage() {
        if (windowPrices.isEmpty()) return 0;
        return windowSum / windowPrices.size();
    }

    /**
     * STOCK SPAN — Number of consecutive days price was ≤ today's
     * O(1) amortized — Monotonic stack
     *
     * INTERVIEW: Stock Span Problem (classic monotonic stack)
     * Span = how many consecutive days (including today) the price
     * has been less than or equal to today's price.
     */
    public int currentSpan() {
        return spanStack.isEmpty() ? 0 : spanStack.peek()[1];
    }

    /**
     * PRICE RANGE QUERY — Prices between two timestamps
     * O(log n + k) — TreeMap.subMap gives range in O(log n)
     */
    public Map<Integer, Double> priceRange(int fromTime, int toTime) {
        return timeIndex.subMap(fromTime, true, toTime, true);
    }

    /**
     * PRICE CHANGE — Percentage change from first to current
     */
    public double priceChange() {
        if (priceHistory.size() < 2) return 0;
        double first = priceHistory.get(0)[1];
        double last = current();
        return ((last - first) / first) * 100;
    }

    /**
     * VOLATILITY — Standard deviation of prices (simple)
     */
    public double volatility() {
        if (priceHistory.size() < 2) return 0;
        double mean = totalVolume / updateCount;
        double sumSqDiff = 0;
        for (double[] entry : priceHistory) {
            double diff = entry[1] - mean;
            sumSqDiff += diff * diff;
        }
        return Math.sqrt(sumSqDiff / updateCount);
    }

    // ==================== DISPLAY ====================

    public void showDashboard(String ticker) {
        System.out.println("\n  ╔══════════════════════════════════════════════╗");
        System.out.printf("  ║  Stock: %-10s                            ║%n", ticker);
        System.out.println("  ╠══════════════════════════════════════════════╣");
        System.out.printf("  ║  Current:    $%-10.2f                     ║%n", current());
        System.out.printf("  ║  Min:        $%-10.2f                     ║%n", minimum());
        System.out.printf("  ║  Max:        $%-10.2f                     ║%n", maximum());
        System.out.printf("  ║  Moving Avg: $%-10.2f  (window=%d)        ║%n", movingAverage(), windowSize);
        System.out.printf("  ║  Change:     %+.2f%%                        ║%n", priceChange());
        System.out.printf("  ║  Volatility: $%-10.2f                     ║%n", volatility());
        System.out.printf("  ║  Span:       %-3d days                       ║%n", currentSpan());
        System.out.printf("  ║  Updates:    %-5d                           ║%n", updateCount);
        System.out.println("  ╚══════════════════════════════════════════════╝");
    }

    /**
     * ASCII CHART — Simple price chart
     */
    public void showChart(int width) {
        if (priceHistory.isEmpty()) return;

        double min = minimum();
        double max = maximum();
        double range = max - min;
        if (range == 0) range = 1;

        System.out.println("\n  Price Chart:");
        System.out.printf("  $%.2f ┐%n", max);

        // Show last 'width' data points
        int start = Math.max(0, priceHistory.size() - width);
        int height = 10;

        for (int row = height; row >= 0; row--) {
            double threshold = min + (range * row / height);
            StringBuilder line = new StringBuilder();
            line.append(String.format("  %6s │", row == height / 2 ? String.format("$%.0f", (max + min) / 2) : ""));

            for (int i = start; i < priceHistory.size(); i++) {
                double price = priceHistory.get(i)[1];
                double normalized = (price - min) / range * height;
                if (Math.abs(normalized - row) < 0.5) {
                    line.append("●");
                } else if (normalized > row) {
                    line.append("│");
                } else {
                    line.append(" ");
                }
            }
            System.out.println(line);
        }

        System.out.printf("  $%.2f ┘", min);
        System.out.print("└");
        System.out.println("─".repeat(Math.min(width, priceHistory.size())));
    }

    public void showHistory(int lastN) {
        System.out.println("\n  Recent Price History:");
        System.out.printf("  %-12s  %-10s  %-10s%n", "Timestamp", "Price", "Change");
        System.out.println("  " + "-".repeat(35));

        int start = Math.max(0, priceHistory.size() - lastN);
        for (int i = start; i < priceHistory.size(); i++) {
            double[] entry = priceHistory.get(i);
            String change = "";
            if (i > 0) {
                double diff = entry[1] - priceHistory.get(i - 1)[1];
                change = String.format("%+.2f", diff);
            }
            System.out.printf("  T=%-9.0f  $%-9.2f  %s%n", entry[0], entry[1], change);
        }
    }

    // ==================== ALERT SYSTEM ====================

    private double alertHigh = Double.MAX_VALUE;
    private double alertLow = 0;

    public void setAlert(double low, double high) {
        this.alertLow = low;
        this.alertHigh = high;
        System.out.printf("  Alert set: notify if price < $%.2f or > $%.2f%n", low, high);
    }

    private void checkAlerts(double price) {
        if (price >= alertHigh) {
            System.out.printf("  🔔 ALERT: Price $%.2f exceeded high threshold $%.2f!%n", price, alertHigh);
        }
        if (price <= alertLow) {
            System.out.printf("  🔔 ALERT: Price $%.2f dropped below low threshold $%.2f!%n", price, alertLow);
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Stock Price Tracker =====\n");

        StockPriceTracker tracker = new StockPriceTracker(5); // 5-period moving avg

        // Simulate stock price updates
        double[] prices = {
            150.00, 152.50, 151.75, 155.00, 153.25,
            156.00, 158.50, 157.00, 160.25, 159.00,
            162.50, 161.00, 165.75, 163.50, 168.00,
            166.25, 170.00, 167.50, 172.00, 169.75,
            175.50, 173.00, 178.25, 176.00, 180.00
        };

        System.out.println("--- Streaming stock prices ---");
        for (int i = 0; i < prices.length; i++) {
            tracker.update(i + 1, prices[i]);
            if (i > 0) {
                double change = prices[i] - prices[i - 1];
                System.out.printf("  T=%2d  $%.2f  (%+.2f)  MA=%.2f%n",
                    i + 1, prices[i], change, tracker.movingAverage());
            }
        }

        // Dashboard
        tracker.showDashboard("AAPL");

        // Price history
        tracker.showHistory(10);

        // Chart
        tracker.showChart(25);

        // Range query
        System.out.println("\n--- Price Range T=5 to T=10 ---");
        Map<Integer, Double> range = tracker.priceRange(5, 10);
        for (var entry : range.entrySet()) {
            System.out.printf("  T=%d: $%.2f%n", entry.getKey(), entry.getValue());
        }

        // Correction test
        System.out.println("\n--- Price Correction ---");
        System.out.println("  Before: price at T=15 = $" + tracker.priceAt(15));
        tracker.update(15, 170.00); // Correct price at T=15
        System.out.println("  After:  price at T=15 = $" + tracker.priceAt(15));
        tracker.showDashboard("AAPL");

        // Set alerts
        tracker.setAlert(160.00, 175.00);

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Update price  2. Dashboard  3. History  4. Chart  5. Range query  6. Set alert  7. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Timestamp: "); int t = scanner.nextInt();
                    System.out.print("Price: "); double p = scanner.nextDouble(); scanner.nextLine();
                    tracker.update(t, p);
                    tracker.checkAlerts(p);
                    System.out.printf("Updated T=%d → $%.2f%n", t, p);
                    break;
                case 2: tracker.showDashboard("CUSTOM"); break;
                case 3:
                    System.out.print("How many recent? "); tracker.showHistory(scanner.nextInt()); scanner.nextLine(); break;
                case 4: tracker.showChart(30); break;
                case 5:
                    System.out.print("From T="); int from = scanner.nextInt();
                    System.out.print("To T="); int to = scanner.nextInt(); scanner.nextLine();
                    Map<Integer, Double> r = tracker.priceRange(from, to);
                    for (var e : r.entrySet()) System.out.printf("  T=%d: $%.2f%n", e.getKey(), e.getValue());
                    break;
                case 6:
                    System.out.print("Low alert: "); double lo = scanner.nextDouble();
                    System.out.print("High alert: "); double hi = scanner.nextDouble(); scanner.nextLine();
                    tracker.setAlert(lo, hi); break;
                case 7: running = false; break;
            }
        }
        scanner.close();
    }
}
