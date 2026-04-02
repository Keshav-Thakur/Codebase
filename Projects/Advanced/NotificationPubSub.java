import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * ============================================================
 * NOTIFICATION DELIVERY SYSTEM (Pub/Sub Pattern)
 * ============================================================
 *
 * CONCEPT: A publish-subscribe notification system supporting
 * multiple channels, topic-based routing, fan-out delivery,
 * priority notifications, and delivery tracking.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Notification System":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Components:                                              │
 * │ 1. Publisher — produces events (user actions, system)    │
 * │ 2. Topic/Channel — named stream of events               │
 * │ 3. Subscriber — consumers registered to topics           │
 * │ 4. Message Broker — routes messages to subscribers       │
 * │ 5. Delivery Tracker — at-least-once guarantee           │
 * │ 6. Notification Store — persistence for offline users   │
 * └──────────────────────────────────────────────────────────┘
 *
 * PUB/SUB PATTERNS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Fan-out              │ 1 msg → all subscribers          │
 * │ Topic-based          │ Subscribe to specific topics      │
 * │ Content-based        │ Filter by message content         │
 * │ Queue (competing)    │ 1 msg → exactly 1 consumer       │
 * │ Wildcard             │ Pattern matching on topics        │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * SCALE CONSIDERATIONS:
 * - Push vs Pull: Push for real-time, Pull for batch
 * - Fan-out on write vs read: Write = pre-compute, Read = lazy
 * - Delivery guarantees: At-most-once, At-least-once, Exactly-once
 *
 * COMPLEXITY:
 * ┌───────────────┬──────────┬────────────────────────────┐
 * │ Publish       │ O(S)     │ S = subscribers on topic   │
 * │ Subscribe     │ O(1)     │ Add to subscriber set      │
 * │ Unsubscribe   │ O(1)     │ Remove from set            │
 * │ Pattern match │ O(T)     │ T = total topics           │
 * └───────────────┴──────────┴────────────────────────────┘
 * ============================================================
 */
public class NotificationPubSub {

    // ==================== DATA MODELS ====================

    enum NotificationType { EMAIL, SMS, PUSH, IN_APP, WEBHOOK }
    enum Priority { URGENT, HIGH, NORMAL, LOW }

    static class Notification {
        String id, topic, title, body, senderId;
        NotificationType type;
        Priority priority;
        long timestamp;
        Map<String, String> metadata;
        boolean delivered;

        Notification(String id, String topic, String title, String body,
                     NotificationType type, Priority priority, String senderId) {
            this.id = id; this.topic = topic; this.title = title;
            this.body = body; this.type = type; this.priority = priority;
            this.senderId = senderId; this.timestamp = System.currentTimeMillis();
            this.metadata = new HashMap<>(); this.delivered = false;
        }
    }

    static class Subscriber {
        String id, name;
        Set<String> subscribedTopics = new HashSet<>();
        Set<NotificationType> preferredChannels = new HashSet<>();
        List<Notification> inbox = new ArrayList<>();
        boolean online;
        int unreadCount;

        Subscriber(String id, String name, boolean online) {
            this.id = id; this.name = name; this.online = online;
            preferredChannels.add(NotificationType.IN_APP); // Default
        }
    }

    // ==================== PUB/SUB BROKER ====================

    /**
     * TOPIC REGISTRY — Map of topic → set of subscriber IDs
     *
     * INTERVIEW: This is the core routing table. When a message
     * is published to a topic, we look up all subscribers and
     * fan-out the notification to each one.
     *
     * Real systems use: Kafka topics, Redis Pub/Sub channels,
     * AWS SNS topics, RabbitMQ exchanges
     */
    private Map<String, Set<String>> topicSubscribers = new ConcurrentHashMap<>();

    /** Subscriber registry */
    private Map<String, Subscriber> subscribers = new ConcurrentHashMap<>();

    /** Notification history (for persistence / replay) */
    private List<Notification> notificationLog = new ArrayList<>();

    /** Pending notifications for offline users */
    private Map<String, Queue<Notification>> pendingDelivery = new ConcurrentHashMap<>();

    /** Wildcard subscriptions: pattern → subscriber IDs */
    private Map<String, Set<String>> wildcardSubs = new ConcurrentHashMap<>();

    /** Delivery tracking */
    private Map<String, Boolean> deliveryStatus = new ConcurrentHashMap<>();

    private int notifCounter = 0;

    // ==================== SUBSCRIBER MANAGEMENT ====================

    public void registerSubscriber(String id, String name, boolean online) {
        subscribers.put(id, new Subscriber(id, name, online));
        pendingDelivery.put(id, new LinkedList<>());
        System.out.printf("  [REG] Subscriber '%s' registered (online=%b)%n", name, online);
    }

