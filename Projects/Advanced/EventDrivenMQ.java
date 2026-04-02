import java.util.*;
import java.util.concurrent.*;

/**
 * ============================================================
 * EVENT-DRIVEN SYSTEM USING MESSAGE QUEUES
 * ============================================================
 *
 * CONCEPT: A message broker with topics, consumer groups, offset
 * management, at-least-once delivery, and partitioned ordering —
 * simulating Apache Kafka's core architecture.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Message Queue / Kafka":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Kafka Architecture:                                      │
 * │ 1. Topic — named stream of messages (like a log)        │
 * │ 2. Partition — ordered, immutable sequence within topic │
 * │ 3. Producer — publishes messages to topics              │
 * │ 4. Consumer Group — set of consumers that cooperate     │
 * │ 5. Offset — position of consumer in partition           │
 * │ 6. Broker — server that stores partitions               │
 * └──────────────────────────────────────────────────────────┘
 *
 * MESSAGE SEMANTICS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ At-most-once         │ Commit before process. May lose  │
 * │ At-least-once        │ Process then commit. May dup     │
 * │ Exactly-once         │ Idempotent + transactional       │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * ORDERING GUARANTEES:
 * - Per-partition: Messages in same partition are ordered
 * - Per-topic: No global ordering across partitions
 * - Key-based: Same key → same partition → ordered
 *
 * CONSUMER GROUPS:
 * - Each partition assigned to exactly ONE consumer in group
 * - Multiple groups can independently consume same topic
 * - Rebalancing when consumers join/leave
 * ============================================================
 */
public class EventDrivenMQ {

    // ==================== DATA MODELS ====================

    static class Message {
        long offset;
        String key, value, topic;
        int partition;
        long timestamp;
        Map<String, String> headers;

        Message(long offset, String key, String value, String topic, int partition) {
            this.offset = offset; this.key = key; this.value = value;
            this.topic = topic; this.partition = partition;
            this.timestamp = System.currentTimeMillis();
            this.headers = new HashMap<>();
        }
    }

    /**
     * PARTITION — An ordered, append-only log of messages
     *
     * INTERVIEW: Key design features:
     * - Immutable: messages are never modified
     * - Append-only: new messages always go to the end
     * - Offset-based: consumers track position via offset
     * - Retention: old messages deleted by time or size policy
     */
    static class Partition {
        int id;
        String topic;
        List<Message> log = new ArrayList<>(); // Append-only log
        long nextOffset = 0;

        Partition(int id, String topic) { this.id = id; this.topic = topic; }

        long append(String key, String value) {
            Message msg = new Message(nextOffset, key, value, topic, id);
            log.add(msg);
            return nextOffset++;
        }

        Message get(long offset) {
            if (offset < 0 || offset >= log.size()) return null;
            return log.get((int) offset);
        }

        long size() { return log.size(); }
    }

    static class Topic {
        String name;
        int numPartitions;
        List<Partition> partitions = new ArrayList<>();

        Topic(String name, int numPartitions) {
            this.name = name; this.numPartitions = numPartitions;
            for (int i = 0; i < numPartitions; i++) {
                partitions.add(new Partition(i, name));
            }
        }
    }

    /**
     * CONSUMER GROUP — Coordinated consumption
     *
     * INTERVIEW: Each partition is assigned to exactly one consumer
     * within a group. This ensures:
     * - No message processed twice within a group
     * - Horizontal scaling by adding consumers
     * - At most partitions = consumers (extra consumers idle)
     */
    static class ConsumerGroup {
        String groupId;
        Map<String, Set<Integer>> assignments = new LinkedHashMap<>(); // consumerId → partitions
        Map<String, Map<Integer, Long>> offsets = new ConcurrentHashMap<>(); // topic → partition → offset

        ConsumerGroup(String groupId) { this.groupId = groupId; }

        long getOffset(String topic, int partition) {
            return offsets.computeIfAbsent(topic, k -> new ConcurrentHashMap<>())
                .getOrDefault(partition, 0L);
        }

        void commitOffset(String topic, int partition, long offset) {
            offsets.computeIfAbsent(topic, k -> new ConcurrentHashMap<>())
                .put(partition, offset);
        }
    }

    // ==================== BROKER ====================

    private Map<String, Topic> topics = new LinkedHashMap<>();
    private Map<String, ConsumerGroup> consumerGroups = new LinkedHashMap<>();
    private long totalMessages = 0;

    // ==================== TOPIC MANAGEMENT ====================

    public Topic createTopic(String name, int partitions) {
        Topic topic = new Topic(name, partitions);
        topics.put(name, topic);
        System.out.printf("  [TOPIC] '%s' created with %d partitions%n", name, partitions);
        return topic;
    }

    // ==================== PRODUCER ====================

