-- ============================================================
-- Smart Library Management System - Database Schema
-- ============================================================
-- WHY NORMALIZATION?
-- Normalization reduces data redundancy and ensures data integrity.
-- Instead of storing user/book info in the transactions table repeatedly,
-- we store IDs (foreign keys) and JOIN when needed.
-- This follows 3NF (Third Normal Form).
-- ============================================================

-- Step 1: Create and select the database
CREATE DATABASE IF NOT EXISTS smart_library;
USE smart_library;

-- ============================================================
-- TABLE: admins
-- Stores login credentials for system administrators.
-- Separate from users for security and role clarity.
-- ============================================================
CREATE TABLE IF NOT EXISTS admins (
    admin_id   INT AUTO_INCREMENT PRIMARY KEY,     -- Unique ID for each admin
    username   VARCHAR(50) NOT NULL UNIQUE,        -- Login username (must be unique)
    password   VARCHAR(100) NOT NULL,              -- Password (in production, store hashed)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE: books
-- Stores book catalog information.
-- 'available_copies' tracks real-time availability without
-- creating duplicate rows — avoids redundancy.
-- ============================================================
CREATE TABLE IF NOT EXISTS books (
    book_id         INT AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(150) NOT NULL,
    author          VARCHAR(100) NOT NULL,
    isbn            VARCHAR(20) NOT NULL UNIQUE,   -- ISBN must be globally unique
    total_copies    INT NOT NULL DEFAULT 1,
    available_copies INT NOT NULL DEFAULT 1,
    added_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE: users
-- Stores registered library members.
-- Email is unique to prevent duplicate registrations.
-- ============================================================
CREATE TABLE IF NOT EXISTS users (
    user_id    INT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    email      VARCHAR(100) NOT NULL UNIQUE,       -- Unique constraint prevents duplicates
    phone      VARCHAR(15),
    registered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE: transactions
-- Tracks all book issue/return events.
-- Uses FOREIGN KEYs to link to books and users tables.
-- WHY FOREIGN KEYS? They enforce referential integrity —
-- you cannot issue a book that doesn't exist, or to a non-existent user.
-- ============================================================
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    book_id        INT NOT NULL,
    user_id        INT NOT NULL,
    issue_date     DATE NOT NULL,
    return_date    DATE,                           -- NULL means book not yet returned
    status         ENUM('ISSUED', 'RETURNED') DEFAULT 'ISSUED',

    -- Foreign key constraints enforce data integrity
    CONSTRAINT fk_book FOREIGN KEY (book_id) REFERENCES books(book_id),
    CONSTRAINT fk_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- ============================================================
-- SEED DATA: Default admin account
-- Username: admin | Password: admin123
-- In production, use bcrypt hashed passwords!
-- ============================================================
INSERT INTO admins (username, password) VALUES ('admin', 'admin123')
    ON DUPLICATE KEY UPDATE username = username;  -- Prevent duplicate seed on re-run

-- ============================================================
-- SAMPLE DATA (optional, for testing)
-- ============================================================
INSERT INTO books (title, author, isbn, total_copies, available_copies) VALUES
    ('Clean Code', 'Robert C. Martin', '978-0132350884', 3, 3),
    ('Effective Java', 'Joshua Bloch', '978-0134685991', 2, 2),
    ('The Pragmatic Programmer', 'Andrew Hunt', '978-0135957059', 2, 2)
ON DUPLICATE KEY UPDATE title = title;

INSERT INTO users (name, email, phone) VALUES
    ('Alice Johnson', 'alice@example.com', '9876543210'),
    ('Bob Smith', 'bob@example.com', '9123456780')
ON DUPLICATE KEY UPDATE email = email;
