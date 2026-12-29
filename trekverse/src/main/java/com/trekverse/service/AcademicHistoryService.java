
package com.trekverse.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.dto.AcademicHistoryDTO;
import com.trekverse.dto.AcademicHistoryDTO.SemesterResult;
import com.trekverse.dto.AcademicHistoryDTO.SubjectResult;
import com.trekverse.entity.Semester;
import com.trekverse.entity.Student;
import com.trekverse.entity.StudentAcademicBaseline;
import com.trekverse.entity.StudentEnrollment;
import com.trekverse.entity.Subject;
import com.trekverse.entity.SubjectGrade;
import com.trekverse.repository.SemesterRepository;
import com.trekverse.repository.StudentAcademicBaselineRepository;
import com.trekverse.repository.StudentEnrollmentRepository;
import com.trekverse.repository.StudentRepository;
import com.trekverse.repository.SubjectGradeRepository;
import com.trekverse.repository.SubjectRepository;
import com.trekverse.repository.UserRepository;

@Service
public class AcademicHistoryService {

    private final StudentRepository studentRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final SubjectRepository subjectRepository;
    private final SemesterRepository semesterRepository;
    private final SubjectGradeRepository gradeRepository;
    private final StudentAcademicBaselineRepository baselineRepository;
    private final UserRepository userRepository;

