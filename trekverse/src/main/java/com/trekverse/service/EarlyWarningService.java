
package com.trekverse.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.trekverse.dto.AcademicHistoryDTO;
import com.trekverse.entity.SupportSettings;

@Service
public class EarlyWarningService {

    private final StudentAnalyticsService analyticsService;
    private final SupportSettingsService supportSettingsService;
    private final AcademicHistoryService academicHistoryService;

    public EarlyWarningService(
            StudentAnalyticsService analyticsService,
            SupportSettingsService supportSettingsService,
            AcademicHistoryService academicHistoryService) {

        this.analyticsService = analyticsService;
        this.supportSettingsService = supportSettingsService;
        this.academicHistoryService = academicHistoryService;
    }

    public Map<String, Object> evaluateStudent(Long studentId) {

        SupportSettings settings =
                supportSettingsService.getSettings();

        BigDecimal attendanceThreshold =
                settings.getAttendanceThreshold();

        BigDecimal marksThreshold =
                settings.getMarksThreshold();

        Map<String, Object> analytics =
                analyticsService.getStudentAnalytics(studentId);

        BigDecimal attendance =
                toBigDecimal(analytics.get("attendancePercentage"));

        BigDecimal marks =
                toBigDecimal(analytics.get("marksPercentage"));

        boolean attendanceAvailable =
                Boolean.TRUE.equals(
                        analytics.get("attendanceDataAvailable"));

        boolean marksAvailable =
                Boolean.TRUE.equals(
                        analytics.get("marksDataAvailable"));

        boolean lowAttendance =
                attendanceAvailable
                        && attendance.compareTo(attendanceThreshold) < 0;

        boolean lowMarks =
                marksAvailable
                        && marks.compareTo(marksThreshold) < 0;

        AcademicHistoryDTO history =
                academicHistoryService.getAcademicHistory(studentId);

        int backlogCount =
                history.getActiveBacklogs() == null
                        ? 0
                        : history.getActiveBacklogs();

        boolean hasBacklogs = backlogCount > 0;

        String supportLevel;
        String recommendation;

        if (lowAttendance && lowMarks) {
            supportLevel = "HIGH";
            recommendation =
                    "Faculty review recommended. Improve attendance and academic performance.";

        } else if (lowAttendance || lowMarks) {
            supportLevel = "MODERATE";

            recommendation = lowAttendance
                    ? "Improve attendance and monitor progress."
                    : "Focus on subject preparation and assessment performance.";

        } else {
            supportLevel = "LOW";
            recommendation =
                    "Performance is currently within the configured thresholds. Continue progress.";
        }

        if (hasBacklogs && "LOW".equals(supportLevel)) {
            supportLevel = "MODERATE";
            recommendation =
                    "A backlog is recorded in your academic history. Prioritize that subject and follow a focused revision plan.";
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("studentId", studentId);
        result.put("backlogCount", backlogCount);
        result.put("currentCgpa", history.getOverallCgpa());
        result.put("previousCgpa", history.getPreviousCgpa());
        result.put("latestSemesterGpa", history.getCurrentSemesterSgpa());

        result.put("backlogReviewRecommended", hasBacklogs);

        result.put(
                "academicHistoryNote",
                hasBacklogs
                        ? "Review the listed backlog subjects and plan a revision schedule."
                        : "No active backlogs are recorded in the academic history.");

        result.put("attendancePercentage", attendance);
        result.put("marksPercentage", marks);

        result.put("attendanceThreshold", attendanceThreshold);
        result.put("marksThreshold", marksThreshold);

        result.put("lowAttendance", lowAttendance);
        result.put("lowMarks", lowMarks);

        result.put("supportLevel", supportLevel);
        result.put("recommendation", recommendation);

        result.put(
                "facultyReviewRequired",
                !"LOW".equals(supportLevel) || hasBacklogs);

        List<String> riskReasons = new ArrayList<>();

        if (lowAttendance) {
            riskReasons.add(
                    "Attendance is below the configured threshold.");
        }

        if (lowMarks) {
            riskReasons.add(
                    "Marks are below the configured threshold.");
        }

        if (hasBacklogs) {
            riskReasons.add(
                    "One or more active backlog subjects are recorded.");
        }

        result.put("riskReasons", riskReasons);

        result.put(
                "thresholdNote",
                "Support thresholds are configurable by the administrator.");

        return result;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.toString());
    }
}
