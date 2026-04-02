import java.util.Scanner;

/**
 * ============================================================
 * BASIC LIBRARY MANAGEMENT USING ARRAYS
 * ============================================================
 * 
 * CONCEPT: A library system using arrays to manage books.
 * Demonstrates CRUD operations, search, and basic sorting on arrays.
 * 
 * KEY INTERVIEW TOPICS:
 * - Array manipulation for real-world scenario
 * - Search: Linear O(n) and Binary O(log n)
 * - Sorting: Bubble Sort, Selection Sort
 * - Status tracking with boolean array
 * 
 * TIME COMPLEXITIES:
 *   Add book              → O(1)
 *   Search by title        → O(n) linear, O(log n) if sorted
 *   Issue/Return book      → O(n) search + O(1) update
 *   Display all            → O(n)
 *   Sort by title          → O(n²) with bubble sort
 * ============================================================
 */
public class LibraryManagement {

    static String[] titles;
    static String[] authors;
    static String[] isbns;
    static boolean[] isIssued; // true = book is issued, false = available
    static int count = 0;
    static int capacity;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter library capacity: ");
        capacity = scanner.nextInt();
        scanner.nextLine();

        titles = new String[capacity];
        authors = new String[capacity];
        isbns = new String[capacity];
        isIssued = new boolean[capacity]; // Default: false (all available)

        // Pre-load some books
        addBook("Data Structures in Java", "Robert Lafore", "ISBN001");
        addBook("Clean Code", "Robert Martin", "ISBN002");
        addBook("Design Patterns", "Gang of Four", "ISBN003");
        addBook("Algorithm Design", "Kleinberg", "ISBN004");

        boolean running = true;
        while (running) {
            System.out.println("\n===== Library Management =====");
            System.out.println("1. Add Book");
            System.out.println("2. Display All Books");
            System.out.println("3. Search Book (by title)");
            System.out.println("4. Issue Book");
            System.out.println("5. Return Book");
            System.out.println("6. Sort by Title");
            System.out.println("7. Available Books Count");
            System.out.println("8. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: addBookFromInput(scanner); break;
                case 2: displayAll(); break;
                case 3: searchByTitle(scanner); break;
                case 4: issueBook(scanner); break;
                case 5: returnBook(scanner); break;
                case 6: sortByTitle(); break;
                case 7: availableCount(); break;
                case 8: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    static void addBook(String title, String author, String isbn) {
        if (count >= capacity) {
            System.out.println("Library is full!");
            return;
        }
        titles[count] = title;
        authors[count] = author;
        isbns[count] = isbn;
        isIssued[count] = false;
        count++;
    }

    static void addBookFromInput(Scanner scanner) {
        System.out.print("Enter title: ");
        String title = scanner.nextLine();
        System.out.print("Enter author: ");
        String author = scanner.nextLine();
        System.out.print("Enter ISBN: ");
        String isbn = scanner.nextLine();
        addBook(title, author, isbn);
        System.out.println("Book added!");
    }

    static void displayAll() {
        if (count == 0) {
            System.out.println("No books in library.");
            return;
        }
        System.out.println("\n--- Library Catalog ---");
        System.out.printf("%-5s %-30s %-20s %-12s %-10s%n", "#", "Title", "Author", "ISBN", "Status");
        System.out.println("-".repeat(80));
        for (int i = 0; i < count; i++) {
            String status = isIssued[i] ? "ISSUED" : "AVAILABLE";
            System.out.printf("%-5d %-30s %-20s %-12s %-10s%n",
                i + 1, titles[i], authors[i], isbns[i], status);
        }
    }

    /**
     * SEARCH BY TITLE — Linear Search: O(n)
     * INTERVIEW: Case-insensitive search using toLowerCase()
     * or equalsIgnoreCase(). Partial match using contains().
     */
    static void searchByTitle(Scanner scanner) {
        System.out.print("Enter title (or partial): ");
        String query = scanner.nextLine().toLowerCase();

        boolean found = false;
        for (int i = 0; i < count; i++) {
            // Partial match — contains() is like SQL LIKE %query%
            if (titles[i].toLowerCase().contains(query)) {
                String status = isIssued[i] ? "ISSUED" : "AVAILABLE";
                System.out.println("Found: " + titles[i] + " by " + authors[i] + " [" + status + "]");
                found = true;
            }
        }
        if (!found) System.out.println("No books found matching '" + query + "'");
    }

    /**
     * ISSUE BOOK — Mark as issued: O(n) for search
     * INTERVIEW: This demonstrates state management with boolean array.
     */
    static void issueBook(Scanner scanner) {
        System.out.print("Enter ISBN to issue: ");
        String isbn = scanner.nextLine();

        for (int i = 0; i < count; i++) {
            if (isbns[i].equals(isbn)) {
                if (isIssued[i]) {
                    System.out.println("Book is already issued!");
                } else {
                    isIssued[i] = true;
                    System.out.println("Book issued: " + titles[i]);
                }
                return;
            }
        }
        System.out.println("ISBN not found!");
    }

    /**
     * RETURN BOOK — Mark as available: O(n) for search
     */
    static void returnBook(Scanner scanner) {
        System.out.print("Enter ISBN to return: ");
        String isbn = scanner.nextLine();

        for (int i = 0; i < count; i++) {
            if (isbns[i].equals(isbn)) {
                if (!isIssued[i]) {
                    System.out.println("Book is not issued!");
                } else {
                    isIssued[i] = false;
                    System.out.println("Book returned: " + titles[i]);
                }
                return;
            }
        }
        System.out.println("ISBN not found!");
    }

    /**
     * SORT BY TITLE — Bubble Sort: O(n²)
     * 
     * INTERVIEW MUST-KNOW: Bubble Sort
     * - Repeatedly swap adjacent elements if out of order
     * - Largest element "bubbles" to the end each pass
     * - n-1 passes needed, each pass does n-i-1 comparisons
     * 
     * IMPORTANT: When sorting parallel arrays, swap ALL arrays
     * at the same indices to keep data consistent!
     * 
     * BETTER SORTING: Use Merge Sort O(n log n) or Java's
     * Arrays.sort() which uses dual-pivot Quicksort.
     */
    static void sortByTitle() {
        // Bubble Sort — O(n²)
        for (int i = 0; i < count - 1; i++) {
            boolean swapped = false; // Optimization: early exit if sorted

            for (int j = 0; j < count - i - 1; j++) {
                // String comparison using compareTo()
                // Returns negative if s1 < s2, 0 if equal, positive if s1 > s2
                if (titles[j].compareToIgnoreCase(titles[j + 1]) > 0) {
                    // Swap ALL parallel arrays to maintain consistency
                    swap(j, j + 1);
                    swapped = true;
                }
            }

            // OPTIMIZATION: If no swaps in a pass, array is sorted
            if (!swapped) break;
        }
        System.out.println("Books sorted by title!");
        displayAll();
    }

    /**
     * SWAP helper — swap elements at indices i and j
     * INTERVIEW: Must swap ALL parallel arrays!
     */
    static void swap(int i, int j) {
        String temp;
        temp = titles[i]; titles[i] = titles[j]; titles[j] = temp;
        temp = authors[i]; authors[i] = authors[j]; authors[j] = temp;
        temp = isbns[i]; isbns[i] = isbns[j]; isbns[j] = temp;
        boolean tempBool = isIssued[i]; isIssued[i] = isIssued[j]; isIssued[j] = tempBool;
    }

    static void availableCount() {
        int available = 0;
        for (int i = 0; i < count; i++) {
            if (!isIssued[i]) available++;
        }
        System.out.println("Available: " + available + "/" + count);
    }
}
