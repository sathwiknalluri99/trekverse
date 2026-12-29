package com.trekverse.service;

import com.trekverse.dto.ImportResult;
import com.trekverse.dto.ImportRowResult;
import com.trekverse.entity.*;
import com.trekverse.repository.*;

import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Service
public class AcademicImportService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_DATA_ROWS = 10_000;

    private static final Map<String, List<String>> HEADERS = Map.of(
        "students", List.of(
            "user_id", "department_id", "roll_number",
            "admission_year", "current_semester"
        ),
        "enrollments", List.of(
            "student_id", "subject_id", "semester_id"
        ),
        "attendance", List.of(
            "enrollment_id", "attendance_date", "status"
        ),
        "marks", List.of(
            "enrollment_id", "assessment_name", "marks_obtained",
            "maximum_marks", "assessment_date"
        ),
        "subject_grades", List.of(
            "enrollment_id", "grade_letter", "grade_point", "backlog"
        ),
        "student_academic_baselines", List.of(
            "student_id", "previous_cgpa",
            "previous_backlogs", "academic_period"
        )
    );

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final DepartmentRepository departmentRepository;
    private final SubjectRepository subjectRepository;
    private final SemesterRepository semesterRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final MarksRepository marksRepository;
    private final SubjectGradeRepository subjectGradeRepository;
    private final StudentAcademicBaselineRepository baselineRepository;

    public AcademicImportService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            DepartmentRepository departmentRepository,
            SubjectRepository subjectRepository,
            SemesterRepository semesterRepository,
            StudentEnrollmentRepository enrollmentRepository,
            AttendanceRepository attendanceRepository,
            MarksRepository marksRepository,
            SubjectGradeRepository subjectGradeRepository,
            StudentAcademicBaselineRepository baselineRepository) {

        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.departmentRepository = departmentRepository;
        this.subjectRepository = subjectRepository;
        this.semesterRepository = semesterRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.marksRepository = marksRepository;
        this.subjectGradeRepository = subjectGradeRepository;
        this.baselineRepository = baselineRepository;
    }

    // ---------------------------------------------------------
    // PREVIEW IMPORT
    // ---------------------------------------------------------

    public ImportResult preview(MultipartFile file, String type)
            throws Exception {

        String key = normalizeType(type);

        validateFile(file);

        List<List<String>> rows = readRows(file);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        List<String> expected = HEADERS.get(key);

        List<String> actual = rows.get(0)
                .stream()
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .toList();

        if (!actual.equals(expected)) {
            throw new IllegalArgumentException(
                    "Invalid headers. Expected: " + expected
            );
        }

        if (rows.size() - 1 > MAX_DATA_ROWS) {
            throw new IllegalArgumentException(
                    "Maximum allowed data rows: " + MAX_DATA_ROWS
            );
        }

        ImportResult result = new ImportResult();

        Set<String> fileKeys = new HashSet<>();

        // Separate duplicate checks for student user IDs and roll numbers.
        Set<String> importedUserIds = new HashSet<>();
        Set<String> importedRollNumbers = new HashSet<>();

        int successful = 0;
        int failed = 0;

        for (int i = 1; i < rows.size(); i++) {

            List<String> values = rows.get(i);
            List<String> errors = new ArrayList<>();

            if (values.size() != expected.size()) {

                errors.add("Incorrect number of columns");

            } else {

                for (int j = 0; j < values.size(); j++) {

                    boolean optional =
                            (key.equals("marks") && j == 4)
                            || (key.equals("student_academic_baselines")
                                && (j == 1 || j == 3));

                    if (!optional && values.get(j).isBlank()) {
                        errors.add(expected.get(j) + " is required");
                    }
                }

                if (errors.isEmpty()) {
                    validateValues(key, values, errors);
                }

                if (errors.isEmpty()) {
                    validateDatabase(key, values, errors);
                }

                if (errors.isEmpty() && key.equals("students")) {

                    String userId = values.get(0).trim();

                    String rollNumber = values.get(2)
                            .trim()
                            .toLowerCase(Locale.ROOT);

                    if (!importedUserIds.add(userId)) {
                        errors.add(
                                "Duplicate user_id in uploaded file."
                        );
                    }

                    if (!importedRollNumbers.add(rollNumber)) {
                        errors.add(
                                "Duplicate roll_number in uploaded file."
                        );
                    }

                } else if (errors.isEmpty()) {

                    String duplicateKey = duplicateKey(key, values);

                    if (!fileKeys.add(duplicateKey)) {
                        errors.add(
                                "Duplicate record found in uploaded file."
                        );
                    }
                }
            }

            boolean valid = errors.isEmpty();

            if (valid) {
                successful++;
            } else {
                failed++;
            }

            result.getRowResults().add(
                    new ImportRowResult(i + 1, valid, errors)
            );
        }

        result.setTotalRows(rows.size() - 1);
        result.setSuccessfulRows(successful);
        result.setFailedRows(failed);

        return result;
    }

    // ---------------------------------------------------------
    // DATABASE VALIDATION
    // ---------------------------------------------------------

    private void validateDatabase(
            String type,
            List<String> v,
            List<String> errors) {

        switch (type) {

            case "students" -> {

                Long userId = Long.parseLong(v.get(0));
                Long departmentId = Long.parseLong(v.get(1));
                String roll = v.get(2).trim();

                if (!userRepository.existsById(userId)) {
                    errors.add("User ID does not exist: " + userId);
                }

                if (!departmentRepository.existsById(departmentId)) {
                    errors.add(
                            "Department ID does not exist: " + departmentId
                    );
                }

                if (studentRepository.existsByUserId(userId)) {
                    errors.add(
                            "Student already exists for this user ID"
                    );
                }

                if (studentRepository.existsByRollNumber(roll)) {
                    errors.add(
                            "Roll number already exists: " + roll
                    );
                }
            }

            case "enrollments" -> {

                Long studentId = Long.parseLong(v.get(0));
                Long subjectId = Long.parseLong(v.get(1));
                Long semesterId = Long.parseLong(v.get(2));

                if (!studentRepository.existsById(studentId)) {
                    errors.add(
                            "Student ID does not exist: " + studentId
                    );
                }

                if (!subjectRepository.existsById(subjectId)) {
                    errors.add(
                            "Subject ID does not exist: " + subjectId
                    );
                }

                if (!semesterRepository.existsById(semesterId)) {
                    errors.add(
                            "Semester ID does not exist: " + semesterId
                    );
                }

                if (enrollmentRepository
                        .existsByStudentIdAndSubjectIdAndSemesterId(
                                studentId, subjectId, semesterId)) {

                    errors.add(
                            "This student is already enrolled in this subject and semester"
                    );
                }
            }

            case "attendance" -> {

                Long enrollmentId = Long.parseLong(v.get(0));
                LocalDate date = LocalDate.parse(v.get(1));

                if (!enrollmentRepository.existsById(enrollmentId)) {
                    errors.add(
                            "Enrollment ID does not exist: " + enrollmentId
                    );

                } else if (attendanceRepository
                        .existsByEnrollmentIdAndAttendanceDate(
                                enrollmentId, date)) {

                    errors.add(
                            "Attendance already exists for this enrollment and date"
                    );
                }
            }

            case "marks" -> {

                Long enrollmentId = Long.parseLong(v.get(0));
                String assessment = v.get(1).trim();

                if (!enrollmentRepository.existsById(enrollmentId)) {
                    errors.add(
                            "Enrollment ID does not exist: " + enrollmentId
                    );

                } else if (marksRepository
                        .findByEnrollmentId(enrollmentId)
                        .stream()
                        .anyMatch(m ->
                                m.getAssessmentName() != null
                                && m.getAssessmentName()
                                    .trim()
                                    .equalsIgnoreCase(assessment))) {

                    errors.add(
                            "Assessment already exists for this enrollment"
                    );
                }
            }

            case "subject_grades" -> {

                Long enrollmentId = Long.parseLong(v.get(0));

                if (!enrollmentRepository.existsById(enrollmentId)) {
                    errors.add(
                            "Enrollment ID does not exist: " + enrollmentId
                    );

                } else if (subjectGradeRepository
                        .existsByEnrollmentId(enrollmentId)) {

                    errors.add(
                            "A final grade already exists for this enrollment"
                    );
                }
            }

            case "student_academic_baselines" -> {

                Long studentId = Long.parseLong(v.get(0));

                if (!studentRepository.existsById(studentId)) {
                    errors.add(
                            "Student ID does not exist: " + studentId
                    );

                } else if (baselineRepository
                        .existsByStudentId(studentId)) {

                    errors.add(
                            "Academic baseline already exists for this student"
                    );
                }
            }

            default -> errors.add("Unsupported import type");
        }
    }

    // ---------------------------------------------------------
    // COMMIT IMPORT
    // ---------------------------------------------------------

    @Transactional(rollbackFor = Exception.class)
    public ImportResult commit(MultipartFile file, String type)
            throws Exception {

        String key = normalizeType(type);

        ImportResult result = preview(file, key);

        if (result.getFailedRows() > 0) {
            throw new IllegalArgumentException(
                    "Import cancelled. Fix all invalid rows before importing. "
                    + result.getFailedRows() + " invalid row(s) found."
            );
        }

        List<List<String>> rows = readRows(file);

        switch (key) {

            case "students" -> {

                List<Student> items = new ArrayList<>();

                for (int i = 1; i < rows.size(); i++) {

                    List<String> v = rows.get(i);

                    Student x = new Student();

                    x.setUserId(Long.parseLong(v.get(0)));
                    x.setDepartmentId(Long.parseLong(v.get(1)));
                    x.setRollNumber(v.get(2).trim());
                    x.setAdmissionYear(Integer.parseInt(v.get(3)));
                    x.setCurrentSemester(Integer.parseInt(v.get(4)));

                    items.add(x);
                }

                studentRepository.saveAll(items);
            }

            case "enrollments" -> {

                List<StudentEnrollment> items = new ArrayList<>();

                for (int i = 1; i < rows.size(); i++) {

                    List<String> v = rows.get(i);

                    StudentEnrollment x = new StudentEnrollment();

                    x.setStudentId(Long.parseLong(v.get(0)));
                    x.setSubjectId(Long.parseLong(v.get(1)));
                    x.setSemesterId(Long.parseLong(v.get(2)));

                    items.add(x);
                }

                enrollmentRepository.saveAll(items);
            }

            case "attendance" -> {

                List<Attendance> items = new ArrayList<>();

                for (int i = 1; i < rows.size(); i++) {

                    List<String> v = rows.get(i);

                    Attendance x = new Attendance();

                    x.setEnrollmentId(Long.parseLong(v.get(0)));
                    x.setAttendanceDate(LocalDate.parse(v.get(1)));

                    x.setStatus(
                            AttendanceStatus.valueOf(
                                    v.get(2).trim().toUpperCase(Locale.ROOT)
                            )
                    );

                    items.add(x);
                }

                attendanceRepository.saveAll(items);
            }

            case "marks" -> {

                List<Marks> items = new ArrayList<>();

                for (int i = 1; i < rows.size(); i++) {

                    List<String> v = rows.get(i);

                    Marks x = new Marks();

                    x.setEnrollmentId(Long.parseLong(v.get(0)));
                    x.setAssessmentName(v.get(1).trim());
                    x.setMarksObtained(new BigDecimal(v.get(2)));
                    x.setMaximumMarks(new BigDecimal(v.get(3)));

                    if (!v.get(4).isBlank()) {
                        x.setAssessmentDate(
                                LocalDate.parse(v.get(4))
                        );
                    }

                    items.add(x);
                }

                marksRepository.saveAll(items);
            }

            case "subject_grades" -> {

                List<SubjectGrade> items = new ArrayList<>();

                for (int i = 1; i < rows.size(); i++) {

                    List<String> v = rows.get(i);

                    SubjectGrade x = new SubjectGrade();

                    x.setEnrollmentId(Long.parseLong(v.get(0)));

                    x.setGradeLetter(
                            v.get(1).trim().toUpperCase(Locale.ROOT)
                    );

                    x.setGradePoint(new BigDecimal(v.get(2)));

                    x.setBacklog(
                            Boolean.parseBoolean(v.get(3).trim())
                    );

                    items.add(x);
                }

                subjectGradeRepository.saveAll(items);
            }

            case "student_academic_baselines" -> {

                List<StudentAcademicBaseline> items = new ArrayList<>();

                for (int i = 1; i < rows.size(); i++) {

                    List<String> v = rows.get(i);

                    StudentAcademicBaseline x =
                            new StudentAcademicBaseline();

                    x.setStudentId(Long.parseLong(v.get(0)));

                    x.setPreviousCgpa(
                            v.get(1).isBlank()
                                    ? null
                                    : new BigDecimal(v.get(1))
                    );

                    x.setPreviousBacklogs(
                            Integer.parseInt(v.get(2))
                    );

                    x.setAcademicPeriod(
                            v.get(3).isBlank()
                                    ? null
                                    : v.get(3).trim()
                    );

                    items.add(x);
                }

                baselineRepository.saveAll(items);
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported import type"
            );
        }

        return result;
    }

    // ---------------------------------------------------------
    // VALUE VALIDATION
    // ---------------------------------------------------------

    private void validateValues(
            String type,
            List<String> v,
            List<String> errors) {

        try {

            switch (type) {

                case "students" -> {

                    long user = Long.parseLong(v.get(0));
                    long dept = Long.parseLong(v.get(1));

                    int year = Integer.parseInt(v.get(3));
                    int semester = Integer.parseInt(v.get(4));

                    if (user <= 0 || dept <= 0) {
                        errors.add(
                                "User and department IDs must be positive"
                        );
                    }

                    if (year < 1900 || year > 2100) {
                        errors.add("Invalid admission year");
                    }

                    if (semester < 1 || semester > 8) {
                        errors.add(
                                "Current semester must be 1-8"
                        );
                    }

                    if (v.get(2).trim().length() > 30) {
                        errors.add(
                                "Roll number cannot exceed 30 characters"
                        );
                    }
                }

                case "enrollments" -> {

                    if (Long.parseLong(v.get(0)) <= 0
                            || Long.parseLong(v.get(1)) <= 0
                            || Long.parseLong(v.get(2)) <= 0) {

                        errors.add("IDs must be positive");
                    }
                }

                case "attendance" -> {

                    if (Long.parseLong(v.get(0)) <= 0) {
                        errors.add(
                                "Enrollment ID must be positive"
                        );
                    }

                    LocalDate date = LocalDate.parse(v.get(1));

                    if (date.isAfter(LocalDate.now())) {
                        errors.add(
                                "Attendance date cannot be in the future"
                        );
                    }

                    if (!Set.of("PRESENT", "ABSENT", "LEAVE")
                            .contains(
                                v.get(2).trim().toUpperCase(Locale.ROOT)
                            )) {

                        errors.add("Invalid attendance status");
                    }
                }

                case "marks" -> {

                    if (Long.parseLong(v.get(0)) <= 0) {
                        errors.add(
                                "Enrollment ID must be positive"
                        );
                    }

                    if (v.get(1).trim().length() > 100) {
                        errors.add(
                                "Assessment name cannot exceed 100 characters"
                        );
                    }

                    BigDecimal obtained = new BigDecimal(v.get(2));
                    BigDecimal maximum = new BigDecimal(v.get(3));

                    if (maximum.signum() <= 0
                            || obtained.signum() < 0
                            || obtained.compareTo(maximum) > 0) {

                        errors.add("Invalid marks range");
                    }

                    if (!v.get(4).isBlank()) {
                        LocalDate.parse(v.get(4));
                    }
                }

                case "subject_grades" -> {

                    if (Long.parseLong(v.get(0)) <= 0) {
                        errors.add(
                                "Enrollment ID must be positive"
                        );
                    }

                    if (v.get(1).trim().length() > 5) {
                        errors.add(
                                "Grade letter cannot exceed 5 characters"
                        );
                    }

                    BigDecimal point = new BigDecimal(v.get(2));

                    if (point.compareTo(BigDecimal.ZERO) < 0
                            || point.compareTo(BigDecimal.TEN) > 0
                            || point.scale() > 2) {

                        errors.add(
                                "Grade point must be between 0 and 10 "
                                + "with at most 2 decimal places"
                        );
                    }

                    String backlog = v.get(3)
                            .trim()
                            .toLowerCase(Locale.ROOT);

                    if (!backlog.equals("true")
                            && !backlog.equals("false")) {

                        errors.add(
                                "Backlog must be true or false"
                        );
                    }
                }

                case "student_academic_baselines" -> {

                    if (Long.parseLong(v.get(0)) <= 0) {
                        errors.add("Student ID must be positive");
                    }

                    if (!v.get(1).isBlank()) {

                        BigDecimal cgpa = new BigDecimal(v.get(1));

                        if (cgpa.compareTo(BigDecimal.ZERO) < 0
                                || cgpa.compareTo(BigDecimal.TEN) > 0
                                || cgpa.scale() > 2) {

                            errors.add(
                                    "Previous CGPA must be between 0 and 10 "
                                    + "with at most 2 decimal places"
                            );
                        }
                    }

                    int backlogs = Integer.parseInt(v.get(2));

                    if (backlogs < 0) {
                        errors.add(
                                "Previous backlogs cannot be negative"
                        );
                    }

                    if (v.get(3).length() > 50) {
                        errors.add(
                                "Academic period cannot exceed 50 characters"
                        );
                    }
                }
            }

        } catch (NumberFormatException ex) {

            errors.add("Invalid number format");

        } catch (Exception ex) {

            errors.add("Invalid date or value format");
        }
    }

    // ---------------------------------------------------------
    // DUPLICATE KEY GENERATION
    // ---------------------------------------------------------

    private String duplicateKey(String type, List<String> v) {

        return switch (type) {

            case "enrollments" ->
                    v.get(0).trim() + "|"
                    + v.get(1).trim() + "|"
                    + v.get(2).trim();

            case "attendance" ->
                    v.get(0).trim() + "|"
                    + v.get(1).trim();

            case "marks" ->
                    v.get(0).trim() + "|"
                    + v.get(1).trim().toLowerCase(Locale.ROOT);

            case "subject_grades" ->
                    v.get(0).trim();

            case "student_academic_baselines" ->
                    v.get(0).trim();

            default ->
                    String.join("|", v);
        };
    }

    // ---------------------------------------------------------
    // IMPORT TYPE NORMALIZATION
    // ---------------------------------------------------------

    private String normalizeType(String type) {

        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(
                    "Import type is required"
            );
        }

        String key = type.trim().toLowerCase(Locale.ROOT);

        if (!HEADERS.containsKey(key)) {
            throw new IllegalArgumentException(
                    "Unsupported import type: " + key
            );
        }

        return key;
    }

    // ---------------------------------------------------------
    // FILE VALIDATION
    // ---------------------------------------------------------

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select a file"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size cannot exceed 10 MB"
            );
        }

        String name = file.getOriginalFilename();

        if (name == null) {
            throw new IllegalArgumentException(
                    "Invalid filename"
            );
        }

        String lower = name.toLowerCase(Locale.ROOT);

        if (!lower.endsWith(".csv")
                && !lower.endsWith(".xls")
                && !lower.endsWith(".xlsx")) {

            throw new IllegalArgumentException(
                    "Only CSV, XLS and XLSX files are supported"
            );
        }
    }

    // ---------------------------------------------------------
    // READ FILE
    // ---------------------------------------------------------

    private List<List<String>> readRows(MultipartFile file)
            throws Exception {

        String name = file.getOriginalFilename()
                .toLowerCase(Locale.ROOT);

        if (name.endsWith(".csv")) {
            return readCsv(file);
        }

        return readExcel(file);
    }

    // ---------------------------------------------------------
    // CSV READER
    // Supports quoted commas, escaped quotes and newlines.
    // ---------------------------------------------------------

    private List<List<String>> readCsv(MultipartFile file)
            throws IOException {

        List<List<String>> rows = new ArrayList<>();

        try (
            PushbackReader reader = new PushbackReader(
                new InputStreamReader(
                    file.getInputStream(),
                    StandardCharsets.UTF_8
                ),
                1
            )
        ) {

            List<String> row = new ArrayList<>();

            StringBuilder field = new StringBuilder();

            boolean quoted = false;

            int ch;

            while ((ch = reader.read()) != -1) {

                char c = (char) ch;

                if (quoted) {

                    if (c == '"') {

                        int next = reader.read();

                        if (next == '"') {

                            field.append('"');

                        } else {

                            quoted = false;

                            if (next != -1) {
                                reader.unread(next);
                            }
                        }

                    } else {

                        field.append(c);
                    }

                } else if (c == '"' && field.length() == 0) {

                    quoted = true;

                } else if (c == ',') {

                    row.add(field.toString().trim());
                    field.setLength(0);

                } else if (c == '\n' || c == '\r') {

                    if (c == '\r') {

                        int next = reader.read();

                        if (next != '\n' && next != -1) {
                            reader.unread(next);
                        }
                    }

                    row.add(field.toString().trim());
                    field.setLength(0);

                    if (!(row.size() == 1
                            && row.get(0).isEmpty())) {

                        rows.add(new ArrayList<>(row));
                    }

                    row.clear();

                } else {

                    field.append(c);
                }
            }

            if (quoted) {
                throw new IllegalArgumentException(
                        "CSV contains an unclosed quoted field"
                );
            }

            if (field.length() > 0 || !row.isEmpty()) {

                row.add(field.toString().trim());
                rows.add(row);
            }
        }

        return rows;
    }

    // ---------------------------------------------------------
    // EXCEL READER
    // ---------------------------------------------------------

    private List<List<String>> readExcel(MultipartFile file)
            throws Exception {

        List<List<String>> rows = new ArrayList<>();

        DataFormatter formatter = new DataFormatter();

        try (
            InputStream input = file.getInputStream();
            Workbook workbook = WorkbookFactory.create(input)
        ) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException(
                        "Workbook has no sheets"
                );
            }

            Sheet sheet = workbook.getSheetAt(0);

            FormulaEvaluator evaluator =
                    workbook.getCreationHelper()
                            .createFormulaEvaluator();

            for (Row row : sheet) {

                List<String> values = new ArrayList<>();

                if (row.getLastCellNum() < 0) {
                    continue;
                }

                for (int i = 0; i < row.getLastCellNum(); i++) {

                    Cell cell = row.getCell(i);

                    values.add(
                            cell == null
                                    ? ""
                                    : formatter.formatCellValue(
                                            cell, evaluator
                                    ).trim()
                    );
                }

                if (values.stream().anyMatch(s -> !s.isBlank())) {
                    rows.add(values);
                }
            }
        }

        return rows;
    }
}