-- Library Management System - MySQL schema, sample data and important queries
-- Author: Chaitanya
-- (Spring Boot creates these tables automatically with ddl-auto=update.
--  This file documents the design and shows the SQL you should be able to explain.)

CREATE DATABASE IF NOT EXISTS library_db;
USE library_db;

CREATE TABLE books (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    author           VARCHAR(255) NOT NULL,
    isbn             VARCHAR(20)  NOT NULL UNIQUE,
    total_copies     INT NOT NULL CHECK (total_copies >= 0),
    available_copies INT NOT NULL CHECK (available_copies >= 0)
);

CREATE TABLE members (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL UNIQUE,
    phone       VARCHAR(15),
    joined_date DATE NOT NULL
);

CREATE TABLE borrow_records (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_id     BIGINT NOT NULL,
    member_id   BIGINT NOT NULL,
    borrow_date DATE NOT NULL,
    due_date    DATE NOT NULL,
    return_date DATE,
    fine        INT NOT NULL DEFAULT 0,
    status      VARCHAR(20) NOT NULL,
    CONSTRAINT fk_borrow_book   FOREIGN KEY (book_id)   REFERENCES books(id),
    CONSTRAINT fk_borrow_member FOREIGN KEY (member_id) REFERENCES members(id)
);

CREATE INDEX idx_borrow_member_status ON borrow_records(member_id, status);
CREATE INDEX idx_borrow_due_date      ON borrow_records(due_date);

-- ---------- Sample data ----------
INSERT INTO books (title, author, isbn, total_copies, available_copies) VALUES
('Clean Code', 'Robert C. Martin', '9780132350884', 3, 3),
('Effective Java', 'Joshua Bloch', '9780134685991', 2, 2),
('Head First Java', 'Kathy Sierra', '9780596009205', 4, 4);

INSERT INTO members (name, email, phone, joined_date) VALUES
('Chaitanya', 'chaitanya@example.com', '9876543210', CURDATE()),
('Ravi Kumar', 'ravi@example.com', '9123456780', CURDATE());

-- ---------- Important queries ----------

-- 1. Books currently borrowed by a member (JOIN)
SELECT b.title, r.borrow_date, r.due_date
FROM borrow_records r
JOIN books b ON b.id = r.book_id
WHERE r.member_id = 1 AND r.status = 'BORROWED';

-- 2. Overdue books with member details (multi-table JOIN)
SELECT m.name, m.email, b.title, r.due_date,
       DATEDIFF(CURDATE(), r.due_date) AS days_late,
       DATEDIFF(CURDATE(), r.due_date) * 5 AS fine_so_far
FROM borrow_records r
JOIN books b   ON b.id = r.book_id
JOIN members m ON m.id = r.member_id
WHERE r.status = 'BORROWED' AND r.due_date < CURDATE();

-- 3. Most borrowed books (GROUP BY + ORDER BY + LIMIT)
SELECT b.title, COUNT(r.id) AS times_borrowed
FROM books b
JOIN borrow_records r ON r.book_id = b.id
GROUP BY b.id, b.title
ORDER BY times_borrowed DESC
LIMIT 5;

-- 4. Members who currently hold 3 or more books (HAVING)
SELECT m.name, COUNT(*) AS books_held
FROM members m
JOIN borrow_records r ON r.member_id = m.id
WHERE r.status = 'BORROWED'
GROUP BY m.id, m.name
HAVING COUNT(*) >= 3;

-- 5. Total fine collected per member (SUM)
SELECT m.name, SUM(r.fine) AS total_fine
FROM members m
JOIN borrow_records r ON r.member_id = m.id
GROUP BY m.id, m.name
HAVING SUM(r.fine) > 0;

-- 6. Books that have never been borrowed (LEFT JOIN + IS NULL)
SELECT b.title
FROM books b
LEFT JOIN borrow_records r ON r.book_id = b.id
WHERE r.id IS NULL;

-- 7. Members with no borrowing activity (subquery)
SELECT name FROM members
WHERE id NOT IN (SELECT DISTINCT member_id FROM borrow_records);

-- 8. Borrow + stock update as ONE transaction (what the service does)
START TRANSACTION;
UPDATE books SET available_copies = available_copies - 1 WHERE id = 1 AND available_copies > 0;
INSERT INTO borrow_records (book_id, member_id, borrow_date, due_date, fine, status)
VALUES (1, 1, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 14 DAY), 0, 'BORROWED');
COMMIT;
