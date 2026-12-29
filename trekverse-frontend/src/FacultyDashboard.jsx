
import React, { useEffect, useState } from "react";
import FacultyAssignmentGrading from "./FacultyAssignmentGrading";
import "./StudentFacultyDashboard.css";

function FacultyDashboard({ api, user, onLogout }) {
  const [activeFacultyPage, setActiveFacultyPage] = useState("faculty-dashboard");
  const [facultySidebarOpen, setFacultySidebarOpen] = useState(false);
  const [summary, setSummary] = useState(null);
  const [students, setStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  // Faculty attendance entry
  const [attendanceSubjects, setAttendanceSubjects] = useState([]);
  const [attendanceSelection, setAttendanceSelection] = useState("");
  const [attendanceDate, setAttendanceDate] = useState(() => {
    const today = new Date();
    return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
  });
  const [attendanceRoster, setAttendanceRoster] = useState([]);
  const [attendanceLoading, setAttendanceLoading] = useState(false);
  const [attendanceSaving, setAttendanceSaving] = useState(false);
  const [attendanceError, setAttendanceError] = useState("");
  const [attendanceMessage, setAttendanceMessage] = useState("");

  const [selectedStudent, setSelectedStudent] = useState(null);
  const [studentAnalytics, setStudentAnalytics] = useState(null);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const [detailsError, setDetailsError] = useState("");

  // Faculty recommendations for the selected student
  const [studentRecommendations, setStudentRecommendations] = useState(null);
  const [recommendationsLoading, setRecommendationsLoading] = useState(false);
  const [recommendationsError, setRecommendationsError] = useState("");

  // Faculty intervention tracking
  const [interventions, setInterventions] = useState([]);
  const [interventionsLoading, setInterventionsLoading] = useState(false);
  const [interventionError, setInterventionError] = useState("");
  const [interventionMessage, setInterventionMessage] = useState("");
  const [savingIntervention, setSavingIntervention] = useState(false);
  const [actionTaken, setActionTaken] = useState("");
  const [facultyRemarks, setFacultyRemarks] = useState("");
  const [followUpDate, setFollowUpDate] = useState("");

  // Load faculty dashboard data
  const loadDashboard = async () => {
    setError("");

    try {
      const [summaryResponse, studentsResponse] = await Promise.all([
        api.get("/api/faculty-dashboard/my-summary"),
        api.get("/api/faculty-dashboard/my-students")
      ]);

      setSummary(summaryResponse.data);

      setStudents(
        Array.isArray(studentsResponse.data)
          ? studentsResponse.data
          : []
      );
    } catch (err) {
      console.error("Faculty dashboard error:", err);

      setError(
        err.response?.data?.message ||
        "Unable to load faculty dashboard."
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  // Refresh dashboard
  const refreshDashboard = async () => {
    setRefreshing(true);
    await loadDashboard();
  };

  // Load individual student analytics
  const viewStudentDetails = async (student) => {
    setSelectedStudent(student);
    setStudentAnalytics(null);
    setDetailsError("");
    setDetailsLoading(true);
    setStudentRecommendations(null);
    setRecommendationsError("");
    setRecommendationsLoading(true);
    setInterventions([]);
    setInterventionMessage("");
    loadInterventions(student.studentId);

    const analyticsPromise = api.get(
      `/api/faculty-dashboard/my-students/${student.studentId}/analytics`
    );
    const recommendationsPromise = api.get(
      `/api/recommendations/faculty/student/${student.studentId}`
    );

    const [analyticsResult, recommendationsResult] = await Promise.allSettled([
      analyticsPromise,
      recommendationsPromise
    ]);

    if (analyticsResult.status === "fulfilled") {
      setStudentAnalytics(analyticsResult.value.data);
    } else {
      console.error("Student analytics error:", analyticsResult.reason);
      setDetailsError(
        analyticsResult.reason.response?.data?.message ||
        "Unable to load student academic details."
      );
    }

    if (recommendationsResult.status === "fulfilled") {
      setStudentRecommendations(recommendationsResult.value.data);
    } else {
      console.error("Student recommendations error:", recommendationsResult.reason);
      setRecommendationsError(
        recommendationsResult.reason.response?.data?.message ||
        "Unable to load student recommendations."
      );
    }

    setDetailsLoading(false);
    setRecommendationsLoading(false);
  };

  // Load intervention history for the selected student
  const loadInterventions = async (studentId) => {
    setInterventionsLoading(true);
    setInterventionError("");
    try {
      const response = await api.get(
        `/api/interventions/student/${studentId}`
      );
      setInterventions(Array.isArray(response.data) ? response.data : []);
    } catch (err) {
      console.error("Intervention history error:", err);
      setInterventionError(
        err.response?.data?.message ||
        "Unable to load intervention history."
      );
    } finally {
      setInterventionsLoading(false);
    }
  };

  // Create a follow-up intervention
  const createIntervention = async (event) => {
    event.preventDefault();
    if (!selectedStudent || !actionTaken.trim()) return;

    setSavingIntervention(true);
    setInterventionError("");
    setInterventionMessage("");
    try {
      await api.post(
        `/api/interventions/student/${selectedStudent.studentId}`,
        {
          actionTaken: actionTaken.trim(),
          facultyRemarks: facultyRemarks.trim() || null,
          followUpDate: followUpDate || null
        }
      );
      setActionTaken("");
      setFacultyRemarks("");
      setFollowUpDate("");
      setInterventionMessage("Intervention saved successfully.");
      await loadInterventions(selectedStudent.studentId);
    } catch (err) {
      console.error("Create intervention error:", err);
      setInterventionError(
        err.response?.data?.message || "Unable to save intervention."
      );
    } finally {
      setSavingIntervention(false);
    }
  };

  // Update follow-up status and outcome
  const updateIntervention = async (intervention, updates) => {
    setInterventionError("");
    setInterventionMessage("");
    try {
      await api.patch(`/api/interventions/${intervention.interventionId}`, updates);
      setInterventionMessage("Intervention updated successfully.");
      await loadInterventions(selectedStudent.studentId);
    } catch (err) {
      console.error("Update intervention error:", err);
      setInterventionError(
        err.response?.data?.message || "Unable to update intervention."
      );
    }
  };

  // Close student details
  const closeStudentDetails = () => {
    setSelectedStudent(null);
    setStudentAnalytics(null);
    setDetailsError("");
    setStudentRecommendations(null);
    setRecommendationsError("");
    setRecommendationsLoading(false);
    setInterventions([]);
    setInterventionError("");
    setInterventionMessage("");
  };

  // Load subject/semester combinations assigned to this faculty member
  const loadAttendanceSubjects = async () => {
    setAttendanceError("");
    try {
      const response = await api.get("/api/attendance/faculty/subjects");
      const rows = Array.isArray(response.data) ? response.data : [];
      setAttendanceSubjects(rows);
      if (rows.length && !attendanceSelection) {
        setAttendanceSelection(`${rows[0].subjectId}:${rows[0].semesterId}`);
      }
    } catch (err) {
      setAttendanceError(err.response?.data?.message || "Unable to load assigned subjects.");
    }
  };

  const loadAttendanceRoster = async () => {
    if (!attendanceSelection || !attendanceDate) {
      setAttendanceError("Select a subject and attendance date.");
      return;
    }
    const [subjectId, semesterId] = attendanceSelection.split(":");
    setAttendanceLoading(true);
    setAttendanceError("");
    setAttendanceMessage("");
    try {
      const response = await api.get("/api/attendance/faculty/roster", {
        params: { subjectId, semesterId, date: attendanceDate }
      });
      setAttendanceRoster((Array.isArray(response.data) ? response.data : []).map((student) => ({
        ...student,
        status: student.status || "PRESENT"
      })));
    } catch (err) {
      setAttendanceError(err.response?.data?.message || "Unable to load students for attendance.");
      setAttendanceRoster([]);
    } finally {
      setAttendanceLoading(false);
    }
  };

  const updateAttendanceStatus = (enrollmentId, status) => {
    setAttendanceRoster((current) => current.map((student) =>
      student.enrollmentId === enrollmentId ? { ...student, status } : student
    ));
  };

  const saveFacultyAttendance = async () => {
    if (!attendanceRoster.length) {
      setAttendanceError("Load the student list before saving attendance.");
      return;
    }
    const [subjectId, semesterId] = attendanceSelection.split(":");
    setAttendanceSaving(true);
    setAttendanceError("");
    setAttendanceMessage("");
    try {
      const response = await api.post("/api/attendance/faculty/bulk", {
        subjectId: Number(subjectId),
        semesterId: Number(semesterId),
        date: attendanceDate,
        records: attendanceRoster.map((student) => ({
          enrollmentId: student.enrollmentId,
          status: student.status
        }))
      });
      setAttendanceMessage(response.data?.message || "Attendance saved successfully.");
      await loadDashboard();
      await loadAttendanceRoster();
    } catch (err) {
      setAttendanceError(err.response?.data?.message || "Unable to save attendance.");
    } finally {
      setAttendanceSaving(false);
    }
  };

  useEffect(() => {
    loadAttendanceSubjects();
  }, []);

  // Format percentage
  const formatPercentage = (value) => {
    const number = Number(value);

    return Number.isFinite(number)
      ? `${number.toFixed(1)}%`
      : "0.0%";
  };

  // Preliminary support indicator
  const getSupportLevel = (attendance, marks) => {
    if (Number(attendance) < 75 || Number(marks) < 40) {
      return "HIGH";
    }

    if (Number(attendance) < 85 || Number(marks) < 60) {
      return "MODERATE";
    }

    return "LOW";
  };

  // Support badge
  const supportBadge = (level) => {
    const styles = {
      HIGH: {
        background: "#fee2e2",
        color: "#b91c1c"
      },
      MODERATE: {
        background: "#fef3c7",
        color: "#92400e"
      },
      LOW: {
        background: "#dcfce7",
        color: "#166534"
      }
    };

    return (
      <span
        style={{
          ...styles[level],
          padding: "6px 12px",
          borderRadius: "20px",
          fontSize: "12px",
          fontWeight: 700
        }}
      >
        {level}
      </span>
    );
  };

  // Dashboard card style
  const cardStyle = {
    background: "#ffffff",
    padding: "22px",
    borderRadius: "14px",
    boxShadow: "0 3px 14px rgba(20, 40, 80, 0.07)",
    height: "100%"
  };

  const detailCardStyle = {
    ...cardStyle,
    border: "1px solid #e7edf5"
  };

  // Loading screen
  if (loading) {
    return (
      <div
        className="d-flex justify-content-center align-items-center"
        style={{ minHeight: "70vh" }}
      >
        <div className="text-center">
          <div className="spinner-border text-primary mb-3" />
          <p>Loading Faculty Dashboard...</p>
        </div>
      </div>
    );
  }

  const facultyMenuItems = [
    ["faculty-dashboard", "⌂", "Dashboard"],
    ["faculty-students", "♟", "My Students"],
    ["faculty-grading", "▤", "Assignment Grading"],
    ["faculty-attendance", "▦", "Attendance"],
    ["faculty-details", "▣", "Student Details"]
  ];
  const facultyPageTitle = facultyMenuItems.find(([id]) => id === activeFacultyPage)?.[2] || "Dashboard";

  return (
    <div className="admin-layout">
      {facultySidebarOpen && <button className="admin-mobile-overlay" aria-label="Close menu" onClick={() => setFacultySidebarOpen(false)} />}
      <aside className={`admin-sidebar ${facultySidebarOpen ? "open" : ""}`}>
        <div className="admin-brand">
          <div className="admin-brand-icon">T</div>
          <div><h2>TREKVERSE</h2><span>FACULTY PORTAL</span></div>
        </div>
        <div className="admin-nav-label">MAIN MENU</div>
        <nav className="admin-navigation">
          {facultyMenuItems.map(([id, icon, label]) => (
            <button key={id} type="button" className={`admin-nav-item ${activeFacultyPage === id ? "active" : ""}`} onClick={() => { setActiveFacultyPage(id); setFacultySidebarOpen(false); }}>
              <span className="admin-nav-icon">{icon}</span><span>{label}</span>
              {activeFacultyPage === id && <span className="admin-active-mark" />}
            </button>
          ))}
        </nav>
        <button className="admin-logout" onClick={onLogout}><span>↪</span> Logout</button>
      </aside>
      <div className="admin-main">
        <header className="admin-topbar">
          <div style={{display:"flex", alignItems:"center", gap:14}}>
            <button className="admin-menu-toggle" onClick={() => setFacultySidebarOpen(true)} aria-label="Open menu">☰</button>
            <div><h2>{facultyPageTitle}</h2><p>Faculty Academic Portal</p></div>
          </div>
          <div className="admin-user">
            <div className="admin-avatar">{(user?.fullName || "F").charAt(0).toUpperCase()}</div>
            <div className="admin-user-info"><strong>{user?.fullName || user?.email || "Faculty"}</strong><span>Faculty</span></div>
          </div>
        </header>
        <main className="admin-content portal-page-content">
        <div style={{ minWidth: 0 }}>
        <div id="faculty-dashboard" />
        <div style={{ display: activeFacultyPage === "faculty-dashboard" ? "block" : "none" }}>
        {/* DASHBOARD TITLE */}
        <div className="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4">
          <div>
            <h3 style={{ color: "#17345f", fontWeight: 700 }}>
              My Dashboard
            </h3>

            <p className="text-secondary mb-0">
              Monitor your assigned students and academic performance.
            </p>
          </div>

          <button
            className="btn btn-outline-primary"
            onClick={refreshDashboard}
            disabled={refreshing}
          >
            {refreshing ? "Refreshing..." : "Refresh Dashboard"}
          </button>
        </div>

        {/* ERROR MESSAGE */}
        {error && (
          <div className="alert alert-danger">
            {error}
          </div>
        )}

        {/* SUMMARY CARDS */}
        {summary && (
          <>
            <div className="row g-3 mb-4">

              <div className="col-12 col-sm-6 col-xl-3">
                <div style={cardStyle}>
                  <p className="text-secondary mb-2">
                    Assigned Students
                  </p>

                  <h2 className="fw-bold" style={{ color: "#2459ad" }}>
                    {summary.totalStudents ?? 0}
                  </h2>

                  <small className="text-secondary">
                    Students under your guidance
                  </small>
                </div>
              </div>

              <div className="col-12 col-sm-6 col-xl-3">
                <div style={cardStyle}>
                  <p className="text-secondary mb-2">
                    Total Enrollments
                  </p>

                  <h2 className="fw-bold" style={{ color: "#0f766e" }}>
                    {summary.totalEnrollments ?? 0}
                  </h2>

                  <small className="text-secondary">
                    Assigned subject enrollments
                  </small>
                </div>
              </div>

              <div className="col-12 col-sm-6 col-xl-3">
                <div style={cardStyle}>
                  <p className="text-secondary mb-2">
                    Average Marks
                  </p>

                  <h2 className="fw-bold" style={{ color: "#7c3aed" }}>
                    {formatPercentage(
                      summary.classAverageMarksPercentage
                    )}
                  </h2>

                  <small className="text-secondary">
                    Class performance
                  </small>
                </div>
              </div>

              <div className="col-12 col-sm-6 col-xl-3">
                <div style={cardStyle}>
                  <p className="text-secondary mb-2">
                    Average Attendance
                  </p>

                  <h2 className="fw-bold" style={{ color: "#d97706" }}>
                    {formatPercentage(
                      summary.averageAttendancePercentage
                    )}
                  </h2>

                  <small className="text-secondary">
                    Class attendance
                  </small>
                </div>
              </div>

            </div>

            {/* SUPPORT DISTRIBUTION */}
            <div className="row g-3 mb-4">

              {["high", "moderate", "low"].map((level) => (
                <div className="col-12 col-md-4" key={level}>
                  <div style={cardStyle}>
                    <p className="text-secondary mb-2">
                      {level.charAt(0).toUpperCase() + level.slice(1)}
                      {" "}Support
                    </p>

                    <h3 className="fw-bold mb-0">
                      {summary.supportDistribution?.[level] ?? 0}
                    </h3>
                  </div>
                </div>
              ))}

            </div>
          </>
        )}

        </div>

        {/* ASSIGNED STUDENTS TABLE */}
        <section id="faculty-students" style={{ ...cardStyle, display: activeFacultyPage === "faculty-students" ? "block" : "none" }}>

          <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
            <div>
              <h5 className="fw-bold mb-1" style={{ color: "#17345f" }}>
                My Assigned Students
              </h5>

              <small className="text-secondary">
                Student-wise academic information
              </small>
            </div>

            <span className="badge bg-primary">
              {students.length} enrollment(s)
            </span>
          </div>

          {students.length === 0 ? (
            <div className="alert alert-info mb-0">
              No students are currently assigned to you.
            </div>
          ) : (
            <div className="table-responsive">

              <table className="table table-hover align-middle">

                <thead className="table-light">
                  <tr>
                    <th>Student</th>
                    <th>Roll Number</th>
                    <th>Subject</th>
                    <th>Semester</th>
                    <th>Attendance</th>
                    <th>Marks</th>
                    <th>Support</th>
                    <th>Action</th>
                  </tr>
                </thead>

                <tbody>
                  {students.map((student) => {
                    const support = getSupportLevel(
                      student.attendancePercentage,
                      student.marksPercentage
                    );

                    return (
                      <tr key={student.enrollmentId}>

                        <td>
                          <strong>{student.studentName}</strong>

                          <div className="text-secondary small">
                            Student ID: {student.studentId}
                          </div>
                        </td>

                        <td>{student.rollNumber}</td>

                        <td>
                          <strong>{student.subjectName}</strong>

                          <div className="text-secondary small">
                            {student.subjectCode}
                          </div>
                        </td>

                        <td>
                          {student.semesterNumber}

                          <div className="text-secondary small">
                            {student.academicYear}
                          </div>
                        </td>

                        <td>
                          {formatPercentage(
                            student.attendancePercentage
                          )}
                        </td>

                        <td>
                          {formatPercentage(student.marksPercentage)}
                        </td>

                        <td>
                          {supportBadge(support)}
                        </td>

                        <td>
                          <button
                            className="btn btn-sm btn-primary"
                            onClick={() => viewStudentDetails(student)}
                          >
                            View Details
                          </button>
                        </td>

                      </tr>
                    );
                  })}
                </tbody>

              </table>
            </div>
          )}

          <p className="text-secondary small mb-0 mt-2">
            Support labels in this table are preliminary indicators based
            on attendance and marks. The official support assessment is
            provided by the TREKVERSE recommendation and early-warning
            services.
          </p>

        </section>

        {/* STUDENT DETAILS SECTION */}
        {selectedStudent && (
          <section
            id="faculty-details"
            className="mt-4"
            style={{
              ...cardStyle,
              display: activeFacultyPage === "faculty-details" ? "block" : "none",
              padding: "28px",
              border: "1px solid #dbe5f1"
            }}
          >

            <div className="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4">

              <div>
                <h4 className="fw-bold mb-1" style={{ color: "#17345f" }}>
                  Student Academic Details
                </h4>

                <p className="text-secondary mb-0">
                  {selectedStudent.studentName}
                  {" · "}
                  {selectedStudent.rollNumber}
                </p>
              </div>

              <button
                className="btn btn-outline-secondary"
                onClick={closeStudentDetails}
              >
                Close Details
              </button>

            </div>

            {/* DETAILS LOADING */}
            {detailsLoading && (
              <div className="text-center py-4">
                <div className="spinner-border text-primary mb-2" />
                <p>Loading student analytics...</p>
              </div>
            )}

            {/* DETAILS ERROR */}
            {detailsError && (
              <div className="alert alert-danger">
                {detailsError}
              </div>
            )}

            {/* ANALYTICS DATA */}
            {studentAnalytics && (
              <>

                {/* ACADEMIC SUMMARY CARDS */}
                <div className="row g-3 mb-4">

                  <div className="col-12 col-md-3">
                    <div style={detailCardStyle}>
                      <p className="text-secondary mb-2">
                        Attendance
                      </p>

                      <h3 className="fw-bold text-success">
                        {formatPercentage(
                          studentAnalytics.attendancePercentage
                        )}
                      </h3>
                    </div>
                  </div>

                  <div className="col-12 col-md-3">
                    <div style={detailCardStyle}>
                      <p className="text-secondary mb-2">
                        Marks Percentage
                      </p>

                      <h3 className="fw-bold text-primary">
                        {formatPercentage(
                          studentAnalytics.marksPercentage
                        )}
                      </h3>
                    </div>
                  </div>

                  <div className="col-12 col-md-3">
                    <div style={detailCardStyle}>
                      <p className="text-secondary mb-2">
                        Present Days
                      </p>

                      <h3 className="fw-bold text-success">
                        {studentAnalytics.presentDays ?? 0}
                      </h3>
                    </div>
                  </div>

                  <div className="col-12 col-md-3">
                    <div style={detailCardStyle}>
                      <p className="text-secondary mb-2">
                        Absent Days
                      </p>

                      <h3 className="fw-bold text-danger">
                        {studentAnalytics.absentDays ?? 0}
                      </h3>
                    </div>
                  </div>

                </div>

                {/* ADDITIONAL ACADEMIC INFORMATION */}
                <div className="row g-3 mb-4">

                  <div className="col-12 col-md-4">
                    <div style={detailCardStyle}>
                      <p className="text-secondary mb-1">
                        Total Subjects
                      </p>

                      <h4 className="fw-bold">
                        {studentAnalytics.totalSubjects ?? 0}
                      </h4>
                    </div>
                  </div>

                  <div className="col-12 col-md-4">
                    <div style={detailCardStyle}>
                      <p className="text-secondary mb-1">
                        Leave Days
                      </p>

                      <h4 className="fw-bold">
                        {studentAnalytics.leaveDays ?? 0}
                      </h4>
                    </div>
                  </div>

                  <div className="col-12 col-md-4">
                    <div style={detailCardStyle}>
                      <p className="text-secondary mb-1">
                        Marks Obtained
                      </p>

                      <h4 className="fw-bold">
                        {Number(
                          studentAnalytics.totalMarksObtained ?? 0
                        ).toFixed(1)}
                        {" / "}
                        {Number(
                          studentAnalytics.totalMaximumMarks ?? 0
                        ).toFixed(1)}
                      </h4>
                    </div>
                  </div>

                </div>

                {/* SUBJECT-WISE PERFORMANCE TABLE */}
                <h5 className="fw-bold mb-3" style={{ color: "#17345f" }}>
                  Subject-wise Performance
                </h5>

                {studentAnalytics.subjectPerformance?.length > 0 ? (
                  <div className="table-responsive">

                    <table className="table table-bordered align-middle">

                      <thead className="table-light">
                        <tr>
                          <th>Subject</th>
                          <th>Attendance</th>
                          <th>Present</th>
                          <th>Absent</th>
                          <th>Leave</th>
                          <th>Marks</th>
                          <th>Percentage</th>
                        </tr>
                      </thead>

                      <tbody>
                        {studentAnalytics.subjectPerformance.map(
                          (subject) => (
                            <tr key={subject.subjectId}>

                              <td>
                                <strong>{subject.subjectName}</strong>
                              </td>

                              <td>
                                {formatPercentage(
                                  subject.attendancePercentage
                                )}
                              </td>

                              <td>{subject.presentDays ?? 0}</td>

                              <td>{subject.absentDays ?? 0}</td>

                              <td>{subject.leaveDays ?? 0}</td>

                              <td>
                                {Number(
                                  subject.marksObtained ?? 0
                                ).toFixed(1)}
                                {" / "}
                                {Number(
                                  subject.maximumMarks ?? 0
                                ).toFixed(1)}
                              </td>

                              <td>
                                <strong>
                                  {formatPercentage(
                                    subject.marksPercentage
                                  )}
                                </strong>
                              </td>

                            </tr>
                          )
                        )}
                      </tbody>

                    </table>
                  </div>
                ) : (
                  <div className="alert alert-info">
                    No subject performance records are available.
                  </div>
                )}

                {/* SUBJECT PERFORMANCE CHART */}
                <div className="mt-4">

                  <h5
                    className="fw-bold mb-3"
                    style={{ color: "#17345f" }}
                  >
                    Subject Performance Comparison
                  </h5>

                  {studentAnalytics.subjectPerformance?.length > 0 ? (
                    <div style={detailCardStyle}>

                      {studentAnalytics.subjectPerformance.map(
                        (subject) => {
                          const marks = Math.max(
                            0,
                            Math.min(
                              100,
                              Number(subject.marksPercentage) || 0
                            )
                          );

                          return (
                            <div
                              className="mb-4"
                              key={subject.subjectId}
                            >

                              <div className="d-flex justify-content-between mb-2">

                                <strong>
                                  {subject.subjectName}
                                </strong>

                                <strong>
                                  {marks.toFixed(1)}%
                                </strong>

                              </div>

                              <div
                                className="progress"
                                style={{
                                  height: "14px",
                                  borderRadius: "10px"
                                }}
                              >
                                <div
                                  className={`progress-bar ${
                                    marks >= 75
                                      ? "bg-success"
                                      : marks >= 40
                                      ? "bg-warning"
                                      : "bg-danger"
                                  }`}
                                  role="progressbar"
                                  style={{
                                    width: `${marks}%`
                                  }}
                                  aria-valuenow={marks}
                                  aria-valuemin="0"
                                  aria-valuemax="100"
                                />
                              </div>

                              <small className="text-secondary">
                                Attendance:{" "}
                                {formatPercentage(
                                  subject.attendancePercentage
                                )}
                              </small>

                            </div>
                          );
                        }
                      )}

                    </div>
                  ) : (
                    <div className="alert alert-info">
                      Subject performance data is not available.
                    </div>
                  )}

                </div>

              </>
            )}

            {/* FACULTY ACADEMIC RECOMMENDATIONS */}
            <div className="mt-4 pt-4" style={{ borderTop: "1px solid #e7edf5" }}>
              <h5 className="fw-bold mb-1" style={{ color: "#17345f" }}>
                Academic Recommendations
              </h5>
              <p className="text-secondary small mb-3">
                Recommendations generated from this student's academic performance and configured support thresholds.
              </p>

              {recommendationsLoading && (
                <div className="text-center py-3">
                  <div className="spinner-border spinner-border-sm text-primary me-2" />
                  Loading academic recommendations...
                </div>
              )}

              {recommendationsError && (
                <div className="alert alert-warning">{recommendationsError}</div>
              )}

              {studentRecommendations && !recommendationsLoading && (
                <div style={detailCardStyle}>
                  <div className="row g-3 mb-3">
                    <div className="col-12 col-md-6">
                      <div className="p-3 rounded" style={{ background: "#f0f7ff" }}>
                        <small className="text-secondary d-block">Overall Attendance</small>
                        <h4 className="fw-bold mb-0 text-primary">
                          {formatPercentage(studentRecommendations.overallAttendance)}
                        </h4>
                        <small className="text-secondary">
                          Threshold: {formatPercentage(studentRecommendations.attendanceThreshold)}
                        </small>
                      </div>
                    </div>
                    <div className="col-12 col-md-6">
                      <div className="p-3 rounded" style={{ background: "#f5f3ff" }}>
                        <small className="text-secondary d-block">Overall Marks</small>
                        <h4 className="fw-bold mb-0" style={{ color: "#6d28d9" }}>
                          {formatPercentage(studentRecommendations.overallMarks)}
                        </h4>
                        <small className="text-secondary">
                          Threshold: {formatPercentage(studentRecommendations.marksThreshold)}
                        </small>
                      </div>
                    </div>
                  </div>

                  <h6 className="fw-bold mb-2">Suggested Actions</h6>
                  {Array.isArray(studentRecommendations.recommendations) &&
                  studentRecommendations.recommendations.length > 0 ? (
                    <ul className="mb-0">
                      {studentRecommendations.recommendations.map((recommendation, index) => (
                        <li key={`${index}-${recommendation}`} className="mb-2">
                          {recommendation}
                        </li>
                      ))}
                    </ul>
                  ) : (
                    <p className="text-secondary mb-0">
                      No recommendations are available for this student.
                    </p>
                  )}
                </div>
              )}
            </div>

            {/* FACULTY INTERVENTION TRACKING */}
            <div className="mt-4 pt-4" style={{ borderTop: "1px solid #e7edf5" }}>
              <h5 className="fw-bold mb-1" style={{ color: "#17345f" }}>
                Faculty Intervention Tracking
              </h5>
              <p className="text-secondary small mb-3">
                Record support actions, faculty remarks, follow-up dates and outcomes.
              </p>

              {interventionError && (
                <div className="alert alert-danger">{interventionError}</div>
              )}
              {interventionMessage && (
                <div className="alert alert-success">{interventionMessage}</div>
              )}

              <form onSubmit={createIntervention} style={detailCardStyle}>
                <h6 className="fw-bold mb-3">Add New Intervention</h6>
                <div className="mb-3">
                  <label className="form-label fw-semibold">Action Taken *</label>
                  <textarea
                    className="form-control"
                    rows="3"
                    value={actionTaken}
                    onChange={(event) => setActionTaken(event.target.value)}
                    placeholder="Describe the academic support or action provided..."
                    maxLength={1000}
                    required
                  />
                </div>
                <div className="mb-3">
                  <label className="form-label fw-semibold">Faculty Remarks</label>
                  <textarea
                    className="form-control"
                    rows="2"
                    value={facultyRemarks}
                    onChange={(event) => setFacultyRemarks(event.target.value)}
                    placeholder="Add observations or guidance..."
                    maxLength={2000}
                  />
                </div>
                <div className="mb-3" style={{ maxWidth: "260px" }}>
                  <label className="form-label fw-semibold">Follow-up Date</label>
                  <input
                    type="date"
                    className="form-control"
                    value={followUpDate}
                    onChange={(event) => setFollowUpDate(event.target.value)}
                  />
                </div>
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={savingIntervention || !actionTaken.trim()}
                >
                  {savingIntervention ? "Saving..." : "Save Intervention"}
                </button>
              </form>

              <div className="mt-4">
                <h6 className="fw-bold mb-3">Intervention History</h6>
                {interventionsLoading ? (
                  <div className="text-center py-3">
                    <div className="spinner-border spinner-border-sm text-primary me-2" />
                    Loading intervention history...
                  </div>
                ) : interventions.length === 0 ? (
                  <div className="alert alert-info mb-0">
                    No interventions have been recorded for this student.
                  </div>
                ) : (
                  <div className="table-responsive">
                    <table className="table table-bordered table-hover align-middle">
                      <thead className="table-light">
                        <tr>
                          <th>Action Taken</th>
                          <th>Faculty Remarks</th>
                          <th>Follow-up Date</th>
                          <th>Status</th>
                          <th>Outcome</th>
                          <th>Update</th>
                        </tr>
                      </thead>
                      <tbody>
                        {interventions.map((intervention) => (
                          <tr key={intervention.interventionId}>
                            <td style={{ minWidth: "190px", whiteSpace: "pre-wrap" }}>
                              {intervention.actionTaken}
                            </td>
                            <td style={{ minWidth: "170px", whiteSpace: "pre-wrap" }}>
                              {intervention.facultyRemarks || "—"}
                            </td>
                            <td>{intervention.followUpDate || "—"}</td>
                            <td style={{ minWidth: "145px" }}>
                              <select
                                className="form-select form-select-sm"
                                value={intervention.followUpStatus || "PENDING"}
                                onChange={(event) => updateIntervention(intervention, {
                                  followUpStatus: event.target.value
                                })}
                              >
                                <option value="PENDING">Pending</option>
                                <option value="IN_PROGRESS">In Progress</option>
                                <option value="COMPLETED">Completed</option>
                              </select>
                            </td>
                            <td style={{ minWidth: "180px" }}>
                              {intervention.outcome || "—"}
                            </td>
                            <td style={{ minWidth: "210px" }}>
                              <InterventionOutcomeEditor
                                intervention={intervention}
                                onSave={(updates) => updateIntervention(intervention, updates)}
                              />
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>

          </section>
        )}

        {/* FACULTY ATTENDANCE MANAGEMENT */}
        <section className="admin-panel" style={{ display: activeFacultyPage === "faculty-attendance" ? "block" : "none" }}>
          <div className="admin-panel-heading">
            <div>
              <h3>Attendance Management</h3>
              <p>Select your assigned subject, choose a date and record each student's attendance.</p>
            </div>
          </div>

          {attendanceError && <div className="admin-error" role="alert">{attendanceError}</div>}
          {attendanceMessage && <p className="admin-message" role="status">{attendanceMessage}</p>}

          <div className="admin-form" style={{ maxWidth: "900px" }}>
            <label htmlFor="faculty-attendance-subject">Assigned Subject & Semester</label>
            <select id="faculty-attendance-subject" value={attendanceSelection} onChange={(event) => { setAttendanceSelection(event.target.value); setAttendanceRoster([]); }}>
              <option value="">Select subject</option>
              {attendanceSubjects.map((item) => (
                <option key={`${item.subjectId}:${item.semesterId}`} value={`${item.subjectId}:${item.semesterId}`}>
                  {item.subjectName} — Semester {item.semesterNumber} ({item.academicYear})
                </option>
              ))}
            </select>
            <label htmlFor="faculty-attendance-date">Attendance Date</label>
            <input id="faculty-attendance-date" type="date" max={new Date().toISOString().slice(0, 10)} value={attendanceDate} onChange={(event) => setAttendanceDate(event.target.value)} />
            <button type="button" className="admin-primary-button" onClick={loadAttendanceRoster} disabled={attendanceLoading || !attendanceSelection}>
              {attendanceLoading ? "Loading Students..." : "Load Students"}
            </button>
          </div>

          {attendanceSubjects.length === 0 && <div className="admin-note mt-3">No subjects are currently assigned to your faculty account. Ask the administrator to assign a subject and students first.</div>}

          {attendanceRoster.length > 0 && (
            <>
              <div className="d-flex flex-wrap gap-3 align-items-center mt-4 mb-3">
                <span className="badge bg-success">Present: {attendanceRoster.filter((student) => student.status === "PRESENT").length}</span>
                <span className="badge bg-danger">Absent: {attendanceRoster.filter((student) => student.status === "ABSENT").length}</span>
                <span className="badge bg-warning text-dark">Leave: {attendanceRoster.filter((student) => student.status === "LEAVE").length}</span>
              </div>
              <div className="admin-table-wrap">
                <table className="admin-table">
                  <thead><tr><th>Roll Number</th><th>Student Name</th><th>Attendance Status</th></tr></thead>
                  <tbody>
                    {attendanceRoster.map((student) => (
                      <tr key={student.enrollmentId}>
                        <td>{student.rollNumber}</td>
                        <td>{student.studentName}</td>
                        <td>
                          <select aria-label={`Attendance status for ${student.studentName}`} value={student.status} onChange={(event) => updateAttendanceStatus(student.enrollmentId, event.target.value)} style={{ minWidth: "145px", padding: "8px", border: "1px solid #dce4ee", borderRadius: "7px" }}>
                            <option value="PRESENT">Present</option>
                            <option value="ABSENT">Absent</option>
                            <option value="LEAVE">Leave</option>
                          </select>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <button type="button" className="admin-primary-button" onClick={saveFacultyAttendance} disabled={attendanceSaving}>
                {attendanceSaving ? "Saving Attendance..." : "Save Attendance"}
              </button>
              <p className="text-secondary small mt-2 mb-0">You can reopen the same date to correct a record. Saving updates the existing entry instead of creating a duplicate.</p>
            </>
          )}
          {!attendanceLoading && attendanceRoster.length === 0 && attendanceSelection && attendanceMessage === "" && (
            <p className="admin-empty mt-3">Choose a subject and date, then select Load Students.</p>
          )}
        </section>

        {/* ASSIGNMENT GRADING */}
        <section id="faculty-grading" className="mt-4" style={{ display: activeFacultyPage === "faculty-grading" ? "block" : "none" }}><FacultyAssignmentGrading api={api} /></section>

        {/* THRESHOLD INFORMATION */}
        {summary?.thresholdNote && (
          <p className="text-secondary small mt-3">
            Note: {summary.thresholdNote}
          </p>
        )}

        </div>
        </main>
      </div>
    </div>
  );
}

function InterventionOutcomeEditor({ intervention, onSave }) {
  const [outcome, setOutcome] = useState(intervention.outcome || "");
  const [remarks, setRemarks] = useState(intervention.facultyRemarks || "");
  const [date, setDate] = useState(intervention.followUpDate || "");

  useEffect(() => {
    setOutcome(intervention.outcome || "");
    setRemarks(intervention.facultyRemarks || "");
    setDate(intervention.followUpDate || "");
  }, [intervention]);

  return (
    <div>
      <textarea
        className="form-control form-control-sm mb-2"
        rows="2"
        value={outcome}
        onChange={(event) => setOutcome(event.target.value)}
        placeholder="Record outcome..."
        maxLength={2000}
      />
      <textarea
        className="form-control form-control-sm mb-2"
        rows="2"
        value={remarks}
        onChange={(event) => setRemarks(event.target.value)}
        placeholder="Update remarks..."
        maxLength={2000}
      />
      <input
        type="date"
        className="form-control form-control-sm mb-2"
        value={date}
        onChange={(event) => setDate(event.target.value)}
      />
      <button
        type="button"
        className="btn btn-sm btn-outline-primary"
        onClick={() => onSave({
          outcome,
          facultyRemarks: remarks,
          followUpDate: date || null
        })}
      >
        Save Update
      </button>
    </div>
  );
}

export default FacultyDashboard;
