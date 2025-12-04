import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

class Course {
    private final String courseId;
    private String courseName;
    private String duration;
    private String instructor;
    private int capacity;
    private int enrolled;
    private final LocalDateTime createdAt;

    public Course(String courseId, String courseName, String duration, String instructor, int capacity) {
        this.courseId = Objects.requireNonNull(courseId, "Course ID cannot be null");
        this.courseName = normalize(courseName, "No Course");
        this.duration = normalize(duration, "N/A");
        this.instructor = normalize(instructor, "TBA");
        this.capacity = capacity > 0 ? capacity : 30;
        this.enrolled = 0;
        this.createdAt = LocalDateTime.now();
    }

    private static String normalize(String s, String def) {
        return (s == null || s.trim().isEmpty()) ? def : s.trim();
    }

    public String getCourseId() { return courseId; }
    public String getCourseName() { return courseName; }
    public void setCourseName(String name) { this.courseName = normalize(name, "No Course"); }
    public String getDuration() { return duration; }
    public void setDuration(String dur) { this.duration = normalize(dur, "N/A"); }
    public String getInstructor() { return instructor; }
    public void setInstructor(String inst) { this.instructor = normalize(inst, "TBA"); }
    public int getCapacity() { return capacity; }
    public void setCapacity(int cap) { this.capacity = cap > 0 ? cap : 30; }
    public int getEnrolled() { return enrolled; }
    public void incrementEnrolled() { if (enrolled < capacity) enrolled++; }
    public void decrementEnrolled() { if (enrolled > 0) enrolled--; }
    public boolean isFull() { return enrolled >= capacity; }
    public int getAvailableSeats() { return capacity - enrolled; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Course course = (Course) o;
        return Objects.equals(courseId, course.courseId);
    }
    @Override
    public int hashCode() { return Objects.hash(courseId); }
    @Override
    public String toString() { return courseName + " (" + courseId + ") - " + instructor; }

    public boolean matches(String query) {
        String q = query.toLowerCase();
        return courseId.toLowerCase().contains(q) || 
               courseName.toLowerCase().contains(q) ||
               instructor.toLowerCase().contains(q);
    }

    public SimpleStringProperty courseIdProperty() { return new SimpleStringProperty(courseId); }
    public SimpleStringProperty courseNameProperty() { return new SimpleStringProperty(courseName); }
    public SimpleStringProperty durationProperty() { return new SimpleStringProperty(duration); }
    public SimpleStringProperty instructorProperty() { return new SimpleStringProperty(instructor); }
    public SimpleStringProperty capacityProperty() { return new SimpleStringProperty(String.valueOf(capacity)); }
    public SimpleStringProperty enrolledProperty() { return new SimpleStringProperty(String.valueOf(enrolled)); }
    public SimpleStringProperty availabilityProperty() { 
        return new SimpleStringProperty(enrolled + "/" + capacity); 
    }
}

class Student {
    private final String studentId;
    private String studentName;
    private String email;
    private String department;
    private int year;
    private double gpa;
    private final List<Course> enrolledCourses;
    private final Map<Course, Grade> grades;
    private final LocalDateTime registrationDate;
    private String status;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");

    public Student(String studentId, String studentName, String email, String department, int year) {
        this.studentId = Objects.requireNonNull(studentId, "Student ID cannot be null");
        this.studentName = normalize(studentName, "No Name");
        setEmail(email);
        setDepartment(department);
        setYear(year);
        this.gpa = 0.0;
        this.enrolledCourses = new ArrayList<>();
        this.grades = new HashMap<>();
        this.registrationDate = LocalDateTime.now();
        this.status = "Active";
    }

    private static String normalize(String s, String def) {
        return (s == null || s.trim().isEmpty()) ? def : s.trim();
    }

