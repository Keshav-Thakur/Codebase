import java.util.*;

/**
 * ============================================================
 * FRAUD DETECTION RULE ENGINE
 * ============================================================
 *
 * CONCEPT: A rule-based fraud detection system for financial
 * transactions, using configurable rules, risk scoring, velocity
 * checks, geographic anomaly detection, and pattern matching.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Fraud Detection System":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Pipeline:                                                │
 * │ 1. Transaction ingested                                 │
 * │ 2. Feature extraction (amount, location, frequency)     │
 * │ 3. Rule evaluation (configurable rules engine)          │
 * │ 4. ML model scoring (real-time inference)               │
 * │ 5. Risk score aggregation                               │
 * │ 6. Decision: APPROVE / REVIEW / BLOCK                   │
 * │ 7. Alert generation for suspicious activity             │
 * └──────────────────────────────────────────────────────────┘
 *
 * RULE TYPES:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Threshold            │ Amount > $10,000 → high risk     │
 * │ Velocity             │ > 5 txns in 1 hour → suspicious │
 * │ Geographic           │ Multiple countries in 1 hour     │
 * │ Pattern              │ Known fraud pattern matching     │
 * │ Behavioral           │ Deviation from user's norm       │
 * │ Blacklist            │ Known fraudulent merchants/IPs   │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * LATENCY: Must decide in < 100ms for real-time transactions
 * ============================================================
 */
public class FraudDetectionEngine {

    // ==================== DATA MODELS ====================

    enum Decision { APPROVED, REVIEW, BLOCKED }
    enum RiskLevel { LOW, MEDIUM, HIGH, CRITICAL }

    static class Transaction {
        String id, userId, merchantId, merchantCategory;
        double amount;
        String currency, country, city, ipAddress, deviceId;
        long timestamp;
        boolean isOnline;

        Transaction(String id, String userId, double amount, String merchantId,
                    String category, String country, String city) {
            this.id = id; this.userId = userId; this.amount = amount;
            this.merchantId = merchantId; this.merchantCategory = category;
            this.country = country; this.city = city;
            this.timestamp = System.currentTimeMillis();
            this.isOnline = true;
        }
    }

    static class FraudAlert {
        String transactionId, userId, rule;
        double riskScore;
        Decision decision;
        String reason;
        long timestamp;

        FraudAlert(String txnId, String userId, String rule, double score,
                   Decision decision, String reason) {
            this.transactionId = txnId; this.userId = userId; this.rule = rule;
            this.riskScore = score; this.decision = decision; this.reason = reason;
            this.timestamp = System.currentTimeMillis();
        }
    }

    // ==================== RULE ENGINE ====================

    /**
     * RULE INTERFACE — Strategy pattern
     *
     * INTERVIEW: Rule engine uses Strategy pattern.
     * Each rule is a function: Transaction → risk score (0-1).
     * Rules are composable and configurable at runtime.
     */
    interface FraudRule {
        String getName();
        double evaluate(Transaction txn, UserProfile profile);
    }

    static class UserProfile {
        String userId;
        double avgTransactionAmount;
        double maxTransactionAmount;
        Set<String> knownCountries = new HashSet<>();
        Set<String> knownMerchants = new HashSet<>();
        Set<String> knownDevices = new HashSet<>();
        List<Transaction> recentTransactions = new ArrayList<>();
        int totalTransactions;

        UserProfile(String userId) { this.userId = userId; }

        void addTransaction(Transaction txn) {
            recentTransactions.add(txn);
            totalTransactions++;
            // Keep only last 100 transactions
            if (recentTransactions.size() > 100) recentTransactions.remove(0);

            // Update profile stats
            double total = recentTransactions.stream().mapToDouble(t -> t.amount).sum();
            avgTransactionAmount = total / recentTransactions.size();
            maxTransactionAmount = Math.max(maxTransactionAmount, txn.amount);
            knownCountries.add(txn.country);
            knownMerchants.add(txn.merchantId);
            if (txn.deviceId != null) knownDevices.add(txn.deviceId);
        }
    }

