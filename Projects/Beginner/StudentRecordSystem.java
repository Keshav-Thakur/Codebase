import java.util.Scanner;

/**
 * ============================================================
 * STUDENT RECORD SYSTEM USING ARRAYS
 * ============================================================
 * 
 * CONCEPT: Demonstrates how arrays can store structured data.
 * Arrays are the simplest data structure — fixed-size, contiguous
 * memory blocks with O(1) access by index.
 * 
 * KEY INTERVIEW TOPICS:
 * - Array CRUD operations (Create, Read, Update, Delete)
 * - Linear search in unsorted arrays: O(n)
 * - Shifting elements on insert/delete: O(n)
 * - Fixed capacity vs dynamic resizing
 * 
 * TIME COMPLEXITIES:
 *   Add student    → O(1) amortized (append at end)
 *   Search by ID   → O(n) linear scan
 *   Delete by ID   → O(n) shift elements left
 *   Display all    → O(n)
 * 
 * SPACE COMPLEXITY: O(n) where n = max capacity
 * ============================================================
 */
public class StudentRecordSystem {

    // --- Parallel arrays to store student data ---
    // In interviews, you might be asked: "Why not use a class?"
    // Answer: Parallel arrays are simpler for small systems,
    // but a Student class is better for real-world (OOP principle).
    static int[] ids;
    static String[] names;
    static double[] grades;
    static int count = 0;       // Tracks how many students are currently stored
    static int capacity;        // Maximum number of students the system can hold

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter maximum number of students: ");
        capacity = scanner.nextInt();

        // Allocate arrays with fixed capacity
        // INTERVIEW NOTE: Arrays have fixed size in Java.
        // If you need dynamic sizing, use ArrayList internally (which doubles capacity).
        ids = new int[capacity];
        names = new String[capacity];
        grades = new double[capacity];

        boolean running = true;
        while (running) {
            System.out.println("\n===== Student Record System =====");
            System.out.println("1. Add Student");
            System.out.println("2. Display All Students");
            System.out.println("3. Search Student by ID");
            System.out.println("4. Update Student Grade");
            System.out.println("5. Delete Student by ID");
            System.out.println("6. Exit");
            System.out.print("Choose option: ");

            int choice = scanner.nextInt();
            switch (choice) {
                case 1: addStudent(scanner); break;
                case 2: displayAll(); break;
                case 3: searchById(scanner); break;
                case 4: updateGrade(scanner); break;
                case 5: deleteById(scanner); break;
                case 6: running = false; break;
                default: System.out.println("Invalid option!");
            }
        }
        scanner.close();
        System.out.println("System closed.");
    }

    /**
     * ADD STUDENT — O(1) if space available
     * Simply places data at index 'count' and increments.
     * This is the beauty of arrays: direct index access.
     */
    static void addStudent(Scanner scanner) {
        // Check if array is full — important edge case in interviews!
        if (count >= capacity) {
            System.out.println("System is full! Cannot add more students.");
            return;
        }
        System.out.print("Enter Student ID: ");
        int id = scanner.nextInt();

        // Check for duplicate ID — linear search O(n)
        for (int i = 0; i < count; i++) {
            if (ids[i] == id) {
                System.out.println("Student with this ID already exists!");
                return;
            }
        }

        scanner.nextLine(); // consume newline left by nextInt()
        System.out.print("Enter Student Name: ");
        String name = scanner.nextLine();
        System.out.print("Enter Student Grade: ");
        double grade = scanner.nextDouble();

        // Store at current count index, then increment
        ids[count] = id;
        names[count] = name;
        grades[count] = grade;
        count++;

        System.out.println("Student added successfully!");
    }

    /**
     * DISPLAY ALL — O(n)
     * Simply iterate through all stored records.
     */
    static void displayAll() {
        if (count == 0) {
            System.out.println("No students in system.");
            return;
        }
        System.out.println("\n--- All Students ---");
        System.out.printf("%-10s %-20s %-10s%n", "ID", "Name", "Grade");
        System.out.println("-".repeat(40));
        for (int i = 0; i < count; i++) {
            System.out.printf("%-10d %-20s %-10.2f%n", ids[i], names[i], grades[i]);
        }
    }

    /**
     * SEARCH BY ID — O(n) linear search
     * INTERVIEW TIP: If array were sorted by ID, we could use
     * binary search for O(log n). That's a common follow-up question!
     */
    static void searchById(Scanner scanner) {
        System.out.print("Enter Student ID to search: ");
        int id = scanner.nextInt();

        for (int i = 0; i < count; i++) {
            if (ids[i] == id) {
                System.out.println("Found: ID=" + ids[i] + ", Name=" + names[i] + ", Grade=" + grades[i]);
                return;
            }
        }
        System.out.println("Student not found!");
    }

    /**
     * UPDATE GRADE — O(n) for search + O(1) for update
     * Array update by index is O(1), the bottleneck is finding the index.
     */
    static void updateGrade(Scanner scanner) {
        System.out.print("Enter Student ID to update: ");
        int id = scanner.nextInt();

        for (int i = 0; i < count; i++) {
            if (ids[i] == id) {
                System.out.print("Enter new grade: ");
                grades[i] = scanner.nextDouble();
                System.out.println("Grade updated!");
                return;
            }
        }
        System.out.println("Student not found!");
    }

    /**
     * DELETE BY ID — O(n)
     * INTERVIEW KEY CONCEPT: Deletion in an array requires shifting
     * all elements after the deleted one to the left by one position.
     * This is why linked lists are preferred when frequent deletions are needed.
     */
    static void deleteById(Scanner scanner) {
        System.out.print("Enter Student ID to delete: ");
        int id = scanner.nextInt();

        for (int i = 0; i < count; i++) {
            if (ids[i] == id) {
                // Shift all elements after index i to the left
                // INTERVIEW: This shifting is O(n) in worst case (deleting first element)
                for (int j = i; j < count - 1; j++) {
                    ids[j] = ids[j + 1];
                    names[j] = names[j + 1];
                    grades[j] = grades[j + 1];
                }
                count--; // Reduce the count
                System.out.println("Student deleted successfully!");
                return;
            }
        }
        System.out.println("Student not found!");
    }
}
