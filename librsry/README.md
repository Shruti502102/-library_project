# Smart Library Management System
### Java + MySQL + JDBC | Senior Backend Developer Project

---

## Project Folder Structure

```
SmartLibrary/
│
├── schema.sql                          ← Run this first in MySQL
│
└── src/
    └── com/
        └── library/
            ├── db/
            │   └── DatabaseConnection.java     ← Singleton JDBC connection
            │
            ├── model/
            │   ├── Book.java                   ← Book POJO (Encapsulation)
            │   ├── User.java                   ← User POJO
            │   └── Transaction.java            ← Transaction POJO
            │
            ├── service/
            │   └── LibraryService.java         ← All business logic + DB queries
            │
            └── main/
                └── Main.java                   ← Entry point, menu, user interaction
```

**Why this structure?**
Each package has a single responsibility. `db` manages connections, `model` holds data, `service` runs logic, `main` handles UI. This mirrors real-world Spring Boot layered architecture and makes code maintainable and testable.

---

## Setup Instructions

### Prerequisites
- Java JDK 17+ (or JDK 11 with minor changes to switch expressions)
- MySQL 8.0+
- MySQL Connector/J (JDBC Driver JAR)
- IntelliJ IDEA (Community or Ultimate) OR VS Code with Java Extension Pack

---

### Step 1 — Set Up MySQL Database

1. Open MySQL Workbench or any MySQL client
2. Run the schema file:

```sql
SOURCE /path/to/SmartLibrary/schema.sql;
```

Or paste and run the contents of `schema.sql` manually.

This creates:
- Database: `smart_library`
- Tables: `admins`, `books`, `users`, `transactions`
- Default admin: username=`admin`, password=`admin123`
- Sample books and users for testing

---

### Step 2 — Add MySQL JDBC Driver

Download `mysql-connector-j-8.x.x.jar` from:
https://dev.mysql.com/downloads/connector/j/

**In IntelliJ IDEA:**
1. File → Project Structure → Libraries → `+` → Java
2. Select the downloaded `.jar` file → OK → Apply

**In VS Code:**
1. Create a `lib/` folder in project root
2. Drop the `.jar` file there
3. In `.vscode/settings.json` add:
```json
{
  "java.project.referencedLibraries": ["lib/*.jar"]
}
```

---

### Step 3 — Configure Database Credentials

Open `src/com/library/db/DatabaseConnection.java` and update:

```java
private static final String URL      = "jdbc:mysql://localhost:3306/smart_library";
private static final String USER     = "root";       // ← Your MySQL username
private static final String PASSWORD = "root";       // ← Your MySQL password
```

---

### Step 4 — Run the Application

**IntelliJ IDEA:**
- Right-click `Main.java` → Run 'Main.main()'

**VS Code:**
- Open `Main.java`, click the ▶ Run button above `main()`

**Terminal / Command Line:**
```bash
# From project root
javac -cp "lib/mysql-connector-j-8.x.x.jar" -d out $(find src -name "*.java")
java -cp "out:lib/mysql-connector-j-8.x.x.jar" com.library.main.Main
```

---

### Step 5 — Login & Use

Default credentials:
- **Username:** admin
- **Password:** admin123

Menu options guide you through all features.

---

## Feature Walkthrough

| Feature              | What happens in the DB                              |
|----------------------|-----------------------------------------------------|
| Admin Login          | SELECT from `admins` with username+password         |
| Add Book             | INSERT into `books`                                 |
| Delete Book          | DELETE from `books` (checks no active issues first) |
| Register User        | INSERT into `users`                                 |
| Issue Book           | INSERT into `transactions` + UPDATE `available_copies - 1` (atomic) |
| Return Book          | UPDATE `transactions` status + `available_copies + 1` (atomic) |
| View All Books       | SELECT * FROM `books`                               |
| View All Users       | SELECT * FROM `users`                              |
| View All Transactions| 3-table JOIN: `transactions ⋈ books ⋈ users`        |

---

## OOP Concepts Demonstrated

| Concept          | Where                                                          |
|------------------|----------------------------------------------------------------|
| **Encapsulation**| All model fields are `private` with public getters/setters    |
| **Polymorphism** | `toString()` overridden in Book, User, Transaction — each prints itself differently when called via `forEach(System.out::println)` |
| **Abstraction**  | `LibraryService` hides all SQL complexity from `Main`         |
| **Single Responsibility** | Each class has exactly one job                      |
| **Singleton Pattern** | `DatabaseConnection` creates only one connection        |

---

## Database Design Notes

**Why Normalization?**
- `transactions` stores `book_id` and `user_id` (not full book/user data)
- Changing a user's name only requires 1 update in `users`, not thousands of rows
- Foreign Keys enforce that you cannot issue a non-existent book to a non-existent user

**Why JDBC Transactions (commit/rollback)?**
- Issuing a book requires 2 DB writes (INSERT transaction + UPDATE book copies)
- If the second write fails, rollback() undoes the first — no inconsistent data
- This is the ACID principle: Atomicity ensures all-or-nothing

---

## Common Interview Questions & Answers

---

**Q1: What is the purpose of PreparedStatement vs Statement?**

