
package com.trekverse.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.trekverse.entity.Attendance;
import com.trekverse.entity.AttendanceStatus;
import com.trekverse.entity.Marks;
import com.trekverse.entity.StudentEnrollment;
import com.trekverse.repository.AttendanceRepository;
import com.trekverse.repository.MarksRepository;
import com.trekverse.repository.StudentEnrollmentRepository;
import com.trekverse.repository.SubjectRepository;

@Service
public class StudentAnalyticsService {

    private final AttendanceRepository attendanceRepository;
    private final MarksRepository marksRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final SubjectRepository subjectRepository;

    public StudentAnalyticsService(
            AttendanceRepository attendanceRepository,
            MarksRepository marksRepository,
            StudentEnrollmentRepository enrollmentRepository,
            SubjectRepository subjectRepository) {

        this.attendanceRepository = attendanceRepository;
        this.marksRepository = marksRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.subjectRepository = subjectRepository;
    }

    public Map<String, Object> getStudentAnalytics(Long studentId) {
        return getStudentAnalytics(studentId, null);
    }

    public Map<String, Object> getStudentAnalytics(
            Long studentId, Long semesterId) {

        List<StudentEnrollment> enrollments =
                new ArrayList<>(
                        enrollmentRepository.findByStudentId(studentId));

        if (semesterId != null) {
            enrollments.removeIf(
                    enrollment ->
                            !semesterId.equals(enrollment.getSemesterId()));
        }

        Map<String, Object> result = new LinkedHashMap<>();

        if (enrollments.isEmpty()) {
            result.put("studentId", studentId);
            result.put("semesterId", semesterId);
            result.put("totalSubjects", 0);
            result.put("attendancePercentage", BigDecimal.ZERO);
            result.put("marksPercentage", BigDecimal.ZERO);
            result.put("presentDays", 0);
            result.put("absentDays", 0);
            result.put("leaveDays", 0);
            result.put("totalMarksObtained", BigDecimal.ZERO);
            result.put("totalMaximumMarks", BigDecimal.ZERO);
            result.put("attendanceDataAvailable", false);
            result.put("marksDataAvailable", false);
            result.put("subjectPerformance", new ArrayList<>());
            return result;
        }

        int totalPresent = 0;
        int totalAbsent = 0;
        int totalLeave = 0;

        BigDecimal totalObtained = BigDecimal.ZERO;
        BigDecimal totalMaximum = BigDecimal.ZERO;

        List<Map<String, Object>> subjectResults = new ArrayList<>();

        for (StudentEnrollment enrollment : enrollments) {

            Long enrollmentId = enrollment.getEnrollmentId();

            List<Attendance> attendanceRecords =
                    attendanceRepository.findByEnrollmentId(enrollmentId);

            int present = 0;
            int absent = 0;
            int leave = 0;

            for (Attendance record : attendanceRecords) {
                if (record.getStatus() == AttendanceStatus.PRESENT) {
                    present++;
                } else if (record.getStatus() == AttendanceStatus.ABSENT) {
                    absent++;
                } else if (record.getStatus() == AttendanceStatus.LEAVE) {
                    leave++;
                }
            }

            totalPresent += present;
            totalAbsent += absent;
            totalLeave += leave;

            int attendanceDenominator = present + absent;

            BigDecimal attendancePercentage =
                    attendanceDenominator == 0
                            ? BigDecimal.ZERO
                            : BigDecimal.valueOf(present)
                                    .multiply(BigDecimal.valueOf(100))
                                    .divide(
                                            BigDecimal.valueOf(attendanceDenominator),
                                            2,
                                            RoundingMode.HALF_UP);

            List<Marks> markRecords =
                    marksRepository.findByEnrollmentId(enrollmentId);

            BigDecimal obtained = BigDecimal.ZERO;
            BigDecimal maximum = BigDecimal.ZERO;

            for (Marks mark : markRecords) {
                obtained = obtained.add(mark.getMarksObtained());
                maximum = maximum.add(mark.getMaximumMarks());
            }

            totalObtained = totalObtained.add(obtained);
            totalMaximum = totalMaximum.add(maximum);

            BigDecimal marksPercentage =
                    maximum.compareTo(BigDecimal.ZERO) == 0
                            ? BigDecimal.ZERO
                            : obtained.multiply(BigDecimal.valueOf(100))
                                    .divide(
                                            maximum,
                                            2,
                                            RoundingMode.HALF_UP);

            Map<String, Object> subjectData = new LinkedHashMap<>();

            subjectData.put("subjectId", enrollment.getSubjectId());

            subjectData.put(
                    "subjectName",
                    subjectRepository.findById(enrollment.getSubjectId())
                            .map(subject -> subject.getSubjectName())
                            .orElse("Unknown Subject"));

            subjectData.put("semesterId", enrollment.getSemesterId());
            subjectData.put("attendancePercentage", attendancePercentage);
            subjectData.put("totalClasses", present + absent);
            subjectData.put("presentDays", present);
            subjectData.put("absentDays", absent);
            subjectData.put("leaveDays", leave);
            subjectData.put("marksObtained", obtained);
            subjectData.put("maximumMarks", maximum);
            subjectData.put("marksPercentage", marksPercentage);

            subjectResults.add(subjectData);
        }

        int attendanceDenominator = totalPresent + totalAbsent;

        BigDecimal overallAttendance =
                attendanceDenominator == 0
                        ? BigDecimal.ZERO
                        : BigDecimal.valueOf(totalPresent)
                                .multiply(BigDecimal.valueOf(100))
                                .divide(
                                        BigDecimal.valueOf(attendanceDenominator),
                                        2,
                                        RoundingMode.HALF_UP);

        BigDecimal overallMarks =
                totalMaximum.compareTo(BigDecimal.ZERO) == 0
                        ? BigDecimal.ZERO
                        : totalObtained.multiply(BigDecimal.valueOf(100))
                                .divide(
                                        totalMaximum,
                                        2,
                                        RoundingMode.HALF_UP);

        result.put("studentId", studentId);
        result.put("semesterId", semesterId);
        result.put("totalSubjects", enrollments.size());
        result.put("attendancePercentage", overallAttendance);
        result.put("marksPercentage", overallMarks);
        result.put("presentDays", totalPresent);
        result.put("absentDays", totalAbsent);
        result.put("leaveDays", totalLeave);
        result.put("totalClasses", attendanceDenominator);
        result.put("totalMarksObtained", totalObtained);
        result.put("totalMaximumMarks", totalMaximum);
        result.put("attendanceDataAvailable", attendanceDenominator > 0);
        result.put(
                "marksDataAvailable",
                totalMaximum.compareTo(BigDecimal.ZERO) > 0);
        result.put("subjectPerformance", subjectResults);

        return result;
    }
}
