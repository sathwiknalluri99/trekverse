
package com.trekverse.dto;

import java.math.BigDecimal;
import java.util.List;

public class AcademicHistoryDTO {

    private Long studentId;
    private String rollNumber;
    private String studentName;
    private Integer currentSemester;
    private String currentAcademicYear;
    private BigDecimal currentSemesterSgpa;
    private List<RegisteredSubject> registeredSubjects;
    private BigDecimal overallCgpa;
    private BigDecimal previousCgpa;
    private Integer previousBacklogs;
    private Integer totalSemesters;
    private Integer activeBacklogs;
    private List<SemesterResult> semesters;

    public AcademicHistoryDTO() {}

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public Integer getCurrentSemester() { return currentSemester; }
    public void setCurrentSemester(Integer currentSemester) { this.currentSemester = currentSemester; }

    public String getCurrentAcademicYear() { return currentAcademicYear; }
    public void setCurrentAcademicYear(String currentAcademicYear) { this.currentAcademicYear = currentAcademicYear; }

    public BigDecimal getCurrentSemesterSgpa() { return currentSemesterSgpa; }
    public void setCurrentSemesterSgpa(BigDecimal currentSemesterSgpa) {
        this.currentSemesterSgpa = currentSemesterSgpa;
    }

    public List<RegisteredSubject> getRegisteredSubjects() { return registeredSubjects; }
    public void setRegisteredSubjects(List<RegisteredSubject> registeredSubjects) {
        this.registeredSubjects = registeredSubjects;
    }

    public BigDecimal getOverallCgpa() { return overallCgpa; }
    public void setOverallCgpa(BigDecimal overallCgpa) { this.overallCgpa = overallCgpa; }

    public BigDecimal getPreviousCgpa() { return previousCgpa; }
    public void setPreviousCgpa(BigDecimal previousCgpa) { this.previousCgpa = previousCgpa; }

    public Integer getPreviousBacklogs() { return previousBacklogs; }
    public void setPreviousBacklogs(Integer previousBacklogs) { this.previousBacklogs = previousBacklogs; }

    public Integer getTotalSemesters() { return totalSemesters; }
    public void setTotalSemesters(Integer totalSemesters) { this.totalSemesters = totalSemesters; }

    public Integer getActiveBacklogs() { return activeBacklogs; }
    public void setActiveBacklogs(Integer activeBacklogs) { this.activeBacklogs = activeBacklogs; }

    public List<SemesterResult> getSemesters() { return semesters; }
    public void setSemesters(List<SemesterResult> semesters) { this.semesters = semesters; }

    public static class RegisteredSubject {
        private Long subjectId;
        private String subjectCode;
        private String subjectName;
        private BigDecimal credits;

        public Long getSubjectId() { return subjectId; }
        public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

        public String getSubjectCode() { return subjectCode; }
        public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }

        public String getSubjectName() { return subjectName; }
        public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

        public BigDecimal getCredits() { return credits; }
        public void setCredits(BigDecimal credits) { this.credits = credits; }
    }

    public static class SemesterResult {
        private Long semesterId;
        private Integer semesterNumber;
        private String academicYear;
        private BigDecimal sgpa;
        private Integer totalSubjects;
        private Integer backlogCount;
        private List<SubjectResult> subjects;

        public Long getSemesterId() { return semesterId; }
        public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

        public Integer getSemesterNumber() { return semesterNumber; }
        public void setSemesterNumber(Integer semesterNumber) { this.semesterNumber = semesterNumber; }

        public String getAcademicYear() { return academicYear; }
        public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

        public BigDecimal getSgpa() { return sgpa; }
        public void setSgpa(BigDecimal sgpa) { this.sgpa = sgpa; }

        public Integer getTotalSubjects() { return totalSubjects; }
        public void setTotalSubjects(Integer totalSubjects) { this.totalSubjects = totalSubjects; }

        public Integer getBacklogCount() { return backlogCount; }
        public void setBacklogCount(Integer backlogCount) { this.backlogCount = backlogCount; }

        public List<SubjectResult> getSubjects() { return subjects; }
        public void setSubjects(List<SubjectResult> subjects) { this.subjects = subjects; }
    }

    public static class SubjectResult {
        private Long subjectId;
        private String subjectCode;
        private String subjectName;
        private BigDecimal credits;
        private String gradeLetter;
        private BigDecimal gradePoint;
        private boolean backlog;

        public Long getSubjectId() { return subjectId; }
        public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

        public String getSubjectCode() { return subjectCode; }
        public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }

        public String getSubjectName() { return subjectName; }
        public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

        public BigDecimal getCredits() { return credits; }
        public void setCredits(BigDecimal credits) { this.credits = credits; }

        public String getGradeLetter() { return gradeLetter; }
        public void setGradeLetter(String gradeLetter) { this.gradeLetter = gradeLetter; }

        public BigDecimal getGradePoint() { return gradePoint; }
        public void setGradePoint(BigDecimal gradePoint) { this.gradePoint = gradePoint; }

        public boolean isBacklog() { return backlog; }
        public void setBacklog(boolean backlog) { this.backlog = backlog; }
    }
}