    /**
     * SUBSCRIBE TO TOPIC — O(1)
     * INTERVIEW: Creates the mapping topic → subscriber in routing table.
     */
    public void subscribe(String subscriberId, String topic) {
        Subscriber sub = subscribers.get(subscriberId);
        if (sub == null) return;

        topicSubscribers.computeIfAbsent(topic, k -> ConcurrentHashMap.newKeySet()).add(subscriberId);
        sub.subscribedTopics.add(topic);
        System.out.printf("  [SUB] %s subscribed to '%s'%n", sub.name, topic);
    }

    /**
     * WILDCARD SUBSCRIBE — Pattern matching
     *
     * INTERVIEW: Supports patterns like "order.*", "user.#"
     * '*' matches one level, '#' matches zero or more levels
     * Used in AMQP (RabbitMQ) topic exchanges.
     */
    public void subscribeWildcard(String subscriberId, String pattern) {
        wildcardSubs.computeIfAbsent(pattern, k -> ConcurrentHashMap.newKeySet()).add(subscriberId);
        System.out.printf("  [SUB] %s subscribed to pattern '%s'%n",
            subscribers.get(subscriberId).name, pattern);
    }

    public void unsubscribe(String subscriberId, String topic) {
        Set<String> subs = topicSubscribers.get(topic);
        if (subs != null) subs.remove(subscriberId);
        Subscriber sub = subscribers.get(subscriberId);
        if (sub != null) sub.subscribedTopics.remove(topic);
    }

    public void setChannelPreference(String subscriberId, NotificationType... types) {
        Subscriber sub = subscribers.get(subscriberId);
        if (sub != null) {
            sub.preferredChannels.clear();
            sub.preferredChannels.addAll(Arrays.asList(types));
        }
    }

    // ==================== PUBLISH / FAN-OUT ====================

    /**
     * PUBLISH — Fan-out notification to all subscribers on topic
     *
     * INTERVIEW: Fan-out on write vs Fan-out on read:
     * - Write: Pre-deliver to each subscriber's inbox (Twitter old model)
     *   Pro: Read is O(1). Con: Celebrity problem (millions of followers)
     * - Read: Store once, compute feed on read (Twitter new model)
     *   Pro: Write is O(1). Con: Read is O(followers)
     *
     * Here we do fan-out on write for simplicity.
     */
    public void publish(String topic, String title, String body,
                        NotificationType type, Priority priority, String senderId) {
        String id = "notif-" + (++notifCounter);
        Notification notif = new Notification(id, topic, title, body, type, priority, senderId);
        notificationLog.add(notif);

        // Direct topic subscribers
        Set<String> directSubs = topicSubscribers.getOrDefault(topic, Collections.emptySet());

        // Wildcard subscribers
        Set<String> wildcardMatched = new HashSet<>();
        for (var entry : wildcardSubs.entrySet()) {
            if (matchesWildcard(topic, entry.getKey())) {
                wildcardMatched.addAll(entry.getValue());
            }
        }

        Set<String> allTargets = new HashSet<>(directSubs);
        allTargets.addAll(wildcardMatched);

        System.out.printf("  [PUB] %s → topic='%s' title='%s' → %d recipients%n",
            id, topic, title, allTargets.size());

        // Fan-out delivery
        for (String subId : allTargets) {
            deliverNotification(subId, notif);
        }
    }

    /**
     * DELIVER — Route notification to subscriber
     * Handles online/offline, channel preferences.
     */
    private void deliverNotification(String subscriberId, Notification notif) {
        Subscriber sub = subscribers.get(subscriberId);
        if (sub == null) return;

        if (sub.online) {
            sub.inbox.add(notif);
            sub.unreadCount++;
            notif.delivered = true;
            deliveryStatus.put(notif.id + ":" + subscriberId, true);

            for (NotificationType channel : sub.preferredChannels) {
                System.out.printf("    → [%s] %s received '%s' via %s%n",
                    notif.priority, sub.name, notif.title, channel);
            }
        } else {
            // Queue for later delivery
            pendingDelivery.get(subscriberId).offer(notif);
            deliveryStatus.put(notif.id + ":" + subscriberId, false);
            System.out.printf("    → %s is offline. Queued for later.%n", sub.name);
        }
    }

    /**
     * WILDCARD MATCHING — topic "order.created" matches "order.*"
     * Simple wildcard: * matches any single segment
     */
    private boolean matchesWildcard(String topic, String pattern) {
        String regex = pattern.replace(".", "\\.").replace("*", "[^.]+");
        return topic.matches(regex);
    }

    /**
     * COME ONLINE — Deliver pending notifications
     * INTERVIEW: When user comes online, flush their pending queue.
     */
    public void userComesOnline(String subscriberId) {
        Subscriber sub = subscribers.get(subscriberId);
        if (sub == null) return;
        sub.online = true;

        Queue<Notification> pending = pendingDelivery.get(subscriberId);
        int count = pending.size();
        while (!pending.isEmpty()) {
            Notification n = pending.poll();
            sub.inbox.add(n);
            sub.unreadCount++;
            deliveryStatus.put(n.id + ":" + subscriberId, true);
        }
        if (count > 0)
            System.out.printf("  [ONLINE] %s came online. Delivered %d pending notifications.%n",
                sub.name, count);
    }

