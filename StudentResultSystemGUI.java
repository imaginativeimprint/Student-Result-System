import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

// Constants for the application
class Constants {
    public static final String ADMIN_PASSWORD = "admin123";
    public static final int PASSING_MARKS = 40;
    public static final int MAX_MARKS = 100;
    public static final double MAX_GRADE_POINTS = 10.0;
    public static final String DATE_FORMAT = "dd-MM-yyyy";
    public static final String DATA_FILE = "students_data.ser";
    public static final Color PRIMARY_COLOR = new Color(41, 128, 185);
    public static final Color SECONDARY_COLOR = new Color(52, 152, 219);
    public static final Color SUCCESS_COLOR = new Color(46, 204, 113);
    public static final Color ERROR_COLOR = new Color(231, 76, 60);
    public static final Color WARNING_COLOR = new Color(241, 196, 15);
}

// Enhanced Student class with serialization
class Student implements Serializable {
    private static final long serialVersionUID = 1L;
    private String usn;
    private String name;
    private String dob;
    private Map<Integer, Semester> semesters;
    
    public Student(String usn, String name, String dob) {
        this.usn = usn;
        this.name = name;
        this.dob = dob;
        this.semesters = new LinkedHashMap<>();
    }
    
    // Getters and setters
    public String getUsn() { return usn; }
    public String getName() { return name; }
    public String getDob() { return dob; }
    public Map<Integer, Semester> getSemesters() { return semesters; }
    
    public void addSemester(int semNumber, Semester semester) {
        semesters.put(semNumber, semester);
    }
    
    public void removeSemester(int semNumber) {
        semesters.remove(semNumber);
    }
    
    public boolean hasMarksInSemester(int semNumber) {
        Semester sem = semesters.get(semNumber);
        if (sem == null) return false;
        
        for (Subject subject : sem.getSubjects()) {
            if (subject.getMarks() != -1) {
                return true;
            }
        }
        return false;
    }
    
    public boolean hasFailedInAnySubject(int semNumber) {
        Semester sem = semesters.get(semNumber);
        if (sem == null) return false;
        
        for (Subject subject : sem.getSubjects()) {
            if (subject.hasMarks() && subject.getMarks() < Constants.PASSING_MARKS) {
                return true;
            }
        }
        return false;
    }
    
    public boolean isPreviousSemesterCompleted(int currentSem) {
        for (int sem = 1; sem < currentSem; sem++) {
            Semester semester = semesters.get(sem);
            if (semester == null || !semester.allSubjectsHaveMarks()) {
                return false;
            }
        }
        return true;
    }
    
    public int getHighestCompletedSemester() {
        for (int sem = 8; sem >= 1; sem--) {
            Semester semester = semesters.get(sem);
            if (semester != null && semester.allSubjectsHaveMarks()) {
                return sem;
            }
        }
        return 0;
    }
    
    public int countCompletedSemesters() {
        int count = 0;
        for (int sem = 1; sem <= 8; sem++) {
            Semester semester = semesters.get(sem);
            if (semester != null && semester.allSubjectsHaveMarks()) {
                count++;
            }
        }
        return count;
    }
    
    public String getOverallStatus() {
        boolean hasFailures = false;
        boolean allCompleted = true;
        
        for (int sem = 1; sem <= 8; sem++) {
            Semester semester = semesters.get(sem);
            if (semester != null) {
                if (semester.allSubjectsHaveMarks()) {
                    if (semester.hasFailedSubjects()) {
                        hasFailures = true;
                    }
                } else if (semester.hasAnyMarks()) {
                    allCompleted = false;
                }
            }
        }
        
        if (hasFailures) return "FAIL";
        if (allCompleted) return "PASS";
        return "IN PROGRESS";
    }
    
    public double calculateOverallCGPA() {
        double totalSGPA = 0;
        int count = 0;
        
        for (int sem = 1; sem <= 8; sem++) {
            Semester semester = semesters.get(sem);
            if (semester != null && semester.allSubjectsHaveMarks()) {
                double sgpa = semester.calculateSGPA();
                totalSGPA += sgpa;
                count++;
            }
        }
        
        return count == 0 ? 0 : totalSGPA / count;
    }
}

// Enhanced Subject class
class Subject implements Serializable {
    private static final long serialVersionUID = 1L;
    private String code;
    private String name;
    private int credits;
    private int marks;
    
    public Subject(String code, String name, int credits) {
        this.code = code;
        this.name = name;
        this.credits = credits;
        this.marks = -1;
    }
    
    // Getters and setters
    public String getCode() { return code; }
    public String getName() { return name; }
    public int getCredits() { return credits; }
    public int getMarks() { return marks; }
    
    public void setMarks(int marks) {
        if (marks < 0 || marks > Constants.MAX_MARKS) {
            throw new IllegalArgumentException("Marks must be between 0 and " + Constants.MAX_MARKS);
        }
        this.marks = marks;
    }
    
    public boolean isPass() {
        return marks >= Constants.PASSING_MARKS;
    }
    
    public String getGrade() {
        if (marks == -1) return "N/A";
        if (marks < 40) return "F";
        else if (marks >= 90) return "S";
        else if (marks >= 80) return "A";
        else if (marks >= 70) return "B";
        else if (marks >= 60) return "C";
        else if (marks >= 50) return "D";
        else return "E";
    }
    
    public double getGradePoints() {
        if (marks == -1) return 0.0;
        if (marks < Constants.PASSING_MARKS) return 0.0;
        else if (marks >= 90) return 10.0;
        else if (marks >= 80) return 9.0;
        else if (marks >= 70) return 8.0;
        else if (marks >= 60) return 7.0;
        else if (marks >= 50) return 6.0;
        else if (marks >= 40) return 5.0;
        else return 0.0;
    }
    
    public boolean hasMarks() {
        return marks != -1;
    }
    
    @Override
    public String toString() {
        return code + " - " + name + " (" + credits + " credits)";
    }
}

// Enhanced Semester class
class Semester implements Serializable {
    private static final long serialVersionUID = 1L;
    private int semNumber;
    private List<Subject> subjects;
    
    public Semester(int semNumber) {
        this.semNumber = semNumber;
        this.subjects = new ArrayList<>();
    }
    
