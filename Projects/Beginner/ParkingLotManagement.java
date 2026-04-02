import java.util.Scanner;

/**
 * ============================================================
 * PARKING LOT MANAGEMENT USING STACK
 * ============================================================
 * 
 * CONCEPT: A narrow parking lot where cars are stacked.
 * The last car parked must leave first (LIFO — like a stack!).
 * Think of a narrow garage where cars line up one behind another.
 * 
 * REAL-WORLD ANALOGY:
 * - A dead-end parking lane where you can only enter/exit from one end
 * - Stack of plates in a cafeteria
 * 
 * KEY INTERVIEW TOPICS:
 * - Stack implementation from scratch (array-based)
 * - LIFO property and its applications
 * - Stack overflow/underflow
 * - When Stack is the WRONG choice (random access needed)
 * 
 * TIME COMPLEXITIES:
 *   Park car (push)      → O(1)
 *   Remove car (pop)     → O(1) if top, O(n) if not top
 *   Check top car (peek) → O(1)
 *   Search car           → O(n)
 * ============================================================
 */
public class ParkingLotManagement {

    static class Car {
        String licensePlate;
        String ownerName;
        long entryTime; // Timestamp in milliseconds

        Car(String licensePlate, String ownerName) {
            this.licensePlate = licensePlate;
            this.ownerName = ownerName;
            this.entryTime = System.currentTimeMillis();
        }

        @Override
        public String toString() {
            return licensePlate + " (" + ownerName + ")";
        }
    }

    // Array-based stack implementation
    static Car[] lot;
    static int top = -1;
    static int capacity;

    // Temporary stack for removing cars that aren't on top
    // INTERVIEW: This is a classic stack problem — to access
    // a car that's not on top, you must pop all cars above it
    // to a temporary stack, remove the target, then push back.
    static Car[] tempLot;
    static int tempTop = -1;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter parking lot capacity: ");
        capacity = scanner.nextInt();
        scanner.nextLine();

        lot = new Car[capacity];
        tempLot = new Car[capacity]; // Temp stack same size

        boolean running = true;
        while (running) {
            System.out.println("\n===== Parking Lot (Stack) =====");
            System.out.println("Spots used: " + (top + 1) + "/" + capacity);
            System.out.println("1. Park Car (Push)");
            System.out.println("2. Remove Last Car (Pop)");
            System.out.println("3. Remove Specific Car");
            System.out.println("4. View Last Parked Car (Peek)");
            System.out.println("5. View All Cars");
            System.out.println("6. Search Car");
            System.out.println("7. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: parkCar(scanner); break;
                case 2: removeLastCar(); break;
                case 3: removeSpecificCar(scanner); break;
                case 4: peekCar(); break;
                case 5: viewAll(); break;
                case 6: searchCar(scanner); break;
                case 7: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * PARK CAR — Push onto stack: O(1)
     * INTERVIEW: Always check for stack overflow!
     */
    static void parkCar(Scanner scanner) {
        if (top == capacity - 1) {
            System.out.println("Parking lot is FULL! (Stack Overflow)");
            return;
        }

        System.out.print("Enter license plate: ");
        String plate = scanner.nextLine();
        System.out.print("Enter owner name: ");
        String owner = scanner.nextLine();

        Car car = new Car(plate, owner);
        lot[++top] = car; // Push: increment then assign

        System.out.println("Car parked at spot " + (top + 1) + ": " + car);
    }

    /**
     * REMOVE LAST CAR — Pop from stack: O(1)
     * INTERVIEW: This is the standard stack pop.
     * The last car in is the first car out.
     */
    static void removeLastCar() {
        if (top == -1) {
            System.out.println("Parking lot is EMPTY! (Stack Underflow)");
            return;
        }

        Car removed = lot[top--]; // Pop: get then decrement
        System.out.println("Removed: " + removed);
        System.out.println("Duration: " + getDuration(removed.entryTime));
    }

    /**
     * REMOVE SPECIFIC CAR — O(n) — Must move cars above it!
     * 
     * INTERVIEW CLASSIC PROBLEM:
     * To remove a car in the middle of a stack:
     * 1. Pop all cars above the target to a temporary stack
     * 2. Pop the target car
     * 3. Push all cars back from temporary stack
     * 
     * This demonstrates why stacks are INEFFICIENT for random access.
     * If you need random access, use an array or linked list instead.
     */
    static void removeSpecificCar(Scanner scanner) {
        if (top == -1) {
            System.out.println("Parking lot is empty!");
            return;
        }

        System.out.print("Enter license plate to remove: ");
        String plate = scanner.nextLine();

        // First, find if the car exists
        int targetIndex = -1;
        for (int i = 0; i <= top; i++) {
            if (lot[i].licensePlate.equalsIgnoreCase(plate)) {
                targetIndex = i;
                break;
            }
        }

        if (targetIndex == -1) {
            System.out.println("Car not found!");
            return;
        }

        // If it's on top, simple pop
        if (targetIndex == top) {
            removeLastCar();
            return;
        }

        // INTERVIEW KEY: Move cars above target to temp stack
        System.out.println("Moving " + (top - targetIndex) + " cars to let this car out...");
        tempTop = -1;

        // Step 1: Pop all cars above target to temp stack
        while (top > targetIndex) {
            tempLot[++tempTop] = lot[top--]; // Pop from main, push to temp
        }

        // Step 2: Remove the target car
        Car removed = lot[top--];
        System.out.println("Removed: " + removed);
        System.out.println("Duration: " + getDuration(removed.entryTime));

        // Step 3: Push cars back from temp to main
        while (tempTop >= 0) {
            lot[++top] = tempLot[tempTop--]; // Pop from temp, push to main
        }

        System.out.println("Other cars moved back into position.");
    }

    /**
     * PEEK — View top of stack without removing: O(1)
     */
    static void peekCar() {
        if (top == -1) {
            System.out.println("Parking lot is empty!");
            return;
        }
        System.out.println("Last parked (top): " + lot[top]);
    }

    /**
     * VIEW ALL — Display stack contents: O(n)
     * INTERVIEW: Display from top to bottom to show stack order.
     */
    static void viewAll() {
        if (top == -1) {
            System.out.println("Parking lot is empty!");
            return;
        }

        System.out.println("\n--- Parking Lot (top → bottom) ---");
        System.out.println("(Top car can exit first)\n");
        for (int i = top; i >= 0; i--) {
            String position = (i == top) ? " ← TOP (can exit)" : "";
            System.out.println("Spot " + (i + 1) + ": " + lot[i] + position);
        }
        System.out.println("\n[EXIT/ENTRANCE ↑]");
    }

    /**
     * SEARCH CAR — Linear search: O(n)
     * Also tells how many cars need to move for this car to exit.
     */
    static void searchCar(Scanner scanner) {
        System.out.print("Enter license plate: ");
        String plate = scanner.nextLine();

        for (int i = 0; i <= top; i++) {
            if (lot[i].licensePlate.equalsIgnoreCase(plate)) {
                int carsAbove = top - i;
                System.out.println("Found at spot " + (i + 1) + ": " + lot[i]);
                System.out.println("Cars that need to move for exit: " + carsAbove);
                return;
            }
        }
        System.out.println("Car not found in parking lot.");
    }

    /**
     * Calculate parking duration
     */
    static String getDuration(long entryTime) {
        long duration = System.currentTimeMillis() - entryTime;
        long seconds = duration / 1000;
        long minutes = seconds / 60;
        return minutes + " min " + (seconds % 60) + " sec";
    }
}
