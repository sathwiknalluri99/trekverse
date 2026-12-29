
import React, { useEffect, useState } from "react";
import axios from "axios";
import AdminDashboard from "./AdminDashboard";
import FacultyDashboard from "./FacultyDashboard";
import AcademicHistory from "./AcademicHistory";
import StudentAttendance from "./StudentAttendance";
import StudentAssignments from "./StudentAssignments";
import "./StudentFacultyDashboard.css";

const api = axios.create({
  baseURL: "http://localhost:8080",
  withCredentials: true
});

function App() {
  const [user, setUser] = useState(null);
  const [activeStudentPage, setActiveStudentPage] = useState("student-dashboard");
  const [studentSidebarOpen, setStudentSidebarOpen] = useState(false);
  const [checkingSession, setCheckingSession] = useState(true);

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [selectedRole, setSelectedRole] = useState("STUDENT");

  const [analytics, setAnalytics] = useState(null);
  const [academicRecord, setAcademicRecord] = useState(null);
  const [warning, setWarning] = useState(null);
  const [recommendations, setRecommendations] = useState([]);
  const [studyTasks, setStudyTasks] = useState([]);

  const [loading, setLoading] = useState(false);
  const [dashboardRefreshing, setDashboardRefreshing] = useState(false);
  const [tasksRefreshing, setTasksRefreshing] = useState(false);
  const [creatingTask, setCreatingTask] = useState(false);
  const [downloadingPDF, setDownloadingPDF] = useState(false);

  const [error, setError] = useState("");
  const [dashboardError, setDashboardError] = useState("");
  const [taskMessage, setTaskMessage] = useState("");
  const [pdfMessage, setPdfMessage] = useState("");
  const [studentAssignments, setStudentAssignments] = useState([]);
  const [assignmentSummary, setAssignmentSummary] = useState(null);
  const [assignmentLoading, setAssignmentLoading] = useState(false);
  const [assignmentMessage, setAssignmentMessage] = useState("");
  const [submittingAssignmentId, setSubmittingAssignmentId] = useState(null);
  const [whatIfInputs, setWhatIfInputs] = useState({ attendancePercentage: "", studyHoursPerWeek: "", assignmentCompletionPercentage: "", assessmentScore: "" });
  const [whatIfResult, setWhatIfResult] = useState(null);
  const [whatIfLoading, setWhatIfLoading] = useState(false);
  const [whatIfError, setWhatIfError] = useState("");

  const [newTask, setNewTask] = useState({
    goalTitle: "",
    description: "",
    plannedDate: "",
    plannedHours: ""
  });

  // RESTORE SESSION
  useEffect(() => {
    const restoreSession = async () => {
      try {
        const response = await api.get("/api/auth/me");
        setUser(response.data);
      } catch (err) {
        setUser(null);
      } finally {
        setCheckingSession(false);
      }
    };

    restoreSession();
  }, []);

  // LOGIN
  const handleLogin = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      const response = await api.post("/api/auth/login", {
        email,
        password
      });

      const loggedInUser = response.data;

      if (loggedInUser.role !== selectedRole) {
        await api.post("/api/auth/logout");
        setError("Please select the correct account role.");
        return;
      }

      setUser(loggedInUser);

    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Login failed. Check your email and password."
      );
    } finally {
      setLoading(false);
    }
  };

  // LOAD DASHBOARD
  const loadDashboard = async () => {
    if (!user || user.role !== "STUDENT") return;

    if (!user.studentId) {
      setDashboardError("Student profile ID is missing. Please log out and log in again.");
      return;
    }

    setDashboardError("");

    try {
      const [
        analyticsResponse,
        warningResponse,
        recommendationResponse,
        academicRecordResponse
      ] = await Promise.all([
        api.get("/api/analytics/me"),
        api.get(`/api/early-warning/student/${user.studentId}`),
        api.get(`/api/recommendations/student/${user.studentId}`),
        api.get("/api/academic-history/my-history")
      ]);

      setAnalytics(analyticsResponse.data);
      setAcademicRecord(academicRecordResponse.data);
      setWarning(warningResponse.data);

      const recommendationData = recommendationResponse.data;
      setRecommendations(
        recommendationData.recommendations || []
      );

    } catch (err) {
      console.error("Dashboard loading error:", err);
      setDashboardError(
        "Unable to load dashboard information. Please check your backend APIs."
      );
    }
  };

  // REFRESH DASHBOARD
  const refreshDashboard = async () => {
    if (dashboardRefreshing) return;

    setDashboardRefreshing(true);

    try {
      await loadDashboard();
    } finally {
      setDashboardRefreshing(false);
    }
  };

  // LOAD STUDY TASKS
  const loadStudyTasks = async () => {
    if (!user || user.role !== "STUDENT") return;

    setTaskMessage("");

    try {
      const response = await api.get(
        "/api/study-plans/my-plans"
      );

      setStudyTasks(response.data);

    } catch (err) {
      console.error("Study tasks loading error:", err);
      setTaskMessage("Unable to load study tasks.");
    }
  };

  // Assignment data is loaded by the StudentAssignments component.
  const loadStudentAssignments = async () => {};
  const submitStudentAssignment = async () => {};

  const runWhatIfSimulation = async (event) => {
    event.preventDefault();
    setWhatIfError("");
    setWhatIfResult(null);
    const payload = {};
    Object.entries(whatIfInputs).forEach(([key, value]) => {
      if (value !== "") payload[key] = Number(value);
    });
    if (Object.values(payload).some((value) => !Number.isFinite(value))) {
      setWhatIfError("Enter valid numeric scenario values.");
      return;
    }
    setWhatIfLoading(true);
    try {
      const response = await api.post(`/api/simulator/student/${user.studentId}`, payload);
      setWhatIfResult(response.data || null);
    } catch (err) {
      setWhatIfError(err.response?.data?.message || "Unable to calculate the What-If scenario.");
    } finally {
      setWhatIfLoading(false);
    }
  };

  // REFRESH TASKS
  const refreshTasks = async () => {
    if (tasksRefreshing) return;

    setTasksRefreshing(true);

    try {
      await loadStudyTasks();
    } finally {
      setTasksRefreshing(false);
    }
  };

  // CREATE STUDY TASK
  const createStudyTask = async (e) => {
    e.preventDefault();

    if (!user) return;

    setCreatingTask(true);
    setTaskMessage("");

    try {
      const taskData = {
        studentId: user.studentId,
        goalTitle: newTask.goalTitle,
        description: newTask.description,
        plannedDate: newTask.plannedDate,
        plannedHours: Number(newTask.plannedHours),
        status: "PENDING"
      };

      await api.post("/api/study-plans/my-plans", taskData);

      setTaskMessage("Study task created successfully!");

      setNewTask({
        goalTitle: "",
        description: "",
        plannedDate: "",
        plannedHours: ""
      });

      await loadStudyTasks();

    } catch (err) {
      console.error("Create task error:", err);
      setTaskMessage(
        err.response?.data?.message ||
        "Unable to create study task."
      );
    } finally {
      setCreatingTask(false);
    }
  };

  // DOWNLOAD PDF REPORT
  const downloadPDFReport = async () => {
    if (!user) return;

    setDownloadingPDF(true);
    setPdfMessage("");

    try {
      const response = await api.get(
        `/api/reports/student/${user.studentId}/pdf`,
        {
          responseType: "blob"
        }
      );

      const pdfBlob = new Blob(
        [response.data],
        { type: "application/pdf" }
      );

      const downloadUrl = window.URL.createObjectURL(pdfBlob);
      const link = document.createElement("a");

      link.href = downloadUrl;
      link.download = `TREKVERSE_Student_Report_${user.studentId}.pdf`;

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(downloadUrl);

      setPdfMessage("Your academic report was downloaded successfully.");

    } catch (err) {
      console.error("PDF download error:", err);

      setPdfMessage(
        "Unable to download PDF report. Please check your login and backend."
      );
    } finally {
      setDownloadingPDF(false);
    }
  };

  // LOAD DATA AFTER LOGIN OR SESSION RESTORATION
  useEffect(() => {
    if (user && user.role === "STUDENT") {
      loadDashboard();
      loadStudyTasks();
      loadStudentAssignments();
    }
  }, [user]);

  // UPDATE TASK STATUS
  const updateTaskStatus = async (taskId, status) => {
    setTaskMessage("");

    try {
      await api.patch(
        `/api/study-plans/my-plans/${taskId}/status`,
        null,
        { params: { status } }
      );

      setTaskMessage("Task status updated successfully.");
      await loadStudyTasks();

    } catch (err) {
      console.error("Status update error:", err);
      setTaskMessage("Unable to update task status.");
    }
  };

  // DELETE TASK
  const deleteTask = async (taskId) => {
    if (!window.confirm("Are you sure you want to delete this task?")) {
      return;
    }

    try {
      await api.delete(`/api/study-plans/my-plans/${taskId}`);

      setTaskMessage("Task deleted successfully.");
      await loadStudyTasks();

    } catch (err) {
      console.error("Delete task error:", err);
      setTaskMessage("Unable to delete task.");
    }
  };

  // LOGOUT
  const handleLogout = async () => {
    try {
      await api.post("/api/auth/logout");
    } catch (err) {
      console.error("Logout error:", err);
    }

    setUser(null);
    setAnalytics(null);
    setWarning(null);
    setRecommendations([]);
    setStudyTasks([]);
    setStudentAssignments([]);
    setAssignmentSummary(null);
    setWhatIfResult(null);
    setEmail("");
    setPassword("");
    setError("");
    setDashboardError("");
    setTaskMessage("");
    setPdfMessage("");
  };

  const cardStyle = {
    background: "white",
    padding: "22px",
    borderRadius: "14px",
    boxShadow: "0 3px 12px rgba(0,0,0,0.06)"
  };

  const numberStyle = {
    fontSize: "29px",
    fontWeight: "bold",
    color: "#234f9b",
    marginTop: "10px"
  };

  const sectionStyle = {
    ...cardStyle,
    marginTop: "25px"
  };

  if (checkingSession) {
    return (
      <div className="text-center mt-5">
        <h4>Restoring your TREKVERSE session...</h4>
      </div>
    );
  }

  // LOGIN SCREEN
  if (!user) {
    return (
      <div style={{
        minHeight: "100vh",
        background: "linear-gradient(135deg,#10264c,#244b80)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        padding: "20px"
      }}>
        <form
          onSubmit={handleLogin}
          style={{
            background: "white",
            padding: "38px",
            borderRadius: "18px",
            width: "100%",
            maxWidth: "420px"
          }}
        >
          <h1 className="text-center" style={{ color: "#17345f" }}>
            TREKVERSE
          </h1>

          <p className="text-center text-muted mb-4">
            Academic Performance Monitoring System
          </p>

          <label>Email Address</label>
          <input
            type="email"
            className="form-control mb-3"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />

          <label>Password</label>
          <input
            type="password"
            className="form-control mb-3"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />

          <label>Login As</label>
          <select
            className="form-select mb-3"
            value={selectedRole}
            onChange={(e) => setSelectedRole(e.target.value)}
          >
            <option value="STUDENT">Student</option>
            <option value="FACULTY">Faculty</option>
            <option value="ADMIN">Administrator</option>
          </select>

          {error && (
            <div className="alert alert-danger">{error}</div>
          )}

          <button
            type="submit"
            className="btn btn-primary w-100"
            disabled={loading}
          >
            {loading ? "Please wait..." : "Login"}
          </button>
        </form>
      </div>
    );
  }

  // ADMIN DASHBOARD
  if (user.role === "ADMIN") {
    return (
      <AdminDashboard
        api={api}
        user={user}
        onLogout={handleLogout}
      />
    );
  }

  // FACULTY DASHBOARD
