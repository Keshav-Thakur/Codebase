import java.util.Scanner;

/**
 * ============================================================
 * BANK ACCOUNT SYSTEM USING LINKED LIST
 * ============================================================
 * 
 * CONCEPT: A banking system where accounts are stored in a
 * singly linked list. Each node represents a bank account.
 * Demonstrates linked list operations in a real-world context
 * and introduces the concept of maintaining sorted order.
 * 
 * KEY INTERVIEW TOPICS:
 * - Linked list with complex data per node
 * - Sorted insertion (insert in order)
 * - Traversal with accumulation (total balance)
 * - Node deletion with edge case handling
 * 
 * WHY LINKED LIST FOR BANK ACCOUNTS?
 * - Dynamic size: accounts can be opened/closed at any time
 * - No wasted space like arrays with fixed capacity
 * - Easy insertion/deletion without shifting
 * 
 * TRADEOFF: No direct access by index. To find account,
 * must traverse from head → O(n). A HashMap would be O(1).
 * In practice, banks use databases with B-Tree indexes!
 * ============================================================
 */
public class BankAccountSystem {

    static class AccountNode {
        int accountNumber;
        String holderName;
        double balance;
        String accountType; // SAVINGS or CHECKING
        AccountNode next;

        AccountNode(int accountNumber, String holderName, double balance, String accountType) {
            this.accountNumber = accountNumber;
            this.holderName = holderName;
            this.balance = balance;
            this.accountType = accountType;
            this.next = null;
        }

        @Override
        public String toString() {
            return String.format("Acc#%d | %s | %s | Balance: $%.2f",
                accountNumber, holderName, accountType, balance);
        }
    }