    public String getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String name) { this.studentName = normalize(name, "No Name"); }
    public String getEmail() { return email; }

    public void setEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            this.email = "N/A";
        } else if (EMAIL_PATTERN.matcher(email.trim()).matches()) {
            this.email = email.trim();
        } else {
            throw new IllegalArgumentException("Invalid email format");
        }
    }

    public String getDepartment() { return department; }
    public void setDepartment(String dept) { this.department = normalize(dept, "Undeclared"); }

    public int getYear() { return year; }
    public void setYear(int y) { this.year = (y >= 1 && y <= 6) ? y : 1; }

    public double getGpa() { return gpa; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getRegistrationDate() { return registrationDate; }

    public List<Course> getEnrolledCourses() { return new ArrayList<>(enrolledCourses); }
    public Grade getGradeForCourse(Course c) { return grades.getOrDefault(c, new Grade("N/A", 0.0)); }

    public void enrollInCourse(Course c) throws IllegalStateException {
        if (c.isFull()) {
            throw new IllegalStateException("Course is full");
        }
        if (enrolledCourses.contains(c)) {
            throw new IllegalStateException("Already enrolled in this course");
        }
        enrolledCourses.add(c);
        c.incrementEnrolled();
    }

    public void dropCourse(Course c) {
        enrolledCourses.remove(c);
        grades.remove(c);
        c.decrementEnrolled();
    }

    public void assignGrade(Course c, String letterGrade, double points) {
        if (!enrolledCourses.contains(c)) {
            throw new IllegalStateException("Student not enrolled in course: " + c.getCourseName());
        }
        grades.put(c, new Grade(letterGrade, points));
        calculateGPA();
    }

    private void calculateGPA() {
        if (grades.isEmpty()) {
            this.gpa = 0.0;
            return;
        }
        double totalPoints = grades.values().stream()
                .mapToDouble(Grade::getPoints)
                .sum();
        this.gpa = totalPoints / grades.size();
    }

    public List<Course> getUnenrolledCourses(List<Course> allCourses) {
        return allCourses.stream()
                .filter(c -> !enrolledCourses.contains(c))
                .collect(Collectors.toList());
    }

    public int getCreditHours() {
        return enrolledCourses.size() * 3;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Student student = (Student) o;
        return Objects.equals(studentId, student.studentId);
    }
    @Override
    public int hashCode() { return Objects.hash(studentId); }

    public SimpleStringProperty studentIdProperty() { return new SimpleStringProperty(studentId); }
    public SimpleStringProperty studentNameProperty() { return new SimpleStringProperty(studentName); }
    public SimpleStringProperty emailProperty() { return new SimpleStringProperty(email); }
    public SimpleStringProperty departmentProperty() { return new SimpleStringProperty(department); }
    public SimpleStringProperty yearProperty() { return new SimpleStringProperty(String.valueOf(year)); }
    public SimpleStringProperty gpaProperty() { return new SimpleStringProperty(String.format("%.2f", gpa)); }
    public SimpleStringProperty statusProperty() { return new SimpleStringProperty(status); }
    public SimpleStringProperty coursesProperty() { return new SimpleStringProperty(String.valueOf(enrolledCourses.size())); }
}

class Grade {
    private final String letterGrade;
    private final double points;

    public Grade(String letterGrade, double points) {
        this.letterGrade = letterGrade;
        this.points = points;
    }

    public String getLetterGrade() { return letterGrade; }
    public double getPoints() { return points; }

    @Override
    public String toString() { return letterGrade + " (" + points + ")"; }
}

public class CourseManagementApp extends Application {

    private final ObservableList<Course> courses = FXCollections.observableArrayList();
    private final ObservableList<Student> students = FXCollections.observableArrayList();
    private final Map<String, Double> gradeScale = createGradeScale();

    private Map<String, Double> createGradeScale() {
        Map<String, Double> scale = new HashMap<>();
        scale.put("A+", 4.0);
        scale.put("A", 4.0);
        scale.put("A-", 3.7);
        scale.put("B+", 3.3);
        scale.put("B", 3.0);
        scale.put("B-", 2.7);
        scale.put("C+", 2.3);
        scale.put("C", 2.0);
        scale.put("C-", 1.7);
        scale.put("D+", 1.3);
        scale.put("D", 1.0);
        scale.put("F", 0.0);
        return scale;
    }

