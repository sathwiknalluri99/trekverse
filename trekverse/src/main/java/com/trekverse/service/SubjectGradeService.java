
package com.trekverse.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.*;
import com.trekverse.repository.*;

@Service
public class SubjectGradeService {

    private final SubjectGradeRepository gradeRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final SubjectRepository subjectRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final StudentAcademicBaselineRepository baselineRepository;

    public SubjectGradeService(
            SubjectGradeRepository gradeRepository,
            StudentEnrollmentRepository enrollmentRepository,
            SubjectRepository subjectRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            StudentAcademicBaselineRepository baselineRepository) {

        this.gradeRepository = gradeRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.subjectRepository = subjectRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.baselineRepository = baselineRepository;
    }

    // SAVE SUBJECT GRADE
    @Transactional
    public SubjectGrade save(SubjectGrade input) {

        validate(input);

        if (!enrollmentRepository.existsById(input.getEnrollmentId())) {
            throw new IllegalArgumentException(
                    "Enrollment was not found.");
        }

        if (gradeRepository.existsByEnrollmentId(input.getEnrollmentId())) {
            throw new IllegalArgumentException(
                    "A final grade already exists for this enrollment. Use update instead.");
        }

        input.setGradeLetter(
                input.getGradeLetter().trim().toUpperCase(Locale.ROOT)
        );

        return gradeRepository.save(input);
    }

    // UPDATE SUBJECT GRADE
    @Transactional
    public SubjectGrade update(Long id, SubjectGrade input) {

        validate(input);

        SubjectGrade existing = gradeRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Grade record not found."));

        if (!enrollmentRepository.existsById(input.getEnrollmentId())) {
            throw new IllegalArgumentException(
                    "Enrollment was not found.");
        }

        gradeRepository.findByEnrollmentId(input.getEnrollmentId())
                .ifPresent(other -> {
                    if (!other.getSubjectGradeId().equals(id)) {
                        throw new IllegalArgumentException(
                                "A grade already exists for this enrollment.");
                    }
                });

        existing.setEnrollmentId(input.getEnrollmentId());

        existing.setGradeLetter(
                input.getGradeLetter().trim().toUpperCase(Locale.ROOT)
        );

        existing.setGradePoint(input.getGradePoint());
        existing.setBacklog(input.isBacklog());

        return gradeRepository.save(existing);
    }

    // DELETE SUBJECT GRADE
    @Transactional
    public void delete(Long id) {

        if (!gradeRepository.existsById(id)) {
            throw new IllegalArgumentException(
                    "Grade record not found.");
        }

        gradeRepository.deleteById(id);
    }

    // GET STUDENT SUBJECT GRADES
    public List<Map<String, Object>> getStudentGrades(Long studentId) {

        List<StudentEnrollment> enrollments =
                enrollmentRepository.findByStudentId(studentId);

        if (enrollments.isEmpty()) {
            return List.of();
        }

        List<Long> ids = enrollments.stream()
                .map(StudentEnrollment::getEnrollmentId)
                .toList();

        Map<Long, StudentEnrollment> enrollmentById =
                new HashMap<>();

        enrollments.forEach(e ->
                enrollmentById.put(e.getEnrollmentId(), e)
        );

        List<Map<String, Object>> rows = new ArrayList<>();

        for (SubjectGrade grade :
                gradeRepository.findByEnrollmentIdIn(ids)) {

            StudentEnrollment enrollment =
                    enrollmentById.get(grade.getEnrollmentId());

            if (enrollment == null) {
                continue;
            }

            Subject subject = subjectRepository
                    .findById(enrollment.getSubjectId())
                    .orElse(null);

            Map<String, Object> row = new LinkedHashMap<>();

            row.put("subjectGradeId", grade.getSubjectGradeId());
            row.put("enrollmentId", grade.getEnrollmentId());
            row.put("subjectId", enrollment.getSubjectId());

            row.put(
                    "subjectName",
                    subject == null
                            ? "Unknown subject"
                            : subject.getSubjectName()
            );

            row.put(
                    "subjectCode",
                    subject == null
                            ? ""
                            : subject.getSubjectCode()
            );

            row.put(
                    "credits",
                    subject == null
                            ? BigDecimal.ZERO
                            : subject.getCredits()
            );

            row.put("semesterId", enrollment.getSemesterId());
            row.put("gradeLetter", grade.getGradeLetter());
            row.put("gradePoint", grade.getGradePoint());
            row.put("backlog", grade.isBacklog());

            rows.add(row);
        }

        rows.sort(Comparator.comparing(
                r -> ((Number) r.get("semesterId")).longValue()
        ));

        return rows;
    }

