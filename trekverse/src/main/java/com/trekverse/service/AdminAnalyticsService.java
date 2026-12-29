
package com.trekverse.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.*;
import com.trekverse.repository.*;

@Service
@Transactional(readOnly = true)
public class AdminAnalyticsService {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final MarksRepository marksRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;

    private final SupportSettingsService supportSettingsService;

    public AdminAnalyticsService(
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            DepartmentRepository departmentRepository,
            SemesterRepository semesterRepository,
            SubjectRepository subjectRepository,
            StudentEnrollmentRepository enrollmentRepository,
            AttendanceRepository attendanceRepository,
            MarksRepository marksRepository,
            AssignmentRepository assignmentRepository,
            AssignmentSubmissionRepository assignmentSubmissionRepository,
            SupportSettingsService supportSettingsService) {

        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.semesterRepository = semesterRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.marksRepository = marksRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentSubmissionRepository = assignmentSubmissionRepository;
        this.supportSettingsService = supportSettingsService;
    }

    public Map<String, Object> getAdminAnalytics() {

        List<Student> students = studentRepository.findAll();
        List<StudentEnrollment> enrollments = enrollmentRepository.findAll();

        SupportSettings settings = supportSettingsService.getSettings();

        double attendanceThreshold =
                settings.getAttendanceThreshold().doubleValue();

        double marksThreshold =
                settings.getMarksThreshold().doubleValue();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalStudents", students.size());
        result.put("totalFaculty", facultyRepository.count());
        result.put("totalDepartments", departmentRepository.count());
        result.put("totalSubjects", subjectRepository.count());
        result.put("totalSemesters", semesterRepository.count());
        result.put("totalEnrollments", enrollments.size());

        result.put("overallAttendancePercentage",
                calculateOverallAttendance(enrollments));

        result.put("overallMarksPercentage",
                calculateOverallMarks(enrollments));

        result.put("supportDistribution",
                calculateSupportDistribution(
                        students,
                        enrollments,
                        attendanceThreshold,
                        marksThreshold));

        result.put("departmentDistribution",
                calculateDepartmentDistribution(students));

        result.put("semesterPerformance",
                calculateSemesterPerformance(enrollments));

        result.put("subjectPerformance",
                calculateSubjectPerformance(enrollments));

        result.put("assignmentAnalytics",
                calculateAssignmentAnalytics(enrollments));

        result.put("dataQuality",
                calculateDataQuality(enrollments));

        result.put("attendanceThreshold", attendanceThreshold);
        result.put("marksThreshold", marksThreshold);

        result.put("thresholdNote",
                "Support thresholds are configurable by the administrator.");

        return result;
    }

    private double calculateOverallAttendance(
            List<StudentEnrollment> enrollments) {

        long present = 0;
        long absent = 0;

        for (StudentEnrollment enrollment : enrollments) {

            present += attendanceRepository.countByEnrollmentIdAndStatus(
                    enrollment.getEnrollmentId(),
                    AttendanceStatus.PRESENT);

            absent += attendanceRepository.countByEnrollmentIdAndStatus(
                    enrollment.getEnrollmentId(),
                    AttendanceStatus.ABSENT);
        }

        return percentage(present, present + absent);
    }