if (user.role === "FACULTY") {
  return (
    <FacultyDashboard
      api={api}
      user={user}
      onLogout={handleLogout}
    />
  );
}

  // STUDENT DASHBOARD
  const studentMenuItems = [
    ["student-dashboard", "⌂", "Dashboard"],
    ["student-performance", "▥", "Academic Performance"],
    ["student-attendance", "◷", "Attendance"],
    ["student-history", "▤", "Academic History"],
    ["student-warning", "♧", "Early Warning & Support"],
    ["student-recommendations", "★", "Recommendations"],
    ["student-assignments", "▣", "Assignments"],
    ["student-simulator", "⇄", "What-If Simulator"],
    ["student-planner", "▦", "Study Planner"]
  ];
  const studentPageTitle = studentMenuItems.find(([id]) => id === activeStudentPage)?.[2] || "Dashboard";

  return (
    <div className="admin-layout">
      {studentSidebarOpen && <button className="admin-mobile-overlay" aria-label="Close menu" onClick={() => setStudentSidebarOpen(false)} />}
      <aside className={`admin-sidebar ${studentSidebarOpen ? "open" : ""}`}>
        <div className="admin-brand">
          <div className="admin-brand-icon">T</div>
          <div><h2>TREKVERSE</h2><span>STUDENT PORTAL</span></div>
        </div>
        <div className="admin-nav-label">MAIN MENU</div>
        <nav className="admin-navigation">
          {studentMenuItems.map(([id, icon, label]) => (
            <button key={id} type="button" className={`admin-nav-item ${activeStudentPage === id ? "active" : ""}`} onClick={() => { setActiveStudentPage(id); setStudentSidebarOpen(false); }}>
              <span className="admin-nav-icon">{icon}</span><span>{label}</span>
              {activeStudentPage === id && <span className="admin-active-mark" />}
            </button>
          ))}
        </nav>
        <button className="admin-logout" onClick={handleLogout}><span>↪</span> Logout</button>
      </aside>
      <div className="admin-main">
        <header className="admin-topbar">
          <div style={{display:"flex", alignItems:"center", gap:14}}>
            <button className="admin-menu-toggle" onClick={() => setStudentSidebarOpen(true)} aria-label="Open menu">☰</button>
            <div><h2>{studentPageTitle}</h2><p>Student Academic Portal</p></div>
          </div>
          <div className="admin-user">
            <div className="admin-avatar">{(user?.fullName || "S").charAt(0).toUpperCase()}</div>
            <div className="admin-user-info"><strong>{user?.fullName || "Student"}</strong><span>Student</span></div>
          </div>
        </header>
        <main className="admin-content portal-page-content">
        <div style={{ minWidth: 0 }}>
        <div id="student-dashboard" />
        <div style={{ display: activeStudentPage === "student-dashboard" ? "block" : "none" }}>
        <h3 style={{ color: "#17345f" }}>My Dashboard</h3>
        <p className="text-secondary">
          Your academic performance overview
        </p>

        {dashboardError && <div className="alert alert-warning">{dashboardError}</div>}

        {/* ANALYTICS CARDS */}
        <div style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit,minmax(210px,1fr))",
          gap: "20px",
          marginTop: "15px"
        }}>
          <div style={cardStyle}>
            Attendance Percentage
            <div style={numberStyle}>
              {analytics
                ? `${Number(analytics.attendancePercentage || 0).toFixed(1)}%`
                : "--"}
            </div>
          </div>

          <div style={cardStyle}>
            Average Marks
            <div style={numberStyle}>
              {analytics
                ? `${Number(analytics.marksPercentage || 0).toFixed(1)}%`
                : "--"}
            </div>
          </div>

          <div style={cardStyle}>
            Total Subjects
            <div style={numberStyle}>
              {analytics ? analytics.totalSubjects : "--"}
            </div>
          </div>

          <div style={cardStyle}>
            Attendance Present Days
            <div style={numberStyle}>
              {analytics ? analytics.presentDays : "--"}
            </div>
          </div>

          <div style={cardStyle}>
            Current CGPA
            <div style={numberStyle}>
              {academicRecord?.overallCgpa != null ? Number(academicRecord.overallCgpa).toFixed(2) : "Not available"}
            </div>
            <small className="text-muted">Based on recorded final grades</small>
          </div>

          <div style={cardStyle}>
            Previous CGPA
            <div style={numberStyle}>
              {academicRecord?.previousCgpa != null ? Number(academicRecord.previousCgpa).toFixed(2) : "Not available"}
            </div>
            <small className="text-muted">Cumulative CGPA before latest semester</small>
          </div>

          <div style={cardStyle}>
            Backlog Subjects
            <div style={numberStyle}>
              {academicRecord?.activeBacklogs ?? 0}
            </div>
          </div>
          <div style={cardStyle}>
            Current Semester
            <div style={numberStyle}>
              {academicRecord?.currentSemester ? `Sem ${academicRecord.currentSemester}` : "—"}
            </div>
          </div>
          <div style={cardStyle}>
            Current SGPA
            <div style={numberStyle}>
              {academicRecord?.currentSemesterSgpa != null ? Number(academicRecord.currentSemesterSgpa).toFixed(2) : "—"}
            </div>
          </div>
        </div>

        </div>

        {/* STUDENT ATTENDANCE */}
        <section id="student-attendance" style={{ display: activeStudentPage === "student-attendance" ? "block" : "none" }}>
          <StudentAttendance api={api} />
        </section>

        {/* SUBJECT PERFORMANCE */}
        <section id="student-performance" style={{ ...sectionStyle, display: activeStudentPage === "student-performance" ? "block" : "none" }}>
          <h4 style={{ color: "#17345f" }}>
            Subject-wise Performance
          </h4>

          {analytics?.subjectPerformance?.length > 0 ? (
            <div className="table-responsive mt-3">
              <table className="table table-hover">
                <thead>
                  <tr>
                    <th>Subject</th>
                    <th>Attendance</th>
                    <th>Marks</th>
                    <th>Present</th>
                    <th>Absent</th>
                  </tr>
                </thead>

                <tbody>
                  {analytics.subjectPerformance.map((subject) => (
                    <tr key={`${subject.subjectId}-${subject.semesterId}`}>
                      <td>{subject.subjectName}</td>
                      <td>
                        {Number(subject.attendancePercentage || 0).toFixed(1)}%
                      </td>
                      <td>
                        {Number(subject.marksPercentage || 0).toFixed(1)}%
                      </td>
                      <td>{subject.presentDays}</td>
                      <td>{subject.absentDays}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <p className="text-secondary mt-3">
              {analytics
                ? "No subject performance records available."
                : "Waiting for academic data..."}
            </p>
          )}
        </section>

        {/* ACADEMIC SNAPSHOT */}
        {activeStudentPage === "student-dashboard" && (
          <section style={sectionStyle}>
            <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
              <div>
                <h4 className="mb-1" style={{ color: "#17345f" }}>Academic Snapshot</h4>
                <p className="text-secondary mb-0">A quick view of your current semester progress.</p>
              </div>
              <span className="badge text-bg-light border">
                {academicRecord?.currentAcademicYear || "Academic year not available"}
              </span>
            </div>
            <div className="row g-3">
              <div className="col-6 col-md-3"><div className="p-3 rounded-3 bg-light h-100"><small className="text-secondary">Present</small><div className="fs-4 fw-bold">{analytics?.presentDays ?? 0}</div></div></div>
              <div className="col-6 col-md-3"><div className="p-3 rounded-3 bg-light h-100"><small className="text-secondary">Absent</small><div className="fs-4 fw-bold">{analytics?.absentDays ?? 0}</div></div></div>
              <div className="col-6 col-md-3"><div className="p-3 rounded-3 bg-light h-100"><small className="text-secondary">Leave</small><div className="fs-4 fw-bold">{analytics?.leaveDays ?? 0}</div></div></div>
              <div className="col-6 col-md-3"><div className="p-3 rounded-3 bg-light h-100"><small className="text-secondary">Registered Subjects</small><div className="fs-4 fw-bold">{analytics?.totalSubjects ?? 0}</div></div></div>
            </div>
          </section>
        )}

        {/* EARLY WARNING */}
        <section id="student-warning" style={{ ...sectionStyle, display: activeStudentPage === "student-warning" ? "block" : "none" }}>
          <h4 style={{ color: "#17345f" }}>
            Early Warning & Academic Support
          </h4>

          {warning ? (
            <>
              <div className={`alert ${
                warning.supportLevel === "LOW"
                  ? "alert-success"
                  : warning.supportLevel === "MODERATE"
                  ? "alert-warning"
                  : "alert-danger"
              } mt-3`}>
                <h5>Support Level: {warning.supportLevel}</h5>
                <p className="mb-0">{warning.recommendation}</p>
              </div>

              <p>
                <strong>Attendance:</strong>{" "}
                {Number(warning.attendancePercentage || 0).toFixed(1)}%
              </p>

              <p>
                <strong>Marks:</strong>{" "}
                {Number(warning.marksPercentage || 0).toFixed(1)}%
              </p>

              <p>
                <strong>Low Attendance:</strong>{" "}
                {warning.lowAttendance ? "Yes" : "No"}
              </p>

              <p>
                <strong>Low Marks:</strong>{" "}
                {warning.lowMarks ? "Yes" : "No"}
              </p>

              <p>
                <strong>Faculty Review Required:</strong>{" "}
                {warning.facultyReviewRequired ? "Yes" : "No"}
              </p>

              <p><strong>Recorded backlog subjects:</strong> {warning.backlogCount ?? 0}</p>
              <p><strong>Current CGPA:</strong> {warning.currentCgpa ?? "Not available"} · <strong>Previous CGPA:</strong> {warning.previousCgpa ?? "Not available"}</p>
              {warning.latestSemesterGpa != null && <p><strong>Latest semester GPA:</strong> {warning.latestSemesterGpa} · <strong>Declining trend:</strong> {warning.semesterPerformanceDeclining ? "Yes" : "No"}</p>}
              {warning.riskReasons?.length > 0 && <ul>{warning.riskReasons.map((reason, index) => <li key={index}>{reason}</li>)}</ul>}
              {warning.backlogReviewRecommended && (
                <div className="alert alert-warning">
                  <strong>Academic history review recommended.</strong>
                  <p className="mb-0">{warning.academicHistoryNote}</p>
                </div>
              )}
              <div className="alert alert-light">
                <small>{warning.thresholdNote} {warning.academicHistoryNote}</small>
              </div>
            </>
          ) : (
            <p>Loading academic support information...</p>
          )}
        </section>

        {/* RECOMMENDATIONS */}
        <section id="student-recommendations" style={{ ...sectionStyle, display: activeStudentPage === "student-recommendations" ? "block" : "none" }}>
          <h4 style={{ color: "#17345f" }}>
            Personalized Study Recommendations
          </h4>

          <p className="text-secondary">
            Suggestions based on your academic performance.
          </p>

          {recommendations.length > 0 ? (
            recommendations.map((item, index) => (
              <div key={index} className="alert alert-primary">
                <strong>Recommendation {index + 1}</strong>
                <p className="mb-0 mt-2">{item}</p>
              </div>
            ))
          ) : (
            <p>No recommendations available yet.</p>
          )}

          <small className="text-secondary">
            Recommendations are guidance based on available academic records.
          </small>
        </section>

        {/* ASSIGNMENT SUBMISSION */}
        <section id="student-assignments" style={{ ...sectionStyle, display: activeStudentPage === "student-assignments" ? "block" : "none" }}>
          <StudentAssignments api={api} />
        </section>

        {/* WHAT-IF SIMULATOR */}
        <section id="student-simulator" style={{ ...sectionStyle, display: activeStudentPage === "student-simulator" ? "block" : "none" }}>
          <h4 style={{ color: "#17345f" }}>What-If Performance Simulator</h4>
          <p className="text-muted">Explore an illustrative scenario. This does not modify your official academic records.</p>
          <form onSubmit={runWhatIfSimulation} className="row g-3">
            {[{key:"attendancePercentage",label:"Target attendance (%)",min:0,max:100,step:1},{key:"studyHoursPerWeek",label:"Study hours per week",min:0,max:168,step:0.5},{key:"assignmentCompletionPercentage",label:"Assignment completion (%)",min:0,max:100,step:1},{key:"assessmentScore",label:"Expected assessment score (%)",min:0,max:100,step:1}].map(field => <div className="col-md-6" key={field.key}>
              <label className="form-label">{field.label}</label>
              <input className="form-control" type="number" min={field.min} max={field.max} step={field.step} value={whatIfInputs[field.key]} onChange={e => setWhatIfInputs(previous => ({...previous,[field.key]:e.target.value}))} placeholder="Leave blank to use current/default value" />
            </div>)}
            <div className="col-12"><button className="btn btn-primary" type="submit" disabled={whatIfLoading}>{whatIfLoading ? "Calculating..." : "Run What-If Simulation"}</button></div>
          </form>
          {whatIfError && <div className="alert alert-danger mt-3">{whatIfError}</div>}
          {whatIfResult && <div className="card border-0 shadow-sm mt-4">
            <div className="card-body">
              <h5 className="mb-3">Simulation Result</h5>
              <div className="row g-3">
                <div className="col-6 col-lg-3"><div className="p-3 bg-light rounded-3"><small className="text-secondary">Current marks</small><div className="fs-4 fw-bold">{Number(whatIfResult.currentMarks ?? 0).toFixed(2)}%</div></div></div>
                <div className="col-6 col-lg-3"><div className="p-3 bg-light rounded-3"><small className="text-secondary">Estimated marks</small><div className="fs-4 fw-bold text-primary">{Number(whatIfResult.estimatedMarks ?? 0).toFixed(2)}%</div></div></div>
                <div className="col-6 col-lg-3"><div className="p-3 bg-light rounded-3"><small className="text-secondary">Estimated change</small><div className="fs-4 fw-bold">{Number(whatIfResult.estimatedImprovement ?? 0).toFixed(2)}%</div></div></div>
                <div className="col-6 col-lg-3"><div className="p-3 bg-light rounded-3"><small className="text-secondary">Scenario attendance</small><div className="fs-4 fw-bold">{Number(whatIfResult.scenarioAttendance ?? 0).toFixed(1)}%</div></div></div>
              </div>
              <p className="text-secondary small mt-3 mb-0">{whatIfResult.disclaimer}</p>
            </div>
          </div>}
        </section>

        {/* STUDY PLANNER */}
        <section id="student-planner" style={{ ...sectionStyle, display: activeStudentPage === "student-planner" ? "block" : "none" }}>
          <h4 style={{ color: "#17345f" }}>My Study Tasks</h4>

          <div className="border rounded-3 p-3 mt-3 mb-4">
            <h5 className="mb-3">Create New Study Task</h5>

            <form onSubmit={createStudyTask}>
              <label className="form-label">Goal Title</label>
              <input
                type="text"
                className="form-control mb-3"
                placeholder="Example: Complete Java preparation"
                value={newTask.goalTitle}
                onChange={(e) =>
                  setNewTask({
                    ...newTask,
                    goalTitle: e.target.value
                  })
                }
                required
              />

              <label className="form-label">Description</label>
              <textarea
                className="form-control mb-3"
                rows="3"
                placeholder="Enter your study task details"
                value={newTask.description}
                onChange={(e) =>
                  setNewTask({
                    ...newTask,
                    description: e.target.value
                  })
                }
              />

              <label className="form-label">Planned Date</label>
              <input
                type="date"
                className="form-control mb-3"
                value={newTask.plannedDate}
                onChange={(e) =>
                  setNewTask({
                    ...newTask,
                    plannedDate: e.target.value
                  })
                }
                required
              />

              <label className="form-label">Study Hours</label>
              <input
                type="number"
                className="form-control mb-3"
                min="0.5"
                step="0.5"
                placeholder="Example: 2"
                value={newTask.plannedHours}
                onChange={(e) =>
                  setNewTask({
                    ...newTask,
                    plannedHours: e.target.value
                  })
                }
                required
              />

              <button
                type="submit"
                className="btn btn-primary"
                disabled={creatingTask}
              >
                {creatingTask ? (
                  <>
                    <span className="spinner-border spinner-border-sm me-2"></span>
                    Saving Task...
                  </>
                ) : (
                  "Add Study Task"
                )}
              </button>
            </form>
          </div>

          <div className="d-flex justify-content-between align-items-center flex-wrap gap-2">
            <h5 className="mb-0">My Saved Tasks</h5>

            <button
              className="btn btn-outline-primary btn-sm"
              onClick={refreshTasks}
              disabled={tasksRefreshing}
            >
              {tasksRefreshing ? (
                <>
                  <span className="spinner-border spinner-border-sm me-2"></span>
                  Loading Tasks...
                </>
              ) : (
                "Refresh Tasks"
              )}
            </button>
          </div>

          {taskMessage && (
            <div className="alert alert-info mt-3">
              {taskMessage}
            </div>
          )}

          {studyTasks.length > 0 ? (
            studyTasks.map((task) => (
              <div
                key={task.planId}
                className="border rounded-3 p-3 mt-3"
                style={{ background: "white" }}
              >
                <h6 className="fw-bold">{task.goalTitle}</h6>

                <p className="text-secondary">{task.description}</p>

                <p>
                  <strong>Planned Date:</strong> {task.plannedDate}
                </p>

                <p>
                  <strong>Study Hours:</strong> {task.plannedHours} hours
                </p>

                <p>
                  <strong>Status:</strong>{" "}
                  <span className="badge bg-secondary">
                    {task.status}
                  </span>
                </p>

                <label className="form-label fw-bold">
                  Update Status
                </label>

                <select
                  className="form-select mb-3"
                  value={task.status}
                  onChange={(e) =>
                    updateTaskStatus(task.planId, e.target.value)
                  }
                >
                  <option value="PENDING">Pending</option>
                  <option value="IN_PROGRESS">In Progress</option>
                  <option value="COMPLETED">Completed</option>
                </select>

                <button
                  className="btn btn-outline-danger btn-sm"
                  onClick={() => deleteTask(task.planId)}
                >
                  Delete Task
                </button>
              </div>
            ))
          ) : (
            <p className="text-secondary mt-3">
              No study tasks available. Add tasks to your study planner.
            </p>
          )}
        </section>
        {/* STUDENT ACADEMIC HISTORY */}
        <div id="student-academic-history" style={{ display: activeStudentPage === "student-history" ? "block" : "none" }}><AcademicHistory api={api} /></div>
        </div>
        </main>
      </div>
    </div>
  );
}

export default App;
