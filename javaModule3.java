import java.math.BigDecimal;
import java.sql.*;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class StudentDBApp {
    private static final String URL = env("DB_URL", "jdbc:mysql://localhost:3306/student_db");
    private static final String USER = env("DB_USER", "root");
    private static final String PASSWORD = env("DB_PASSWORD", "");
    private static final Scanner sc = new Scanner(System.in);

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null ? fallback : value;
    }

    public static void main(String[] args) {
        try (Connection con = DriverManager.getConnection(URL, USER, PASSWORD)) {
            while (true) {
                System.out.println("\n1.Add  2.View  3.Update course  4.Delete  5.Pay fee  0.Exit");
                String choice = ask("Choice: ");
                try {
                    switch (choice) {
                        case "1": add(con); break;
                        case "2": view(con); break;
                        case "3": update(con); break;
                        case "4": delete(con); break;
                        case "5": payFee(con); break;
                        case "0": return;
                        default: System.out.println("Invalid choice.");
                    }
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                } catch (SQLException e) {
                    System.out.println("Database error: " + e.getMessage());
                }
            }
        } catch (SQLException e) {
            System.out.println("Could not connect: " + e.getMessage());
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed.");
        }
    }

    private static String ask(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private static String askText(String prompt, int max) {
        String text = ask(prompt);
        if (text.isEmpty() || text.length() > max) {
            throw new IllegalArgumentException("Enter 1 to " + max + " characters.");
        }
        return text;
    }

    private static int askId() {
        String text = ask("Student ID: ");
        if (!text.matches("\\d{1,9}")) throw new IllegalArgumentException("Invalid ID.");
        return Integer.parseInt(text);
    }

    private static BigDecimal askAmount(String prompt) {
        String text = ask(prompt);
        if (!text.matches("\\d{1,8}(\\.\\d{1,2})?") || new BigDecimal(text).signum() == 0) {
            throw new IllegalArgumentException("Enter a positive amount.");
        }
        return new BigDecimal(text);
    }

    private static void add(Connection con) throws SQLException {
        String name = askText("Name: ", 100);
        String course = askText("Course: ", 50);
        BigDecimal fee = askAmount("Total fee: ");
        String sql = "INSERT INTO students (name, course, total_fee) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, course);
            ps.setBigDecimal(3, fee);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) System.out.println("Added with ID " + rs.getInt(1));
            }
        }
    }

    private static void view(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM students ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println(rs.getInt("id") + " | " + rs.getString("name") + " | "
                        + rs.getString("course") + " | Paid " + rs.getBigDecimal("fee_paid")
                        + " of " + rs.getBigDecimal("total_fee"));
            }
            if (!found) System.out.println("No records.");
        }
    }

    private static void update(Connection con) throws SQLException {
        int id = askId();
        String course = askText("New course: ", 50);
        try (PreparedStatement ps = con.prepareStatement("UPDATE students SET course = ? WHERE id = ?")) {
            ps.setString(1, course);
            ps.setInt(2, id);
            System.out.println(ps.executeUpdate() > 0 ? "Updated." : "Student not found.");
        }
    }

    private static void delete(Connection con) throws SQLException {
        int id = askId();
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM students WHERE id = ?")) {
            ps.setInt(1, id);
            System.out.println(ps.executeUpdate() > 0 ? "Deleted." : "Student not found.");
        }
    }

    // Transaction: the balance update and the payment record succeed or fail together
    private static void payFee(Connection con) throws SQLException {
        int id = askId();
        BigDecimal amount = askAmount("Amount: ");
        con.setAutoCommit(false);
        try {
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE students SET fee_paid = fee_paid + ? WHERE id = ? AND fee_paid + ? <= total_fee")) {
                ps.setBigDecimal(1, amount);
                ps.setInt(2, id);
                ps.setBigDecimal(3, amount);
                if (ps.executeUpdate() == 0) {
                    throw new IllegalArgumentException("Student not found or amount exceeds the fee due.");
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO payments (student_id, amount) VALUES (?, ?)")) {
                ps.setInt(1, id);
                ps.setBigDecimal(2, amount);
                ps.executeUpdate();
            }
            con.commit();
            System.out.println("Payment recorded.");
        } catch (SQLException | RuntimeException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }
}
