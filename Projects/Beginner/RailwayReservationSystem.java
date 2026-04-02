import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;

/**
 * ============================================================
 * RAILWAY RESERVATION SYSTEM (QUEUE BASED)
 * ============================================================
 * 
 * CONCEPT: Uses a queue (FIFO) to manage train ticket booking.
 * Passengers who request tickets first get served first.
 * If seats are full, passengers are added to a waiting list queue.
 * 
 * DESIGN:
 * - Fixed number of seats in a train
 * - Booking queue: passengers waiting to book
 * - Waitlist queue: passengers waiting for cancellations
 * - On cancellation: first waitlisted passenger gets the seat
 * 
 * KEY INTERVIEW TOPICS:
 * - Queue for fair ordering (FIFO)
 * - Java's Queue interface and LinkedList implementation
 * - Waitlist pattern (queue of queues concept)
 * - State management between confirmed and waitlisted
 * 
 * JAVA QUEUE INTERFACE:
 *   offer(e) → add to rear (returns false if full)
 *   poll()   → remove from front (returns null if empty)
 *   peek()   → view front (returns null if empty)
 *   add(e), remove(), element() → throw exceptions instead
 * ============================================================
 */
public class RailwayReservationSystem {

    static class Passenger {
        int pnr;
        String name;
        int age;

        Passenger(int pnr, String name, int age) {
            this.pnr = pnr;
            this.name = name;
            this.age = age;
        }

        @Override
        public String toString() {
            return "PNR: " + pnr + " | " + name + " | Age: " + age;
        }
    }

    // Confirmed passengers stored in an array (like actual seats)
    static Passenger[] seats;
    static int totalSeats;
    static int bookedCount = 0;

    // Waiting list uses a Queue — FIFO order for fairness
    // INTERVIEW: LinkedList implements both List and Queue in Java
    static Queue<Passenger> waitlist = new LinkedList<>();

    static int pnrCounter = 1000; // Auto-increment PNR numbers

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter total seats in train: ");
        totalSeats = scanner.nextInt();
        seats = new Passenger[totalSeats];
        scanner.nextLine();

        boolean running = true;
        while (running) {
            System.out.println("\n===== Railway Reservation System =====");
            System.out.println("1. Book Ticket");
            System.out.println("2. Cancel Ticket (by PNR)");
            System.out.println("3. Check PNR Status");
            System.out.println("4. View All Bookings");
            System.out.println("5. View Waiting List");
            System.out.println("6. Availability");
            System.out.println("7. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: bookTicket(scanner); break;
                case 2: cancelTicket(scanner); break;
                case 3: checkPNR(scanner); break;
                case 4: viewBookings(); break;
                case 5: viewWaitlist(); break;
                case 6: availability(); break;
                case 7: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * BOOK TICKET
     * If seats available → assign a seat
     * If full → add to waitlist queue (FIFO)
     * 
     * INTERVIEW: This demonstrates the "overflow to queue" pattern,
     * common in load balancing, request handling, etc.
     */
    static void bookTicket(Scanner scanner) {
        System.out.print("Enter passenger name: ");
        String name = scanner.nextLine();
        System.out.print("Enter age: ");
        int age = scanner.nextInt();
        scanner.nextLine();

        pnrCounter++;
        Passenger passenger = new Passenger(pnrCounter, name, age);

        if (bookedCount < totalSeats) {
            // Seat available — confirm booking
            seats[bookedCount] = passenger;
            bookedCount++;
            System.out.println("Ticket CONFIRMED! PNR: " + passenger.pnr + " | Seat: " + bookedCount);
        } else {
            // No seats — add to waiting list
            // INTERVIEW: Queue.offer() is preferred over add()
            // offer() returns false on failure, add() throws exception
            waitlist.offer(passenger);
            System.out.println("No seats available. Added to WAITING LIST.");
            System.out.println("PNR: " + passenger.pnr + " | Waitlist Position: " + waitlist.size());
        }
    }

    /**
     * CANCEL TICKET
     * INTERVIEW KEY CONCEPT:
     * When a confirmed ticket is cancelled, the FIRST person
     * in the waitlist (queue front) gets the seat automatically.
     * This is FIFO fairness in action!
     */
    static void cancelTicket(Scanner scanner) {
        System.out.print("Enter PNR to cancel: ");
        int pnr = scanner.nextInt();

        // Search in confirmed seats
        for (int i = 0; i < bookedCount; i++) {
            if (seats[i].pnr == pnr) {
                System.out.println("Cancelled: " + seats[i].name);

                // Check if anyone is waiting
                if (!waitlist.isEmpty()) {
                    // QUEUE OPERATION: poll() removes and returns front element
                    Passenger nextPassenger = waitlist.poll();
                    seats[i] = nextPassenger; // Give cancelled seat to waitlisted passenger
                    System.out.println("Seat assigned to waitlisted passenger: " + nextPassenger.name +
                                     " (PNR: " + nextPassenger.pnr + ")");
                } else {
                    // No waitlist — shift remaining passengers (or leave empty)
                    for (int j = i; j < bookedCount - 1; j++) {
                        seats[j] = seats[j + 1];
                    }
                    seats[bookedCount - 1] = null;
                    bookedCount--;
                }
                return;
            }
        }

        // Check in waitlist
        // INTERVIEW: To remove from middle of a queue, we need to
        // iterate. LinkedList allows this since it implements List too.
        for (Passenger p : waitlist) {
            if (p.pnr == pnr) {
                waitlist.remove(p);
                System.out.println("Removed from waiting list: " + p.name);
                return;
            }
        }

        System.out.println("PNR not found!");
    }

    /**
     * CHECK PNR STATUS — Search both confirmed and waitlist
     */
    static void checkPNR(Scanner scanner) {
        System.out.print("Enter PNR: ");
        int pnr = scanner.nextInt();

        // Check confirmed
        for (int i = 0; i < bookedCount; i++) {
            if (seats[i].pnr == pnr) {
                System.out.println("Status: CONFIRMED | Seat: " + (i + 1) + " | " + seats[i]);
                return;
            }
        }

        // Check waitlist
        int position = 1;
        for (Passenger p : waitlist) {
            if (p.pnr == pnr) {
                System.out.println("Status: WAITING | Position: " + position + " | " + p);
                return;
            }
            position++;
        }

        System.out.println("PNR not found!");
    }

    static void viewBookings() {
        System.out.println("\n--- Confirmed Bookings ---");
        if (bookedCount == 0) {
            System.out.println("No bookings yet.");
            return;
        }
        for (int i = 0; i < bookedCount; i++) {
            System.out.println("Seat " + (i + 1) + ": " + seats[i]);
        }
    }

    static void viewWaitlist() {
        System.out.println("\n--- Waiting List ---");
        if (waitlist.isEmpty()) {
            System.out.println("No passengers in waiting list.");
            return;
        }
        int pos = 1;
        for (Passenger p : waitlist) {
            System.out.println("Position " + pos + ": " + p);
            pos++;
        }
    }

    static void availability() {
        int available = totalSeats - bookedCount;
        System.out.println("Total Seats: " + totalSeats);
        System.out.println("Booked: " + bookedCount);
        System.out.println("Available: " + available);
        System.out.println("Waitlisted: " + waitlist.size());
    }
}