    // ==================== FRAUD RULES ====================

    private List<FraudRule> rules = new ArrayList<>();
    private Map<String, UserProfile> userProfiles = new HashMap<>();
    private Set<String> blacklistedMerchants = new HashSet<>();
    private Set<String> blacklistedIPs = new HashSet<>();
    private List<FraudAlert> alerts = new ArrayList<>();
    private Map<String, Double> ruleWeights = new HashMap<>();

    // Decision thresholds
    private double reviewThreshold = 0.4;
    private double blockThreshold = 0.7;

    // Stats
    private int approved, reviewed, blocked, totalTxns;

    public FraudDetectionEngine() {
        initializeRules();
    }

    private void initializeRules() {
        /**
         * RULE 1: HIGH AMOUNT — Unusually large transaction
         * Score increases with amount, maxes at 1.0 for > $50K
         */
        rules.add(new FraudRule() {
            @Override public String getName() { return "HIGH_AMOUNT"; }
            @Override public double evaluate(Transaction txn, UserProfile profile) {
                if (txn.amount > 50000) return 1.0;
                if (txn.amount > 10000) return 0.7;
                if (txn.amount > 5000) return 0.4;
                if (txn.amount > 1000) return 0.2;
                return 0.0;
            }
        });
        ruleWeights.put("HIGH_AMOUNT", 0.2);

        /**
         * RULE 2: AMOUNT DEVIATION — Compared to user's average
         * INTERVIEW: Behavioral anomaly detection.
         * If txn > 3× user's average → suspicious
         */
        rules.add(new FraudRule() {
            @Override public String getName() { return "AMOUNT_DEVIATION"; }
            @Override public double evaluate(Transaction txn, UserProfile profile) {
                if (profile.avgTransactionAmount == 0) return 0.1; // New user baseline risk
                double ratio = txn.amount / profile.avgTransactionAmount;
                if (ratio > 10) return 1.0;
                if (ratio > 5) return 0.7;
                if (ratio > 3) return 0.4;
                return 0.0;
            }
        });
        ruleWeights.put("AMOUNT_DEVIATION", 0.25);

        /**
         * RULE 3: VELOCITY CHECK — Too many transactions in short time
         * INTERVIEW: Uses sliding window to count recent transactions.
         * Redis: ZADD + ZRANGEBYSCORE for time-windowed counting.
         */
        rules.add(new FraudRule() {
            @Override public String getName() { return "VELOCITY"; }
            @Override public double evaluate(Transaction txn, UserProfile profile) {
                long oneHourAgo = txn.timestamp - 3600000;
                long count = profile.recentTransactions.stream()
                    .filter(t -> t.timestamp > oneHourAgo).count();
                if (count > 10) return 1.0;
                if (count > 5) return 0.6;
                if (count > 3) return 0.3;
                return 0.0;
            }
        });
        ruleWeights.put("VELOCITY", 0.2);

        /**
         * RULE 4: GEOGRAPHIC ANOMALY — Transaction from unusual location
         * INTERVIEW: "Impossible travel" detection.
         * If user transacted in NYC 5 min ago and now in London → fraud
         */
        rules.add(new FraudRule() {
            @Override public String getName() { return "GEO_ANOMALY"; }
            @Override public double evaluate(Transaction txn, UserProfile profile) {
                if (profile.knownCountries.isEmpty()) return 0.0;
                if (!profile.knownCountries.contains(txn.country)) return 0.6;

                // Check for rapid location change
                if (!profile.recentTransactions.isEmpty()) {
                    Transaction last = profile.recentTransactions
                        .get(profile.recentTransactions.size() - 1);
                    long timeDiff = txn.timestamp - last.timestamp;
                    if (!last.country.equals(txn.country) && timeDiff < 3600000) {
                        return 0.9; // Different country within 1 hour = impossible travel
                    }
                }
                return 0.0;
            }
        });
        ruleWeights.put("GEO_ANOMALY", 0.25);

        /**
         * RULE 5: BLACKLIST CHECK — Known bad actors
         */
        rules.add(new FraudRule() {
            @Override public String getName() { return "BLACKLIST"; }
            @Override public double evaluate(Transaction txn, UserProfile profile) {
                if (blacklistedMerchants.contains(txn.merchantId)) return 1.0;
                if (txn.ipAddress != null && blacklistedIPs.contains(txn.ipAddress)) return 1.0;
                return 0.0;
            }
        });
        ruleWeights.put("BLACKLIST", 0.1);
    }

