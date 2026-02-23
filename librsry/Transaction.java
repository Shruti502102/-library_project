package com.library.model;

import java.time.LocalDate;

/**
 * Transaction — Model class representing a book issue/return event.
 *
 * WHY A SEPARATE TRANSACTION CLASS?
 * Transactions are a distinct concept — they record EVENTS (issue/return),
 * not just data. Keeping them separate supports the Open/Closed Principle:
 * we can add new transaction types (e.g., RENEW) without touching Book or User.
 *
 * The 'status' field uses a String matching the DB ENUM('ISSUED','RETURNED').
 */
public class Transaction {

    private int       transactionId;
    private int       bookId;
    private int       userId;
    private LocalDate issueDate;
    private LocalDate returnDate;   // null if not yet returned
    private String    status;       // "ISSUED" or "RETURNED"

    // For display purposes — joined from books/users tables
    private String    bookTitle;
    private String    userName;

    // ── Constructor for fetching from DB ─────────────────────────────────────
    public Transaction(int transactionId, int bookId, int userId,
                       LocalDate issueDate, LocalDate returnDate, String status) {
        this.transactionId = transactionId;
        this.bookId        = bookId;
        this.userId        = userId;
        this.issueDate     = issueDate;
        this.returnDate    = returnDate;
        this.status        = status;
    }

    // ── Getters & Setters ────────────────────────────────────────────────────

    public int       getTransactionId() { return transactionId; }
    public int       getBookId()        { return bookId; }
    public int       getUserId()        { return userId; }
    public LocalDate getIssueDate()     { return issueDate; }
    public LocalDate getReturnDate()    { return returnDate; }
    public String    getStatus()        { return status; }
    public String    getBookTitle()     { return bookTitle; }
    public String    getUserName()      { return userName; }

    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }
    public void setUserName(String userName)   { this.userName = userName; }
    public void setReturnDate(LocalDate d)     { this.returnDate = d; }
    public void setStatus(String status)       { this.status = status; }

    @Override
    public String toString() {
        String ret = (returnDate != null) ? returnDate.toString() : "Not returned";
        return String.format(
            "| TxnID: %-4d | Book: %-25s | User: %-20s | Issued: %s | Returned: %-12s | %s |",
            transactionId, bookTitle, userName, issueDate, ret, status
        );
    }
}
