import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * ============================================================
 * PHONE DIRECTORY USING HASHMAP
 * ============================================================
 * 
 * CONCEPT: A phone directory needs fast lookup by name.
 * HashMap provides O(1) average-case lookup, insert, and delete.
 * 
 * HASHMAP DEEP DIVE (Interview must-know):
 * 
 * HOW IT WORKS INTERNALLY:
 * 1. Key.hashCode() → integer hash code
 * 2. Index = hash & (array.length - 1)  [bitwise AND for modulo]
 * 3. Place entry at that index in the bucket array
 * 4. Collision? → Chain using linked list (Java 8+: tree after 8 nodes)
 * 
 * KEY PROPERTIES:
 * - Load Factor: 0.75 (default) — resize when 75% full
 * - Initial Capacity: 16 (default)
 * - Resize: double the capacity, rehash all entries
 * - Null keys/values: HashMap allows one null key
 * 
 * IMPORTANT METHODS:
 *   put(K, V)        → O(1) avg — add/update entry
 *   get(K)           → O(1) avg — retrieve by key
 *   remove(K)        → O(1) avg — delete entry
 *   containsKey(K)   → O(1) avg — check if key exists
 *   containsValue(V) → O(n) — must scan all values
 *   keySet()         → Set<K> — all keys
 *   values()         → Collection<V> — all values
 *   entrySet()       → Set<Entry<K,V>> — all pairs
 * 
 * HASHMAP vs HASHTABLE vs CONCURRENTHASHMAP:
 * | Feature       | HashMap        | Hashtable       | ConcurrentHashMap |
 * |---------------|----------------|-----------------|-------------------|
 * | Thread-safe   | No             | Yes (synchronized) | Yes (segments) |
 * | Null keys     | Yes (1)        | No              | No                |
 * | Performance   | Fast           | Slow (sync)     | Good (segment lock)|
 * | Since         | Java 1.2       | Java 1.0        | Java 1.5          |
 * ============================================================
 */
public class PhoneDirectory {

    /**
     * Contact class — stores a person's contact details.
     * A person can have multiple phone numbers.
     */
    static class Contact {
        String name;
        List<String> phoneNumbers; // Multiple numbers per contact
        String email;

        Contact(String name, String phone, String email) {
            this.name = name;
            this.phoneNumbers = new ArrayList<>();
            this.phoneNumbers.add(phone);
            this.email = email;
        }

        void addPhone(String phone) {
            phoneNumbers.add(phone);
        }

        @Override
        public String toString() {
            return name + " | Phones: " + phoneNumbers + " | Email: " + email;
        }
    }

    // Main directory: name → Contact
    // INTERVIEW: Key choice affects performance.
    // Using name as key gives O(1) lookup by name.
    static Map<String, Contact> directory = new HashMap<>();

    // Reverse lookup: phone → name (for "who called me?" feature)
    // INTERVIEW: Sometimes you need indexes on multiple fields.
    // This is similar to database indexing.
    static Map<String, String> phoneToName = new HashMap<>();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // Pre-load contacts
        addContact("Alice", "555-0101", "alice@email.com");
        addContact("Bob", "555-0202", "bob@email.com");
        addContact("Charlie", "555-0303", "charlie@email.com");
        addContact("Diana", "555-0404", "diana@email.com");

