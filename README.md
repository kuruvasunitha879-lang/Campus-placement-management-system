# Campus-placement-management-system
A menu-driven Campus Placement Management System built with Java 21, JDBC, and MySQL 8.x. Supports transactional student registration, job listings, eligibility-checked applications, one-way status updates, and real-time placement reporting via a normalized 5-table schema.
# Campus Placement Management System (CPMS)

A menu-driven **Java 21 + JDBC + MySQL 8.x** console application that streamlines campus placement workflows—from student onboarding and job postings to automated eligibility screening, application decisions, and real-time reporting.

> Built as a single-class JDBC project (`com.cdg.cpms.Main`) using standard `java.sql` APIs inside `main()` with no custom helper classes or methods.

## Features

- **Student Registration (Atomic Transaction)** — Captures student name, department, 6 integer semester marks (`0–100`), and comma-separated skills (trimmed, uppercased via `Locale.ROOT`, and deduplicated with `LinkedHashSet`). Commits across 3 tables together or rolls back completely on failure.
- **Admin Menu (6 Operations)** — View all students (with marks and skills), add jobs with minimum percentage cutoffs, list jobs, view all applications via 3-table `JOIN`, update `PENDING` applications to `SELECTED`/`REJECTED` (one-way lock), and view placement reports.
- **Student Menu (ID-Gated, 4 Operations)** — Verifies the student ID exists, then allows viewing own profile (with calculated arithmetic average), browsing jobs, applying for eligible openings, and tracking own applications.
- **Live Placement Reporting** — Calculates total students, jobs, applications, and status counts (`PENDING`, `SELECTED`, `REJECTED`) using SQL `COUNT(*)` and `GROUP BY` with zero-initialized counters.

## Tech Stack

| Component | Details |
|---|---|
| Language & Runtime | Java 21 (`module CPMS { requires java.sql; }`) |
| Database Connectivity | JDBC (`PreparedStatement`, `ResultSet`, batching, transactions) |
| Database | MySQL 8.x (`cpms_db`) |
| Driver | MySQL Connector/J `26.10.0` |
| IDE | Eclipse |

## Database Schema (Normalized — 5 Tables)

- `students` — Master student records (`student_id` PK, `AUTO_INCREMENT`)
- `student_semester_marks` — 6 rows per student (`student_id`, `semester_no` composite PK; `CHECK` constraints for semesters `1–6` and marks `0–100`)
- `student_skills` — Unique uppercase skills per student (`student_id`, `skill_name` composite PK)
- `jobs` — Job listings with `min_percentage` cutoff (`job_id` PK, `AUTO_INCREMENT`)
- `job_applications` — Student-job applications with `UNIQUE(student_id, job_id)` and `PENDING` / `SELECTED` / `REJECTED` status

## Key JDBC & Security Practices

- Parameterized `PreparedStatement` queries throughout (no SQL string concatenation)
- `Statement.RETURN_GENERATED_KEYS` to retrieve auto-generated IDs
- `addBatch()` / `executeBatch()` for semester marks and skills inserts
- Manual transaction handling (`setAutoCommit(false)`, `commit()`, `rollback()`, restored in `finally`)
- `try-with-resources` for automatic closing of `PreparedStatement` and `ResultSet`
- Handles `SQLIntegrityConstraintViolationException` to prevent duplicate job applications

## Getting Started

1. **Prerequisites:** JDK 21, MySQL 8.x, MySQL Connector/J `26.10.0`, Eclipse IDE.
2. **Database Setup:** Create the `cpms_db` database and the 5 normalized tables with appropriate primary keys, foreign keys, `UNIQUE(student_id, job_id)`, and `CHECK` constraints.
3. **Configure Project:**
   - Import the project into Eclipse (`CPMS`).
   - Update the MySQL Connector/J JAR path in `.classpath` if needed.
   - Update the JDBC URL, username, and password in `src/com/cdg/cpms/Main.java` (avoid committing real credentials).
4. **Run:** Execute `com.cdg.cpms.Main` from Eclipse.

## Project Structure

```text
CPMS/
├── .project
├── .classpath
└── src/
    ├── module-info.java
    └── com/cdg/cpms/
        └── Main.java
```

## Scope Notes

- Uses menu-based role selection (built-in Admin choice with ID `0`; students enter their generated ID). Password authentication, profile editing/deletion, and a web UI are outside the current classroom scope and planned as future enhancements.
