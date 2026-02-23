package com.library.model;

/**
 * User — Model class representing a registered library member.
 *
 * Follows the same encapsulation pattern as Book.
 * Keeping User separate from Admin reinforces the Single Responsibility Principle:
 * each class has one reason to change.
 */
public class User {

    private int    userId;
    private String name;
    private String email;
    private String phone;

    // ── Constructors ─────────────────────────────────────────────────────────

    /** Used when fetching from database (all fields known). */
    public User(int userId, String name, String email, String phone) {
        this.userId = userId;
        this.name   = name;
        this.email  = email;
        this.phone  = phone;
    }

    /** Used when registering a new user (ID assigned by DB). */
    public User(String name, String email, String phone) {
        this.name  = name;
        this.email = email;
        this.phone = phone;
    }

    // ── Getters & Setters ────────────────────────────────────────────────────

    public int    getUserId() { return userId; }
    public String getName()   { return name; }
    public String getEmail()  { return email; }
    public String getPhone()  { return phone; }

    public void setUserId(int userId) { this.userId = userId; }
    public void setName(String name)  { this.name = name; }
    public void setEmail(String email){ this.email = email; }
    public void setPhone(String phone){ this.phone = phone; }

    /** Readable string representation for display tables. */
    @Override
    public String toString() {
        return String.format(
            "| %-4d | %-25s | %-30s | %-12s |",
            userId, name, email, phone
        );
    }
}