    private double calculateOverallMarks(
            List<StudentEnrollment> enrollments) {

        BigDecimal obtained = BigDecimal.ZERO;
        BigDecimal maximum = BigDecimal.ZERO;

        for (StudentEnrollment enrollment : enrollments) {

            List<Marks> marksList =
                    marksRepository.findByEnrollmentId(
                            enrollment.getEnrollmentId());

            for (Marks mark : marksList) {

                if (mark.getMarksObtained() != null
                        && mark.getMaximumMarks() != null) {

                    obtained = obtained.add(mark.getMarksObtained());
                    maximum = maximum.add(mark.getMaximumMarks());
                }
            }
        }

        if (maximum.compareTo(BigDecimal.ZERO) == 0) {
            return 0.0;
        }

        return obtained.multiply(BigDecimal.valueOf(100))
                .divide(maximum, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private Map<String, Long> calculateSupportDistribution(
            List<Student> students,
            List<StudentEnrollment> enrollments,
            double attendanceThreshold,
            double marksThreshold) {

        Map<String, Long> distribution = new LinkedHashMap<>();

        distribution.put("HIGH", 0L);
        distribution.put("MODERATE", 0L);
        distribution.put("LOW", 0L);
        distribution.put("NO_DATA", 0L);

        Map<Long, List<StudentEnrollment>> studentEnrollments =
                enrollments.stream().collect(
                        Collectors.groupingBy(
                                StudentEnrollment::getStudentId));

        for (Student student : students) {

            List<StudentEnrollment> records =
                    studentEnrollments.getOrDefault(
                            student.getStudentId(),
                            Collections.emptyList());

            long present = 0;
            long absent = 0;

            BigDecimal obtained = BigDecimal.ZERO;
            BigDecimal maximum = BigDecimal.ZERO;

            for (StudentEnrollment enrollment : records) {

                present += attendanceRepository
                        .countByEnrollmentIdAndStatus(
                                enrollment.getEnrollmentId(),
                                AttendanceStatus.PRESENT);

                absent += attendanceRepository
                        .countByEnrollmentIdAndStatus(
                                enrollment.getEnrollmentId(),
                                AttendanceStatus.ABSENT);

                for (Marks mark : marksRepository.findByEnrollmentId(
                        enrollment.getEnrollmentId())) {

                    if (mark.getMarksObtained() != null
                            && mark.getMaximumMarks() != null) {

                        obtained = obtained.add(mark.getMarksObtained());
                        maximum = maximum.add(mark.getMaximumMarks());
                    }
                }
            }

            boolean hasAttendance = present + absent > 0;
            boolean hasMarks = maximum.compareTo(BigDecimal.ZERO) > 0;

            if (!hasAttendance && !hasMarks) {
                distribution.merge("NO_DATA", 1L, Long::sum);
                continue;
            }

            boolean lowAttendance = hasAttendance
                    && percentage(present, present + absent)
                            < attendanceThreshold;

            boolean lowMarks = hasMarks
                    && obtained.multiply(BigDecimal.valueOf(100))
                            .divide(maximum, 2, RoundingMode.HALF_UP)
                            .doubleValue() < marksThreshold;

            if (lowAttendance && lowMarks) {
                distribution.merge("HIGH", 1L, Long::sum);
            } else if (lowAttendance || lowMarks) {
                distribution.merge("MODERATE", 1L, Long::sum);
            } else {
                distribution.merge("LOW", 1L, Long::sum);
            }
        }

        return distribution;
    }

    private List<Map<String, Object>> calculateDepartmentDistribution(
            List<Student> students) {

        List<Map<String, Object>> result = new ArrayList<>();

        for (Department department : departmentRepository.findAll()) {

            long count = students.stream()
                    .filter(student -> Objects.equals(
                            student.getDepartmentId(),
                            department.getDepartmentId()))
                    .count();

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("departmentId", department.getDepartmentId());
            item.put("departmentName", department.getDepartmentName());
            item.put("departmentCode", department.getDepartmentCode());
            item.put("studentCount", count);

            result.add(item);
        }

        return result;
    }

    private List<Map<String, Object>> calculateSemesterPerformance(
            List<StudentEnrollment> enrollments) {

        List<Map<String, Object>> result = new ArrayList<>();

        for (Semester semester : semesterRepository.findAll()) {

            List<StudentEnrollment> semesterEnrollments =
                    enrollments.stream()
                            .filter(e -> Objects.equals(
                                    e.getSemesterId(),
                                    semester.getSemesterId()))
                            .toList();

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("semesterId", semester.getSemesterId());
            item.put("semesterNumber", semester.getSemesterNumber());
            item.put("academicYear", semester.getAcademicYear());
            item.put("enrollmentCount", semesterEnrollments.size());

            item.put("attendancePercentage",
                    calculateOverallAttendance(semesterEnrollments));

            item.put("marksPercentage",
                    calculateOverallMarks(semesterEnrollments));

            result.add(item);
        }

        return result;
    }

    private List<Map<String, Object>> calculateSubjectPerformance(
            List<StudentEnrollment> enrollments) {

        List<Map<String, Object>> result = new ArrayList<>();

        for (Subject subject : subjectRepository.findAll()) {

            List<StudentEnrollment> subjectEnrollments =
                    enrollments.stream()
                            .filter(e -> Objects.equals(
                                    e.getSubjectId(),
                                    subject.getSubjectId()))
                            .toList();

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("subjectId", subject.getSubjectId());
            item.put("subjectCode", subject.getSubjectCode());
            item.put("subjectName", subject.getSubjectName());
            item.put("enrollmentCount", subjectEnrollments.size());

            item.put("attendancePercentage",
                    calculateOverallAttendance(subjectEnrollments));

            item.put("marksPercentage",
                    calculateOverallMarks(subjectEnrollments));

            result.add(item);
        }

        return result;
    }

    // Assignment submission analytics
    private Map<String, Object> calculateAssignmentAnalytics(
            List<StudentEnrollment> enrollments) {

        List<Assignment> assignments = assignmentRepository.findAll();

        List<AssignmentSubmission> submissions =
                assignmentSubmissionRepository.findAll();

        long upcoming = assignments.stream()
                .filter(a -> a.getDueDate() != null)
                .filter(a -> !a.getDueDate().isBefore(LocalDate.now()))
                .count();

        // Build eligible student lists for each assignment.
        Map<Long, Set<Long>> eligibleStudents = new HashMap<>();

        long expectedSubmissions = 0;

        for (Assignment assignment : assignments) {

            Set<Long> studentIds = enrollments.stream()
                    .filter(e -> Objects.equals(
                            e.getSubjectId(),
                            assignment.getSubjectId()))
                    .map(StudentEnrollment::getStudentId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            eligibleStudents.put(
                    assignment.getAssignmentId(),
                    studentIds);

            expectedSubmissions += studentIds.size();
        }

        // Count unique students who submitted each assignment.
        Map<Long, Set<Long>> submittedStudents = new HashMap<>();

        for (AssignmentSubmission submission : submissions) {

            Long assignmentId = submission.getAssignmentId();
            Long studentId = submission.getStudentId();

            Set<Long> eligible =
                    eligibleStudents.get(assignmentId);

            if (eligible == null || studentId == null
                    || !eligible.contains(studentId)) {
                continue;
            }

            submittedStudents
                    .computeIfAbsent(
                            assignmentId,
                            key -> new HashSet<>())
                    .add(studentId);
        }

        long completedSubmissions = submittedStudents.values()
                .stream()
                .mapToLong(Set::size)
                .sum();

        long pendingSubmissions = Math.max(
                0,
                expectedSubmissions - completedSubmissions);

        double completionPercentage =
                percentage(completedSubmissions, expectedSubmissions);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalAssignments", assignments.size());
        result.put("upcomingAssignments", upcoming);
        result.put("expectedSubmissions", expectedSubmissions);
        result.put("completedSubmissions", completedSubmissions);
        result.put("pendingSubmissions", pendingSubmissions);
        result.put("completionPercentage", completionPercentage);

        result.put("completionNote",
                "Completion is calculated from enrolled students and recorded submissions.");

        return result;
    }

    private Map<String, Object> calculateDataQuality(
            List<StudentEnrollment> enrollments) {

        long withoutAttendance = 0;
        long withoutMarks = 0;

        for (StudentEnrollment enrollment : enrollments) {

            List<Attendance> attendance =
                    attendanceRepository.findByEnrollmentId(
                            enrollment.getEnrollmentId());

            List<Marks> marks =
                    marksRepository.findByEnrollmentId(
                            enrollment.getEnrollmentId());

            if (attendance.isEmpty()) {
                withoutAttendance++;
            }

            if (marks.isEmpty()) {
                withoutMarks++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("enrollmentsWithoutAttendance", withoutAttendance);
        result.put("enrollmentsWithoutMarks", withoutMarks);

        return result;
    }

    private double percentage(long obtained, long maximum) {

        if (maximum == 0) {
            return 0.0;
        }

        return BigDecimal.valueOf(obtained)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(maximum),
                        2,
                        RoundingMode.HALF_UP)
                .doubleValue();
    }
}