    public void initializeDefaultSubjects() {
        subjects.clear();
        switch(semNumber) {
            case 1:
                addSubject(new Subject("M101", "Mathematics-I", 4));
                addSubject(new Subject("P101", "Physics", 4));
                addSubject(new Subject("C101", "Chemistry", 3));
                addSubject(new Subject("E101", "Electrical Engineering", 3));
                addSubject(new Subject("ME101", "Mechanical Engineering", 3));
                break;
            case 2:
                addSubject(new Subject("M102", "Mathematics-II", 4));
                addSubject(new Subject("P102", "Advanced Physics", 4));
                addSubject(new Subject("C102", "Advanced Chemistry", 3));
                addSubject(new Subject("CS101", "Computer Science", 3));
                addSubject(new Subject("CE101", "Civil Engineering", 3));
                break;
            case 3:
                addSubject(new Subject("DSA", "Data Structures", 4));
                addSubject(new Subject("OOP", "Object Oriented Programming", 4));
                addSubject(new Subject("DBMS", "Database Management", 3));
                addSubject(new Subject("OS", "Operating Systems", 3));
                addSubject(new Subject("DM", "Discrete Mathematics", 3));
                break;
            case 4:
                addSubject(new Subject("ALGO", "Algorithms", 4));
                addSubject(new Subject("CN", "Computer Networks", 4));
                addSubject(new Subject("SE", "Software Engineering", 3));
                addSubject(new Subject("TOC", "Theory of Computation", 3));
                addSubject(new Subject("MP", "Microprocessors", 3));
                break;
            case 5:
                addSubject(new Subject("AI", "Artificial Intelligence", 4));
                addSubject(new Subject("ML", "Machine Learning", 4));
                addSubject(new Subject("WT", "Web Technologies", 3));
                addSubject(new Subject("CG", "Computer Graphics", 3));
                addSubject(new Subject("DAA", "Design Analysis of Algorithms", 3));
                break;
            case 6:
                addSubject(new Subject("BD", "Big Data", 4));
                addSubject(new Subject("CC", "Cloud Computing", 4));
                addSubject(new Subject("IOT", "Internet of Things", 3));
                addSubject(new Subject("IS", "Information Security", 3));
                addSubject(new Subject("CD", "Compiler Design", 3));
                break;
            case 7:
                addSubject(new Subject("DS", "Data Science", 4));
                addSubject(new Subject("NLP", "Natural Language Processing", 4));
                addSubject(new Subject("BC", "Blockchain", 3));
                addSubject(new Subject("ARVR", "AR/VR Technologies", 3));
                addSubject(new Subject("ES", "Embedded Systems", 3));
                break;
            case 8:
                addSubject(new Subject("PM", "Project Management", 4));
                addSubject(new Subject("ESD", "Enterprise System Design", 4));
                addSubject(new Subject("QA", "Quality Assurance", 3));
                addSubject(new Subject("IPR", "IPR and Patents", 3));
                addSubject(new Subject("PP", "Professional Practice", 3));
                break;
        }
    }
    
    // Getters
    public int getSemNumber() { return semNumber; }
    public List<Subject> getSubjects() { return subjects; }
    
    public void addSubject(Subject subject) {
        subjects.add(subject);
    }
    
    public void removeSubject(String subjectCode) {
        subjects.removeIf(subject -> subject.getCode().equals(subjectCode));
    }
    
    public boolean hasAnyMarks() {
        for (Subject subject : subjects) {
            if (subject.hasMarks()) {
                return true;
            }
        }
        return false;
    }
    
    public boolean allSubjectsHaveMarks() {
        for (Subject subject : subjects) {
            if (!subject.hasMarks()) {
                return false;
            }
        }
        return true;
    }
    
    public boolean hasFailedSubjects() {
        for (Subject subject : subjects) {
            if (subject.hasMarks() && !subject.isPass()) {
                return true;
            }
        }
        return false;
    }
    
    public int getFailedSubjectCount() {
        int count = 0;
        for (Subject subject : subjects) {
            if (subject.hasMarks() && !subject.isPass()) {
                count++;
            }
        }
        return count;
    }
    
    public double calculateSGPA() {
        double totalCredits = 0;
        double totalGradePoints = 0;
        boolean hasAnyMarks = false;
        
        for (Subject subject : subjects) {
            if (subject.hasMarks()) {
                totalCredits += subject.getCredits();
                totalGradePoints += subject.getGradePoints() * subject.getCredits();
                hasAnyMarks = true;
            }
        }
        
        return hasAnyMarks ? (totalCredits == 0 ? 0 : totalGradePoints / totalCredits) : 0;
    }
    
    public boolean isPass() {
        return !hasFailedSubjects();
    }
    
    public String getResultStatus() {
        if (!hasAnyMarks()) return "No Data";
        if (!allSubjectsHaveMarks()) return "Incomplete";
        return isPass() ? "PASS" : "FAIL";
    }
}

// Course Catalog Singleton
class CourseCatalog {
    private static CourseCatalog instance;
    private Map<Integer, List<Subject>> semesterSubjects;
    
    private CourseCatalog() {
        semesterSubjects = new HashMap<>();
        initializeCatalog();
    }
    
    public static synchronized CourseCatalog getInstance() {
        if (instance == null) {
            instance = new CourseCatalog();
        }
        return instance;
    }
    
    private void initializeCatalog() {
        for (int sem = 1; sem <= 8; sem++) {
            Semester tempSem = new Semester(sem);
            tempSem.initializeDefaultSubjects();
            semesterSubjects.put(sem, new ArrayList<>(tempSem.getSubjects()));
        }
    }
    
    public List<Subject> getSubjectsForSemester(int semester) {
        return new ArrayList<>(semesterSubjects.getOrDefault(semester, new ArrayList<>()));
    }
    
    public void addSubjectToSemester(int semester, Subject subject) {
        semesterSubjects.computeIfAbsent(semester, k -> new ArrayList<>()).add(subject);
    }
    
    public void removeSubjectFromSemester(int semester, String subjectCode) {
        List<Subject> subjects = semesterSubjects.get(semester);
        if (subjects != null) {
            subjects.removeIf(s -> s.getCode().equals(subjectCode));
        }
    }
}