    // ==================== EVALUATION ====================

    /**
     * EVALUATE TRANSACTION — Run all rules, compute aggregate score
     *
     * INTERVIEW: Weighted scoring model.
     * finalScore = Σ(rule_score × rule_weight) / Σ(weights)
     *
     * Real systems combine rules with ML model predictions:
     * finalScore = α × rules_score + (1-α) × ml_score
     */
    public FraudAlert evaluateTransaction(Transaction txn) {
        totalTxns++;

        // Get or create user profile
        UserProfile profile = userProfiles.computeIfAbsent(
            txn.userId, k -> new UserProfile(txn.userId));

        // Evaluate all rules
        Map<String, Double> ruleScores = new LinkedHashMap<>();
        double weightedSum = 0, totalWeight = 0;

        for (FraudRule rule : rules) {
            double score = rule.evaluate(txn, profile);
            ruleScores.put(rule.getName(), score);
            double weight = ruleWeights.getOrDefault(rule.getName(), 1.0);
            weightedSum += score * weight;
            totalWeight += weight;
        }

        double finalScore = totalWeight > 0 ? weightedSum / totalWeight : 0;

        // Make decision
        Decision decision;
        if (finalScore >= blockThreshold) { decision = Decision.BLOCKED; blocked++; }
        else if (finalScore >= reviewThreshold) { decision = Decision.REVIEW; reviewed++; }
        else { decision = Decision.APPROVED; approved++; }

        // Build reason
        StringBuilder reason = new StringBuilder();
        for (var entry : ruleScores.entrySet()) {
            if (entry.getValue() > 0) {
                reason.append(entry.getKey()).append("=")
                      .append(String.format("%.2f", entry.getValue())).append(" ");
            }
        }

        // Create alert
        FraudAlert alert = new FraudAlert(txn.id, txn.userId,
            ruleScores.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("NONE"),
            finalScore, decision, reason.toString().trim());
        alerts.add(alert);

        // Update user profile
        profile.addTransaction(txn);

        // Print result
        String icon = decision == Decision.APPROVED ? "✓" :
                     decision == Decision.REVIEW ? "⚠" : "✗";
        System.out.printf("  [%s] Txn %s: $%.2f %s→%s score=%.3f %s %s%n",
            icon, txn.id, txn.amount, txn.userId, txn.merchantId,
            finalScore, decision, reason.toString().trim());

        return alert;
    }

    // ==================== MANAGEMENT ====================

    public void addBlacklistedMerchant(String merchantId) {
        blacklistedMerchants.add(merchantId);
    }

    public void addBlacklistedIP(String ip) {
        blacklistedIPs.add(ip);
    }

    // ==================== DISPLAY ====================

    public void showStats() {
        System.out.println("\n  ╔═══════════════════════════════════╗");
        System.out.println("  ║   Fraud Detection Dashboard       ║");
        System.out.println("  ╠═══════════════════════════════════╣");
        System.out.printf("  ║  Total transactions: %-13d ║%n", totalTxns);
        System.out.printf("  ║  Approved:           %-13d ║%n", approved);
        System.out.printf("  ║  Under review:       %-13d ║%n", reviewed);
        System.out.printf("  ║  Blocked:            %-13d ║%n", blocked);
        System.out.printf("  ║  Block rate:         %-12.1f%% ║%n",
            totalTxns > 0 ? (double) blocked / totalTxns * 100 : 0);
        System.out.printf("  ║  Active rules:       %-13d ║%n", rules.size());
        System.out.printf("  ║  Blacklisted merchants: %-10d ║%n", blacklistedMerchants.size());
        System.out.println("  ╚═══════════════════════════════════╝");
    }

