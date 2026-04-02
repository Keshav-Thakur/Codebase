import java.util.Scanner;

/**
 * ============================================================
 * ONLINE EXAM SYSTEM (MCQ USING ARRAYS)
 * ============================================================
 * 
 * CONCEPT: A multiple-choice quiz system using 2D arrays
 * and parallel arrays. Demonstrates array indexing, 2D arrays,
 * and scoring logic.
 * 
 * KEY INTERVIEW TOPICS:
 * - 2D arrays for tabular data (questions × options)
 * - Parallel arrays for related data
 * - Array indexing and bounds checking
 * - Score calculation and percentage
 * 
 * 2D ARRAY LAYOUT:
 *   options[questionIndex][optionIndex]
 *   options[0][0] = "Option A for Q1"
 *   options[0][1] = "Option B for Q1"
 *   options[1][0] = "Option A for Q2"
 * 
 * INTERVIEW NOTE ON 2D ARRAYS:
 * - In Java, 2D arrays are arrays of arrays (jagged possible)
 * - Access: arr[row][col]
 * - Memory: row-major order
 * - int[][] arr = new int[rows][cols];
 * ============================================================
 */
public class OnlineExamSystem {

    // Parallel arrays for exam data
    static String[] questions;
    static String[][] options;  // 2D array: [questionIndex][4 options]
    static int[] correctAnswers; // Index of correct option (0-3)
    static int[] userAnswers;    // User's selected option
    static int totalQuestions;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        loadExam();

        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║     ONLINE MCQ EXAMINATION SYSTEM    ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println("\nSubject: Data Structures & Algorithms");
        System.out.println("Total Questions: " + totalQuestions);
        System.out.println("Each question carries 1 mark.\n");