// Data Persistence Manager
class DataManager {
    public static void saveData(Map<String, Student> students) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(Constants.DATA_FILE))) {
            oos.writeObject(students);
            System.out.println("Data saved successfully.");
        } catch (IOException e) {
            System.err.println("Error saving data: " + e.getMessage());
        }
    }
    
    @SuppressWarnings("unchecked")
    public static Map<String, Student> loadData() {
        File file = new File(Constants.DATA_FILE);
        if (!file.exists()) {
            return new HashMap<>();
        }
        
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (Map<String, Student>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Error loading data: " + e.getMessage());
            return new HashMap<>();
        }
    }
}

// Main GUI Application
public class StudentResultSystemGUI extends JFrame {
    private Map<String, Student> students;
    private CourseCatalog courseCatalog;
    private DecimalFormat df;
    
    // GUI Components
    private JTabbedPane tabbedPane;
    private CardLayout cardLayout;
    private JPanel mainPanel;
    
    // Login Panel
    private JPanel loginPanel;
    private JComboBox<String> loginTypeCombo;
    private JTextField usnField;
    private JPasswordField passwordField;
    private JTextField dobField;
    
    // Student Dashboard
    private JPanel studentDashboard;
    private JLabel studentWelcomeLabel;
    private JComboBox<Integer> semesterCombo;
    private JTable resultTable;
    private DefaultTableModel resultTableModel;
    private JTextArea resultSummaryArea;
    
    // Admin Dashboard
    private JPanel adminDashboard;
    private JTable studentsTable;
    private DefaultTableModel studentsTableModel;
    private JTextField searchField;
    
    public StudentResultSystemGUI() {
        students = DataManager.loadData();
        courseCatalog = CourseCatalog.getInstance();
        df = new DecimalFormat("#.##");
        
        initializeGUI();
        loadSampleData();
    }
    
    private void initializeGUI() {
        setTitle("East West Institute of Technology - Result Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        // Set application icon
        try {
            setIconImage(Toolkit.getDefaultToolkit().getImage("ewit_logo.png"));
        } catch (Exception e) {
            // Use default if logo not found
        }
        
        // Create menu bar
        createMenuBar();
        
        // Create main panel with card layout
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        
        // Create login panel
        createLoginPanel();
        
        // Create student dashboard
        createStudentDashboard();
        
        // Create admin dashboard
        createAdminDashboard();
        
        // Add panels to main panel
        mainPanel.add(loginPanel, "LOGIN");
        mainPanel.add(studentDashboard, "STUDENT");
        mainPanel.add(adminDashboard, "ADMIN");
        
        add(mainPanel);
        cardLayout.show(mainPanel, "LOGIN");
        
        // Style the frame
        getContentPane().setBackground(Color.WHITE);
    }
    
    private void createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        
        JMenu fileMenu = new JMenu("File");
        JMenuItem saveItem = new JMenuItem("Save Data");
        JMenuItem exitItem = new JMenuItem("Exit");
        
        saveItem.addActionListener(e -> DataManager.saveData(students));
        exitItem.addActionListener(e -> {
            DataManager.saveData(students);
            System.exit(0);
        });
        
        fileMenu.add(saveItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        
        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(e -> showAboutDialog());
        
        helpMenu.add(aboutItem);
        
        menuBar.add(fileMenu);
        menuBar.add(helpMenu);
        
        setJMenuBar(menuBar);
    }
    
    private void createLoginPanel() {
        loginPanel = new JPanel(new BorderLayout());
        loginPanel.setBackground(Color.WHITE);
        
        // Header
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(Constants.PRIMARY_COLOR);
        headerPanel.setPreferredSize(new Dimension(0, 100));
        
        JLabel titleLabel = new JLabel("EWIT RESULT MANAGEMENT SYSTEM", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 28));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel);
        