    @Override
    public void start(Stage primaryStage) {
        initializeSampleData();

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root");

        HBox header = createHeader();
        root.setTop(header);

        TabPane tabPane = new TabPane();
        tabPane.getStyleClass().add("tab-pane");
        tabPane.getTabs().addAll(
            createDashboardTab(),
            createCoursesTab(),
            createStudentsTab(),
            createEnrollmentsTab(),
            createSearchTab()
        );
        root.setCenter(tabPane);

        HBox footer = createFooter();
        root.setBottom(footer);

        Scene scene = new Scene(root, 1400, 850);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        primaryStage.setTitle("Course Management System");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void initializeSampleData() {
        Course c1 = new Course("CS101", "Data Structures", "4 months", "Dr. Smith", 30);
        Course c2 = new Course("CS102", "Machine Learning", "6 months", "Prof. Johnson", 25);
        Course c3 = new Course("CS103", "Web Development", "3 months", "Dr. Williams", 35);
        Course c4 = new Course("CS104", "Database Systems", "4 months", "Prof. Brown", 28);
        courses.addAll(c1, c2, c3, c4);

        try {
            Student s1 = new Student("S001", "Ashreya Ravikumar", "ashreya@university.edu", "Computer Science", 3);
            s1.enrollInCourse(c1);
            s1.enrollInCourse(c2);
            s1.assignGrade(c1, "A+", 4.0);
            s1.assignGrade(c2, "A", 4.0);

            Student s2 = new Student("S002", "Rahul Menon", "rahul@university.edu", "Computer Science", 2);
            s2.enrollInCourse(c1);
            s2.enrollInCourse(c3);
            s2.assignGrade(c1, "B+", 3.3);

            Student s3 = new Student("S003", "Priya Sharma", "priya@university.edu", "Information Technology", 3);
            s3.enrollInCourse(c2);
            s3.enrollInCourse(c4);

            students.addAll(s1, s2, s3);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private HBox createHeader() {
        HBox header = new HBox();
        header.getStyleClass().add("header");

        Text title = new Text("Course Management System");
        title.getStyleClass().add("title");

        Text subtitle = new Text("University Academic Portal");
        subtitle.getStyleClass().add("subtitle");

        VBox titleBox = new VBox(2);
        titleBox.getChildren().addAll(title, subtitle);

        HBox.setHgrow(titleBox, Priority.ALWAYS);
        header.getChildren().addAll(titleBox);
        return header;
    }

    private HBox createFooter() {
        HBox footer = new HBox();
        footer.getStyleClass().add("footer");
        footer.setAlignment(Pos.CENTER);
        footer.getChildren().add(new Text("© 2025 Ashreya Ravikumar | Advanced Course Management System"));
        return footer;
    }

    private Tab createDashboardTab() {
        Tab tab = new Tab("Dashboard");
        tab.setClosable(false);

        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));

        GridPane stats = new GridPane();
        stats.setHgap(20);
        stats.setVgap(20);

        VBox courseStat = createStatCard("Total Courses", String.valueOf(courses.size()), "#3b82f6");
        VBox studentStat = createStatCard("Total Students", String.valueOf(students.size()), "#10b981");
        int totalEnrollments = students.stream().mapToInt(s -> s.getEnrolledCourses().size()).sum();
        VBox enrollStat = createStatCard("Total Enrollments", String.valueOf(totalEnrollments), "#f59e0b");
        double avgGpa = students.stream().mapToDouble(Student::getGpa).average().orElse(0.0);
        VBox gpaStat = createStatCard("Average GPA", String.format("%.2f", avgGpa), "#8b5cf6");

        stats.add(courseStat, 0, 0);
        stats.add(studentStat, 1, 0);
        stats.add(enrollStat, 2, 0);
        stats.add(gpaStat, 3, 0);

        Label recentTitle = new Label("Recent Activities");
        recentTitle.setFont(Font.font("System", FontWeight.BOLD, 18));

        ListView<String> activityList = new ListView<>();
        activityList.getStyleClass().add("activity-list");
        activityList.setPrefHeight(300);
        ObservableList<String> activities = FXCollections.observableArrayList(
            "New student enrolled: " + (students.isEmpty() ? "None" : students.get(students.size() - 1).getStudentName()),
            "Course added: " + (courses.isEmpty() ? "None" : courses.get(courses.size() - 1).getCourseName()),
            "Total active students: " + students.stream().filter(s -> "Active".equals(s.getStatus())).count(),
            "Courses at capacity: " + courses.stream().filter(Course::isFull).count()
        );
        activityList.setItems(activities);

        layout.getChildren().addAll(stats, recentTitle, activityList);
        tab.setContent(new ScrollPane(layout));
        return tab;
    }

    private VBox createStatCard(String label, String value, String color) {
        VBox card = new VBox(10);
        card.getStyleClass().add("stat-card");
        card.setStyle("-fx-border-color: " + color + "; -fx-border-width: 0 0 0 4;");
        card.setPrefWidth(250);
        card.setPrefHeight(120);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(15));

        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("System", FontWeight.BOLD, 32));
        valueLabel.setStyle("-fx-text-fill: " + color + ";");