    /**
     * PRODUCE — Send message to topic
     *
     * INTERVIEW: Partition selection:
     * 1. If key provided: hash(key) % numPartitions
     *    → Same key always goes to same partition → ordered
     * 2. If no key: round-robin across partitions
     *
     * This is why Kafka guarantees per-key ordering.
     */
    public long produce(String topicName, String key, String value) {
        Topic topic = topics.get(topicName);
        if (topic == null) { System.out.println("  Topic not found!"); return -1; }

        // Partition selection
        int partition;
        if (key != null) {
            partition = Math.abs(key.hashCode()) % topic.numPartitions;
        } else {
            partition = (int) (totalMessages % topic.numPartitions); // Round-robin
        }

        long offset = topic.partitions.get(partition).append(key, value);
        totalMessages++;

        System.out.printf("  [PRODUCE] %s[p%d] key=%s offset=%d: %s%n",
            topicName, partition, key, offset, truncate(value, 50));
        return offset;
    }

    // ==================== CONSUMER ====================

    /**
     * CONSUME — Read messages from topic for a consumer group
     *
     * INTERVIEW: Consumer reads from its assigned partitions
     * starting from the committed offset. After processing,
     * commits the new offset.
     *
     * At-least-once: process first, then commit offset
     * At-most-once: commit offset first, then process
     */
    public List<Message> consume(String topicName, String groupId, String consumerId, int maxMessages) {
        Topic topic = topics.get(topicName);
        if (topic == null) return Collections.emptyList();

        ConsumerGroup group = consumerGroups.computeIfAbsent(groupId, k -> new ConsumerGroup(groupId));

        // Auto-assign partitions if not assigned
        if (!group.assignments.containsKey(consumerId)) {
            rebalance(topicName, groupId, consumerId);
        }

        Set<Integer> assigned = group.assignments.getOrDefault(consumerId, Collections.emptySet());
        List<Message> messages = new ArrayList<>();

        for (int partId : assigned) {
            Partition partition = topic.partitions.get(partId);
            long offset = group.getOffset(topicName, partId);

            while (offset < partition.size() && messages.size() < maxMessages) {
                Message msg = partition.get(offset);
                messages.add(msg);
                offset++;
            }

            // Commit offset (at-least-once: after processing)
            group.commitOffset(topicName, partId, offset);
        }

        if (!messages.isEmpty()) {
            System.out.printf("  [CONSUME] %s/%s got %d messages from %s%n",
                groupId, consumerId, messages.size(), topicName);
        }
        return messages;
    }

    /**
     * REBALANCE — Assign partitions to consumers
     *
     * INTERVIEW: When consumers join/leave, partitions are redistributed.
     * Strategies:
     * - Range: partitions / consumers, remainder to first consumers
     * - Round-robin: alternate partition assignment
     * - Sticky: minimize movement from previous assignment
     */
    private void rebalance(String topicName, String groupId, String newConsumerId) {
        Topic topic = topics.get(topicName);
        ConsumerGroup group = consumerGroups.get(groupId);
        if (topic == null || group == null) return;

        group.assignments.put(newConsumerId, new HashSet<>());

        // Simple round-robin assignment
        List<String> consumers = new ArrayList<>(group.assignments.keySet());
        for (String cid : consumers) group.assignments.get(cid).clear();

        for (int i = 0; i < topic.numPartitions; i++) {
            String assignedConsumer = consumers.get(i % consumers.size());
            group.assignments.get(assignedConsumer).add(i);
        }

        System.out.printf("  [REBALANCE] Group '%s': ", groupId);
        for (var entry : group.assignments.entrySet()) {
            System.out.printf("%s→p%s ", entry.getKey(), entry.getValue());
        }
        System.out.println();
    }

    // ==================== EVENT-DRIVEN APPLICATION ====================

    /**
     * EVENT HANDLER — Process events based on type
     *
     * INTERVIEW: Event-Driven Architecture patterns:
     * - Event Sourcing: Store events as source of truth
     * - CQRS: Separate read/write models
     * - Saga: Distributed transactions via event chains
     * - Event Notification: Just notify, consumer fetches data
     */
    public void processEvent(Message msg) {
        String eventType = msg.key;
        if (eventType == null) eventType = "unknown";

        switch (eventType) {
            case "order.created":
                System.out.printf("    → Processing new order: %s%n", msg.value);
                // Trigger: inventory check, payment, notification
                produce("inventory-checks", msg.key, "Check stock for: " + msg.value);
                produce("notifications", "email", "Order confirmation: " + msg.value);
                break;
            case "payment.completed":
                System.out.printf("    → Payment received: %s%n", msg.value);
                produce("order-updates", "order.paid", "Payment confirmed: " + msg.value);
                break;
            case "user.registered":
                System.out.printf("    → New user registered: %s%n", msg.value);
                produce("notifications", "email", "Welcome email to: " + msg.value);
                produce("analytics", "user.signup", msg.value);
                break;
            default:
                System.out.printf("    → Generic event: %s = %s%n", eventType, msg.value);
        }
    }