        // Main content
        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(50, 100, 50, 100));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // Login type
        gbc.gridx = 0; gbc.gridy = 0;
        contentPanel.add(new JLabel("Login Type:"), gbc);
        
        gbc.gridx = 1;
        loginTypeCombo = new JComboBox<>(new String[]{"Student Login", "Management Login"});
        loginTypeCombo.setPreferredSize(new Dimension(200, 30));
        contentPanel.add(loginTypeCombo, gbc);
        
        // USN Field
        gbc.gridx = 0; gbc.gridy = 1;
        contentPanel.add(new JLabel("USN:"), gbc);
        
        gbc.gridx = 1;
        usnField = new JTextField(20);
        usnField.setPreferredSize(new Dimension(200, 30));
        contentPanel.add(usnField, gbc);
        
        // DOB Field (for students)
        gbc.gridx = 0; gbc.gridy = 2;
        JLabel dobLabel = new JLabel("Date of Birth:");
        contentPanel.add(dobLabel, gbc);
        
        gbc.gridx = 1;
        dobField = new JTextField(20);
        dobField.setPreferredSize(new Dimension(200, 30));
        contentPanel.add(dobField, gbc);
        
        // Password Field (for admin)
        gbc.gridx = 0; gbc.gridy = 3;
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setVisible(false);
        contentPanel.add(passwordLabel, gbc);
        
        gbc.gridx = 1;
        passwordField = new JPasswordField(20);
        passwordField.setPreferredSize(new Dimension(200, 30));
        passwordField.setVisible(false);
        contentPanel.add(passwordField, gbc);
        
        // Login button
        gbc.gridx = 0; gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        JButton loginButton = new JButton("Login");
        loginButton.setBackground(Constants.SUCCESS_COLOR);
        loginButton.setForeground(Color.WHITE);
        loginButton.setFont(new Font("Arial", Font.BOLD, 14));
        loginButton.setPreferredSize(new Dimension(150, 40));
        loginButton.addActionListener(e -> performLogin());
        contentPanel.add(loginButton, gbc);
        
        // Add listener to show/hide fields based on login type
        loginTypeCombo.addActionListener(e -> {
            boolean isStudent = loginTypeCombo.getSelectedIndex() == 0;
            dobLabel.setVisible(isStudent);
            dobField.setVisible(isStudent);
            passwordLabel.setVisible(!isStudent);
            passwordField.setVisible(!isStudent);
        });
        
        loginPanel.add(headerPanel, BorderLayout.NORTH);
        loginPanel.add(contentPanel, BorderLayout.CENTER);
        
        // Footer
        JPanel footerPanel = new JPanel();
        footerPanel.setBackground(Color.LIGHT_GRAY);
        footerPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        JLabel footerLabel = new JLabel("© 2024 East West Institute of Technology. All rights reserved.");
        footerPanel.add(footerLabel);
        loginPanel.add(footerPanel, BorderLayout.SOUTH);
    }
    
    private void createStudentDashboard() {
        studentDashboard = new JPanel(new BorderLayout());
        
        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Constants.PRIMARY_COLOR);
        headerPanel.setPreferredSize(new Dimension(0, 80));
        
        JLabel titleLabel = new JLabel("Student Dashboard", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        
        studentWelcomeLabel = new JLabel("", SwingConstants.RIGHT);
        studentWelcomeLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        studentWelcomeLabel.setForeground(Color.WHITE);
        studentWelcomeLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 20));
        
        headerPanel.add(titleLabel, BorderLayout.CENTER);
        headerPanel.add(studentWelcomeLabel, BorderLayout.EAST);
        
        // Control Panel
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel semLabel = new JLabel("Select Semester:");
        semesterCombo = new JComboBox<>();
        for (int i = 1; i <= 8; i++) semesterCombo.addItem(i);
        semesterCombo.addItem(-1); // For "All Semesters"
        semesterCombo.setSelectedIndex(-1);
        
        JButton viewResultButton = new JButton("View Result");
        viewResultButton.setBackground(Constants.SECONDARY_COLOR);
        viewResultButton.setForeground(Color.WHITE);
        
        JButton viewAllButton = new JButton("View All Semesters");
        viewAllButton.setBackground(Constants.SECONDARY_COLOR);
        viewAllButton.setForeground(Color.WHITE);
        
        JButton logoutButton = new JButton("Logout");
        logoutButton.setBackground(Constants.ERROR_COLOR);
        logoutButton.setForeground(Color.WHITE);
        
        controlPanel.add(semLabel);
        controlPanel.add(semesterCombo);
        controlPanel.add(viewResultButton);
        controlPanel.add(viewAllButton);
        controlPanel.add(Box.createHorizontalStrut(50));
        controlPanel.add(logoutButton);
        
        // Result Table
        String[] columns = {"Subject Code", "Subject Name", "Credits", "Marks", "Grade", "Status"};
        resultTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        resultTable = new JTable(resultTableModel);
        resultTable.setRowHeight(25);
        resultTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        
        JScrollPane tableScrollPane = new JScrollPane(resultTable);
        
        // Result Summary Panel
        JPanel summaryPanel = new JPanel(new BorderLayout());
        summaryPanel.setBorder(BorderFactory.createTitledBorder("Result Summary"));
        
        resultSummaryArea = new JTextArea(5, 50);
        resultSummaryArea.setEditable(false);
        resultSummaryArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        resultSummaryArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        summaryPanel.add(new JScrollPane(resultSummaryArea), BorderLayout.CENTER);
        
        // Add action listeners
        viewResultButton.addActionListener(e -> displaySemesterResult());
        viewAllButton.addActionListener(e -> displayAllSemestersResult());
        logoutButton.addActionListener(e -> cardLayout.show(mainPanel, "LOGIN"));
        
        // Add components to dashboard
        studentDashboard.add(headerPanel, BorderLayout.NORTH);
        studentDashboard.add(controlPanel, BorderLayout.CENTER);
        studentDashboard.add(tableScrollPane, BorderLayout.CENTER);
        studentDashboard.add(summaryPanel, BorderLayout.SOUTH);
        
        // Split pane for better layout
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScrollPane, summaryPanel);
        splitPane.setDividerLocation(400);
        studentDashboard.add(splitPane, BorderLayout.CENTER);
        studentDashboard.add(controlPanel, BorderLayout.NORTH);
    }
    
    private void createAdminDashboard() {
        adminDashboard = new JPanel(new BorderLayout());
        
        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Constants.PRIMARY_COLOR);
        headerPanel.setPreferredSize(new Dimension(0, 80));
        
        JLabel titleLabel = new JLabel("Management Dashboard", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        
        JButton logoutButton = new JButton("Logout");
        logoutButton.setBackground(Constants.ERROR_COLOR);
        logoutButton.setForeground(Color.WHITE);
        logoutButton.setBorder(BorderFactory.createEmptyBorder(5, 20, 5, 20));
        
        headerPanel.add(titleLabel, BorderLayout.CENTER);
        headerPanel.add(logoutButton, BorderLayout.EAST);
        
        // Control Panel with tabs
        tabbedPane = new JTabbedPane();
        
        // Tab 1: Student Management
        JPanel studentManagementPanel = createStudentManagementPanel();
        tabbedPane.addTab("Student Management", studentManagementPanel);
        
        // Tab 2: Marks Management
        JPanel marksManagementPanel = createMarksManagementPanel();
        tabbedPane.addTab("Marks Management", marksManagementPanel);
        
        // Tab 3: Reports
        JPanel reportsPanel = createReportsPanel();
        tabbedPane.addTab("Reports", reportsPanel);
        
        logoutButton.addActionListener(e -> cardLayout.show(mainPanel, "LOGIN"));
        
        adminDashboard.add(headerPanel, BorderLayout.NORTH);
        adminDashboard.add(tabbedPane, BorderLayout.CENTER);
    }
    
    private JPanel createStudentManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        JButton addButton = new JButton("Add Student");
        addButton.setBackground(Constants.SUCCESS_COLOR);
        addButton.setForeground(Color.WHITE);
        
        JButton editButton = new JButton("Edit Student");
        editButton.setBackground(Constants.WARNING_COLOR);
        editButton.setForeground(Color.WHITE);
        
        JButton deleteButton = new JButton("Delete Student");
        deleteButton.setBackground(Constants.ERROR_COLOR);
        deleteButton.setForeground(Color.WHITE);
        
        JButton refreshButton = new JButton("Refresh");
        refreshButton.setBackground(Constants.SECONDARY_COLOR);
        refreshButton.setForeground(Color.WHITE);
        
        searchField = new JTextField(20);
        JButton searchButton = new JButton("Search");
        
        toolbar.add(addButton);
        toolbar.add(editButton);
        toolbar.add(deleteButton);
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(new JLabel("Search:"));
        toolbar.add(searchField);
        toolbar.add(searchButton);
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(refreshButton);
        
        // Students Table
        String[] columns = {"USN", "Name", "DOB", "Completed Semesters", "CGPA", "Status"};
        studentsTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        studentsTable = new JTable(studentsTableModel);
        studentsTable.setRowHeight(25);
        studentsTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        
        JScrollPane scrollPane = new JScrollPane(studentsTable);
        
        // Add action listeners
        addButton.addActionListener(e -> showAddStudentDialog());
        editButton.addActionListener(e -> showEditStudentDialog());
        deleteButton.addActionListener(e -> deleteStudent());
        refreshButton.addActionListener(e -> refreshStudentsTable());
        searchButton.addActionListener(e -> searchStudents());
        
        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // Load initial data
        refreshStudentsTable();
        
        return panel;
    }
    
    private JPanel createMarksManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Enter/Update Marks"));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // USN selection
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Select Student:"), gbc);
        
        gbc.gridx = 1;
        JComboBox<String> studentCombo = new JComboBox<>();
        refreshStudentCombo(studentCombo);
        formPanel.add(studentCombo, gbc);
        
        // Semester selection
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Semester:"), gbc);
        
        gbc.gridx = 1;
        JComboBox<Integer> marksSemCombo = new JComboBox<>();
        for (int i = 1; i <= 8; i++) marksSemCombo.addItem(i);
        formPanel.add(marksSemCombo, gbc);
        
        // Load Subjects button
        gbc.gridx = 0; gbc.gridy = 2;
        gbc.gridwidth = 2;
        JButton loadSubjectsButton = new JButton("Load Subjects");
        loadSubjectsButton.setBackground(Constants.SECONDARY_COLOR);
        loadSubjectsButton.setForeground(Color.WHITE);
        formPanel.add(loadSubjectsButton, gbc);
        
        // Subjects table for entering marks
        String[] subjectColumns = {"Subject", "Credits", "Current Marks", "New Marks"};
        DefaultTableModel marksTableModel = new DefaultTableModel(subjectColumns, 0);
        JTable marksTable = new JTable(marksTableModel);
        
        JScrollPane marksScrollPane = new JScrollPane(marksTable);
        marksScrollPane.setPreferredSize(new Dimension(500, 200));
        
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        formPanel.add(marksScrollPane, gbc);
        
        // Save button
        gbc.gridx = 0; gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        JButton saveMarksButton = new JButton("Save Marks");
        saveMarksButton.setBackground(Constants.SUCCESS_COLOR);
        saveMarksButton.setForeground(Color.WHITE);
        saveMarksButton.setPreferredSize(new Dimension(150, 30));
        formPanel.add(saveMarksButton, gbc);
        
        // Action listeners
        loadSubjectsButton.addActionListener(e -> {
            String selectedUSN = (String) studentCombo.getSelectedItem();
            Integer selectedSem = (Integer) marksSemCombo.getSelectedItem();
            if (selectedUSN != null && selectedSem != null) {
                loadSubjectsForMarks(selectedUSN, selectedSem, marksTableModel);
            }
        });
        
        saveMarksButton.addActionListener(e -> {
            String selectedUSN = (String) studentCombo.getSelectedItem();
            Integer selectedSem = (Integer) marksSemCombo.getSelectedItem();
            if (selectedUSN != null && selectedSem != null) {
                saveMarks(selectedUSN, selectedSem, marksTableModel);
            }
        });
        
        panel.add(formPanel, BorderLayout.CENTER);
        return panel;
    }
    
    private JPanel createReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JTextArea reportsArea = new JTextArea();
        reportsArea.setEditable(false);
        reportsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        
        JScrollPane scrollPane = new JScrollPane(reportsArea);
        
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        JButton generateReportButton = new JButton("Generate Department Report");
        generateReportButton.setBackground(Constants.PRIMARY_COLOR);
        generateReportButton.setForeground(Color.WHITE);
        
        JButton toppersButton = new JButton("Show Toppers");
        toppersButton.setBackground(Constants.SUCCESS_COLOR);
        toppersButton.setForeground(Color.WHITE);
        
        JButton failuresButton = new JButton("Show Failures");
        failuresButton.setBackground(Constants.ERROR_COLOR);
        failuresButton.setForeground(Color.WHITE);
        
        controlPanel.add(generateReportButton);
        controlPanel.add(toppersButton);
        controlPanel.add(failuresButton);
        
        generateReportButton.addActionListener(e -> generateDepartmentReport(reportsArea));
        toppersButton.addActionListener(e -> showToppersReport(reportsArea));
        failuresButton.addActionListener(e -> showFailuresReport(reportsArea));
        
        panel.add(controlPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private void performLogin() {
        int loginType = loginTypeCombo.getSelectedIndex();
        
        if (loginType == 0) { // Student login
            String usn = usnField.getText().trim();
            String dob = dobField.getText().trim();
            
            if (!validateDOB(dob)) {
                JOptionPane.showMessageDialog(this, "Invalid date format. Use DD-MM-YYYY", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            Student student = students.get(usn);
            if (student != null && student.getDob().equals(dob)) {
                currentStudent = student;
                studentWelcomeLabel.setText("Welcome, " + student.getName() + " (USN: " + student.getUsn() + ")");
                cardLayout.show(mainPanel, "STUDENT");
                clearLoginFields();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid USN or Date of Birth", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        } else { // Admin login
            String password = new String(passwordField.getPassword());
            if (password.equals(Constants.ADMIN_PASSWORD)) {
                cardLayout.show(mainPanel, "ADMIN");
                clearLoginFields();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid password", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private Student currentStudent; // Track currently logged in student
    
    private void displaySemesterResult() {
        if (currentStudent == null) return;
        
        Integer selectedSem = (Integer) semesterCombo.getSelectedItem();
        if (selectedSem == null || selectedSem == -1) {
            JOptionPane.showMessageDialog(this, "Please select a semester", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        Semester semester = currentStudent.getSemesters().get(selectedSem);
        if (semester == null) {
            resultTableModel.setRowCount(0);
            resultSummaryArea.setText("No data available for Semester " + selectedSem);
            return;
        }
        
        // Clear table
        resultTableModel.setRowCount(0);
        
        // Add subjects to table
        boolean hasAnyMarks = false;
        int failCount = 0;
        double totalCredits = 0;
        double totalGradePoints = 0;
        
        for (Subject subject : semester.getSubjects()) {
            String marksStr = subject.getMarks() == -1 ? "N/A" : String.valueOf(subject.getMarks());
            String grade = subject.getGrade();
            String status = subject.hasMarks() ? (subject.isPass() ? "PASS" : "FAIL") : "N/A";
            
            if (subject.hasMarks() && !subject.isPass()) {
                failCount++;
            }
            
            if (subject.hasMarks()) {
                hasAnyMarks = true;
                totalCredits += subject.getCredits();
                totalGradePoints += subject.getGradePoints() * subject.getCredits();
            }
            
            resultTableModel.addRow(new Object[]{
                subject.getCode(),
                subject.getName(),
                subject.getCredits(),
                marksStr,
                grade,
                status
            });
        }
        
        // Update summary
        StringBuilder summary = new StringBuilder();
        summary.append("SEMESTER ").append(selectedSem).append(" RESULT\n");
        summary.append("=".repeat(50)).append("\n");
        
        if (hasAnyMarks) {
            double sgpa = totalCredits == 0 ? 0 : totalGradePoints / totalCredits;
            summary.append(String.format("SGPA: %.2f\n", sgpa));
            summary.append("Failed Subjects: ").append(failCount).append("\n");
            
            if (semester.allSubjectsHaveMarks()) {
                if (failCount > 0) {
                    summary.append("RESULT: FAIL\n");
                    summary.append("Must clear ").append(failCount).append(" subject(s)\n");
                } else {
                    summary.append("RESULT: PASS\n");
                }
            } else {
                summary.append("RESULT: INCOMPLETE\n");
                summary.append("Some marks are pending\n");
            }
            
            // Show CGPA
            double cgpa = currentStudent.calculateOverallCGPA();
            summary.append(String.format("\nOverall CGPA: %.2f", cgpa));
        } else {
            summary.append("No marks entered for this semester");
        }
        
        resultSummaryArea.setText(summary.toString());
    }
    
    private void displayAllSemestersResult() {
        if (currentStudent == null) return;
        
        resultTableModel.setRowCount(0);
        
        StringBuilder summary = new StringBuilder();
        summary.append("ALL SEMESTERS RESULT SUMMARY\n");
        summary.append("=".repeat(50)).append("\n");
        
        double totalSGPA = 0;
        int completedCount = 0;
        
        for (int sem = 1; sem <= 8; sem++) {
            Semester semester = currentStudent.getSemesters().get(sem);
            if (semester != null && semester.hasAnyMarks()) {
                double sgpa = semester.calculateSGPA();
                if (sgpa > 0) {
                    totalSGPA += sgpa;
                    completedCount++;
                    
                    String status = semester.getResultStatus();
                    summary.append(String.format("Semester %d: SGPA=%.2f, Status=%s", 
                        sem, sgpa, status));
                    
                    if (semester.hasFailedSubjects()) {
                        summary.append(String.format(" (Failed: %d subjects)", 
                            semester.getFailedSubjectCount()));
                    }
                    summary.append("\n");
                }
            }
        }
        
        if (completedCount > 0) {
            double cgpa = totalSGPA / completedCount;
            summary.append("\n").append("=".repeat(50)).append("\n");
            summary.append(String.format("Overall CGPA: %.2f\n", cgpa));
            summary.append("Completed Semesters: ").append(completedCount).append("/8\n");
            summary.append("Overall Status: ").append(currentStudent.getOverallStatus());
        } else {
            summary.append("No semester data with marks available");
        }
        
        resultSummaryArea.setText(summary.toString());
    }
    
    private void showAddStudentDialog() {
        JDialog dialog = new JDialog(this, "Add New Student", true);
        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // USN
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("USN:"), gbc);
        
        gbc.gridx = 1;
        JTextField usnField = new JTextField(20);
        panel.add(usnField, gbc);
        
        // Name
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Name:"), gbc);
        
        gbc.gridx = 1;
        JTextField nameField = new JTextField(20);
        panel.add(nameField, gbc);
        
        // DOB
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Date of Birth (DD-MM-YYYY):"), gbc);
        
        gbc.gridx = 1;
        JTextField dobField = new JTextField(20);
        panel.add(dobField, gbc);
        
        // Buttons
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        JPanel buttonPanel = new JPanel(new FlowLayout());
        
        JButton saveButton = new JButton("Save");
        saveButton.setBackground(Constants.SUCCESS_COLOR);
        saveButton.setForeground(Color.WHITE);
        
        JButton cancelButton = new JButton("Cancel");
        cancelButton.setBackground(Constants.ERROR_COLOR);
        cancelButton.setForeground(Color.WHITE);
        
        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);
        panel.add(buttonPanel, gbc);
        
        saveButton.addActionListener(e -> {
            String usn = usnField.getText().trim();
            String name = nameField.getText().trim();
            String dob = dobField.getText().trim();
            
            if (usn.isEmpty() || name.isEmpty() || dob.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "All fields are required", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (!validateDOB(dob)) {
                JOptionPane.showMessageDialog(dialog, "Invalid date format. Use DD-MM-YYYY", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (students.containsKey(usn)) {
                JOptionPane.showMessageDialog(dialog, "Student with this USN already exists", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            Student student = new Student(usn, name, dob);
            students.put(usn, student);
            refreshStudentsTable();
            dialog.dispose();
            JOptionPane.showMessageDialog(this, "Student added successfully", "Success", JOptionPane.INFORMATION_MESSAGE);
        });
        
        cancelButton.addActionListener(e -> dialog.dispose());
        
        dialog.add(panel);
        dialog.setVisible(true);
    }
    
    private void showEditStudentDialog() {
        int selectedRow = studentsTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a student to edit", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String usn = (String) studentsTableModel.getValueAt(selectedRow, 0);
        Student student = students.get(usn);
        
        JDialog dialog = new JDialog(this, "Edit Student", true);
        dialog.setSize(400, 250);
        dialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // USN (read-only)
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("USN:"), gbc);
        
        gbc.gridx = 1;
        JLabel usnLabel = new JLabel(student.getUsn());
        panel.add(usnLabel, gbc);
        
        // Name
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Name:"), gbc);
        
        gbc.gridx = 1;
        JTextField nameField = new JTextField(student.getName(), 20);
        panel.add(nameField, gbc);
        
        // DOB
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Date of Birth:"), gbc);
        
        gbc.gridx = 1;
        JTextField dobField = new JTextField(student.getDob(), 20);
        panel.add(dobField, gbc);
        
        // Buttons
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        JPanel buttonPanel = new JPanel(new FlowLayout());
        
        JButton saveButton = new JButton("Save");
        saveButton.setBackground(Constants.SUCCESS_COLOR);
        saveButton.setForeground(Color.WHITE);
        
        JButton cancelButton = new JButton("Cancel");
        cancelButton.setBackground(Constants.ERROR_COLOR);
        cancelButton.setForeground(Color.WHITE);
        
        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);
        panel.add(buttonPanel, gbc);
        
        saveButton.addActionListener(e -> {
            String newName = nameField.getText().trim();
            String newDob = dobField.getText().trim();
            
            if (newName.isEmpty() || newDob.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "All fields are required", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (!validateDOB(newDob)) {
                JOptionPane.showMessageDialog(dialog, "Invalid date format. Use DD-MM-YYYY", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // In a real application, we would update the student object
            // For now, we'll create a new one (since fields are final in our design)
            Student updatedStudent = new Student(student.getUsn(), newName, newDob);
            updatedStudent.getSemesters().putAll(student.getSemesters());
            students.put(usn, updatedStudent);
            
            refreshStudentsTable();
            dialog.dispose();
            JOptionPane.showMessageDialog(this, "Student updated successfully", "Success", JOptionPane.INFORMATION_MESSAGE);
        });
        
        cancelButton.addActionListener(e -> dialog.dispose());
        
        dialog.add(panel);
        dialog.setVisible(true);
    }
    
    private void deleteStudent() {
        int selectedRow = studentsTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a student to delete", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String usn = (String) studentsTableModel.getValueAt(selectedRow, 0);
        String name = (String) studentsTableModel.getValueAt(selectedRow, 1);
        
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to delete student:\n" + name + " (" + usn + ")?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            students.remove(usn);
            refreshStudentsTable();
            JOptionPane.showMessageDialog(this, "Student deleted successfully", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void refreshStudentsTable() {
        studentsTableModel.setRowCount(0);
        
        for (Student student : students.values()) {
            int completedSems = student.countCompletedSemesters();
            double cgpa = student.calculateOverallCGPA();
            String status = student.getOverallStatus();
            
            studentsTableModel.addRow(new Object[]{
                student.getUsn(),
                student.getName(),
                student.getDob(),
                completedSems,
                String.format("%.2f", cgpa),
                status
            });
        }
    }
    
    private void refreshStudentCombo(JComboBox<String> combo) {
        combo.removeAllItems();
        for (Student student : students.values()) {
            combo.addItem(student.getUsn() + " - " + student.getName());
        }
    }
    
    private void loadSubjectsForMarks(String usnWithName, int semester, DefaultTableModel tableModel) {
        String usn = usnWithName.split(" - ")[0];
        Student student = students.get(usn);
        if (student == null) return;
        
        Semester sem = student.getSemesters().get(semester);
        if (sem == null) {
            sem = new Semester(semester);
            sem.initializeDefaultSubjects();
            student.addSemester(semester, sem);
        }
        
        tableModel.setRowCount(0);
        for (Subject subject : sem.getSubjects()) {
            String currentMarks = subject.getMarks() == -1 ? "" : String.valueOf(subject.getMarks());
            tableModel.addRow(new Object[]{
                subject.getCode() + " - " + subject.getName(),
                subject.getCredits(),
                currentMarks,
                ""
            });
        }
    }
    
    private void saveMarks(String usnWithName, int semester, DefaultTableModel tableModel) {
        String usn = usnWithName.split(" - ")[0];
        Student student = students.get(usn);
        if (student == null) return;
        
        Semester sem = student.getSemesters().get(semester);
        if (sem == null) return;
        
        boolean hasError = false;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String newMarksStr = (String) tableModel.getValueAt(i, 3);
            if (newMarksStr != null && !newMarksStr.trim().isEmpty()) {
                try {
                    int marks = Integer.parseInt(newMarksStr.trim());
                    if (marks < 0 || marks > Constants.MAX_MARKS) {
                        JOptionPane.showMessageDialog(this, 
                            "Marks must be between 0 and " + Constants.MAX_MARKS + " for row " + (i + 1),
                            "Error", JOptionPane.ERROR_MESSAGE);
                        hasError = true;
                        break;
                    }
                    
                    // Find and update the subject
                    String subjectInfo = (String) tableModel.getValueAt(i, 0);
                    String subjectCode = subjectInfo.split(" - ")[0];
                    
                    for (Subject subject : sem.getSubjects()) {
                        if (subject.getCode().equals(subjectCode)) {
                            subject.setMarks(marks);
                            break;
                        }
                    }
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, 
                        "Invalid marks format for row " + (i + 1),
                        "Error", JOptionPane.ERROR_MESSAGE);
                    hasError = true;
                    break;
                }
            }
        }
        
        if (!hasError) {
            JOptionPane.showMessageDialog(this, "Marks saved successfully", "Success", JOptionPane.INFORMATION_MESSAGE);
            refreshStudentsTable();
        }
    }
    
    private void searchStudents() {
        String searchText = searchField.getText().toLowerCase();
        
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(studentsTableModel);
        studentsTable.setRowSorter(sorter);
        
        if (searchText.trim().length() == 0) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + searchText));
        }
    }
    
    private void generateDepartmentReport(JTextArea reportArea) {
        StringBuilder report = new StringBuilder();
        report.append("EAST WEST INSTITUTE OF TECHNOLOGY\n");
        report.append("DEPARTMENT REPORT\n");
        report.append("=".repeat(60)).append("\n\n");
        
        int totalStudents = students.size();
        int passedStudents = 0;
        int failedStudents = 0;
        int inProgressStudents = 0;
        
        double highestCGPA = 0;
        String topperName = "";
        String topperUSN = "";
        
        for (Student student : students.values()) {
            String status = student.getOverallStatus();
            switch (status) {
                case "PASS": passedStudents++; break;
                case "FAIL": failedStudents++; break;
                default: inProgressStudents++; break;
            }
            
            double cgpa = student.calculateOverallCGPA();
            if (cgpa > highestCGPA) {
                highestCGPA = cgpa;
                topperName = student.getName();
                topperUSN = student.getUsn();
            }
        }
        
        report.append(String.format("Total Students: %d\n", totalStudents));
        report.append(String.format("Passed: %d (%.1f%%)\n", passedStudents, 
            totalStudents > 0 ? (passedStudents * 100.0 / totalStudents) : 0));
        report.append(String.format("Failed: %d (%.1f%%)\n", failedStudents,
            totalStudents > 0 ? (failedStudents * 100.0 / totalStudents) : 0));
        report.append(String.format("In Progress: %d (%.1f%%)\n\n", inProgressStudents,
            totalStudents > 0 ? (inProgressStudents * 100.0 / totalStudents) : 0));
        
        report.append("CLASS TOPPER:\n");
        report.append(String.format("  Name: %s\n", topperName));
        report.append(String.format("  USN: %s\n", topperUSN));
        report.append(String.format("  CGPA: %.2f\n\n", highestCGPA));
        
        report.append("SEMESTER-WISE STATISTICS:\n");
        for (int sem = 1; sem <= 8; sem++) {
            int studentsInSem = 0;
            int passedInSem = 0;
            
            for (Student student : students.values()) {
                Semester semester = student.getSemesters().get(sem);
                if (semester != null && semester.allSubjectsHaveMarks()) {
                    studentsInSem++;
                    if (semester.isPass()) {
                        passedInSem++;
                    }
                }
            }
            
            if (studentsInSem > 0) {
                report.append(String.format("  Semester %d: %d students, Pass Rate: %.1f%%\n",
                    sem, studentsInSem, (passedInSem * 100.0 / studentsInSem)));
            }
        }
        
        reportArea.setText(report.toString());
    }
    
    private void showToppersReport(JTextArea reportArea) {
        List<Student> studentList = new ArrayList<>(students.values());
        studentList.sort((s1, s2) -> 
            Double.compare(s2.calculateOverallCGPA(), s1.calculateOverallCGPA()));
        
        StringBuilder report = new StringBuilder();
        report.append("TOP 10 STUDENTS BY CGPA\n");
        report.append("=".repeat(60)).append("\n\n");
        report.append(String.format("%-5s %-15s %-25s %-8s %-10s\n", 
            "Rank", "USN", "Name", "CGPA", "Status"));
        report.append("-".repeat(60)).append("\n");
        
        int count = 0;
        for (Student student : studentList) {
            if (count >= 10) break;
            double cgpa = student.calculateOverallCGPA();
            if (cgpa > 0) {
                count++;
                report.append(String.format("%-5d %-15s %-25s %-8.2f %-10s\n",
                    count, student.getUsn(), student.getName(), cgpa, student.getOverallStatus()));
            }
        }
        
        reportArea.setText(report.toString());
    }
    
    private void showFailuresReport(JTextArea reportArea) {
        StringBuilder report = new StringBuilder();
        report.append("STUDENTS WITH FAILED SUBJECTS\n");
        report.append("=".repeat(60)).append("\n\n");
        
        boolean hasFailures = false;
        
        for (Student student : students.values()) {
            List<String> failedSemesters = new ArrayList<>();
            
            for (int sem = 1; sem <= 8; sem++) {
                Semester semester = student.getSemesters().get(sem);
                if (semester != null && semester.hasFailedSubjects()) {
                    failedSemesters.add("Sem " + sem + " (" + semester.getFailedSubjectCount() + " subjects)");
                }
            }
            
            if (!failedSemesters.isEmpty()) {
                hasFailures = true;
                report.append(String.format("%s - %s\n", student.getUsn(), student.getName()));
                report.append("  Failed in: ").append(String.join(", ", failedSemesters)).append("\n");
                report.append("  Overall Status: ").append(student.getOverallStatus()).append("\n\n");
            }
        }
        
        if (!hasFailures) {
            report.append("No students have failed subjects. Excellent!\n");
        }
        
        reportArea.setText(report.toString());
    }
    
    private boolean validateDOB(String dob) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Constants.DATE_FORMAT);
            LocalDate.parse(dob, formatter);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
    
    private void clearLoginFields() {
        usnField.setText("");
        dobField.setText("");
        passwordField.setText("");
    }
    
    private void loadSampleData() {
        // Add sample students if database is empty
        if (students.isEmpty()) {
            Student s1 = new Student("EWIT00172", "Shashank", "15-06-1999");
            Student s2 = new Student("EWIT00131", "Priti Ranjan", "20-08-1999");
            Student s3 = new Student("EWIT00147", "Rajeev", "10-12-1998");
            Student s4 = new Student("EWIT00137", "Rahul", "05-03-1999");
            
            // Add some sample marks
            addSampleMarks(s1);
            addSampleMarks(s2);
            
            students.put(s1.getUsn(), s1);
            students.put(s2.getUsn(), s2);
            students.put(s3.getUsn(), s3);
            students.put(s4.getUsn(), s4);
            
            DataManager.saveData(students);
        }
    }
    
    private void addSampleMarks(Student student) {
        Semester sem1 = new Semester(1);
        sem1.initializeDefaultSubjects();
        
        // Add some marks
        for (Subject subject : sem1.getSubjects()) {
            subject.setMarks(75 + (int)(Math.random() * 20));
        }
        
        student.addSemester(1, sem1);
    }
    
    private void showAboutDialog() {
        JOptionPane.showMessageDialog(this,
            "East West Institute of Technology\n" +
            "Result Management System\n\n" +
            "Version 2.0 (GUI Edition)\n" +
            "© 2024 EWIT. All rights reserved.\n\n" +
            "Features:\n" +
            "• Student Result Management\n" +
            "• CGPA/SGPA Calculation\n" +
            "• Department Reports\n" +
            "• Data Persistence\n" +
            "• User-friendly GUI Interface",
            "About EWIT RMS",
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    public static void main(String[] args) {
        // Set look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> {
            StudentResultSystemGUI app = new StudentResultSystemGUI();
            app.setVisible(true);
        });
    }
}