    // ==================== QUERY ====================

    public void showInbox(String subscriberId) {
        Subscriber sub = subscribers.get(subscriberId);
        if (sub == null) return;
        System.out.printf("\n  Inbox for %s (%d unread):%n", sub.name, sub.unreadCount);
        if (sub.inbox.isEmpty()) { System.out.println("  (empty)"); return; }
        for (int i = sub.inbox.size() - 1; i >= 0; i--) {
            Notification n = sub.inbox.get(i);
            System.out.printf("  [%s] [%s] %s: %s%n", n.priority, n.topic, n.title, n.body);
        }
        sub.unreadCount = 0; // Mark all as read
    }

    public void showTopics() {
        System.out.println("\n  Active Topics:");
        for (var entry : topicSubscribers.entrySet()) {
            System.out.printf("  %-25s → %d subscribers%n", entry.getKey(), entry.getValue().size());
        }
    }

    public void showDeliveryStats() {
        long total = deliveryStatus.size();
        long delivered = deliveryStatus.values().stream().filter(b -> b).count();
        System.out.println("\n  ╔═════════════════════════════╗");
        System.out.println("  ║  Notification Stats         ║");
        System.out.println("  ╠═════════════════════════════╣");
        System.out.printf("  ║  Total sent:      %-9d ║%n", notificationLog.size());
        System.out.printf("  ║  Deliveries:      %-9d ║%n", total);
        System.out.printf("  ║  Delivered:       %-9d ║%n", delivered);
        System.out.printf("  ║  Pending:         %-9d ║%n", total - delivered);
        System.out.printf("  ║  Topics:          %-9d ║%n", topicSubscribers.size());
        System.out.printf("  ║  Subscribers:     %-9d ║%n", subscribers.size());
        System.out.println("  ╚═════════════════════════════╝");
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Notification Pub/Sub System =====\n");

        NotificationPubSub system = new NotificationPubSub();

        // Register subscribers
        system.registerSubscriber("u1", "Alice", true);
        system.registerSubscriber("u2", "Bob", true);
        system.registerSubscriber("u3", "Charlie", false); // Offline
        system.registerSubscriber("u4", "Diana", true);
        system.registerSubscriber("u5", "Eve", true);

        // Set channel preferences
        system.setChannelPreference("u1", NotificationType.PUSH, NotificationType.EMAIL);
        system.setChannelPreference("u4", NotificationType.SMS);

        // Subscribe to topics
        system.subscribe("u1", "order.updates");
        system.subscribe("u1", "promotions");
        system.subscribe("u2", "order.updates");
        system.subscribe("u2", "system.alerts");
        system.subscribe("u3", "order.updates"); // Offline user
        system.subscribe("u4", "system.alerts");
        system.subscribe("u4", "promotions");
        system.subscribe("u5", "promotions");

        // Wildcard subscription
        system.subscribeWildcard("u5", "order.*"); // Matches order.updates, order.shipped, etc.

        System.out.println();

        // Publish notifications
        system.publish("order.updates", "Order Shipped", "Your order #1234 has shipped!",
            NotificationType.PUSH, Priority.HIGH, "system");
        System.out.println();

        system.publish("promotions", "Flash Sale!", "50% off all items for the next 2 hours",
            NotificationType.EMAIL, Priority.NORMAL, "marketing");
        System.out.println();

        system.publish("system.alerts", "Maintenance", "Scheduled maintenance tonight 2-4 AM",
            NotificationType.IN_APP, Priority.URGENT, "ops");
        System.out.println();

        system.publish("order.shipped", "Delivery Update", "Package out for delivery",
            NotificationType.PUSH, Priority.NORMAL, "logistics");
        System.out.println();

        // Show inboxes
        system.showInbox("u1");
        system.showInbox("u3"); // Should be empty (offline)

        // Charlie comes online — get pending notifications
        System.out.println();
        system.userComesOnline("u3");
        system.showInbox("u3"); // Now has notifications

        // Stats
        system.showTopics();
        system.showDeliveryStats();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Publish  2. Inbox  3. Topics  4. Stats  5. User online  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Topic: "); String topic = scanner.nextLine();
                    System.out.print("Title: "); String title = scanner.nextLine();
                    System.out.print("Body: "); String body = scanner.nextLine();
                    system.publish(topic, title, body, NotificationType.IN_APP, Priority.NORMAL, "user");
                    break;
                case 2: System.out.print("User ID: "); system.showInbox(scanner.nextLine()); break;
                case 3: system.showTopics(); break;
                case 4: system.showDeliveryStats(); break;
                case 5: System.out.print("User ID: "); system.userComesOnline(scanner.nextLine()); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
