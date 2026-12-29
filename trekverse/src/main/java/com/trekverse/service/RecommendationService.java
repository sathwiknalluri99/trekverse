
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
public class RecommendationService {

    private final StudentAnalyticsService analyticsService;
    private final SupportSettingsService supportSettingsService;
    private final AcademicHistoryService academicHistoryService;

    public RecommendationService(
            StudentAnalyticsService analyticsService,
            SupportSettingsService supportSettingsService,
            AcademicHistoryService academicHistoryService) {

        this.analyticsService = analyticsService;
        this.supportSettingsService = supportSettingsService;
        this.academicHistoryService = academicHistoryService;
    }

    public Map<String, Object> generateRecommendations(Long studentId) {

        Map<String, Object> analytics =
                analyticsService.getStudentAnalytics(studentId);

        SupportSettings settings =
                supportSettingsService.getSettings();

        BigDecimal attendanceThreshold =
                settings.getAttendanceThreshold();

        BigDecimal marksThreshold =
                settings.getMarksThreshold();

        BigDecimal attendance =
                toBigDecimal(analytics.get("attendancePercentage"));

        BigDecimal marks =
                toBigDecimal(analytics.get("marksPercentage"));

        AcademicHistoryDTO history =
                academicHistoryService.getAcademicHistory(studentId);

        List<String> recommendations = new ArrayList<>();

        int backlogCount =
                history.getActiveBacklogs() == null
                        ? 0
                        : history.getActiveBacklogs();

        if (backlogCount > 0) {
            recommendations.add(
                    "Prioritize preparation for your "
                    + backlogCount
                    + " recorded backlog subject(s). Review the subject syllabus and practise previous assessment questions.");
        }

        boolean attendanceAvailable =
                Boolean.TRUE.equals(
                        analytics.get("attendanceDataAvailable"));

        boolean marksAvailable =
                Boolean.TRUE.equals(
                        analytics.get("marksDataAvailable"));

        if (attendanceAvailable
                && attendance.compareTo(attendanceThreshold) < 0) {
            recommendations.add(
                    "Improve class attendance and maintain regular participation.");
        }

        if (marksAvailable
                && marks.compareTo(marksThreshold) < 0) {
            recommendations.add(
                    "Spend additional time revising concepts and preparing for assessments.");
        }

        Object subjectObject = analytics.get("subjectPerformance");

        if (subjectObject instanceof List<?> subjects) {

            for (Object item : subjects) {

                if (!(item instanceof Map<?, ?> subject)) {
                    continue;
                }

                String subjectName =
                        String.valueOf(subject.get("subjectName"));

                BigDecimal subjectMarks =
                        toBigDecimal(subject.get("marksPercentage"));

                BigDecimal subjectAttendance =
                        toBigDecimal(subject.get("attendancePercentage"));

                boolean subjectMarksAvailable =
                        toBigDecimal(subject.get("maximumMarks"))
                                .compareTo(BigDecimal.ZERO) > 0;

                if (subjectMarksAvailable
                        && subjectMarks.compareTo(marksThreshold) < 0) {

                    recommendations.add(
                            "Focus more on " + subjectName
                            + " because assessment performance needs improvement.");
                }

                boolean subjectAttendanceAvailable =
                        toBigDecimal(subject.get("totalClasses"))
                                .compareTo(BigDecimal.ZERO) > 0;

                if (subjectAttendanceAvailable
                        && subjectAttendance.compareTo(attendanceThreshold) < 0) {

                    recommendations.add(
                            "Attend more classes for " + subjectName + ".");
                }
            }
        }

        if (recommendations.isEmpty()) {
            if (!attendanceAvailable && !marksAvailable) {
                recommendations.add(
                        "Your attendance and marks records are not available yet. Check again after faculty updates your academic records.");
            } else {
                recommendations.add(
                        "Your recorded attendance and marks meet the configured thresholds. Maintain your study schedule and review each subject weekly.");

                recommendations.add(
                        "Use the Study Planner to set weekly goals and track assignment and revision progress.");
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("studentId", studentId);
        result.put("overallAttendance", attendance);
        result.put("overallMarks", marks);
        result.put("backlogCount", backlogCount);
        result.put("attendanceThreshold", attendanceThreshold);
        result.put("marksThreshold", marksThreshold);
        result.put("recommendations", recommendations);

        return result;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.toString());
    }
}