    static AccountNode head = null;
    static int accountCounter = 1000; // Auto-increment account numbers
    static int totalAccounts = 0;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        boolean running = true;
        while (running) {
            System.out.println("\n╔══════════════════════════════════════╗");
            System.out.println("║       BANK ACCOUNT SYSTEM            ║");
            System.out.println("╚══════════════════════════════════════╝");
            System.out.println("1.  Open New Account");
            System.out.println("2.  Deposit");
            System.out.println("3.  Withdraw");
            System.out.println("4.  Transfer Between Accounts");
            System.out.println("5.  Check Balance");
            System.out.println("6.  Close Account");
            System.out.println("7.  View All Accounts");
            System.out.println("8.  Bank Statistics");
            System.out.println("9.  View Transaction History");
            System.out.println("10. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: openAccount(scanner); break;
                case 2: deposit(scanner); break;
                case 3: withdraw(scanner); break;
                case 4: transfer(scanner); break;
                case 5: checkBalance(scanner); break;
                case 6: closeAccount(scanner); break;
                case 7: viewAll(); break;
                case 8: bankStats(); break;
                case 9: transactionHistory(scanner); break;
                case 10: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * OPEN ACCOUNT — Insert at end of linked list: O(n)
     * Alternatively, insert in sorted order by account number.
     * 
     * SORTED INSERTION (Interview classic):
     * 1. If empty or new node goes before head → insert at head
     * 2. Otherwise, traverse to find correct position
     * 3. Link new node between prev and current
     */
    static void openAccount(Scanner scanner) {
        System.out.print("Enter holder name: ");
        String name = scanner.nextLine();
        System.out.print("Account type (SAVINGS/CHECKING): ");
        String type = scanner.nextLine().toUpperCase();
        System.out.print("Initial deposit: $");
        double deposit = scanner.nextDouble();
        scanner.nextLine();

        if (deposit < 0) {
            System.out.println("Invalid deposit amount!");
            return;
        }

        accountCounter++;
        AccountNode newAccount = new AccountNode(accountCounter, name, deposit, type);

        // SORTED INSERTION by account number
        // INTERVIEW: This maintains the list in order for efficient display
        if (head == null || head.accountNumber > accountCounter) {
            // Insert at head
            newAccount.next = head;
            head = newAccount;
        } else {
            // Find correct position
            AccountNode current = head;
            while (current.next != null && current.next.accountNumber < accountCounter) {
                current = current.next;
            }
            newAccount.next = current.next;
            current.next = newAccount;
        }

        totalAccounts++;
        System.out.println("Account opened successfully!");
        System.out.println("Account Number: " + accountCounter);
        System.out.printf("Balance: $%.2f%n", deposit);
    }

    /**
     * FIND ACCOUNT — Linear search: O(n)
     * INTERVIEW: This helper is used by deposit, withdraw, etc.
     * Extracting it avoids code duplication (DRY principle).
     */
    static AccountNode findAccount(int accNum) {
        AccountNode current = head;
        while (current != null) {
            if (current.accountNumber == accNum) {
                return current;
            }
            current = current.next;
        }
        return null; // Not found
    }

    /**
     * DEPOSIT — Find account + update balance: O(n) + O(1)
     */
    static void deposit(Scanner scanner) {
        System.out.print("Enter account number: ");
        int accNum = scanner.nextInt();

        AccountNode account = findAccount(accNum);
        if (account == null) {
            System.out.println("Account not found!");
            return;
        }

        System.out.print("Enter deposit amount: $");
        double amount = scanner.nextDouble();

        if (amount <= 0) {
            System.out.println("Invalid amount!");
            return;
        }

        account.balance += amount;
        System.out.printf("Deposited $%.2f. New balance: $%.2f%n", amount, account.balance);
    }

    /**
     * WITHDRAW — Find account + validate + update: O(n)
     * INTERVIEW: Must check for sufficient balance!
     * This is a boundary condition check.
     */
    static void withdraw(Scanner scanner) {
        System.out.print("Enter account number: ");
        int accNum = scanner.nextInt();

        AccountNode account = findAccount(accNum);
        if (account == null) {
            System.out.println("Account not found!");
            return;
        }

        System.out.print("Enter withdrawal amount: $");
        double amount = scanner.nextDouble();

        if (amount <= 0) {
            System.out.println("Invalid amount!");
            return;
        }

        // Check sufficient balance
        if (amount > account.balance) {
            System.out.printf("Insufficient funds! Available: $%.2f%n", account.balance);
            return;
        }

        account.balance -= amount;
        System.out.printf("Withdrawn $%.2f. New balance: $%.2f%n", amount, account.balance);
    }

    /**
     * TRANSFER — Move money between two accounts
     * INTERVIEW: This demonstrates atomic-like operations.
     * In real systems, this must be a database transaction
     * (either both succeed or both fail — ACID properties).
     */
    static void transfer(Scanner scanner) {
        System.out.print("Enter source account number: ");
        int fromAcc = scanner.nextInt();
        System.out.print("Enter destination account number: ");
        int toAcc = scanner.nextInt();

        AccountNode from = findAccount(fromAcc);
        AccountNode to = findAccount(toAcc);

        if (from == null || to == null) {
            System.out.println("One or both accounts not found!");
            return;
        }

        System.out.print("Enter transfer amount: $");
        double amount = scanner.nextDouble();

        if (amount <= 0 || amount > from.balance) {
            System.out.println("Invalid amount or insufficient funds!");
            return;
        }

        // Perform transfer — debit source, credit destination
        from.balance -= amount;
        to.balance += amount;

        System.out.printf("Transferred $%.2f from Acc#%d to Acc#%d%n",
            amount, fromAcc, toAcc);
        System.out.printf("Source balance: $%.2f | Destination balance: $%.2f%n",
            from.balance, to.balance);
    }

    /**
     * CHECK BALANCE — O(n) search
     */
    static void checkBalance(Scanner scanner) {
        System.out.print("Enter account number: ");
        int accNum = scanner.nextInt();

        AccountNode account = findAccount(accNum);
        if (account == null) {
            System.out.println("Account not found!");
            return;
        }

        System.out.println(account);
    }

    /**
     * CLOSE ACCOUNT — Delete node from linked list: O(n)
     * 
     * INTERVIEW: Same deletion pattern as ContactBook:
     * Case 1: Delete head
     * Case 2: Delete middle/tail (need previous pointer)
     */
    static void closeAccount(Scanner scanner) {
        System.out.print("Enter account number to close: ");
        int accNum = scanner.nextInt();

        if (head == null) {
            System.out.println("No accounts in system!");
            return;
        }

        // Case 1: Closing head account
        if (head.accountNumber == accNum) {
            if (head.balance > 0) {
                System.out.printf("Remaining balance of $%.2f will be returned.%n", head.balance);
            }
            System.out.println("Closed: " + head.holderName + "'s account");
            head = head.next;
            totalAccounts--;
            return;
        }

        // Case 2: Search with previous pointer
        AccountNode prev = head;
        AccountNode current = head.next;

        while (current != null) {
            if (current.accountNumber == accNum) {
                if (current.balance > 0) {
                    System.out.printf("Remaining balance of $%.2f will be returned.%n", current.balance);
                }
                System.out.println("Closed: " + current.holderName + "'s account");
                prev.next = current.next; // Bypass the node
                totalAccounts--;
                return;
            }
            prev = current;
            current = current.next;
        }
        System.out.println("Account not found!");
    }

    /**
     * VIEW ALL — Traverse entire linked list: O(n)
     */
    static void viewAll() {
        if (head == null) {
            System.out.println("No accounts in system.");
            return;
        }

        System.out.println("\n--- All Bank Accounts ---");
        AccountNode current = head;
        int index = 1;
        while (current != null) {
            System.out.println(index + ". " + current);
            current = current.next;
            index++;
        }
    }

    /**
     * BANK STATISTICS — Traverse and accumulate: O(n)
     * INTERVIEW: Demonstrates traversal with computation.
     * Finding min, max, sum, avg all require full traversal.
     */
    static void bankStats() {
        if (head == null) {
            System.out.println("No accounts.");
            return;
        }

        double totalBalance = 0;
        double maxBalance = Double.MIN_VALUE;
        double minBalance = Double.MAX_VALUE;
        String richest = "", poorest = "";
        int savingsCount = 0, checkingCount = 0;

        AccountNode current = head;
        while (current != null) {
            totalBalance += current.balance;

            if (current.balance > maxBalance) {
                maxBalance = current.balance;
                richest = current.holderName;
            }
            if (current.balance < minBalance) {
                minBalance = current.balance;
                poorest = current.holderName;
            }

            if (current.accountType.equals("SAVINGS")) savingsCount++;
            else checkingCount++;

            current = current.next;
        }

        System.out.println("\n--- Bank Statistics ---");
        System.out.println("Total accounts: " + totalAccounts);
        System.out.println("Savings accounts: " + savingsCount);
        System.out.println("Checking accounts: " + checkingCount);
        System.out.printf("Total balance: $%.2f%n", totalBalance);
        System.out.printf("Average balance: $%.2f%n", totalBalance / totalAccounts);
        System.out.printf("Highest balance: $%.2f (%s)%n", maxBalance, richest);
        System.out.printf("Lowest balance: $%.2f (%s)%n", minBalance, poorest);
    }

    /**
     * TRANSACTION HISTORY placeholder
     * INTERVIEW: In a real system, you'd use another linked list
     * per account to store transactions (timestamp, type, amount).
     */
    static void transactionHistory(Scanner scanner) {
        System.out.println("Transaction history would be implemented with a");
        System.out.println("separate linked list per account, storing:");
        System.out.println("  - Timestamp");
        System.out.println("  - Transaction type (deposit/withdraw/transfer)");
        System.out.println("  - Amount");
        System.out.println("  - Balance after transaction");
        System.out.println("This is left as an exercise to implement!");
    }
}
