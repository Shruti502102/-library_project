package com.library.main;

import com.library.db.DatabaseConnection;
import com.library.model.Book;
import com.library.model.Transaction;
import com.library.model.User;
import com.library.service.LibraryService;

import java.util.InputMismatchException;
import java.util.List;
import java.util.Scanner;

/**
 * Main — Entry point of the Smart Library Management System.
 *
 * WHY IS MAIN SEPARATE FROM SERVICE?
 * This class ONLY handles user interaction (displaying menus, reading inputs).
 * All business logic is delegated to LibraryService.
 * This is the MVC-inspired separation: Main = View/Controller, Service = Model.
 *
 * The Scanner reads input from System.in (standard input / keyboard).
 */
public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static LibraryService service;

    public static void main(String[] args) {
        service = new LibraryService();

        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║   Smart Library Management System        ║");
        System.out.println("╚══════════════════════════════════════════╝");

        // Gate access behind admin login
        if (!loginPrompt()) {
            System.out.println("Too many failed attempts. Exiting.");
            DatabaseConnection.closeConnection();
            return;
        }

        // Main menu loop — keeps running until admin chooses to exit
        boolean running = true;
        while (running) {
            showMainMenu();
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1  -> addBook();
                case 2  -> deleteBook();
                case 3  -> registerUser();
                case 4  -> issueBook();
                case 5  -> returnBook();
                case 6  -> viewAllBooks();
                case 7  -> viewAllUsers();
                case 8  -> viewAllTransactions();
                case 0  -> running = false;
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }

        System.out.println("\nGoodbye! Closing database connection...");
        DatabaseConnection.closeConnection();
    }

    // ════════════════════════════════════════════════════════════════════════
    //  LOGIN
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Prompts for admin credentials up to 3 times.
     * Returns true if login succeeds, false after 3 failures.
     */
    private static boolean loginPrompt() {
        int attempts = 0;
        while (attempts < 3) {
            System.out.println("\n─── Admin Login ───────────────────────────");
            System.out.print("Username: ");
            String username = scanner.nextLine().trim();
            System.out.print("Password: ");
            String password = scanner.nextLine().trim();

            if (service.adminLogin(username, password)) {
                System.out.println("✔ Login successful! Welcome, " + username + ".\n");
                return true;
            } else {
                attempts++;
                System.out.println("✘ Invalid credentials. Attempts left: " + (3 - attempts));
            }
        }
        return false;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  MENU DISPLAY
    // ════════════════════════════════════════════════════════════════════════

    private static void showMainMenu() {
        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.println("║              MAIN MENU                   ║");
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║  1. Add Book                             ║");
        System.out.println("║  2. Delete Book                          ║");
        System.out.println("║  3. Register User                        ║");
        System.out.println("║  4. Issue Book                           ║");
        System.out.println("║  5. Return Book                          ║");
        System.out.println("║  6. View All Books                       ║");
        System.out.println("║  7. View All Users                       ║");
        System.out.println("║  8. View All Transactions                ║");
        System.out.println("║  0. Exit                                 ║");
        System.out.println("╚══════════════════════════════════════════╝");
    }

    // ════════════════════════════════════════════════════════════════════════
    //  FEATURE IMPLEMENTATIONS
    // ════════════════════════════════════════════════════════════════════════

    /** Collects book details and calls service.addBook(). */
    private static void addBook() {
        System.out.println("\n─── Add Book ──────────────────────────────");
        System.out.print("Title  : "); String title  = scanner.nextLine().trim();
        System.out.print("Author : "); String author = scanner.nextLine().trim();
        System.out.print("ISBN   : "); String isbn   = scanner.nextLine().trim();
        int copies = readInt("Copies : ");

        if (title.isEmpty() || author.isEmpty() || isbn.isEmpty() || copies <= 0) {
            System.out.println("✘ Invalid input. All fields required and copies must be > 0.");
            return;
        }

        Book book = new Book(title, author, isbn, copies);
        if (service.addBook(book)) {
            System.out.println("✔ Book \"" + title + "\" added successfully.");
        } else {
            System.out.println("✘ Failed to add book (possibly duplicate ISBN).");
        }
    }

    /** Asks for book ID and calls service.deleteBook(). */
    private static void deleteBook() {
        System.out.println("\n─── Delete Book ───────────────────────────");
        viewAllBooks(); // Show existing books to help admin pick an ID
        int bookId = readInt("Enter Book ID to delete: ");

        if (service.deleteBook(bookId)) {
            System.out.println("✔ Book deleted successfully.");
        } else {
            System.out.println("✘ Failed to delete book.");
        }
    }

    /** Collects user details and calls service.registerUser(). */
    private static void registerUser() {
        System.out.println("\n─── Register User ─────────────────────────");
        System.out.print("Name  : "); String name  = scanner.nextLine().trim();
        System.out.print("Email : "); String email = scanner.nextLine().trim();
        System.out.print("Phone : "); String phone = scanner.nextLine().trim();

        if (name.isEmpty() || email.isEmpty()) {
            System.out.println("✘ Name and Email are required.");
            return;
        }

        User user = new User(name, email, phone);
        if (service.registerUser(user)) {
            System.out.println("✔ User \"" + name + "\" registered successfully.");
        } else {
            System.out.println("✘ Registration failed (possibly duplicate email).");
        }
    }

    /** Issues a book to a user by their respective IDs. */
    private static void issueBook() {
        System.out.println("\n─── Issue Book ────────────────────────────");
        viewAllBooks();
        int bookId = readInt("Enter Book ID to issue: ");
        viewAllUsers();
        int userId = readInt("Enter User ID        : ");

        if (service.issueBook(bookId, userId)) {
            System.out.println("✔ Book issued successfully.");
        } else {
            System.out.println("✘ Could not issue book. See error above.");
        }
    }

    /** Processes a book return. */
    private static void returnBook() {
        System.out.println("\n─── Return Book ───────────────────────────");
        int bookId = readInt("Enter Book ID to return: ");
        int userId = readInt("Enter User ID           : ");

        if (service.returnBook(bookId, userId)) {
            System.out.println("✔ Book returned successfully.");
        } else {
            System.out.println("✘ Could not process return. See error above.");
        }
    }

    /** Displays all books in a formatted table. */
    private static void viewAllBooks() {
        System.out.println("\n─── All Books ─────────────────────────────────────────────────────────────────");
        List<Book> books = service.getAllBooks();
        if (books.isEmpty()) {
            System.out.println("No books found in the catalog.");
            return;
        }
        System.out.println("| ID   | Title                          | Author               | ISBN            | Total | Available |");
        System.out.println("|------|--------------------------------|----------------------|-----------------|-------|-----------|");
        books.forEach(System.out::println); // Uses Book.toString() — polymorphism
    }

    /** Displays all registered users in a formatted table. */
    private static void viewAllUsers() {
        System.out.println("\n─── All Users ─────────────────────────────────────────────────────────────────");
        List<User> users = service.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("No users registered.");
            return;
        }
        System.out.println("| ID   | Name                      | Email                          | Phone        |");
        System.out.println("|------|---------------------------|--------------------------------|--------------|");
        users.forEach(System.out::println); // Uses User.toString() — polymorphism
    }

    /** Displays all transactions with book/user info via JOIN. */
    private static void viewAllTransactions() {
        System.out.println("\n─── All Transactions ──────────────────────────────────────────────────────────");
        List<Transaction> txns = service.getAllTransactions();
        if (txns.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }
        txns.forEach(System.out::println); // Uses Transaction.toString() — polymorphism
    }

    // ════════════════════════════════════════════════════════════════════════
    //  UTILITY
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Safely reads an integer from the user.
     * Handles InputMismatchException so invalid input doesn't crash the app.
     */
    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int val = scanner.nextInt();
                scanner.nextLine(); // Consume the trailing newline
                return val;
            } catch (InputMismatchException e) {
                System.out.println("✘ Please enter a valid number.");
                scanner.nextLine(); // Clear invalid input from buffer
            }
        }
    }
}
