package com.cdg.cpms;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Scanner;
import java.util.Set;

public class Main {

	public static void main(String[] args) {
		Scanner sc = new Scanner(System.in);

		Connection dbConnection = null;
		Statement dbStatement = null;
		ResultSet dbResultSet = null; // it is interface used to store records return from the query

		try {
			Class.forName("com.mysql.cj.jdbc.Driver");

			// YOUR FORMAT - Connection in same style as your first code
			dbConnection = DriverManager.getConnection("jdbc:mysql://localhost:3306/cpms_db", "root", "password");
			dbStatement = dbConnection.createStatement();

			System.out.println("==============================================");
			System.out.println("       CAMPUS PLACEMENT MANAGEMENT SYSTEM");
			System.out.println("==============================================");
			System.out.println("Database connected successfully.");

			boolean running = true;
			while (running) {
				System.out.println("\n------------- MAIN MENU -------------");
				System.out.println("1. Register student");
				System.out.println("2. Admin menu");
				System.out.println("3. Student menu");
				System.out.println("0. Exit");
				System.out.print("Enter choice: ");
				String choice = sc.nextLine().trim();

				switch (choice) {
					case "1": {
						String studentName;
						do {
							System.out.print("Enter student name: ");
							studentName = sc.nextLine().trim();
							if (studentName.isEmpty()) System.out.println("Name cannot be blank.");
						} while (studentName.isEmpty());

						String department;
						do {
							System.out.print("Enter department: ");
							department = sc.nextLine().trim();
							if (department.isEmpty()) System.out.println("Department cannot be blank.");
						} while (department.isEmpty());

						int[] marks = new int[6];
						int total = 0;
						for (int i = 0; i < 6; i++) {
							while (true) {
								System.out.print("Enter semester " + (i + 1) + " percentage (0-100): ");
								String input = sc.nextLine().trim();
								try {
									int mark = Integer.parseInt(input);
									if (mark < 0 || mark > 100) {
										System.out.println("Mark must be between 0 and 100.");
									} else {
										marks[i] = mark;
										total += mark;
										break;
									}
								} catch (NumberFormatException e) {
									System.out.println("Please enter a whole number.");
								}
							}
						}
						double average = total / 6.0;

						System.out.print("Enter skills separated by commas: ");
						String skillsInput = sc.nextLine();
						Set<String> skills = new LinkedHashSet<>();
						for (String skill : skillsInput.split(",")) {
							String cleaned = skill.trim().toUpperCase(Locale.ROOT);
							if (!cleaned.isEmpty()) skills.add(cleaned);
						}

						boolean oldAutoCommit = dbConnection.getAutoCommit();
						int generatedStudentId = -1;
						try {
							dbConnection.setAutoCommit(false);
							String studentSql = "INSERT INTO students(student_name, department) VALUES (?, ?)";
							try (PreparedStatement ps = dbConnection.prepareStatement(studentSql, Statement.RETURN_GENERATED_KEYS)) {
								ps.setString(1, studentName);
								ps.setString(2, department);
								ps.executeUpdate();
								try (ResultSet keys = ps.getGeneratedKeys()) {
									if (!keys.next()) throw new SQLException("Student ID was not generated.");
									generatedStudentId = keys.getInt(1);
								}
							}

							String marksSql = "INSERT INTO student_semester_marks(student_id, semester_no, percentage) VALUES (?, ?, ?)";
							try (PreparedStatement ps = dbConnection.prepareStatement(marksSql)) {
								for (int i = 0; i < marks.length; i++) {
									ps.setInt(1, generatedStudentId);
									ps.setInt(2, i + 1);
									ps.setInt(3, marks[i]);
									ps.addBatch();
								}
								ps.executeBatch();
							}

							if (!skills.isEmpty()) {
								String skillsSql = "INSERT INTO student_skills(student_id, skill_name) VALUES (?, ?)";
								try (PreparedStatement ps = dbConnection.prepareStatement(skillsSql)) {
									for (String skill : skills) {
										ps.setInt(1, generatedStudentId);
										ps.setString(2, skill);
										ps.addBatch();
									}
									ps.executeBatch();
								}
							}

							dbConnection.commit();
							System.out.printf(Locale.ROOT,
									"Student registered successfully! Student ID: %d | Average: %.2f%%%n",
									generatedStudentId, average);
						} catch (SQLException e) {
							dbConnection.rollback();
							System.out.println("Registration failed. All changes were rolled back: " + e.getMessage());
						} finally {
							dbConnection.setAutoCommit(oldAutoCommit);
						}
						break;
					}

					case "2": {
						boolean adminRunning = true;
						while (adminRunning) {
							System.out.println("\n------------- ADMIN MENU -------------");
							System.out.println("1. View all students");
							System.out.println("2. Add a job");
							System.out.println("3. View all jobs");
							System.out.println("4. View all applications");
							System.out.println("5. Update application status");
							System.out.println("6. View reports");
							System.out.println("0. Back to main menu");
							System.out.print("Enter choice: ");
							String adminChoice = sc.nextLine().trim();

							switch (adminChoice) {
								case "1": {
									String sql = "SELECT student_id, student_name, department FROM students ORDER BY student_id";
									try (PreparedStatement ps = dbConnection.prepareStatement(sql);
										 ResultSet rs = ps.executeQuery()) {
										boolean found = false;
										while (rs.next()) {
											found = true;
											int id = rs.getInt("student_id");
											System.out.println("\nStudent ID: " + id);
											System.out.println("Name: " + rs.getString("student_name"));
											System.out.println("Department: " + rs.getString("department"));

											try (PreparedStatement markPs = dbConnection.prepareStatement(
													"SELECT semester_no, percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no")) {
												markPs.setInt(1, id);
												try (ResultSet markRs = markPs.executeQuery()) {
													System.out.print("Semester marks: ");
													while (markRs.next()) {
														System.out.print("S" + markRs.getInt("semester_no") + "="
																+ markRs.getInt("percentage") + "% ");
													}
												}
											}

											try (PreparedStatement skillPs = dbConnection.prepareStatement(
													"SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name")) {
												skillPs.setInt(1, id);
												try (ResultSet skillRs = skillPs.executeQuery()) {
													System.out.print("\nSkills: ");
													boolean hasSkill = false;
													while (skillRs.next()) {
														if (hasSkill) System.out.print(", ");
														System.out.print(skillRs.getString("skill_name"));
														hasSkill = true;
													}
													if (!hasSkill) System.out.print("No skills added");
													System.out.println();
												}
											}
										}
										if (!found) System.out.println("No records found.");
									}
									break;
								}
								case "2": {
									System.out.print("Enter company name: ");
									String company = sc.nextLine().trim();
									System.out.print("Enter job title: ");
									String title = sc.nextLine().trim();
									if (company.isEmpty() || title.isEmpty()) {
										System.out.println("Company name and job title cannot be blank.");
										break;
									}

									double minimum;
									while (true) {
										System.out.print("Enter minimum average percentage (0-100): ");
										try {
											minimum = Double.parseDouble(sc.nextLine().trim());
											if (minimum < 0 || minimum > 100) {
												System.out.println("Percentage must be between 0 and 100.");
											} else break;
										} catch (NumberFormatException e) {
											System.out.println("Please enter a valid number.");
										}
									}

									String sql = "INSERT INTO jobs(company_name, job_title, min_percentage) VALUES (?, ?, ?)";
									try (PreparedStatement ps = dbConnection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
										ps.setString(1, company);
										ps.setString(2, title);
										ps.setDouble(3, minimum);
										ps.executeUpdate();
										try (ResultSet keys = ps.getGeneratedKeys()) {
											if (keys.next()) System.out.println("Job added successfully. Job ID: " + keys.getInt(1));
											else System.out.println("Job added, but generated ID could not be read.");
										}
									}
									break;
								}
								case "3": {
									String sql = "SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id";
									try (PreparedStatement ps = dbConnection.prepareStatement(sql);
										 ResultSet rs = ps.executeQuery()) {
										boolean found = false;
										System.out.println("\nID | Company | Job title | Minimum %");
										while (rs.next()) {
											found = true;
											System.out.printf(Locale.ROOT, "%d | %s | %s | %.2f%%%n",
													rs.getInt("job_id"), rs.getString("company_name"),
													rs.getString("job_title"), rs.getDouble("min_percentage"));
										}
										if (!found) System.out.println("No records found.");
									}
									break;
								}
								case "4": {
									String sql = "SELECT a.application_id, a.student_id, s.student_name, a.job_id, " +
											"j.company_name, j.job_title, a.application_status " +
											"FROM job_applications a JOIN students s ON a.student_id=s.student_id " +
											"JOIN jobs j ON a.job_id=j.job_id ORDER BY a.application_id";
									try (PreparedStatement ps = dbConnection.prepareStatement(sql);
										 ResultSet rs = ps.executeQuery()) {
										boolean found = false;
										System.out.println("\nApplication | Student ID | Student | Job ID | Company | Job | Status");
										while (rs.next()) {
											found = true;
											System.out.printf("%d | %d | %s | %d | %s | %s | %s%n",
													rs.getInt("application_id"), rs.getInt("student_id"),
													rs.getString("student_name"), rs.getInt("job_id"),
													rs.getString("company_name"), rs.getString("job_title"),
													rs.getString("application_status"));
										}
										if (!found) System.out.println("No records found.");
									}
									break;
								}
								case "5": {
									int applicationId;
									while (true) {
										System.out.print("Enter application ID: ");
										try {
											applicationId = Integer.parseInt(sc.nextLine().trim());
											if (applicationId <= 0) System.out.println("Enter a positive ID.");
											else break;
										} catch (NumberFormatException e) {
											System.out.println("Enter a valid integer ID.");
										}
									}
									System.out.print("Enter new status (SELECTED/REJECTED): ");
									String status = sc.nextLine().trim().toUpperCase(Locale.ROOT);
									if (!status.equals("SELECTED") && !status.equals("REJECTED")) {
										System.out.println("Invalid status. Choose SELECTED or REJECTED.");
										break;
									}
									String sql = "UPDATE job_applications SET application_status = ? " +
											"WHERE application_id = ? AND application_status = 'PENDING'";
									try (PreparedStatement ps = dbConnection.prepareStatement(sql)) {
										ps.setString(1, status);
										ps.setInt(2, applicationId);
										int updated = ps.executeUpdate();
										if (updated == 1) System.out.println("Application status updated to " + status + ".");
										else System.out.println("Application not found or it has already been decided.");
									}
									break;
								}
								case "6": {
									String totalsSql = "SELECT (SELECT COUNT(*) FROM students) AS total_students, " +
											"(SELECT COUNT(*) FROM jobs) AS total_jobs, " +
											"(SELECT COUNT(*) FROM job_applications) AS total_applications";
									try (PreparedStatement ps = dbConnection.prepareStatement(totalsSql);
										 ResultSet rs = ps.executeQuery()) {
										if (rs.next()) {
											System.out.println("\n--------- PLACEMENT REPORT ---------");
											System.out.println("Total students: " + rs.getInt("total_students"));
											System.out.println("Total jobs: " + rs.getInt("total_jobs"));
											System.out.println("Total applications: " + rs.getInt("total_applications"));
										}
									}

									int pending = 0, selected = 0, rejected = 0;
									String countSql = "SELECT application_status, COUNT(*) AS application_count " +
											"FROM job_applications GROUP BY application_status";
									try (PreparedStatement ps = dbConnection.prepareStatement(countSql);
										 ResultSet rs = ps.executeQuery()) {
										while (rs.next()) {
											String currentStatus = rs.getString("application_status");
											int count = rs.getInt("application_count");
											if ("PENDING".equals(currentStatus)) pending = count;
											else if ("SELECTED".equals(currentStatus)) selected = count;
											else if ("REJECTED".equals(currentStatus)) rejected = count;
										}
									}
									System.out.println("Pending applications: " + pending);
									System.out.println("Selected applications: " + selected);
									System.out.println("Rejected applications: " + rejected);
									break;
								}
								case "0":
									adminRunning = false;
									break;
								default:
									System.out.println("Invalid choice. Please try again.");
							}
						}
						break;
					}

					case "3": {
						int studentId;
						while (true) {
							System.out.print("Enter your student ID: ");
							try {
								studentId = Integer.parseInt(sc.nextLine().trim());
								if (studentId <= 0) System.out.println("Enter a positive student ID.");
								else break;
							} catch (NumberFormatException e) {
								System.out.println("Enter a valid integer ID.");
							}
						}

						boolean studentExists;
						try (PreparedStatement ps = dbConnection.prepareStatement(
								"SELECT student_id FROM students WHERE student_id = ?")) {
							ps.setInt(1, studentId);
							try (ResultSet rs = ps.executeQuery()) {
								studentExists = rs.next();
							}
						}
						if (!studentExists) {
							System.out.println("Student not found. Please register first.");
							break;
						}

						boolean studentRunning = true;
						while (studentRunning) {
							System.out.println("\n------------- STUDENT MENU -------------");
							System.out.println("1. View my profile");
							System.out.println("2. View jobs");
							System.out.println("3. Apply for a job");
							System.out.println("4. View my applications");
							System.out.println("0. Back to main menu");
							System.out.print("Enter choice: ");
							String studentChoice = sc.nextLine().trim();

							switch (studentChoice) {
								case "1": {
									try (PreparedStatement ps = dbConnection.prepareStatement(
											"SELECT student_name, department FROM students WHERE student_id = ?")) {
										ps.setInt(1, studentId);
										try (ResultSet rs = ps.executeQuery()) {
											if (rs.next()) {
												System.out.println("Student ID: " + studentId);
												System.out.println("Name: " + rs.getString("student_name"));
												System.out.println("Department: " + rs.getString("department"));
											}
										}
									}

									int total = 0, count = 0;
									try (PreparedStatement ps = dbConnection.prepareStatement(
											"SELECT semester_no, percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no")) {
										ps.setInt(1, studentId);
										try (ResultSet rs = ps.executeQuery()) {
											System.out.print("Semester marks: ");
											while (rs.next()) {
												int mark = rs.getInt("percentage");
												total += mark;
												count++;
												System.out.print("S" + rs.getInt("semester_no") + "=" + mark + "% ");
											}
										}
									}
									if (count > 0) System.out.printf(Locale.ROOT, "%nAverage: %.2f%%%n", total / (double) count);

									try (PreparedStatement ps = dbConnection.prepareStatement(
											"SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name")) {
										ps.setInt(1, studentId);
										try (ResultSet rs = ps.executeQuery()) {
											System.out.print("Skills: ");
											boolean found = false;
											while (rs.next()) {
												if (found) System.out.print(", ");
												System.out.print(rs.getString("skill_name"));
												found = true;
											}
											if (!found) System.out.print("No skills added");
											System.out.println();
										}
									}
									break;
								}
								case "2": {
									String sql = "SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id";
									try (PreparedStatement ps = dbConnection.prepareStatement(sql);
										 ResultSet rs = ps.executeQuery()) {
										boolean found = false;
										System.out.println("\nJob ID | Company | Job title | Minimum %");
										while (rs.next()) {
											found = true;
											System.out.printf(Locale.ROOT, "%d | %s | %s | %.2f%%%n",
													rs.getInt("job_id"), rs.getString("company_name"),
													rs.getString("job_title"), rs.getDouble("min_percentage"));
										}
										if (!found) System.out.println("No jobs available.");
									}
									break;
								}
								case "3": {
									int jobId;
									while (true) {
										System.out.print("Enter job ID to apply: ");
										try {
											jobId = Integer.parseInt(sc.nextLine().trim());
											if (jobId <= 0) System.out.println("Enter a positive job ID.");
											else break;
										} catch (NumberFormatException e) {
											System.out.println("Enter a valid integer ID.");
										}
									}

									double average;
									int markCount = 0;
									int markTotal = 0;
									try (PreparedStatement ps = dbConnection.prepareStatement(
											"SELECT percentage FROM student_semester_marks WHERE student_id = ?")) {
										ps.setInt(1, studentId);
										try (ResultSet rs = ps.executeQuery()) {
											while (rs.next()) {
												markTotal += rs.getInt("percentage");
												markCount++;
											}
										}
									}
									if (markCount != 6) {
										System.out.println("Your profile does not contain all six semester marks. Contact admin.");
										break;
									}
									average = markTotal / 6.0;

									Double minimum = null;
									try (PreparedStatement ps = dbConnection.prepareStatement(
											"SELECT min_percentage FROM jobs WHERE job_id = ?")) {
										ps.setInt(1, jobId);
										try (ResultSet rs = ps.executeQuery()) {
											if (rs.next()) minimum = rs.getDouble("min_percentage");
										}
									}
									if (minimum == null) {
										System.out.println("Job not found.");
										break;
									}
									if (average < minimum) {
										System.out.printf(Locale.ROOT,
												"Not eligible. Your average is %.2f%%; required minimum is %.2f%%.%n",
												average, minimum);
										break;
									}

									try (PreparedStatement ps = dbConnection.prepareStatement(
											"INSERT INTO job_applications(student_id, job_id, application_status) VALUES (?, ?, 'PENDING')",
											Statement.RETURN_GENERATED_KEYS)) {
										ps.setInt(1, studentId);
										ps.setInt(2, jobId);
										ps.executeUpdate();
										try (ResultSet keys = ps.getGeneratedKeys()) {
											if (keys.next()) System.out.println("Application submitted successfully. Application ID: "
													+ keys.getInt(1) + " | Status: PENDING");
											else System.out.println("Application submitted successfully. Status: PENDING");
										}
									} catch (SQLIntegrityConstraintViolationException e) {
										System.out.println("You have already applied for this job.");
									}
									break;
								}
								case "4": {
									String sql = "SELECT a.application_id, j.job_title, j.company_name, a.application_status " +
											"FROM job_applications a JOIN jobs j ON a.job_id=j.job_id " +
											"WHERE a.student_id = ? ORDER BY a.application_id";
									try (PreparedStatement ps = dbConnection.prepareStatement(sql)) {
										ps.setInt(1, studentId);
										try (ResultSet rs = ps.executeQuery()) {
											boolean found = false;
											System.out.println("\nApplication ID | Company | Job title | Status");
											while (rs.next()) {
												found = true;
												System.out.printf("%d | %s | %s | %s%n",
														rs.getInt("application_id"), rs.getString("company_name"),
														rs.getString("job_title"), rs.getString("application_status"));
											}
											if (!found) System.out.println("No applications found.");
										}
									}
									break;
								}
								case "0":
									studentRunning = false;
									break;
								default:
									System.out.println("Invalid choice. Please try again.");
							}
						}
						break;
					}

					case "0":
						running = false;
						System.out.println("Thank you for using Campus Placement Management System.");
						break;
					default:
						System.out.println("Invalid choice. Please enter 0, 1, 2, or 3.");
				}
			}
		} catch (ClassNotFoundException exception) {
			exception.printStackTrace();
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			// YOUR FORMAT - Closing in finally
			try {
				if (dbResultSet != null) {
					dbResultSet.close();
				}
				if (dbStatement != null) {
					dbStatement.close();
				}
				if (dbConnection != null) {
					dbConnection.close();
				}
			} catch (SQLException exception) {
				exception.printStackTrace();
			}
			sc.close();
		}
	}
}