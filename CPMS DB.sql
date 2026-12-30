CREATE DATABASE cpms_db;
USE cpms_db;

CREATE TABLE students(
   student_id INT AUTO_INCREMENT NOT NULL PRIMARY KEY,
   student_name VARCHAR(50) NOT NULL,
   department VARCHAR(50) NOT NULL
);
CREATE TABLE student_semester_marks(
   student_id INT NOT NULL,
   semester_no INT NOT NULL CHECK (semester_no BETWEEN 1 AND 6),
   percentage INT NOT NULL CHECK (percentage BETWEEN 0 AND 100),
   PRIMARY KEY (student_id, semester_no),
   FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE
);
CREATE TABLE student_skills(
   student_id INT NOT NULL,
   skill_name VARCHAR(50) NOT NULL,
   PRIMARY KEY (student_id, skill_name),
   FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE jobs(
   job_id INT AUTO_INCREMENT NOT NULL PRIMARY KEY,
   company_name VARCHAR(100) NOT NULL,
   job_title VARCHAR(100) NOT NULL,
   min_percentage DOUBLE NOT NULL CHECK (min_percentage BETWEEN 0 AND 100)
);

CREATE TABLE job_applications(
   application_id INT AUTO_INCREMENT NOT NULL PRIMARY KEY,
   student_id INT NOT NULL,
   job_id INT NOT NULL,
   application_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (application_status IN ('PENDING','SELECTED','REJECTED')),
   UNIQUE (student_id, job_id),
   FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE ON UPDATE CASCADE,
   FOREIGN KEY (job_id) REFERENCES jobs(job_id) ON DELETE CASCADE ON UPDATE CASCADE
);

select* from students;