        Label nameLabel = new Label(label);
        nameLabel.setFont(Font.font("System", FontWeight.NORMAL, 14));
        nameLabel.setStyle("-fx-text-fill: #64748b;");

        card.getChildren().addAll(valueLabel, nameLabel);
        return card;
    }

    private Tab createCoursesTab() {
        Tab tab = new Tab("Courses");
        tab.setClosable(false);

        BorderPane layout = new BorderPane();
        layout.setPadding(new Insets(10));

        GridPane form = new GridPane();
        form.setHgap(10); 
        form.setVgap(10);
        form.setPadding(new Insets(15));
        form.getStyleClass().add("card");

        TextField idField = new TextField(); 
        idField.setPromptText("Auto: CS101, CS102...");
        TextField nameField = new TextField(); 
        nameField.setPromptText("Course Name");
        TextField durField = new TextField(); 
        durField.setPromptText("Duration (e.g., 4 months)");
        TextField instField = new TextField();
        instField.setPromptText("Instructor Name");
        Spinner<Integer> capacitySpinner = new Spinner<>(10, 100, 30);

        Button addBtn = new Button("Add Course");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> {
            String enteredId = idField.getText().trim();
            final String id = enteredId.isEmpty() ? generateId("CS", courses.size() + 101) : enteredId;
            if (courses.stream().anyMatch(c -> c.getCourseId().equals(id))) {
                showAlert("Error", "Course ID already exists: " + id, Alert.AlertType.ERROR);
                return;
            }
            String name = nameField.getText().trim();
            String dur = durField.getText().trim();
            String inst = instField.getText().trim();
            int capacity = capacitySpinner.getValue();
            
            if (name.isEmpty()) {
                showAlert("Error", "Course name is required", Alert.AlertType.ERROR);
                return;
            }
            
            courses.add(new Course(id, name, dur, inst, capacity));
            idField.clear(); nameField.clear(); durField.clear(); instField.clear();
            showAlert("Success", "Course added: " + id, Alert.AlertType.INFORMATION);
        });

        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.getStyleClass().add("btn-danger");

        form.add(new Label("Course ID:"), 0, 0); form.add(idField, 1, 0);
        form.add(new Label("Name:"), 0, 1); form.add(nameField, 1, 1);
        form.add(new Label("Duration:"), 0, 2); form.add(durField, 1, 2);
        form.add(new Label("Instructor:"), 0, 3); form.add(instField, 1, 3);
        form.add(new Label("Capacity:"), 0, 4); form.add(capacitySpinner, 1, 4);
        
        HBox btnBox = new HBox(10);
        btnBox.getChildren().addAll(addBtn, deleteBtn);
        form.add(btnBox, 1, 5);

        layout.setTop(form);

        TableView<Course> table = new TableView<>(courses);
        table.setPlaceholder(new Label("No courses available"));
        
        TableColumn<Course, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("courseId"));
        idCol.setPrefWidth(80);
        
        TableColumn<Course, String> nameCol = new TableColumn<>("Course Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        nameCol.setPrefWidth(200);
        
        TableColumn<Course, String> durCol = new TableColumn<>("Duration");
        durCol.setCellValueFactory(new PropertyValueFactory<>("duration"));
        durCol.setPrefWidth(100);
        
        TableColumn<Course, String> instCol = new TableColumn<>("Instructor");
        instCol.setCellValueFactory(new PropertyValueFactory<>("instructor"));
        instCol.setPrefWidth(150);
        
        TableColumn<Course, String> availCol = new TableColumn<>("Availability");
        availCol.setCellValueFactory(new PropertyValueFactory<>("availability"));
        availCol.setPrefWidth(100);
        
        table.getColumns().addAll(idCol, nameCol, durCol, instCol, availCol);
        
        deleteBtn.setOnAction(e -> {
            Course selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert("Warning", "Please select a course to delete", Alert.AlertType.WARNING);
                return;
            }
            if (selected.getEnrolled() > 0) {
                showAlert("Error", "Cannot delete course with enrolled students", Alert.AlertType.ERROR);
                return;
            }
            courses.remove(selected);
            showAlert("Success", "Course deleted", Alert.AlertType.INFORMATION);
        });
        
        layout.setCenter(new ScrollPane(table));
        tab.setContent(layout);
        return tab;
    }

    private Tab createStudentsTab() {
        Tab tab = new Tab("Students");
        tab.setClosable(false);

        BorderPane layout = new BorderPane();
        layout.setPadding(new Insets(10));

        GridPane form = new GridPane();
        form.setHgap(10); 
        form.setVgap(10);
        form.setPadding(new Insets(15));
        form.getStyleClass().add("card");

        TextField idField = new TextField(); 
        idField.setPromptText("Auto: S001...");
        TextField nameField = new TextField(); 
        nameField.setPromptText("Full Name");
        TextField emailField = new TextField(); 
        emailField.setPromptText("Email Address");
        TextField deptField = new TextField(); 
        deptField.setPromptText("Department");
        Spinner<Integer> yearSpinner = new Spinner<>(1, 6, 1);

        Button addBtn = new Button("Add Student");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> {
            try {
                String enteredId = idField.getText().trim();
                final String id = enteredId.isEmpty() ? generateId("S", students.size() + 1) : enteredId;
                if (students.stream().anyMatch(s -> s.getStudentId().equals(id))) {
                    showAlert("Error", "Student ID exists: " + id, Alert.AlertType.ERROR);
                    return;
                }
                String name = nameField.getText().trim();
                String email = emailField.getText().trim();
                String dept = deptField.getText().trim();
                int year = yearSpinner.getValue();
                
                if (name.isEmpty() || email.isEmpty()) {
                    showAlert("Error", "Name and email are required", Alert.AlertType.ERROR);
                    return;
                }
                
                students.add(new Student(id, name, email, dept, year));
                idField.clear(); nameField.clear(); emailField.clear(); deptField.clear();
                showAlert("Success", "Student added: " + id, Alert.AlertType.INFORMATION);
            } catch (Exception ex) {
                showAlert("Error", "Invalid input: " + ex.getMessage(), Alert.AlertType.ERROR);
            }
        });

        form.add(new Label("Student ID:"), 0, 0); form.add(idField, 1, 0);
        form.add(new Label("Name:"), 0, 1); form.add(nameField, 1, 1);
        form.add(new Label("Email:"), 0, 2); form.add(emailField, 1, 2);
        form.add(new Label("Department:"), 0, 3); form.add(deptField, 1, 3);
        form.add(new Label("Year:"), 0, 4); form.add(yearSpinner, 1, 4);
        form.add(addBtn, 1, 5);

        layout.setTop(form);

        TableView<Student> table = new TableView<>(students);
        table.setPlaceholder(new Label("No students registered"));
        
        TableColumn<Student, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        idCol.setPrefWidth(80);
        
        TableColumn<Student, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        nameCol.setPrefWidth(180);
        
        TableColumn<Student, String> emailCol = new TableColumn<>("Email");
        emailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        emailCol.setPrefWidth(200);
        
        TableColumn<Student, String> deptCol = new TableColumn<>("Department");
        deptCol.setCellValueFactory(new PropertyValueFactory<>("department"));
        deptCol.setPrefWidth(150);
        
        TableColumn<Student, String> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(new PropertyValueFactory<>("year"));
        yearCol.setPrefWidth(60);
        
        TableColumn<Student, String> gpaCol = new TableColumn<>("GPA");
        gpaCol.setCellValueFactory(new PropertyValueFactory<>("gpa"));
        gpaCol.setPrefWidth(70);
        
        TableColumn<Student, String> coursesCol = new TableColumn<>("Courses");
        coursesCol.setCellValueFactory(new PropertyValueFactory<>("courses"));
        coursesCol.setPrefWidth(80);
        
        table.getColumns().addAll(idCol, nameCol, emailCol, deptCol, yearCol, gpaCol, coursesCol);
        layout.setCenter(new ScrollPane(table));

        tab.setContent(layout);
        return tab;
    }

    private Tab createEnrollmentsTab() {
        Tab tab = new Tab("Enrollments");
        tab.setClosable(false);

        SplitPane split = new SplitPane();
        split.setDividerPositions(0.5);

        VBox left = new VBox(15);
        left.setPadding(new Insets(20));
        left.getStyleClass().add("card");

        Label title = new Label("Enroll / Drop Students");
        title.setFont(Font.font("System", FontWeight.BOLD, 16));

        ComboBox<Student> stuCombo = new ComboBox<>(students);
        stuCombo.setPromptText("Select Student");
        stuCombo.setMinWidth(280);

        ComboBox<Course> courseCombo = new ComboBox<>(courses);
        courseCombo.setPromptText("Select Course");
        courseCombo.setMinWidth(280);

        Label infoLabel = new Label();
        infoLabel.setWrapText(true);
        infoLabel.setStyle("-fx-text-fill: #64748b;");

        courseCombo.setOnAction(e -> {
            Course c = courseCombo.getValue();
            if (c != null) {
                infoLabel.setText("Available Seats: " + c.getAvailableSeats() + "/" + c.getCapacity());
            }
        });

        Button enrollBtn = new Button("Enroll Student");
        enrollBtn.getStyleClass().add("btn-success");
        enrollBtn.setOnAction(e -> {
            Student s = stuCombo.getValue();
            Course c = courseCombo.getValue();
            if (s == null || c == null) {
                showAlert("Warning", "Select student and course", Alert.AlertType.WARNING);
                return;
            }
            try {
                s.enrollInCourse(c);
                courses.set(courses.indexOf(c), c);
                showAlert("Success", s.getStudentName() + " enrolled in " + c.getCourseName(), Alert.AlertType.INFORMATION);
                infoLabel.setText("Available Seats: " + c.getAvailableSeats() + "/" + c.getCapacity());
            } catch (IllegalStateException ex) {
                showAlert("Error", ex.getMessage(), Alert.AlertType.ERROR);
            }
        });

        Button dropBtn = new Button("Drop Course");
        dropBtn.getStyleClass().add("btn-danger");
        dropBtn.setOnAction(e -> {
            Student s = stuCombo.getValue();
            Course c = courseCombo.getValue();
            if (s == null || c == null) {
                showAlert("Warning", "Select student and course", Alert.AlertType.WARNING);
                return;
            }
            if (!s.getEnrolledCourses().contains(c)) {
                showAlert("Warning", "Student not enrolled in this course", Alert.AlertType.WARNING);
                return;
            }
            s.dropCourse(c);
            courses.set(courses.indexOf(c), c);
            showAlert("Success", "Dropped " + c.getCourseName(), Alert.AlertType.INFORMATION);
            infoLabel.setText("Available Seats: " + c.getAvailableSeats() + "/" + c.getCapacity());
        });

        left.getChildren().addAll(title, stuCombo, courseCombo, infoLabel, enrollBtn, dropBtn);

        VBox right = new VBox(15);
        right.setPadding(new Insets(20));
        right.getStyleClass().add("card");

        Label gradeTitle = new Label("Assign Grade");
        gradeTitle.setFont(Font.font("System", FontWeight.BOLD, 16));

        ComboBox<Student> gradeStuCombo = new ComboBox<>(students);
        gradeStuCombo.setPromptText("Select Student");
        gradeStuCombo.setMinWidth(280);

        ListView<Course> courseList = new ListView<>();
        courseList.setPrefHeight(120);
        gradeStuCombo.setOnAction(e -> {
            Student s = gradeStuCombo.getValue();
            courseList.setItems(s != null ? FXCollections.observableArrayList(s.getEnrolledCourses()) : FXCollections.observableArrayList());
        });

        ComboBox<String> gradeCombo = new ComboBox<>(FXCollections.observableArrayList(
            "A+", "A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D+", "D", "F"
        ));
        gradeCombo.setPromptText("Select Grade");

        Button assignBtn = new Button("Assign Grade");
        assignBtn.getStyleClass().add("btn-primary");
        assignBtn.setOnAction(e -> {
            Student s = gradeStuCombo.getValue();
            Course c = courseList.getSelectionModel().getSelectedItem();
            String grade = gradeCombo.getValue();
            if (s == null || c == null || grade == null) {
                showAlert("Warning", "Select student, course, and grade", Alert.AlertType.WARNING);
                return;
            }
            try {
                double points = gradeScale.getOrDefault(grade, 0.0);
                s.assignGrade(c, grade, points);
                showAlert("Success", "Grade assigned: " + grade + " (GPA: " + String.format("%.2f", s.getGpa()) + ")", Alert.AlertType.INFORMATION);
                students.set(students.indexOf(s), s);
            } catch (Exception ex) {
                showAlert("Error", ex.getMessage(), Alert.AlertType.ERROR);
            }
        });

        right.getChildren().addAll(gradeTitle, gradeStuCombo, new Label("Enrolled Courses:"), courseList, gradeCombo, assignBtn);

        split.getItems().addAll(left, right);
        tab.setContent(split);
        return tab;
    }

    private Tab createSearchTab() {
        Tab tab = new Tab("Search & Analytics");
        tab.setClosable(false);

        VBox root = new VBox(20);
        root.setPadding(new Insets(20));

        VBox searchBox = new VBox(10);
        searchBox.getStyleClass().add("card");
        Label searchTitle = new Label("Search Courses");
        searchTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        HBox searchRow = new HBox(10);
        TextField searchField = new TextField();
        searchField.setPromptText("Search by ID, name, or instructor");
        searchField.setPrefWidth(300);
        Button searchBtn = new Button("Search");
        searchBtn.getStyleClass().add("btn-primary");
        searchRow.getChildren().addAll(searchField, searchBtn);

        TableView<Course> searchTable = new TableView<>();
        searchTable.setPlaceholder(new Label("Enter query and click Search"));
        searchTable.setPrefHeight(250);
        
        TableColumn<Course, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("courseId"));
        idCol.setPrefWidth(80);
        
        TableColumn<Course, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        nameCol.setPrefWidth(200);
        
        TableColumn<Course, String> instCol = new TableColumn<>("Instructor");
        instCol.setCellValueFactory(new PropertyValueFactory<>("instructor"));
        instCol.setPrefWidth(150);
        
        TableColumn<Course, String> availCol = new TableColumn<>("Availability");
        availCol.setCellValueFactory(new PropertyValueFactory<>("availability"));
        availCol.setPrefWidth(100);
        
        searchTable.getColumns().addAll(idCol, nameCol, instCol, availCol);

        searchBtn.setOnAction(e -> {
            String q = searchField.getText().trim();
            ObservableList<Course> result = q.isEmpty() ?
                courses :
                courses.stream().filter(c -> c.matches(q)).collect(Collectors.toCollection(FXCollections::observableArrayList));
            searchTable.setItems(result);
        });

        searchBox.getChildren().addAll(searchTitle, searchRow, searchTable);

        VBox recBox = new VBox(10);
        recBox.getStyleClass().add("card");
        Label recTitle = new Label("Course Recommendations");
        recTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        ComboBox<Student> stuCombo = new ComboBox<>(students);
        stuCombo.setPromptText("Select Student");
        stuCombo.setPrefWidth(300);
        
        Button recBtn = new Button("Get Recommendations");
        recBtn.getStyleClass().add("btn-secondary");

        TableView<Course> recTable = new TableView<>();
        recTable.setPrefHeight(250);
        
        TableColumn<Course, String> recIdCol = new TableColumn<>("ID");
        recIdCol.setCellValueFactory(new PropertyValueFactory<>("courseId"));
        recIdCol.setPrefWidth(80);
        
        TableColumn<Course, String> recNameCol = new TableColumn<>("Name");
        recNameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        recNameCol.setPrefWidth(200);
        
        TableColumn<Course, String> recInstCol = new TableColumn<>("Instructor");
        recInstCol.setCellValueFactory(new PropertyValueFactory<>("instructor"));
        recInstCol.setPrefWidth(150);
        
        TableColumn<Course, String> recAvailCol = new TableColumn<>("Availability");
        recAvailCol.setCellValueFactory(new PropertyValueFactory<>("availability"));
        recAvailCol.setPrefWidth(100);
        
        recTable.getColumns().addAll(recIdCol, recNameCol, recInstCol, recAvailCol);

        recBtn.setOnAction(e -> {
            Student s = stuCombo.getValue();
            if (s == null) {
                recTable.setItems(FXCollections.observableArrayList());
                return;
            }
            List<Course> unenrolled = s.getUnenrolledCourses(new ArrayList<>(courses));
            recTable.setItems(FXCollections.observableArrayList(unenrolled));
        });

        HBox recControls = new HBox(10);
        recControls.getChildren().addAll(stuCombo, recBtn);
        recBox.getChildren().addAll(recTitle, recControls, recTable);

        root.getChildren().addAll(searchBox, recBox);
        tab.setContent(new ScrollPane(root));
        return tab;
    }

    private String generateId(String prefix, int num) {
        return String.format("%s%03d", prefix, num);
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(content);
            alert.initModality(Modality.APPLICATION_MODAL);
            alert.showAndWait();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}