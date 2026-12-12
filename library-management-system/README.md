# Library Management System (Full Stack)

A full-stack web application: a REST API built with **Java 17, Spring Boot 3, Spring Data JPA, and MySQL/H2** to manage books, members, and borrowing.


# Features
- Add, update, search (with pagination and sorting), and delete books
- Register and manage library members
- Borrow and return books with automatic stock updates
- Business rules: 14-day loan period, maximum 3 active books per member, no duplicate active borrow of the same book
- Automatic fine calculation for late returns (5 per day)
- Overdue books report and member borrowing history
- Input validation and global exception handling with clean JSON errors
- Unit tests with JUnit 5 and Mockito
- Swagger UI for API documentation
- Web dashboard: books (search, paging, add/edit/delete), members, borrow/return with fine display, history and overdue views

# Tech Stack
Java 17+ | Spring Boot 3.2 | Spring Data JPA (Hibernate) | MySQL (H2 for quick start) | Maven | JUnit 5 | Mockito | springdoc-openapi | HTML, CSS, JavaScript

# Database Design

books (1) ----< borrow_records >---- (1) members

- `books`: id, title, author, isbn (unique), total_copies, available_copies
- `members`: id, name, email (unique), phone, joined_date
- `borrow_records`: id, book_id (FK), member_id (FK), borrow_date, due_date, return_date, fine, status

Books and members form a many-to-many relationship, resolved by `borrow_records`.
The schema, sample data, and 8 important SQL queries (JOIN, GROUP BY, HAVING, subquery, transaction) are in [`sql/library_schema.sql`](sql/library_schema.sql).

# Project Structure
library-management-system/
│
├── pom.xml
│
├── README.md
│
├── sql/
│   └── library_schema.sql
│       ├── MySQL Schema
│       ├── Sample Data
│       └── Important Queries
│
└── src/
    │
    ├── main/
    │   │
    │   ├── java/com/chaitanya/library/    ← BACKEND
    │   │   │
    │   │   ├── controller/
    │   │   │   └── REST Endpoints
    │   │   │
    │   │   ├── service/
    │   │   │   └── Business Logic & Transactions
    │   │   │
    │   │   ├── repository/
    │   │   │   └── Database Access (Spring Data JPA)
    │   │   │
    │   │   ├── entity/
    │   │   │   └── Database Tables as Java Classes
    │   │   │
    │   │   ├── dto/
    │   │   │   └── Request / Response Objects & Validation
    │   │   │
    │   │   └── exception/
    │   │       └── Custom Exceptions & Global Handler
    │   │
    │   └── resources/
    │       │
    │       ├── application.properties
    │       │
    │       ├── application-mysql.properties
    │       │
    │       └── static/                   ← FRONTEND
    │           │
    │           ├── index.html
    │           │   └── Page Structure
    │           │
    │           ├── css/
    │           │   └── style.css
    │           │       └── Styling
    │           │
    │           └── js/
    │               └── script.js
    │                   └── Logic & REST API Calls (fetch)
    │
    └── test/
        └── JUnit & Mockito Tests

# How to Run
**Option 1: H2 in-memory database (no setup needed)**
```
mvn spring-boot:run
```
No Maven installed? Use the included Maven Wrapper instead (needs only JDK 17+):
```
.\mvnw.cmd spring-boot:run     (Windows PowerShell)
./mvnw spring-boot:run         (Mac/Linux)
```
H2 console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:librarydb`, user: `sa`, empty password)

**Option 2: MySQL**
1. Create the database: `CREATE DATABASE library_db;`
2. Set your username/password in `src/main/resources/application-mysql.properties`
3. Run: `mvn spring-boot:run -Dspring-boot.run.profiles=mysql`

**Web app (frontend): http://localhost:8080**

Swagger UI: http://localhost:8080/swagger-ui.html

**Run tests:** `mvn test` (or `.\mvnw.cmd test` on Windows)

## API Endpoints
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/books | Add a book |
| GET | /api/books?search=java&page=0&size=10&sortBy=title | List/search books |
| GET | /api/books/{id} | Get one book |
| PUT | /api/books/{id} | Update a book |
| DELETE | /api/books/{id} | Delete a book (only if no borrow history) |
| POST | /api/members | Register a member |
| GET | /api/members | List members |
| GET | /api/members/{id} | Get one member |
| DELETE | /api/members/{id} | Delete a member (only if nothing is borrowed) |
| POST | /api/borrowings | Borrow a book |
| PUT | /api/borrowings/{recordId}/return | Return a book (calculates fine) |
| GET | /api/borrowings/member/{memberId} | Member's borrowing history |
| GET | /api/borrowings | All borrow records |
| GET | /api/borrowings/active | Books currently borrowed |
| GET | /api/borrowings/overdue | All overdue books |

# Sample Requests
Add a book:
```json
POST /api/books
{ "title": "Clean Code", "author": "Robert C. Martin", "isbn": "9780132350884", "totalCopies": 3 }
```
Register a member:
```json
POST /api/members
{ "name": "Chaitanya", "email": "chaitanya@example.com", "phone": "9876543210" }
```
Borrow a book:
```json
POST /api/borrowings
{ "bookId": 1, "memberId": 1 }
```

# Error Response Example
```json
{ "timestamp": "2026-12-12T18:30:00", "status": 400, "error": "Bad Request",
  "message": "Borrow limit reached: a member can hold at most 3 books" }
```

# Key Concepts Demonstrated
-> OOP: encapsulation, layered architecture, custom exception hierarchy, constructor-based dependency injection
-> DBMS/SQL: normalization, primary/foreign keys, unique constraints, indexes, joins, aggregation
-> Transactions (ACID): `@Transactional` on borrow/return so stock and records update together or not at all
-> Testing: Mockito-based unit tests for happy paths and failure cases
