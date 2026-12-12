import java.io.*;
import java.util.*;

public class javamodule1 {

    static class Student {
        int id;
        String name, course;
        double marks;

        Student(int id, String name, String course, double marks) {
            this.id = id;
            this.name = name;
            this.course = course;
            this.marks = marks;
        }

        @Override
        public String toString() {
            return "ID: " + id + " | " + name + " | " + course + " | Marks: " + marks;
        }
    }

    // Class scope: visible to every method in this class
    static final String FILE_NAME = "students.txt";
    static final Map<Integer, Student> students = new HashMap<>();
    static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        try {
            loadFromFile();
        } catch (IOException | IllegalArgumentException e) {
            // Stop here so that a later save cannot overwrite the existing file
            System.out.println("Could not load " + FILE_NAME + ": " + e.getMessage());
            return;
        }

        try {
            runMenu();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Exiting.");
        }
    }

    static void runMenu() {
        while (true) {
            System.out.println("\n1.Add  2.View all  3.Search  4.Edit  5.Delete  6.Courses  0.Exit");
            String choice = readText("Choice: ");
            try {
                switch (choice) {
                    case "1": addStudent(); break;
                    case "2": showStudents(); break;
                    case "3": searchStudent(); break;
                    case "4": editStudent(); break;
                    case "5": deleteStudent(); break;
                    case "6": showCourses(); break;
                    case "0": return;
                    default: System.out.println("Invalid choice.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("File error: " + e.getMessage());
            }
        }
    }

    static void addStudent() throws IOException {
        int id = Integer.parseInt(readText("ID: "));
        if (students.containsKey(id)) {
            throw new IllegalArgumentException("A student with this ID already exists.");
        }
        String name = validateText(readText("Name: "));
        String course = validateText(readText("Course: "));
        double marks = validateMarks(readText("Marks (0-100): "));
        students.put(id, new Student(id, name, course, marks));
        saveToFile();
        System.out.println("Student added.");
    }

    static void showStudents() {
        if (students.isEmpty()) {
            System.out.println("No records found.");
            return;
        }
        List<Integer> ids = new ArrayList<>(students.keySet());
        Collections.sort(ids);
        for (int id : ids) {
            System.out.println(students.get(id));
        }
    }

    // Method overloading: same name, different parameter types
    static List<Student> find(int id) {
        List<Student> result = new ArrayList<>();
        if (students.containsKey(id)) result.add(students.get(id));
        return result;
    }

    static List<Student> find(String name) {
        List<Student> result = new ArrayList<>();
        for (Student s : students.values()) {
            if (s.name.toLowerCase().contains(name.toLowerCase())) result.add(s);
        }
        return result;
    }

    static void searchStudent() {
        String query = readText("Enter ID or name: ");
        List<Student> result = query.matches("\\d+") ? find(Integer.parseInt(query)) : find(query);
        if (result.isEmpty()) System.out.println("No match found.");
        else result.forEach(System.out::println);
    }

    static Student getExisting() {
        int id = Integer.parseInt(readText("ID: "));
        Student s = students.get(id);
        if (s == null) throw new IllegalArgumentException("Student not found.");
        return s;
    }

    static void editStudent() throws IOException {
        Student s = getExisting();
        String name = readText("New name (Enter to keep): ");
        String course = readText("New course (Enter to keep): ");
        String marks = readText("New marks (Enter to keep): ");

        // Validate everything first, so a bad value does not leave a half-edited record
        String newName = name.isEmpty() ? s.name : validateText(name);
        String newCourse = course.isEmpty() ? s.course : validateText(course);
        double newMarks = marks.isEmpty() ? s.marks : validateMarks(marks);

        // Java passes the object reference by value, so changing fields updates the stored record
        s.name = newName;
        s.course = newCourse;
        s.marks = newMarks;
        saveToFile();
        System.out.println("Record updated.");
    }

    static void deleteStudent() throws IOException {
        Student s = getExisting();
        students.remove(s.id);
        saveToFile();
        System.out.println("Record deleted.");
    }

    static void showCourses() {
        Set<String> courses = new HashSet<>(); // HashSet keeps only unique values
        for (Student s : students.values()) courses.add(s.course);
        System.out.println(courses.isEmpty() ? "No courses yet." : "Courses: " + courses);
    }

    static String readText(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    static String validateText(String text) {
        if (text.isEmpty() || text.contains("|")) {
            throw new IllegalArgumentException("Text cannot be empty or contain '|'.");
        }
        return text;
    }

    static double validateMarks(String text) {
        double marks = Double.parseDouble(text);
        if (!(marks >= 0 && marks <= 100)) {
            throw new IllegalArgumentException("Marks must be between 0 and 100.");
        }
        return marks;
    }

    static void saveToFile() throws IOException {
        try (PrintWriter out = new PrintWriter(FILE_NAME, "UTF-8")) {
            for (Student s : students.values()) {
                out.println(s.id + "|" + s.name + "|" + s.course + "|" + s.marks);
            }
            if (out.checkError()) throw new IOException("Could not write records.");
        }
    }

    static void loadFromFile() throws IOException {
        File file = new File(FILE_NAME);
        if (!file.exists()) return;
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\\|");
                if (p.length != 4) throw new IllegalArgumentException("Bad line: " + line);
                int id = Integer.parseInt(p[0]);
                students.put(id, new Student(id, p[1], p[2], Double.parseDouble(p[3])));
            }
        }
    }
}