    // GET ALL STUDENT GRADE RECORDS
    public List<Map<String, Object>> getAllGradeRows() {

        List<Map<String, Object>> result = new ArrayList<>();

        for (Student student : studentRepository.findAll()) {
            result.addAll(getStudentGrades(student.getStudentId()));
        }

        return result;
    }

    // CALCULATE CGPA, SGPA AND BACKLOG SUMMARY
    @Transactional(readOnly = true)
    public Map<String, Object> getSummary(Long studentId) {

        List<Map<String, Object>> rows =
                getStudentGrades(studentId);

        BigDecimal weightedPoints = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;

        int backlogCount = 0;

        NavigableMap<Long, BigDecimal[]> semesterTotals =
                new TreeMap<>();

        for (Map<String, Object> row : rows) {

            BigDecimal credits =
                    (BigDecimal) row.get("credits");

            BigDecimal point =
                    (BigDecimal) row.get("gradePoint");

            if (credits == null || point == null
                    || credits.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            weightedPoints = weightedPoints.add(
                    credits.multiply(point)
            );

            totalCredits = totalCredits.add(credits);

            if (Boolean.TRUE.equals(row.get("backlog"))) {
                backlogCount++;
            }

            Long semesterId =
                    ((Number) row.get("semesterId")).longValue();

            BigDecimal[] totals =
                    semesterTotals.computeIfAbsent(
                            semesterId,
                            k -> new BigDecimal[]{
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO
                            }
                    );

            totals[0] = totals[0].add(
                    credits.multiply(point)
            );

            totals[1] = totals[1].add(credits);
        }

        // CURRENT OVERALL CGPA
        BigDecimal cgpa =
                divide(weightedPoints, totalCredits);

        // LATEST SEMESTER
        Long latestSemesterId =
                semesterTotals.isEmpty()
                        ? null
                        : semesterTotals.lastKey();

        BigDecimal previousWeightedPoints = BigDecimal.ZERO;
        BigDecimal previousCredits = BigDecimal.ZERO;

        BigDecimal latestSemesterGpa = BigDecimal.ZERO;

        List<Map<String, Object>> semesters =
                new ArrayList<>();

        // CALCULATE SEMESTER-WISE GPA
        for (Map.Entry<Long, BigDecimal[]> entry :
                semesterTotals.entrySet()) {

            Long semesterId = entry.getKey();

            BigDecimal[] totals = entry.getValue();

            Map<String, Object> item =
                    new LinkedHashMap<>();

            item.put("semesterId", semesterId);
            item.put("sgpa", divide(totals[0], totals[1]));
            item.put("credits", totals[1]);

            semesters.add(item);

            if (latestSemesterId != null
                    && semesterId.equals(latestSemesterId)) {

                latestSemesterGpa =
                        divide(totals[0], totals[1]);

            } else {

                previousWeightedPoints =
                        previousWeightedPoints.add(totals[0]);

                previousCredits =
                        previousCredits.add(totals[1]);
            }
        }

        // BUILD SUMMARY RESPONSE
        Map<String, Object> result =
                new LinkedHashMap<>();

        // IMPORTED HISTORICAL ACADEMIC BASELINE
        baselineRepository.findByStudentId(studentId)
                .ifPresentOrElse(
                        baseline -> {
                            result.put(
                                    "previousCgpa",
                                    baseline.getPreviousCgpa()
                            );

                            result.put(
                                    "previousBacklogs",
                                    baseline.getPreviousBacklogs()
                            );

                            result.put(
                                    "academicPeriod",
                                    baseline.getAcademicPeriod()
                            );
                        },
                        () -> {
                            result.put("previousCgpa", null);
                            result.put("previousBacklogs", 0);
                            result.put("academicPeriod", null);
                        }
                );

        result.put("studentId", studentId);

        // CURRENT CGPA FROM TREKVERSE RECORDS
        result.put("cgpa", cgpa);

        // EARLIER RECORDED SEMESTERS EXCLUDING LATEST
        result.put(
                "priorRecordedCgpa",
                previousCredits.compareTo(BigDecimal.ZERO) > 0
                        ? divide(previousWeightedPoints, previousCredits)
                        : null
        );

        result.put(
                "latestSemesterGpa",
                latestSemesterId != null
                        ? latestSemesterGpa
                        : null
        );

        result.put("latestSemesterId", latestSemesterId);
        result.put("completedCredits", totalCredits);
        result.put("gradedSubjects", rows.size());
        result.put("backlogCount", backlogCount);
        result.put("semesterHistory", semesters);
        result.put("grades", rows);

        result.put(
                "gradingNote",
                "CGPA is credit-weighted. Previous CGPA is imported historical data and is displayed separately from current TREKVERSE calculations. Grade points must follow the institution's official grading rules."
        );

        return result;
    }

    // CHECK STUDENT DATA ACCESS
    public boolean canAccessStudent(String email, Long studentId) {

        return userRepository.findByEmail(email)
                .flatMap(user ->
                        studentRepository.findByUserId(user.getUserId())
                )
                .map(student ->
                        student.getStudentId().equals(studentId)
                )
                .orElse(false);
    }

    // SAFE DIVISION
    private BigDecimal divide(
            BigDecimal numerator,
            BigDecimal denominator) {

        if (denominator == null
                || denominator.compareTo(BigDecimal.ZERO) == 0) {

            return BigDecimal.ZERO.setScale(2);
        }

        return numerator.divide(
                denominator,
                2,
                RoundingMode.HALF_UP
        );
    }

    // VALIDATE GRADE INPUT
    private void validate(SubjectGrade grade) {

        if (grade == null
                || grade.getEnrollmentId() == null
                || grade.getGradeLetter() == null
                || grade.getGradeLetter().isBlank()
                || grade.getGradePoint() == null) {

            throw new IllegalArgumentException(
                    "Enrollment, grade letter and grade point are required."
            );
        }

        if (grade.getGradePoint().compareTo(BigDecimal.ZERO) < 0
                || grade.getGradePoint().compareTo(BigDecimal.TEN) > 0) {

            throw new IllegalArgumentException(
                    "Grade point must be between 0 and 10."
            );
        }

        String letter =
                grade.getGradeLetter()
                        .trim()
                        .toUpperCase(Locale.ROOT);

        if (!letter.matches("[A-Z][A-Z+-]{0,4}")) {

            throw new IllegalArgumentException(
                    "Enter a valid grade letter."
            );
        }

        Map<String, BigDecimal> confirmed = Map.of(
                "O", BigDecimal.TEN,
                "A+", new BigDecimal("9"),
                "A", new BigDecimal("8")
        );

        BigDecimal confirmedPoint = confirmed.get(letter);

        if (confirmedPoint != null
                && grade.getGradePoint().compareTo(confirmedPoint) != 0) {

            throw new IllegalArgumentException(
                    "Grade point for " + letter
                            + " must be " + confirmedPoint
                            + " based on the configured TREKVERSE grading scale."
            );
        }
    }
}
