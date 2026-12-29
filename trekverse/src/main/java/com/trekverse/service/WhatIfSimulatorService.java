
package com.trekverse.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class WhatIfSimulatorService {

    private final StudentAnalyticsService studentAnalyticsService;

    public WhatIfSimulatorService(
            StudentAnalyticsService studentAnalyticsService) {
        this.studentAnalyticsService = studentAnalyticsService;
    }

    public Map<String, Object> simulate(
            Long studentId,
            Map<String, Object> inputs) {

        if (inputs == null) {
            throw new IllegalArgumentException(
                    "Simulation inputs are required.");
        }

        Map<String, Object> current =
                studentAnalyticsService.getStudentAnalytics(studentId);

        double currentAttendance =
                getNumber(current, "attendancePercentage");

        double currentMarks =
                getNumber(current, "marksPercentage");

        double targetAttendance =
                getInput(inputs, "attendancePercentage", currentAttendance);

        double studyHours =
                getInput(inputs, "studyHoursPerWeek", 0);

        double assignmentCompletion =
                getInput(inputs, "assignmentCompletionPercentage", 0);

        double expectedAssessmentScore =
                getInput(inputs, "assessmentScore", currentMarks);

        validatePercentage(targetAttendance, "attendancePercentage");

        validatePercentage(
                assignmentCompletion,
                "assignmentCompletionPercentage");

        validatePercentage(
                expectedAssessmentScore,
                "assessmentScore");

        if (studyHours < 0 || studyHours > 168) {
            throw new IllegalArgumentException(
                    "Study hours must be between 0 and 168.");
        }

        // Illustrative estimate only; does not update academic records.
        double assessmentImpact =
                (expectedAssessmentScore - currentMarks) * 0.50;

        double assignmentImpact =
                assignmentCompletion * 0.10;

        double studyImpact =
                Math.min(studyHours * 0.25, 10);

        double attendanceImpact =
                (targetAttendance - currentAttendance) * 0.10;

        double estimatedMarks =
                currentMarks
                + assessmentImpact
                + assignmentImpact
                + studyImpact
                + attendanceImpact;

        estimatedMarks =
                Math.max(0, Math.min(100, estimatedMarks));

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("studentId", studentId);

        result.put("currentAttendance", currentAttendance);
        result.put("currentMarks", currentMarks);

        result.put("scenarioAttendance", targetAttendance);
        result.put("studyHoursPerWeek", studyHours);

        result.put(
                "assignmentCompletionPercentage",
                assignmentCompletion);

        result.put(
                "expectedAssessmentScore",
                expectedAssessmentScore);

        result.put(
                "estimatedMarks",
                Math.round(estimatedMarks * 100.0) / 100.0);

        result.put(
                "estimatedImprovement",
                Math.round(
                        (estimatedMarks - currentMarks) * 100.0) / 100.0);

        result.put(
                "disclaimer",
                "This is an illustrative estimate, not an official result. "
                + "Actual academic performance may differ. "
                + "No academic records have been changed.");

        return result;
    }

    private double getNumber(
            Map<String, Object> data,
            String key) {

        Object value = data.get(key);

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        return 0;
    }

    private double getInput(
            Map<String, Object> inputs,
            String key,
            double defaultValue) {

        Object value = inputs.get(key);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        throw new IllegalArgumentException(
                key + " must be a number.");
    }

    private void validatePercentage(
            double value,
            String fieldName) {

        if (value < 0 || value > 100) {
            throw new IllegalArgumentException(
                    fieldName + " must be between 0 and 100.");
        }
    }
}