**Answer:**
`Statement` builds the SQL string directly — if user input contains SQL keywords like `' OR 1=1 --`, it can manipulate the query (SQL Injection). `PreparedStatement` uses `?` placeholders and binds values separately. The DB treats bound values as pure data, never as SQL code. Additionally, PreparedStatements are pre-compiled by the database engine, making repeated queries faster.

---

**Q2: Why did you use the Singleton pattern for DatabaseConnection?**

**Answer:**
Opening a database connection is expensive — it involves network handshake, authentication, and resource allocation. Creating a new connection for every operation would be slow and waste memory. Singleton ensures exactly one connection is created and shared. In production, this evolves into a connection pool (HikariCP), but the concept is the same.

---

**Q3: Explain JDBC transactions — why did you use commit/rollback?**

**Answer:**
Issuing a book requires two operations: inserting a transaction record AND decrementing available copies. If the first succeeds but the second fails (e.g., DB crashes), the book appears issued but copies count is wrong — data corruption. By calling `conn.setAutoCommit(false)`, we group both operations. `commit()` makes both permanent only if both succeed. `rollback()` undoes everything if either fails. This is Atomicity — the A in ACID.

---

**Q4: How does normalization help in this project?**

**Answer:**
Without normalization, the transactions table might store full book title and user name in every row. If a book title changes, you'd need to update thousands of transaction records. With normalization, transactions only store `book_id` and `user_id` as foreign keys. Changes to books or users tables automatically reflect everywhere via JOIN queries. It reduces redundancy, prevents update anomalies, and saves storage.

---

**Q5: What OOP principles did you apply?**

**Answer:**
- **Encapsulation:** Model fields are private; only accessible via getters/setters. This allows adding validation later without breaking existing code.
- **Polymorphism:** Each model class overrides `toString()` from `Object`. The same `forEach(System.out::println)` call works for Books, Users, and Transactions — each prints itself differently.
- **Single Responsibility:** `Main` only handles I/O. `LibraryService` only handles business logic. `DatabaseConnection` only manages the connection.
- **Singleton Pattern:** One connection, shared throughout.

---

**Q6: How would you handle concurrent access (multiple users at the same time)?**

**Answer:**
Currently this is a single-threaded console app. For multi-user access: (1) Use a connection pool like HikariCP instead of a single connection. (2) Add `synchronized` to critical methods or use database-level locking. (3) The JDBC transactions already protect against partial writes. For a web app version, Spring Boot + JPA handles all of this automatically.

---

**Q7: Why is ISBN marked as UNIQUE in the books table?**

**Answer:**
ISBN (International Standard Book Number) is a globally unique identifier for books — no two different books share an ISBN. Marking it UNIQUE in the database adds a constraint at the data layer, not just the application layer. Even if someone bypasses our Java code and inserts directly into MySQL, duplicates are rejected. Defense in depth — we catch `SQLIntegrityConstraintViolationException` in Java too, so both layers are protected.

---

**Q8: How would you improve this project for production?**

**Answer:**
1. **Hash passwords** using BCrypt instead of plain text
2. **Connection pooling** with HikariCP (replaces single Singleton connection)
3. **DAO Pattern** — separate `BookDAO`, `UserDAO`, `TransactionDAO` for cleaner service layer
4. **Logging** with SLF4J/Logback instead of `System.err.println`
5. **Unit tests** with JUnit 5 and Mockito (mock the DB layer)
6. **Configuration file** for DB credentials (don't hardcode them)
7. **REST API** with Spring Boot to make it a web service

---

**Q9: What is the difference between INNER JOIN and LEFT JOIN? Where would you use LEFT JOIN here?**

**Answer:**
`INNER JOIN` returns only rows with matching records in BOTH tables. `LEFT JOIN` returns all rows from the left table, with NULLs for unmatched right-table columns. In this project, if a book was deleted but old transactions reference it (with ON DELETE SET NULL), a LEFT JOIN would still show those historical transactions. Currently we use INNER JOIN because foreign key constraints ensure all referenced books/users exist.

---

**Q10: Explain the flow when a user returns a book.**

**Answer:**
1. User provides `book_id` and `user_id`
2. Service queries `transactions` for an ISSUED record matching both IDs (edge case: no such record → error)
3. `setAutoCommit(false)` begins atomic transaction
4. UPDATE transactions: set `status = 'RETURNED'`, set `return_date = today`
5. UPDATE books: `available_copies + 1`
6. `commit()` if both succeed, else `rollback()`
7. Success/failure message shown in UI

---

## How to Explain Design Decisions in an Interview

Use this structure: **"I chose X because Y, which solves Z problem."**

- *"I used PreparedStatement because it prevents SQL Injection by treating user input as data, not SQL code."*
- *"I used JDBC transactions for issue/return because two DB writes must succeed together — partial updates would corrupt available_copies count."*
- *"I separated Main from LibraryService because the service layer can be tested independently without UI, and the UI can be changed (e.g., to a web frontend) without touching business logic."*
- *"I normalized the schema so that book and user information is stored once and referenced via foreign keys, preventing redundancy and ensuring consistency."*
- *"I used the Singleton pattern for DatabaseConnection because creating a new JDBC connection for every operation is expensive — one shared connection is sufficient for this console app."*

---

*Built with Core Java, JDBC, and MySQL — no frameworks, fully beginner-readable.*