        boolean running = true;
        while (running) {
            System.out.println("1. Start Exam");
            System.out.println("2. View Questions Only");
            System.out.println("3. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt();

            switch (choice) {
                case 1: startExam(scanner); break;
                case 2: viewQuestions(); break;
                case 3: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * LOAD EXAM — Initialize arrays with questions
     * INTERVIEW: Notice how 2D arrays are used for options.
     * Each row = one question's options, each column = one option.
     */
    static void loadExam() {
        totalQuestions = 10;

        questions = new String[totalQuestions];
        options = new String[totalQuestions][4]; // 4 options per question
        correctAnswers = new int[totalQuestions];
        userAnswers = new int[totalQuestions];

        // Q1
        questions[0] = "What is the time complexity of accessing an array element by index?";
        options[0] = new String[]{"O(n)", "O(1)", "O(log n)", "O(n²)"};
        correctAnswers[0] = 1; // O(1)

        // Q2
        questions[1] = "Which data structure uses LIFO principle?";
        options[1] = new String[]{"Queue", "Array", "Stack", "Linked List"};
        correctAnswers[1] = 2; // Stack

        // Q3
        questions[2] = "What is the worst-case time complexity of linear search?";
        options[2] = new String[]{"O(1)", "O(log n)", "O(n)", "O(n²)"};
        correctAnswers[2] = 2; // O(n)

        // Q4
        questions[3] = "Which data structure is best for implementing undo functionality?";
        options[3] = new String[]{"Queue", "Stack", "Array", "HashMap"};
        correctAnswers[3] = 1; // Stack

        // Q5
        questions[4] = "In a linked list, inserting at the head takes:";
        options[4] = new String[]{"O(n)", "O(log n)", "O(n²)", "O(1)"};
        correctAnswers[4] = 3; // O(1)

        // Q6
        questions[5] = "FIFO stands for:";
        options[5] = new String[]{"First In First Out", "First In Final Out",
                                   "Final In First Out", "Fast Input Fast Output"};
        correctAnswers[5] = 0;

        // Q7
        questions[6] = "A circular linked list's last node points to:";
        options[6] = new String[]{"null", "itself", "the head node", "the previous node"};
        correctAnswers[6] = 2; // head node

        // Q8
        questions[7] = "HashSet.contains() has average time complexity of:";
        options[7] = new String[]{"O(n)", "O(log n)", "O(1)", "O(n²)"};
        correctAnswers[7] = 2; // O(1)

        // Q9
        questions[8] = "Which sorting algorithm has best-case O(n)?";
        options[8] = new String[]{"Selection Sort", "Bubble Sort", "Merge Sort", "Quick Sort"};
        correctAnswers[8] = 1; // Bubble Sort (with optimization)

        // Q10
        questions[9] = "A deque allows insertion/deletion from:";
        options[9] = new String[]{"Front only", "Rear only", "Both ends", "Middle only"};
        correctAnswers[9] = 2; // Both ends
    }

    /**
     * START EXAM — Present questions one by one
     * INTERVIEW: Demonstrates array traversal with user input.
     */
    static void startExam(Scanner scanner) {
        System.out.println("\n========== EXAM STARTED ==========\n");

        // Initialize user answers to -1 (unanswered)
        for (int i = 0; i < totalQuestions; i++) {
            userAnswers[i] = -1;
        }

        // Present each question
        for (int i = 0; i < totalQuestions; i++) {
            System.out.println("Question " + (i + 1) + "/" + totalQuestions + ":");
            System.out.println(questions[i]);
            System.out.println();

            // Display options using 2D array access: options[i][j]
            for (int j = 0; j < 4; j++) {
                char optionLetter = (char) ('A' + j); // Convert 0→A, 1→B, etc.
                System.out.println("  " + optionLetter + ") " + options[i][j]);
            }

            // Get user answer
            System.out.print("\nYour answer (A/B/C/D): ");
            String answer = scanner.next().toUpperCase();

            // Convert letter to index: A→0, B→1, C→2, D→3
            // INTERVIEW: Character arithmetic — 'B' - 'A' = 1
            if (answer.length() == 1 && answer.charAt(0) >= 'A' && answer.charAt(0) <= 'D') {
                userAnswers[i] = answer.charAt(0) - 'A';
            } else {
                System.out.println("Invalid input, marked as unanswered.");
            }
            System.out.println("-".repeat(40));
        }

        // Show results
        showResults();
    }

    /**
     * SHOW RESULTS — Calculate and display score
     * INTERVIEW: Simple array comparison and counting.
     */
    static void showResults() {
        System.out.println("\n╔══════════════════════════════════════╗");
        System.out.println("║            EXAM RESULTS              ║");
        System.out.println("╚══════════════════════════════════════╝\n");

        int correct = 0;
        int wrong = 0;
        int unanswered = 0;

        for (int i = 0; i < totalQuestions; i++) {
            System.out.println("Q" + (i + 1) + ": " + questions[i]);

            if (userAnswers[i] == -1) {
                unanswered++;
                System.out.println("   Your answer: (skipped)");
            } else {
                char userOpt = (char) ('A' + userAnswers[i]);
                System.out.println("   Your answer: " + userOpt + ") " + options[i][userAnswers[i]]);
            }

            char correctOpt = (char) ('A' + correctAnswers[i]);
            System.out.println("   Correct: " + correctOpt + ") " + options[i][correctAnswers[i]]);

            if (userAnswers[i] == correctAnswers[i]) {
                correct++;
                System.out.println("   ✓ CORRECT");
            } else {
                wrong++;
                System.out.println("   ✗ WRONG");
            }
            System.out.println();
        }

        // Score summary
        double percentage = (correct * 100.0) / totalQuestions;
        System.out.println("=".repeat(40));
        System.out.printf("Correct:    %d/%d%n", correct, totalQuestions);
        System.out.printf("Wrong:      %d/%d%n", wrong, totalQuestions);
        System.out.printf("Unanswered: %d/%d%n", unanswered, totalQuestions);
        System.out.printf("Score:      %.1f%%%n", percentage);
        System.out.println("Grade: " + getGrade(percentage));
        System.out.println("=".repeat(40));
    }

    static String getGrade(double percentage) {
        if (percentage >= 90) return "A+ (Excellent!)";
        if (percentage >= 80) return "A (Great!)";
        if (percentage >= 70) return "B (Good)";
        if (percentage >= 60) return "C (Average)";
        if (percentage >= 50) return "D (Below Average)";
        return "F (Failed - Review the concepts!)";
    }

    static void viewQuestions() {
        System.out.println("\n--- Question Bank ---");
        for (int i = 0; i < totalQuestions; i++) {
            System.out.println("\nQ" + (i + 1) + ": " + questions[i]);
            for (int j = 0; j < 4; j++) {
                char opt = (char) ('A' + j);
                String marker = (j == correctAnswers[i]) ? " ← Answer" : "";
                System.out.println("  " + opt + ") " + options[i][j] + marker);
            }
        }
    }
}