        boolean running = true;
        while (running) {
            System.out.println("\n===== Phone Directory (HashMap) =====");
            System.out.println("1. Add Contact");
            System.out.println("2. Search by Name");
            System.out.println("3. Search by Phone (reverse lookup)");
            System.out.println("4. Update Contact");
            System.out.println("5. Delete Contact");
            System.out.println("6. Display All");
            System.out.println("7. Search by Prefix");
            System.out.println("8. Statistics");
            System.out.println("9. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: addContactFromInput(scanner); break;
                case 2: searchByName(scanner); break;
                case 3: searchByPhone(scanner); break;
                case 4: updateContact(scanner); break;
                case 5: deleteContact(scanner); break;
                case 6: displayAll(); break;
                case 7: searchByPrefix(scanner); break;
                case 8: showStats(); break;
                case 9: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * ADD CONTACT — O(1) average
     * INTERVIEW: HashMap.put() steps:
     * 1. Compute hashCode() of key
     * 2. Find bucket: hashCode & (capacity - 1)
     * 3. If bucket empty → place entry
     * 4. If bucket occupied → chain (linked list/tree)
     * 5. If key exists → update value
     */
    static void addContact(String name, String phone, String email) {
        String key = name.toLowerCase(); // Normalize key

        if (directory.containsKey(key)) {
            // Key exists — add phone number to existing contact
            directory.get(key).addPhone(phone);
        } else {
            directory.put(key, new Contact(name, phone, email));
        }
        // Update reverse index
        phoneToName.put(phone, name);
    }

    static void addContactFromInput(Scanner scanner) {
        System.out.print("Enter name: ");
        String name = scanner.nextLine();
        System.out.print("Enter phone: ");
        String phone = scanner.nextLine();
        System.out.print("Enter email: ");
        String email = scanner.nextLine();
        addContact(name, phone, email);
        System.out.println("Contact added!");
    }

    /**
     * SEARCH BY NAME — O(1) average using HashMap.get()
     * INTERVIEW: This is why HashMap is perfect for directories!
     * Direct key lookup, no scanning required.
     */
    static void searchByName(Scanner scanner) {
        System.out.print("Enter name: ");
        String name = scanner.nextLine().toLowerCase();

        Contact contact = directory.get(name);
        if (contact != null) {
            System.out.println("Found: " + contact);
        } else {
            System.out.println("Contact not found!");
            // Suggest similar names
            System.out.println("Did you mean: " + findSimilarNames(name));
        }
    }

    /**
     * SEARCH BY PHONE — O(1) using reverse index
     * INTERVIEW: Maintaining a reverse index doubles space
     * but makes reverse lookups O(1) instead of O(n).
     * This is a common space-time tradeoff!
     */
    static void searchByPhone(Scanner scanner) {
        System.out.print("Enter phone number: ");
        String phone = scanner.nextLine();

        String name = phoneToName.get(phone);
        if (name != null) {
            System.out.println("Phone belongs to: " + name);
            System.out.println("Full details: " + directory.get(name.toLowerCase()));
        } else {
            System.out.println("Phone number not found in directory!");
        }
    }

    /**
     * UPDATE CONTACT — O(1) lookup + update
     */
    static void updateContact(Scanner scanner) {
        System.out.print("Enter name to update: ");
        String name = scanner.nextLine().toLowerCase();

        Contact contact = directory.get(name);
        if (contact == null) {
            System.out.println("Contact not found!");
            return;
        }

        System.out.println("Current: " + contact);
        System.out.print("New email (press enter to skip): ");
        String newEmail = scanner.nextLine();
        if (!newEmail.isEmpty()) {
            contact.email = newEmail;
        }

        System.out.print("Add new phone number (press enter to skip): ");
        String newPhone = scanner.nextLine();
        if (!newPhone.isEmpty()) {
            contact.addPhone(newPhone);
            phoneToName.put(newPhone, contact.name);
        }

        System.out.println("Updated: " + contact);
    }

    /**
     * DELETE CONTACT — O(1) HashMap.remove()
     * INTERVIEW: remove() returns the value, or null if not found.
     * Must also clean up reverse index!
     */
    static void deleteContact(Scanner scanner) {
        System.out.print("Enter name to delete: ");
        String name = scanner.nextLine().toLowerCase();

        Contact removed = directory.remove(name);
        if (removed != null) {
            // Clean up reverse index
            for (String phone : removed.phoneNumbers) {
                phoneToName.remove(phone);
            }
            System.out.println("Deleted: " + removed.name);
        } else {
            System.out.println("Contact not found!");
        }
    }

    /**
     * DISPLAY ALL — Iterate over all entries: O(n)
     * INTERVIEW: Three ways to iterate a HashMap:
     * 1. entrySet() — most efficient, gets both key and value
     * 2. keySet() + get() — extra get() call per entry
     * 3. values() — only values, no keys
     */
    static void displayAll() {
        if (directory.isEmpty()) {
            System.out.println("Directory is empty!");
            return;
        }

        System.out.println("\n--- Phone Directory ---");
        int index = 1;

        // Using entrySet() — preferred method!
        // INTERVIEW: entrySet() avoids the extra hash lookup
        // that keySet() + get() requires.
        for (Map.Entry<String, Contact> entry : directory.entrySet()) {
            System.out.println(index + ". " + entry.getValue());
            index++;
        }
    }

    /**
     * SEARCH BY PREFIX — Find all names starting with given prefix: O(n)
     * INTERVIEW: HashMap doesn't support prefix search efficiently.
     * For prefix search, use a Trie (prefix tree) — O(k) where k = prefix length.
     * This O(n) scan is a limitation of HashMap.
     */
    static void searchByPrefix(Scanner scanner) {
        System.out.print("Enter name prefix: ");
        String prefix = scanner.nextLine().toLowerCase();

        System.out.println("\nMatching contacts:");
        boolean found = false;

        // Must scan all keys — HashMap doesn't support range queries
        for (Map.Entry<String, Contact> entry : directory.entrySet()) {
            if (entry.getKey().startsWith(prefix)) {
                System.out.println("  " + entry.getValue());
                found = true;
            }
        }

        if (!found) {
            System.out.println("  No contacts found with prefix '" + prefix + "'");
        }
    }

    /**
     * FIND SIMILAR NAMES — Simple fuzzy search
     */
    static String findSimilarNames(String query) {
        StringBuilder sb = new StringBuilder();
        for (String key : directory.keySet()) {
            // Check if names share at least 3 common starting characters
            int common = 0;
            int minLen = Math.min(key.length(), query.length());
            for (int i = 0; i < minLen; i++) {
                if (key.charAt(i) == query.charAt(i)) common++;
                else break;
            }
            if (common >= 2) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(directory.get(key).name);
            }
        }
        return sb.length() > 0 ? sb.toString() : "no similar names";
    }

    /**
     * STATISTICS — HashMap internal info
     */
    static void showStats() {
        System.out.println("\n--- Directory Statistics ---");
        System.out.println("Total contacts: " + directory.size());
        System.out.println("Total phone numbers indexed: " + phoneToName.size());
        System.out.println("HashMap implementation: java.util.HashMap");
        System.out.println("Default load factor: 0.75");
        System.out.println("Default initial capacity: 16");
    }
}
