package com.library.service;

import com.library.db.DatabaseConnection;
import com.library.model.Book;
import com.library.model.Transaction;
import com.library.model.User;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * LibraryService — The brain of the application.
 *
 * WHY A SERVICE CLASS?
 * The service layer separates BUSINESS LOGIC from the UI (Main class).
 * This is the "S" in SOLID principles (Single Responsibility).
 * - Main handles user interaction (input/output)
 * - LibraryService handles all database operations and business rules
 *
 * All database operations use PreparedStatement (not Statement) to:
 * 1. Prevent SQL Injection attacks
 * 2. Improve performance (query is pre-compiled)
 * 3. Handle special characters in data automatically
 */
public class LibraryService {

    // Shared connection from the singleton
    private final Connection conn;

    public LibraryService() {
        this.conn = DatabaseConnection.getConnection();
    }

    // ════════════════════════════════════════════════════════════════════════
    //  ADMIN
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Validates admin credentials against the database.
     *
     * SECURITY NOTE: In production, never store plain-text passwords.
     * Use BCrypt: BCrypt.checkpw(inputPassword, storedHash).
     *
     * @return true if credentials match a record in 'admins' table
     */
    public boolean adminLogin(String username, String password) {
        // SQL query using ? placeholders — PreparedStatement fills them safely
        String sql = "SELECT admin_id FROM admins WHERE username = ? AND password = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);  // Bind parameter 1 = username
            ps.setString(2, password);  // Bind parameter 2 = password

            ResultSet rs = ps.executeQuery();
            return rs.next(); // 'next()' returns true if at least one row found

        } catch (SQLException e) {
            System.err.println("[Login] Database error: " + e.getMessage());
            return false;
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  BOOK OPERATIONS
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Adds a new book to the library catalog.
     *
     * EDGE CASE: ISBN is UNIQUE in the DB — adding a duplicate ISBN throws
     * SQLIntegrityConstraintViolationException, which we catch and report.
     */
    public boolean addBook(Book book) {
        String sql = "INSERT INTO books (title, author, isbn, total_copies, available_copies) " +
                     "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getIsbn());
            ps.setInt   (4, book.getTotalCopies());
            ps.setInt   (5, book.getAvailableCopies());

            int rowsAffected = ps.executeUpdate(); // Returns number of rows inserted
            return rowsAffected > 0;

        } catch (SQLIntegrityConstraintViolationException e) {
            // Duplicate ISBN
            System.err.println("[Add Book] A book with this ISBN already exists: " + book.getIsbn());
            return false;
        } catch (SQLException e) {
            System.err.println("[Add Book] Error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Deletes a book by its ID.
     *
     * EDGE CASE: Cannot delete a book that is currently issued.
     * We check transactions before deleting.
     */
    public boolean deleteBook(int bookId) {
        // First, check if any copy of this book is currently issued
        String checkSql = "SELECT COUNT(*) FROM transactions WHERE book_id = ? AND status = 'ISSUED'";
        try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setInt(1, bookId);
            ResultSet rs = checkPs.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                System.err.println("[Delete Book] Cannot delete: book is currently issued to a user.");
                return false;
            }
        } catch (SQLException e) {
            System.err.println("[Delete Book] Check error: " + e.getMessage());
            return false;
        }

        // Safe to delete
        String sql = "DELETE FROM books WHERE book_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                System.err.println("[Delete Book] No book found with ID: " + bookId);
                return false;
            }
            return true;
        } catch (SQLException e) {
            System.err.println("[Delete Book] Error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Returns all books in the catalog.
     * Results are mapped from ResultSet rows → Book objects.
     */
    public List<Book> getAllBooks() {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books ORDER BY book_id";

        // try-with-resources ensures Statement is closed after use (prevents memory leaks)
        try (Statement stmt = conn.createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {

            while (rs.next()) {
                // Map each DB row to a Book object
                books.add(new Book(
                    rs.getInt   ("book_id"),
                    rs.getString("title"),
                    rs.getString("author"),
                    rs.getString("isbn"),
                    rs.getInt   ("total_copies"),
                    rs.getInt   ("available_copies")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[View Books] Error: " + e.getMessage());
        }
        return books;
    }

    /**
     * Searches for a book by ID — used internally to validate issue/return requests.
     */
    public Book getBookById(int bookId) {
        String sql = "SELECT * FROM books WHERE book_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Book(
                    rs.getInt   ("book_id"),
                    rs.getString("title"),
                    rs.getString("author"),
                    rs.getString("isbn"),
                    rs.getInt   ("total_copies"),
                    rs.getInt   ("available_copies")
                );
            }
        } catch (SQLException e) {
            System.err.println("[Get Book] Error: " + e.getMessage());
        }
        return null; // null signals "not found"
    }

    // ════════════════════════════════════════════════════════════════════════
    //  USER OPERATIONS
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Registers a new user in the system.
     * EDGE CASE: Email is UNIQUE — duplicate registration is caught.
     */
    public boolean registerUser(User user) {
        String sql = "INSERT INTO users (name, email, phone) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPhone());
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            System.err.println("[Register User] Email already registered: " + user.getEmail());
            return false;
        } catch (SQLException e) {
            System.err.println("[Register User] Error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Returns all registered users.
     */
    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY user_id";
        try (Statement stmt = conn.createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(new User(
                    rs.getInt   ("user_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("phone")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[View Users] Error: " + e.getMessage());
        }
        return users;
    }

    /**
     * Searches for a user by ID — used to validate issue/return.
     */
    public User getUserById(int userId) {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new User(
                    rs.getInt   ("user_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("phone")
                );
            }
        } catch (SQLException e) {
            System.err.println("[Get User] Error: " + e.getMessage());
        }
        return null;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  TRANSACTION OPERATIONS
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Issues a book to a user.
     *
     * HOW TRANSACTIONS WORK (JDBC):
     * We perform TWO updates atomically:
     * 1. INSERT a transaction record (marks book as issued)
     * 2. UPDATE books.available_copies -= 1
     *
     * We use conn.setAutoCommit(false) to start a manual transaction.
     * If BOTH succeed → commit(). If either fails → rollback().
     * This ensures the DB is NEVER left in a half-updated state.
     *
     * EDGE CASES HANDLED:
     * - Book doesn't exist
     * - User doesn't exist
     * - No available copies
     */
    public boolean issueBook(int bookId, int userId) {
        // Validate book
        Book book = getBookById(bookId);
        if (book == null) {
            System.err.println("[Issue] Book ID " + bookId + " not found.");
            return false;
        }
        if (!book.isAvailable()) {
            System.err.println("[Issue] No available copies of \"" + book.getTitle() + "\".");
            return false;
        }

        // Validate user
        User user = getUserById(userId);
        if (user == null) {
            System.err.println("[Issue] User ID " + userId + " not found.");
            return false;
        }

        // Begin atomic transaction — two SQL updates, both must succeed
        try {
            conn.setAutoCommit(false); // Disable auto-commit (start transaction block)

            // Step 1: Record the issue in transactions table
            String insertSql = "INSERT INTO transactions (book_id, user_id, issue_date, status) " +
                               "VALUES (?, ?, ?, 'ISSUED')";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt   (1, bookId);
                ps.setInt   (2, userId);
                ps.setDate  (3, Date.valueOf(LocalDate.now())); // Today's date
                ps.executeUpdate();
            }

            // Step 2: Decrement available copies
            String updateSql = "UPDATE books SET available_copies = available_copies - 1 " +
                               "WHERE book_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }

            conn.commit(); // Both steps succeeded — make changes permanent
            conn.setAutoCommit(true); // Restore auto-commit mode
            return true;

        } catch (SQLException e) {
            // Something went wrong — roll back ALL changes to keep DB consistent
            try { conn.rollback(); conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            System.err.println("[Issue] Transaction failed, rolled back: " + e.getMessage());
            return false;
        }
    }

    /**
     * Returns an issued book.
     *
     * EDGE CASE: The system checks that the user actually has the book issued
     * (status = 'ISSUED'). You can't return a book you never borrowed.
     *
     * Again uses JDBC transactions for atomicity.
     */
    public boolean returnBook(int bookId, int userId) {
        // Find the active (ISSUED) transaction for this book-user pair
        String findSql = "SELECT transaction_id FROM transactions " +
                         "WHERE book_id = ? AND user_id = ? AND status = 'ISSUED' " +
                         "ORDER BY issue_date DESC LIMIT 1";

        int transactionId = -1;
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setInt(1, bookId);
            ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                // No active issue record found → edge case: invalid return
                System.err.println("[Return] No active issue found for Book ID " + bookId +
                                   " and User ID " + userId + ". Cannot return.");
                return false;
            }
            transactionId = rs.getInt("transaction_id");
        } catch (SQLException e) {
            System.err.println("[Return] Lookup error: " + e.getMessage());
            return false;
        }

        // Begin atomic transaction
        try {
            conn.setAutoCommit(false);

            // Step 1: Mark the transaction as RETURNED
            String updateTxn = "UPDATE transactions " +
                                "SET status = 'RETURNED', return_date = ? " +
                                "WHERE transaction_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateTxn)) {
                ps.setDate(1, Date.valueOf(LocalDate.now()));
                ps.setInt (2, transactionId);
                ps.executeUpdate();
            }

            // Step 2: Increment available copies (book is back in stock)
            String updateBook = "UPDATE books SET available_copies = available_copies + 1 " +
                                "WHERE book_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateBook)) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }

            conn.commit();
            conn.setAutoCommit(true);
            return true;

        } catch (SQLException e) {
            try { conn.rollback(); conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            System.err.println("[Return] Transaction failed, rolled back: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves all transactions with book title and user name using a JOIN query.
     *
     * WHY JOIN?
     * Transactions table only stores book_id and user_id (foreign keys).
     * To display meaningful info, we JOIN with books and users tables.
     * This is the core benefit of normalization + relational design.
     *
     * SQL JOIN used: INNER JOIN — only returns rows where matching records exist
     * in all three tables.
     */
    public List<Transaction> getAllTransactions() {
        List<Transaction> transactions = new ArrayList<>();

        // JOIN query: pulls data from 3 tables in a single query
        String sql =
            "SELECT t.transaction_id, t.book_id, t.user_id, " +
            "       t.issue_date, t.return_date, t.status, " +
            "       b.title AS book_title, u.name AS user_name " +
            "FROM transactions t " +
            "INNER JOIN books b ON t.book_id = b.book_id " +  // Link to books table
            "INNER JOIN users u ON t.user_id = u.user_id " +  // Link to users table
            "ORDER BY t.transaction_id DESC";                   // Newest first

        try (Statement stmt = conn.createStatement();
             ResultSet rs   = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Transaction txn = new Transaction(
                    rs.getInt   ("transaction_id"),
                    rs.getInt   ("book_id"),
                    rs.getInt   ("user_id"),
                    rs.getDate  ("issue_date").toLocalDate(),
                    rs.getDate  ("return_date") != null
                        ? rs.getDate("return_date").toLocalDate() : null,
                    rs.getString("status")
                );
                // Set the joined fields (book title and user name)
                txn.setBookTitle(rs.getString("book_title"));
                txn.setUserName (rs.getString("user_name"));
                transactions.add(txn);
            }
        } catch (SQLException e) {
            System.err.println("[View Transactions] Error: " + e.getMessage());
        }
        return transactions;
    }
}
