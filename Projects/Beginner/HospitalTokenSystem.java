import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;

/**
 * ============================================================
 * HOSPITAL TOKEN SYSTEM (QUEUE BASED)
 * ============================================================
 * 
 * CONCEPT: A queue-based system where patients receive tokens
 * and are served in FIFO order. Supports priority for emergencies.
 * 
 * DESIGN:
 * - Two queues: regular and emergency
 * - Emergency patients are served before regular patients
 * - This introduces the concept of PRIORITY QUEUE
 * 
 * KEY INTERVIEW TOPICS:
 * - FIFO queue for fair scheduling
 * - Priority queues (multiple queue approach)
 * - Java's PriorityQueue (min-heap based)
 * - Real-world scheduling algorithms
 * 
 * PRIORITY QUEUE APPROACHES:
 * 1. Multiple queues (used here) — simple, clear separation
 * 2. Java's PriorityQueue — uses a heap internally
 * 3. Custom comparator — flexible priority rules
 * 
 * TIME COMPLEXITIES:
 *   Generate token  → O(1)
 *   Serve next      → O(1)
 *   View queue      → O(n)
 * ============================================================
 */
public class HospitalTokenSystem {

    static class Patient {
        int tokenNumber;
        String name;
        String condition;
        boolean isEmergency;

        Patient(int tokenNumber, String name, String condition, boolean isEmergency) {
            this.tokenNumber = tokenNumber;
            this.name = name;
            this.condition = condition;
            this.isEmergency = isEmergency;
        }

        @Override
        public String toString() {
            String type = isEmergency ? "[EMERGENCY]" : "[REGULAR]";
            return type + " Token #" + tokenNumber + " | " + name + " | " + condition;
        }
    }

    // Two separate queues for priority handling
    // INTERVIEW: This is a simple priority queue using two FIFO queues.
    // Emergency patients are always served before regular patients.
    static Queue<Patient> emergencyQueue = new LinkedList<>();
    static Queue<Patient> regularQueue = new LinkedList<>();

    static int tokenCounter = 0;
    static int patientsServed = 0;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n===== Hospital Token System =====");
            System.out.println("1. Register Patient (Regular)");
            System.out.println("2. Register Emergency Patient");
            System.out.println("3. Serve Next Patient");
            System.out.println("4. View Current Queue");
            System.out.println("5. Statistics");
            System.out.println("6. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: registerPatient(scanner, false); break;
                case 2: registerPatient(scanner, true); break;
                case 3: serveNext(); break;
                case 4: viewQueue(); break;
                case 5: showStats(); break;
                case 6: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * REGISTER PATIENT — Enqueue to appropriate queue: O(1)
     * 
     * INTERVIEW: Notice how we use the same enqueue operation
     * but route to different queues based on priority.
     * This is a form of PRIORITY SCHEDULING.
     */
    static void registerPatient(Scanner scanner, boolean isEmergency) {
        System.out.print("Enter patient name: ");
        String name = scanner.nextLine();
        System.out.print("Enter condition/symptoms: ");
        String condition = scanner.nextLine();

        tokenCounter++;
        Patient patient = new Patient(tokenCounter, name, condition, isEmergency);

        if (isEmergency) {
            emergencyQueue.offer(patient);
            System.out.println("EMERGENCY patient registered!");
        } else {
            regularQueue.offer(patient);
            System.out.println("Regular patient registered.");
        }
        System.out.println("Token Number: " + tokenCounter);
    }

    /**
     * SERVE NEXT PATIENT
     * INTERVIEW KEY CONCEPT: Priority serving
     * - First check emergency queue (higher priority)
     * - If empty, then serve from regular queue
     * 
     * This is how OS process schedulers work (priority scheduling):
     * Higher priority processes get CPU time first.
     */
    static void serveNext() {
        Patient nextPatient;

        // Priority: Emergency first, then Regular
        if (!emergencyQueue.isEmpty()) {
            nextPatient = emergencyQueue.poll(); // Dequeue from emergency
            System.out.println("\n*** SERVING EMERGENCY PATIENT ***");
        } else if (!regularQueue.isEmpty()) {
            nextPatient = regularQueue.poll(); // Dequeue from regular
            System.out.println("\nServing regular patient:");
        } else {
            System.out.println("No patients in queue!");
            return;
        }

        patientsServed++;
        System.out.println(nextPatient);
        System.out.println("Patient is being attended to...");
    }

    /**
     * VIEW QUEUE — Display both queues
     * INTERVIEW: Queue traversal using for-each (doesn't dequeue)
     */
    static void viewQueue() {
        System.out.println("\n--- Current Queue Status ---");

        System.out.println("\nEmergency Queue (" + emergencyQueue.size() + " patients):");
        if (emergencyQueue.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            int pos = 1;
            for (Patient p : emergencyQueue) {
                System.out.println("  " + pos + ". " + p);
                pos++;
            }
        }

        System.out.println("\nRegular Queue (" + regularQueue.size() + " patients):");
        if (regularQueue.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            int pos = 1;
            for (Patient p : regularQueue) {
                System.out.println("  " + pos + ". " + p);
                pos++;
            }
        }

        System.out.println("\nTotal waiting: " + (emergencyQueue.size() + regularQueue.size()));
    }

    static void showStats() {
        System.out.println("\n--- Statistics ---");
        System.out.println("Total tokens issued: " + tokenCounter);
        System.out.println("Patients served: " + patientsServed);
        System.out.println("Emergency waiting: " + emergencyQueue.size());
        System.out.println("Regular waiting: " + regularQueue.size());
    }
}