    public void showAlerts(int lastN) {
        System.out.println("\n  Recent Alerts:");
        int start = Math.max(0, alerts.size() - lastN);
        for (int i = start; i < alerts.size(); i++) {
            FraudAlert a = alerts.get(i);
            if (a.decision != Decision.APPROVED) {
                System.out.printf("  [%s] txn=%s user=%s score=%.3f rule=%s reason=%s%n",
                    a.decision, a.transactionId, a.userId, a.riskScore, a.rule, a.reason);
            }
        }
    }

    public void showUserProfile(String userId) {
        UserProfile p = userProfiles.get(userId);
        if (p == null) { System.out.println("  User not found!"); return; }
        System.out.printf("\n  User: %s | Txns: %d | Avg: $%.2f | Max: $%.2f%n",
            p.userId, p.totalTransactions, p.avgTransactionAmount, p.maxTransactionAmount);
        System.out.printf("  Countries: %s | Merchants: %d%n",
            p.knownCountries, p.knownMerchants.size());
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Fraud Detection Rule Engine =====\n");

        FraudDetectionEngine engine = new FraudDetectionEngine();

        // Blacklist some merchants
        engine.addBlacklistedMerchant("merch_scam_01");
        engine.addBlacklistedIP("198.51.100.0");

        // Build user history
        System.out.println("--- Building normal transaction history ---");
        String[] normalMerchants = {"grocery_store", "gas_station", "coffee_shop", "restaurant"};
        Random rand = new Random(42);
        for (int i = 0; i < 10; i++) {
            double amount = 10 + rand.nextInt(100);
            engine.evaluateTransaction(new Transaction(
                "txn_" + i, "user_alice", amount,
                normalMerchants[rand.nextInt(normalMerchants.length)],
                "retail", "US", "New York"));
        }

        // Suspicious transactions
        System.out.println("\n--- Suspicious Transactions ---");

        // High amount
        engine.evaluateTransaction(new Transaction(
            "txn_100", "user_alice", 25000, "luxury_watches", "luxury", "US", "New York"));

        // Different country (geo anomaly)
        engine.evaluateTransaction(new Transaction(
            "txn_101", "user_alice", 500, "souvenir_shop", "retail", "RU", "Moscow"));

        // Blacklisted merchant
        engine.evaluateTransaction(new Transaction(
            "txn_102", "user_bob", 100, "merch_scam_01", "online", "US", "LA"));

        // Velocity attack — many rapid transactions
        System.out.println("\n--- Velocity Attack Simulation ---");
        for (int i = 0; i < 8; i++) {
            engine.evaluateTransaction(new Transaction(
                "txn_v" + i, "user_charlie", 200 + rand.nextInt(300),
                "online_shop_" + i, "ecommerce", "US", "Chicago"));
        }

        // Stats
        engine.showStats();
        engine.showAlerts(10);
        engine.showUserProfile("user_alice");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Submit txn  2. Stats  3. Alerts  4. User profile  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("User ID: "); String uid = scanner.nextLine();
                    System.out.print("Amount: "); double amt = scanner.nextDouble(); scanner.nextLine();
                    System.out.print("Merchant: "); String merch = scanner.nextLine();
                    System.out.print("Country: "); String country = scanner.nextLine();
                    engine.evaluateTransaction(new Transaction(
                        "txn_" + System.currentTimeMillis(), uid, amt, merch, "manual", country, ""));
                    break;
                case 2: engine.showStats(); break;
                case 3: engine.showAlerts(10); break;
                case 4: System.out.print("User ID: "); engine.showUserProfile(scanner.nextLine()); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