    // ==================== DISPLAY ====================

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }

    public void showTopics() {
        System.out.println("\n  Topics:");
        for (Topic t : topics.values()) {
            long totalMsgs = t.partitions.stream().mapToLong(Partition::size).sum();
            System.out.printf("  %-25s %d partitions, %d messages%n",
                t.name, t.numPartitions, totalMsgs);
            for (Partition p : t.partitions) {
                System.out.printf("    └── partition %d: %d messages (offset 0-%d)%n",
                    p.id, p.size(), p.nextOffset - 1);
            }
        }
    }

    public void showConsumerGroups() {
        System.out.println("\n  Consumer Groups:");
        for (ConsumerGroup g : consumerGroups.values()) {
            System.out.printf("  Group: %s%n", g.groupId);
            for (var entry : g.assignments.entrySet()) {
                System.out.printf("    Consumer: %-15s → partitions %s%n",
                    entry.getKey(), entry.getValue());
            }
            for (var topicOffsets : g.offsets.entrySet()) {
                for (var po : topicOffsets.getValue().entrySet()) {
                    System.out.printf("    Offset: %s[p%d] = %d%n",
                        topicOffsets.getKey(), po.getKey(), po.getValue());
                }
            }
        }
    }

    public void showStats() {
        System.out.println("\n  ╔═══════════════════════════════════════╗");
        System.out.println("  ║   Message Queue Dashboard             ║");
        System.out.println("  ╠═══════════════════════════════════════╣");
        System.out.printf("  ║  Topics:           %-18d ║%n", topics.size());
        System.out.printf("  ║  Consumer groups:   %-18d ║%n", consumerGroups.size());
        System.out.printf("  ║  Total messages:    %-18d ║%n", totalMessages);
        long totalPartitions = topics.values().stream().mapToInt(t -> t.numPartitions).sum();
        System.out.printf("  ║  Total partitions:  %-18d ║%n", totalPartitions);
        System.out.println("  ╚═══════════════════════════════════════╝");
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Event-Driven Message Queue System =====\n");

        EventDrivenMQ mq = new EventDrivenMQ();

        // Create topics
        mq.createTopic("orders", 3);
        mq.createTopic("payments", 2);
        mq.createTopic("notifications", 2);
        mq.createTopic("inventory-checks", 1);
        mq.createTopic("order-updates", 2);
        mq.createTopic("analytics", 1);

        // Produce events
        System.out.println("\n--- Producing Events ---");
        mq.produce("orders", "order.created", "Order #1001: iPhone 15, qty=1, user=alice");
        mq.produce("orders", "order.created", "Order #1002: MacBook Pro, qty=1, user=bob");
        mq.produce("orders", "order.created", "Order #1003: AirPods, qty=2, user=charlie");
        mq.produce("payments", "payment.completed", "Payment $999 for order #1001");
        mq.produce("payments", "payment.completed", "Payment $2499 for order #1002");
        mq.produce("orders", "user.registered", "New user: diana@example.com");

        // Consume and process events
        System.out.println("\n--- Consuming Events (Order Service) ---");
        List<Message> orderEvents = mq.consume("orders", "order-service-group", "order-worker-1", 10);
        for (Message msg : orderEvents) {
            mq.processEvent(msg);
        }

        System.out.println("\n--- Consuming Events (Payment Service) ---");
        List<Message> paymentEvents = mq.consume("payments", "payment-service-group", "payment-worker-1", 10);
        for (Message msg : paymentEvents) {
            mq.processEvent(msg);
        }

        // Multiple consumers in same group
        System.out.println("\n--- Multiple Consumers ---");
        mq.produce("orders", "order.created", "Order #1004: iPad, qty=1, user=eve");
        mq.produce("orders", "order.created", "Order #1005: Watch, qty=1, user=frank");

        // Add second consumer — triggers rebalance
        mq.consume("orders", "order-service-group", "order-worker-2", 5);

        // Different consumer group reads same messages
        System.out.println("\n--- Independent Consumer Group (Analytics) ---");
        List<Message> analyticsEvents = mq.consume("orders", "analytics-group", "analytics-1", 10);
        System.out.printf("  Analytics group consumed %d events independently%n", analyticsEvents.size());

        mq.showTopics();
        mq.showConsumerGroups();
        mq.showStats();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Produce  2. Consume  3. Topics  4. Groups  5. Stats  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Topic: "); String topic = scanner.nextLine();
                    System.out.print("Key: "); String key = scanner.nextLine();
                    System.out.print("Value: "); String val = scanner.nextLine();
                    mq.produce(topic, key.isEmpty() ? null : key, val); break;
                case 2:
                    System.out.print("Topic: "); String ct = scanner.nextLine();
                    System.out.print("Group: "); String cg = scanner.nextLine();
                    System.out.print("Consumer ID: "); String ci = scanner.nextLine();
                    List<Message> msgs = mq.consume(ct, cg, ci, 10);
                    for (Message m : msgs) {
                        System.out.printf("  [%d] key=%s value=%s%n", m.offset, m.key, m.value);
                    } break;
                case 3: mq.showTopics(); break;
                case 4: mq.showConsumerGroups(); break;
                case 5: mq.showStats(); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