    public AcademicHistoryService(
            StudentRepository studentRepository,
            StudentEnrollmentRepository enrollmentRepository,
            SubjectRepository subjectRepository,
            SemesterRepository semesterRepository,
            SubjectGradeRepository gradeRepository,
            StudentAcademicBaselineRepository baselineRepository,
            UserRepository userRepository) {

        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.subjectRepository = subjectRepository;
        this.semesterRepository = semesterRepository;
        this.gradeRepository = gradeRepository;
        this.baselineRepository = baselineRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AcademicHistoryDTO getAcademicHistory(Long studentId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found."));

        AcademicHistoryDTO response = new AcademicHistoryDTO();

        response.setStudentId(student.getStudentId());
        response.setRollNumber(student.getRollNumber());

        userRepository.findById(student.getUserId())
                .ifPresent(user -> response.setStudentName(user.getFullName()));

        response.setCurrentSemester(student.getCurrentSemester());

        StudentAcademicBaseline baseline =
                baselineRepository.findByStudentId(studentId).orElse(null);

        if (baseline != null) {
            response.setPreviousCgpa(baseline.getPreviousCgpa());
            response.setPreviousBacklogs(baseline.getPreviousBacklogs());
        } else {
            response.setPreviousCgpa(null);
            response.setPreviousBacklogs(0);
        }

        List<StudentEnrollment> enrollments =
                enrollmentRepository.findByStudentId(studentId);

        List<AcademicHistoryDTO.RegisteredSubject> registeredSubjects =
                new ArrayList<>();

        Semester currentSemesterEntity = null;

        for (StudentEnrollment enrollment : enrollments) {

            Integer enrollmentSemesterNumber =
                    enrollment.getSemesterId() == null
                    ? null
                    : semesterRepository.findById(enrollment.getSemesterId())
                        .map(Semester::getSemesterNumber).orElse(null);

            if (student.getCurrentSemester() != null
                    && student.getCurrentSemester().equals(enrollmentSemesterNumber)) {

                Subject subject = subjectRepository.findById(
                        enrollment.getSubjectId()).orElse(null);

                Semester semester = semesterRepository.findById(
                        enrollment.getSemesterId()).orElse(null);

                if (semester != null &&
                        (currentSemesterEntity == null ||
                         semester.getSemesterId() >
                         currentSemesterEntity.getSemesterId())) {
                    currentSemesterEntity = semester;
                }

                if (subject != null) {
                    AcademicHistoryDTO.RegisteredSubject item =
                            new AcademicHistoryDTO.RegisteredSubject();

                    item.setSubjectId(subject.getSubjectId());
                    item.setSubjectCode(subject.getSubjectCode());
                    item.setSubjectName(subject.getSubjectName());
                    item.setCredits(subject.getCredits());

                    registeredSubjects.add(item);
                }
            }
        }

        response.setRegisteredSubjects(registeredSubjects);

        if (currentSemesterEntity != null) {
            response.setCurrentAcademicYear(
                    currentSemesterEntity.getAcademicYear());
        }

        if (enrollments.isEmpty()) {
            response.setOverallCgpa(null);
            response.setTotalSemesters(0);
            response.setActiveBacklogs(0);
            response.setSemesters(new ArrayList<>());
            return response;
        }

        List<Long> enrollmentIds = enrollments.stream()
                .map(StudentEnrollment::getEnrollmentId)
                .toList();

        Map<Long, StudentEnrollment> enrollmentMap = new HashMap<>();

        for (StudentEnrollment enrollment : enrollments) {
            enrollmentMap.put(enrollment.getEnrollmentId(), enrollment);
        }

        List<SubjectGrade> grades =
                gradeRepository.findByEnrollmentIdIn(enrollmentIds);

        Map<Long, List<SubjectResult>> semesterSubjects = new TreeMap<>();
        Map<Long, BigDecimal[]> semesterTotals = new TreeMap<>();
        Map<Long, Semester> semesterDetails = new HashMap<>();

        BigDecimal overallWeightedPoints = BigDecimal.ZERO;
        BigDecimal overallCredits = BigDecimal.ZERO;

        int activeBacklogs = 0;

        for (SubjectGrade grade : grades) {

            StudentEnrollment enrollment =
                    enrollmentMap.get(grade.getEnrollmentId());

            if (enrollment == null) continue;

            Subject subject = subjectRepository.findById(
                    enrollment.getSubjectId()).orElse(null);

            if (subject == null) continue;

            Long semesterId = enrollment.getSemesterId();

            Semester semester = semesterRepository.findById(
                    semesterId).orElse(null);

            if (semester == null) continue;

            semesterDetails.put(semesterId, semester);

            SubjectResult subjectResult = new SubjectResult();

            subjectResult.setSubjectId(subject.getSubjectId());
            subjectResult.setSubjectCode(subject.getSubjectCode());
            subjectResult.setSubjectName(subject.getSubjectName());
            subjectResult.setCredits(subject.getCredits());
            subjectResult.setGradeLetter(grade.getGradeLetter());
            subjectResult.setGradePoint(grade.getGradePoint());
            subjectResult.setBacklog(grade.isBacklog());

            semesterSubjects.computeIfAbsent(
                    semesterId, key -> new ArrayList<>()).add(subjectResult);

            if (grade.isBacklog()) {
                activeBacklogs++;
            }

            BigDecimal credits = subject.getCredits();
            BigDecimal gradePoint = grade.getGradePoint();

            if (credits == null || gradePoint == null
                    || credits.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal weightedPoints = credits.multiply(gradePoint);

            overallWeightedPoints =
                    overallWeightedPoints.add(weightedPoints);

            overallCredits = overallCredits.add(credits);

            BigDecimal[] totals = semesterTotals.computeIfAbsent(
                    semesterId,
                    key -> new BigDecimal[]{
                            BigDecimal.ZERO, BigDecimal.ZERO
                    });

            totals[0] = totals[0].add(weightedPoints);
            totals[1] = totals[1].add(credits);
        }

        List<SemesterResult> semesterResults = new ArrayList<>();

        for (Map.Entry<Long, List<SubjectResult>> entry :
                semesterSubjects.entrySet()) {

            Long semesterId = entry.getKey();
            Semester semester = semesterDetails.get(semesterId);

            BigDecimal[] totals = semesterTotals.getOrDefault(
                    semesterId,
                    new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});

            SemesterResult semesterResult = new SemesterResult();

            semesterResult.setSemesterId(semesterId);
            semesterResult.setSemesterNumber(semester.getSemesterNumber());
            semesterResult.setAcademicYear(semester.getAcademicYear());
            semesterResult.setSgpa(divide(totals[0], totals[1]));
            semesterResult.setTotalSubjects(entry.getValue().size());

            int semesterBacklogs = (int) entry.getValue().stream()
                    .filter(SubjectResult::isBacklog)
                    .count();

            semesterResult.setBacklogCount(semesterBacklogs);
            semesterResult.setSubjects(entry.getValue());

            semesterResults.add(semesterResult);
        }

        response.setSemesters(semesterResults);
        response.setTotalSemesters(semesterResults.size());
        response.setActiveBacklogs(activeBacklogs);

        response.setOverallCgpa(
                divide(overallWeightedPoints, overallCredits));

        semesterResults.stream()
                .filter(s -> s.getSemesterNumber() != null
                        && s.getSemesterNumber().equals(
                                student.getCurrentSemester()))
                .max(Comparator.comparing(SemesterResult::getSemesterId))
                .ifPresent(s -> response.setCurrentSemesterSgpa(s.getSgpa()));

        return response;
    }

    private BigDecimal divide(BigDecimal numerator, BigDecimal denominator) {

        if (denominator == null ||
                denominator.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return numerator.divide(
                denominator, 2, RoundingMode.HALF_UP);
    }
}
