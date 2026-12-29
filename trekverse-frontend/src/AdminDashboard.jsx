import "./AdminDashboard.css";
import React, { useEffect, useState } from "react";

const menuItems = [
  { id: "dashboard", label: "Dashboard", icon: "⌂" },
  { id: "students", label: "Students", icon: "♙" },
  { id: "faculty", label: "Faculty", icon: "♟" },
  { id: "departments", label: "Departments", icon: "▦" },
  { id: "semesters", label: "Semesters", icon: "▤" },
  { id: "subjects", label: "Subjects", icon: "▣" },
  { id: "assignment", label: "Faculty Assignment", icon: "⇄" },
  { id: "grades", label: "Grade Entry & CGPA", icon: "★" },
  { id: "import", label: "Academic Data Import", icon: "⇧" },
  { id: "analytics", label: "Analytics", icon: "▥" },
  { id: "settings", label: "Support Settings", icon: "⚙" },
  { id: "reports", label: "Reports", icon: "▧" }
];

function AdminDashboard({ api, user, onLogout }) {
  const [activePage, setActivePage] = useState("dashboard");
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const [students, setStudents] = useState([]);
  const [faculty, setFaculty] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [gradeEnrollments, setGradeEnrollments] = useState([]);
  const [gradeRecords, setGradeRecords] = useState([]);
  const [gradeForm, setGradeForm] = useState({ enrollmentId: "", gradeLetter: "", gradePoint: "", backlog: false });
  const [editingGradeId, setEditingGradeId] = useState(null);
  const [gradeMessage, setGradeMessage] = useState("");
  const [gradeLoading, setGradeLoading] = useState(false);

  const emptyStudentForm = {
    fullName: "", email: "", password: "", departmentId: "",
    rollNumber: "", admissionYear: "", currentSemester: ""
  };
  const [studentForm, setStudentForm] = useState(emptyStudentForm);
  const [editingStudentId, setEditingStudentId] = useState(null);
  const [studentMessage, setStudentMessage] = useState("");
  const [studentSaving, setStudentSaving] = useState(false);

  const [editingFacultyId, setEditingFacultyId] = useState(null);
  const [facultySaving, setFacultySaving] = useState(false);

  const [reportStudentId, setReportStudentId] = useState("");
  const [reportLoading, setReportLoading] = useState(false);
  const [reportMessage, setReportMessage] = useState("");
  const [adminReportLoading, setAdminReportLoading] = useState(false);
  const [adminReportMessage, setAdminReportMessage] = useState("");

  const emptySemesterForm = {
    semesterNumber: "",
    academicYear: "",
    startDate: "",
    endDate: ""
  };
  const [semesterForm, setSemesterForm] = useState(emptySemesterForm);
  const [editingSemesterId, setEditingSemesterId] = useState(null);
  const [semesterMessage, setSemesterMessage] = useState("");
  const [semesterSaving, setSemesterSaving] = useState(false);

  const emptyDepartmentForm = { departmentName: "", departmentCode: "" };
  const [departmentForm, setDepartmentForm] = useState(emptyDepartmentForm);
  const [editingDepartmentId, setEditingDepartmentId] = useState(null);
  const [departmentMessage, setDepartmentMessage] = useState("");
  const [departmentSaving, setDepartmentSaving] = useState(false);

  const emptySubjectForm = {
    subjectCode: "",
    subjectName: "",
    credits: "",
    departmentId: ""
  };
  const [subjectForm, setSubjectForm] = useState(emptySubjectForm);
  const [editingSubjectId, setEditingSubjectId] = useState(null);
  const [subjectMessage, setSubjectMessage] = useState("");
  const [subjectSaving, setSubjectSaving] = useState(false);

  const [loading, setLoading] = useState(false);
  const [pageError, setPageError] = useState("");

  const [facultyForm, setFacultyForm] = useState({
    fullName: "",
    email: "",
    password: "",
    employeeCode: "",
    departmentId: ""
  });

  const [facultyMessage, setFacultyMessage] = useState("");
  const [assignmentForm, setAssignmentForm] = useState({
    enrollmentId: "",
    facultyId: ""
  });
  const [assignmentMessage, setAssignmentMessage] = useState("");
  const [selectedFacultyForAssignments, setSelectedFacultyForAssignments] = useState("");
  const [facultyAssignments, setFacultyAssignments] = useState([]);
  const [assignmentsLoading, setAssignmentsLoading] = useState(false);

  const [importFile, setImportFile] = useState(null);
  const [importType, setImportType] = useState("students");
  const [importResult, setImportResult] = useState(null);
  const [importMessage, setImportMessage] = useState("");
  const [importLoading, setImportLoading] = useState(false);
  const [importCommitLoading, setImportCommitLoading] = useState(false);
  const [importCommitted, setImportCommitted] = useState(false);

  const [analytics, setAnalytics] = useState(null);
  const [analyticsLoading, setAnalyticsLoading] = useState(false);
  const [analyticsError, setAnalyticsError] = useState("");

  const [supportSettings, setSupportSettings] = useState({
    attendanceThreshold: "",
    marksThreshold: ""
  });
  const [settingsLoading, setSettingsLoading] = useState(false);
  const [settingsSaving, setSettingsSaving] = useState(false);
  const [settingsMessage, setSettingsMessage] = useState("");
  const [settingsError, setSettingsError] = useState("");

  const loadAdminData = async () => {
    setLoading(true);
    setPageError("");

    try {
      const results = await Promise.allSettled([
        api.get("/api/admin/students"),
        api.get("/api/admin/faculty"),
        api.get("/api/departments"),
        api.get("/api/subjects"),
        api.get("/api/semesters")
      ]);

      const [studentResult, facultyResult, departmentResult, subjectResult, semesterResult] =
        results;

      if (studentResult.status === "fulfilled") {
        setStudents(Array.isArray(studentResult.value.data)
          ? studentResult.value.data : []);
      }

      if (facultyResult.status === "fulfilled") {
        setFaculty(Array.isArray(facultyResult.value.data)
          ? facultyResult.value.data : []);
      }

      if (departmentResult.status === "fulfilled") {
        setDepartments(Array.isArray(departmentResult.value.data)
          ? departmentResult.value.data : []);
      }

      if (subjectResult.status === "fulfilled") {
        setSubjects(Array.isArray(subjectResult.value.data)
          ? subjectResult.value.data : []);
      }

      if (semesterResult.status === "fulfilled") {
        setSemesters(Array.isArray(semesterResult.value.data)
          ? semesterResult.value.data : []);
      }

      if (results.every((result) => result.status === "rejected")) {
        setPageError("Unable to load Admin data. Check your backend APIs and permissions.");
      }
    } catch (error) {
      console.error("Admin dashboard error:", error);
      setPageError("Unable to load Admin dashboard information.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAdminData();
  }, []);

  const loadAnalytics = async () => {
    setAnalyticsLoading(true);
    setAnalyticsError("");

    try {
      const response = await api.get("/api/admin/analytics");
      setAnalytics(response.data || null);
    } catch (error) {
      console.error("Admin analytics loading error:", error);
      setAnalyticsError(
        error.response?.data?.message ||
        "Unable to load analytics. Confirm that you are logged in as an Admin and the backend API is running."
      );
    } finally {
      setAnalyticsLoading(false);
    }
  };

  useEffect(() => {
    if (activePage === "analytics") loadAnalytics();
    if (activePage === "grades") loadGradebook();
  }, [activePage]);

  useEffect(() => {
    if (activePage === "settings") {
      loadSupportSettings();
    }
  }, [activePage]);


  const loadGradebook = async () => {
    setGradeLoading(true);
    setGradeMessage("");
    try {
      const [enrollmentResponse, gradeResponse] = await Promise.all([
        api.get("/api/enrollments"),
        api.get("/api/grades/admin/all")
      ]);
      setGradeEnrollments(Array.isArray(enrollmentResponse.data) ? enrollmentResponse.data : []);
      setGradeRecords(Array.isArray(gradeResponse.data) ? gradeResponse.data : []);
    } catch (error) {
      console.error("Gradebook loading error:", error);
      setGradeMessage(error.response?.data?.message || "Unable to load enrollments. Please refresh the page.");
    } finally {
      setGradeLoading(false);
    }
  };

  const saveGrade = async (event) => {
    event.preventDefault();
    setGradeMessage("");
    if (!gradeForm.enrollmentId || !gradeForm.gradeLetter.trim() || gradeForm.gradePoint === "") {
      setGradeMessage("Select an enrollment and enter the final grade and grade point.");
      return;
    }
    try {
      const payload = {
        enrollmentId: Number(gradeForm.enrollmentId),
        gradeLetter: gradeForm.gradeLetter.trim().toUpperCase(),
        gradePoint: Number(gradeForm.gradePoint),
        backlog: Boolean(gradeForm.backlog)
      };
      if (editingGradeId !== null) {
        await api.put(`/api/grades/${editingGradeId}`, payload);
        setGradeMessage("Final subject grade updated successfully.");
      } else {
        await api.post("/api/grades", payload);
        setGradeMessage("Final subject grade saved successfully.");
      }
      setEditingGradeId(null);
      setGradeForm({ enrollmentId: "", gradeLetter: "", gradePoint: "", backlog: false });
      await loadGradebook();
    } catch (error) {
      setGradeMessage(error.response?.data?.message || error.response?.data || "Unable to save grade. A grade may already exist for this enrollment.");
    }
  };

  const editGrade = (record) => {
    setEditingGradeId(record.subjectGradeId);
    setGradeForm({
      enrollmentId: String(record.enrollmentId),
      gradeLetter: record.gradeLetter || "",
      gradePoint: String(record.gradePoint ?? ""),
      backlog: Boolean(record.backlog)
    });
    setGradeMessage("Editing selected grade. Save to apply the update.");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const deleteGrade = async (record) => {
    if (!window.confirm(`Delete the final grade ${record.gradeLetter} for ${record.subjectName}?`)) return;
    try {
      await api.delete(`/api/grades/${record.subjectGradeId}`);
      if (editingGradeId === record.subjectGradeId) {
        setEditingGradeId(null);
        setGradeForm({ enrollmentId: "", gradeLetter: "", gradePoint: "", backlog: false });
      }
      setGradeMessage("Final subject grade deleted.");
      await loadGradebook();
    } catch (error) {
      setGradeMessage(error.response?.data?.message || "Unable to delete grade record.");
    }
  };

  const loadSupportSettings = async () => {
    setSettingsLoading(true);
    setSettingsMessage("");
    setSettingsError("");

    try {
      const response = await api.get("/api/admin/support-settings");
      setSupportSettings({
        attendanceThreshold: String(response.data?.attendanceThreshold ?? ""),
        marksThreshold: String(response.data?.marksThreshold ?? "")
      });
    } catch (error) {
      console.error("Support settings loading error:", error);
      setSettingsError(
        error.response?.data?.message ||
        "Unable to load support settings. Confirm that you are logged in as an Admin."
      );
    } finally {
      setSettingsLoading(false);
    }
  };

  const saveSupportSettings = async (event) => {
    event.preventDefault();
    setSettingsMessage("");
    setSettingsError("");

    const attendanceThreshold = Number(supportSettings.attendanceThreshold);
    const marksThreshold = Number(supportSettings.marksThreshold);

    if (
      supportSettings.attendanceThreshold === "" ||
      !Number.isFinite(attendanceThreshold) ||
      attendanceThreshold < 0 ||
      attendanceThreshold > 100
    ) {
      setSettingsError("Attendance threshold must be between 0 and 100.");
      return;
    }

    if (
      supportSettings.marksThreshold === "" ||
      !Number.isFinite(marksThreshold) ||
      marksThreshold < 0 ||
      marksThreshold > 100
    ) {
      setSettingsError("Marks threshold must be between 0 and 100.");
      return;
    }

    setSettingsSaving(true);
    try {
      const response = await api.put("/api/admin/support-settings", {
        attendanceThreshold,
        marksThreshold
      });

      setSupportSettings({
        attendanceThreshold: String(
          response.data?.attendanceThreshold ?? attendanceThreshold
        ),
        marksThreshold: String(
          response.data?.marksThreshold ?? marksThreshold
        )
      });
      setSettingsMessage("Support settings updated successfully.");

      // Refresh analytics so the support distribution reflects the saved thresholds.
      if (activePage === "settings") {
        try {
          const analyticsResponse = await api.get("/api/admin/analytics");
          setAnalytics(analyticsResponse.data || null);
        } catch (analyticsLoadError) {
          console.error("Analytics refresh after settings update failed:", analyticsLoadError);
        }
      }
    } catch (error) {
      console.error("Support settings update error:", error);
      setSettingsError(
        error.response?.data?.message ||
        "Unable to update support settings. Please check the values and try again."
      );
    } finally {
      setSettingsSaving(false);
    }
  };

  const resetStudentForm = () => {
    setStudentForm(emptyStudentForm);
    setEditingStudentId(null);
  };

  const saveStudent = async (event) => {
    event.preventDefault();
    setStudentMessage("");

    const payload = {
      fullName: studentForm.fullName.trim(),
      email: studentForm.email.trim(),
      password: studentForm.password,
      departmentId: Number(studentForm.departmentId),
      rollNumber: studentForm.rollNumber.trim(),
      admissionYear: Number(studentForm.admissionYear),
      currentSemester: Number(studentForm.currentSemester)
    };

    if (!payload.fullName || !payload.email || !payload.rollNumber ||
        !payload.departmentId || !payload.admissionYear || !payload.currentSemester) {
      setStudentMessage("Please complete all required student fields.");
      return;
    }
    if (editingStudentId === null && (!payload.password || payload.password.length < 8)) {
      setStudentMessage("Initial password must contain at least 8 characters.");
      return;
    }
    if (payload.password && payload.password.length < 8) {
      setStudentMessage("Password must contain at least 8 characters, or leave it blank to keep the current password.");
      return;
    }

    setStudentSaving(true);
    try {
      if (editingStudentId !== null) {
        await api.put(`/api/admin/students/${editingStudentId}`, payload);
        setStudentMessage("Student updated successfully.");
      } else {
        await api.post("/api/admin/students", payload);
        setStudentMessage("Student created successfully.");
      }
      resetStudentForm();
      await loadAdminData();
    } catch (error) {
      console.error("Save student error:", error);
      setStudentMessage(error.response?.data?.message || error.response?.data || "Unable to save student.");
    } finally {
      setStudentSaving(false);
    }
  };

  const editStudent = (student) => {
    setEditingStudentId(student.studentId);
    setStudentForm({
      fullName: student.fullName ?? "",
      email: student.email ?? "",
      password: "",
      departmentId: String(student.departmentId ?? ""),
      rollNumber: student.rollNumber ?? "",
      admissionYear: String(student.admissionYear ?? ""),
      currentSemester: String(student.currentSemester ?? "")
    });
    setStudentMessage("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const deleteStudent = async (student) => {
    if (!window.confirm(`Delete ${student.fullName || "this student"}? Students with academic enrollments cannot be deleted.`)) return;
    setStudentMessage("");
    try {
      await api.delete(`/api/admin/students/${student.studentId}`);
      setStudentMessage("Student and login account deleted successfully.");
      if (editingStudentId === student.studentId) resetStudentForm();
      await loadAdminData();
    } catch (error) {
      console.error("Delete student error:", error);
      setStudentMessage(error.response?.data?.message || error.response?.data || "Unable to delete student. Remove or archive linked academic records first.");
    }
  };

  const resetFacultyForm = () => {
    setFacultyForm({ fullName: "", email: "", password: "", employeeCode: "", departmentId: "" });
    setEditingFacultyId(null);
  };

  const saveFaculty = async (event) => {
    event.preventDefault();
    setFacultyMessage("");
    const payload = {
      ...facultyForm,
      fullName: facultyForm.fullName.trim(),
      email: facultyForm.email.trim(),
      employeeCode: facultyForm.employeeCode.trim(),
      departmentId: Number(facultyForm.departmentId)
    };
    if (!payload.fullName || !payload.email || !payload.employeeCode || !payload.departmentId) {
      setFacultyMessage("Please complete all required faculty fields.");
      return;
    }
    if (editingFacultyId === null && (!payload.password || payload.password.length < 8)) {
      setFacultyMessage("Initial password must contain at least 8 characters.");
      return;
    }
    if (payload.password && payload.password.length < 8) {
      setFacultyMessage("Password must contain at least 8 characters, or leave it blank to keep the current password.");
      return;
    }
    setFacultySaving(true);
    try {
      if (editingFacultyId !== null) {
        await api.put(`/api/admin/faculty/${editingFacultyId}`, payload);
        setFacultyMessage("Faculty details updated successfully.");
      } else {
        await api.post("/api/admin/faculty", payload);
        setFacultyMessage("Faculty registered successfully.");
      }
      resetFacultyForm();
      await loadAdminData();
    } catch (error) {
      console.error("Save faculty error:", error);
      setFacultyMessage(error.response?.data?.message || error.response?.data || "Faculty operation failed.");
    } finally {
      setFacultySaving(false);
    }
  };

  const editFaculty = (member) => {
    setEditingFacultyId(member.facultyId);
    setFacultyForm({
      fullName: member.fullName ?? "",
      email: member.email ?? "",
      password: "",
      employeeCode: member.employeeCode ?? "",
      departmentId: String(member.departmentId ?? "")
    });
    setFacultyMessage("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const deleteFaculty = async (member) => {
    if (!window.confirm(`Delete faculty member ${member.fullName || member.employeeCode}? Faculty assigned to student enrollments cannot be deleted.`)) return;
    setFacultyMessage("");
    try {
      await api.delete(`/api/admin/faculty/${member.facultyId}`);
      setFacultyMessage("Faculty member and login account deleted successfully.");
      if (editingFacultyId === member.facultyId) resetFacultyForm();
      await loadAdminData();
    } catch (error) {
      console.error("Delete faculty error:", error);
      setFacultyMessage(error.response?.data?.message || error.response?.data || "Unable to delete faculty. Remove their student assignments first.");
    }
  };

  const downloadAdminReport = async () => {
    setAdminReportLoading(true);
    setAdminReportMessage("");

    try {
      const response = await api.get("/api/reports/admin/pdf", {
        responseType: "blob"
      });

      const blob = new Blob([response.data], {
        type: "application/pdf"
      });

      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");

      link.href = url;
      link.download = "TREKVERSE_Admin_Analytics_Report.pdf";

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(url);
      setAdminReportMessage("Admin analytics PDF downloaded successfully.");
    } catch (error) {
      console.error("Admin report download error:", error);
      setAdminReportMessage(
        "Unable to download the Admin report. Confirm that the Admin PDF endpoint is available and your Admin session is active."
      );
    } finally {
      setAdminReportLoading(false);
    }
  };

  const downloadStudentReport = async (event) => {
    event.preventDefault();
    if (!reportStudentId) {
      setReportMessage("Please select a student.");
      return;
    }
    setReportLoading(true);
    setReportMessage("");
    try {
      const response = await api.get(`/api/reports/student/${reportStudentId}/pdf`, { responseType: "blob" });
      const blob = new Blob([response.data], { type: "application/pdf" });
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `TREKVERSE_Student_Report_${reportStudentId}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
      setReportMessage("Student PDF report downloaded successfully.");
    } catch (error) {
      console.error("Student report download error:", error);
      setReportMessage("Unable to download the report. Confirm that the student has report data and your Admin session is active.");
    } finally {
      setReportLoading(false);
    }
  };

  const resetDepartmentForm = () => {
    setDepartmentForm(emptyDepartmentForm);
    setEditingDepartmentId(null);
  };

  const saveDepartment = async (event) => {
    event.preventDefault();
    setDepartmentMessage("");

    const payload = {
      departmentName: departmentForm.departmentName.trim(),
      departmentCode: departmentForm.departmentCode.trim().toUpperCase()
    };

    if (!payload.departmentName || !payload.departmentCode) {
      setDepartmentMessage("Department name and code are required.");
      return;
    }

    setDepartmentSaving(true);
    try {
      if (editingDepartmentId !== null) {
        await api.put(`/api/departments/${editingDepartmentId}`, payload);
        setDepartmentMessage("Department updated successfully.");
      } else {
        await api.post("/api/departments", payload);
        setDepartmentMessage("Department added successfully.");
      }
      resetDepartmentForm();
      await loadAdminData();
    } catch (error) {
      console.error("Save department error:", error);
      const responseMessage = error.response?.data?.message || error.response?.data;
      setDepartmentMessage(
        typeof responseMessage === "string"
          ? responseMessage
          : "Unable to save department. The department name or code may already exist."
      );
    } finally {
      setDepartmentSaving(false);
    }
  };

  const editDepartment = (department) => {
    setEditingDepartmentId(department.departmentId);
    setDepartmentForm({
      departmentName: department.departmentName ?? "",
      departmentCode: department.departmentCode ?? ""
    });
    setDepartmentMessage("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const deleteDepartment = async (department) => {
    const confirmed = window.confirm(
      `Delete department ${department.departmentName} (${department.departmentCode})? This may fail if students, faculty or subjects are linked to it.`
    );
    if (!confirmed) return;

    setDepartmentMessage("");
    try {
      await api.delete(`/api/departments/${department.departmentId}`);
      setDepartmentMessage("Department deleted successfully.");
      if (editingDepartmentId === department.departmentId) resetDepartmentForm();
      await loadAdminData();
    } catch (error) {
      console.error("Delete department error:", error);
      const responseMessage = error.response?.data?.message || error.response?.data;
      setDepartmentMessage(
        typeof responseMessage === "string"
          ? responseMessage
          : "Unable to delete department. It may be linked to students, faculty or subjects."
      );
    }
  };

  const resetSubjectForm = () => {
    setSubjectForm(emptySubjectForm);
    setEditingSubjectId(null);
  };

  const saveSubject = async (event) => {
    event.preventDefault();
    setSubjectMessage("");

    const credits = Number(subjectForm.credits);
    if (!Number.isFinite(credits) || credits <= 0 || credits > 99.9) {
      setSubjectMessage("Credits must be greater than 0 and no more than 99.9.");
      return;
    }

    if (!subjectForm.departmentId) {
      setSubjectMessage("Please select a department.");
      return;
    }

    const payload = {
      subjectCode: subjectForm.subjectCode.trim().toUpperCase(),
      subjectName: subjectForm.subjectName.trim(),
      credits,
      departmentId: Number(subjectForm.departmentId)
    };

    if (!payload.subjectCode || !payload.subjectName) {
      setSubjectMessage("Subject code and subject name are required.");
      return;
    }

    setSubjectSaving(true);
    try {
      if (editingSubjectId !== null) {
        await api.put(`/api/subjects/${editingSubjectId}`, payload);
        setSubjectMessage("Subject updated successfully.");
      } else {
        await api.post("/api/subjects", payload);
        setSubjectMessage("Subject added successfully.");
      }
      resetSubjectForm();
      await loadAdminData();
    } catch (error) {
      console.error("Save subject error:", error);
      const responseMessage = error.response?.data?.message || error.response?.data;
      setSubjectMessage(
        typeof responseMessage === "string"
          ? responseMessage
          : "Unable to save subject. Check whether the subject code is already used and the department exists."
      );
    } finally {
      setSubjectSaving(false);
    }
  };

  const editSubject = (subject) => {
    setEditingSubjectId(subject.subjectId);
    setSubjectForm({
      subjectCode: subject.subjectCode ?? "",
      subjectName: subject.subjectName ?? "",
      credits: String(subject.credits ?? ""),
      departmentId: String(subject.departmentId ?? "")
    });
    setSubjectMessage("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const deleteSubject = async (subject) => {
    const confirmed = window.confirm(
      `Delete subject ${subject.subjectName} (${subject.subjectCode})? This may fail if marks, attendance, assignments or enrollments are linked to it.`
    );
    if (!confirmed) return;

    setSubjectMessage("");
    try {
      await api.delete(`/api/subjects/${subject.subjectId}`);
      setSubjectMessage("Subject deleted successfully.");
      if (editingSubjectId === subject.subjectId) resetSubjectForm();
      await loadAdminData();
    } catch (error) {
      console.error("Delete subject error:", error);
      const responseMessage = error.response?.data?.message || error.response?.data;
      setSubjectMessage(
        typeof responseMessage === "string"
          ? responseMessage
          : "Unable to delete subject. It may be linked to existing academic records."
      );
    }
  };

  const resetSemesterForm = () => {
    setSemesterForm(emptySemesterForm);
    setEditingSemesterId(null);
  };

  const saveSemester = async (event) => {
    event.preventDefault();
    setSemesterMessage("");

    const semesterNumber = Number(semesterForm.semesterNumber);
    if (!Number.isInteger(semesterNumber) || semesterNumber < 1 || semesterNumber > 12) {
      setSemesterMessage("Semester number must be a whole number between 1 and 12.");
      return;
    }

    if (semesterForm.startDate && semesterForm.endDate && semesterForm.endDate < semesterForm.startDate) {
      setSemesterMessage("End date cannot be earlier than start date.");
      return;
    }

    const payload = {
      semesterNumber,
      academicYear: semesterForm.academicYear.trim(),
      startDate: semesterForm.startDate || null,
      endDate: semesterForm.endDate || null
    };

    setSemesterSaving(true);
    try {
      if (editingSemesterId) {
        await api.put(`/api/semesters/${editingSemesterId}`, payload);
        setSemesterMessage("Semester updated successfully.");
      } else {
        await api.post("/api/semesters", payload);
        setSemesterMessage("Semester added successfully.");
      }
      resetSemesterForm();
      await loadAdminData();
    } catch (error) {
      console.error("Save semester error:", error);
      setSemesterMessage(
        error.response?.data?.message ||
        error.response?.data ||
        "Unable to save semester. Check the backend response."
      );
    } finally {
      setSemesterSaving(false);
    }
  };

  const editSemester = (semester) => {
    setEditingSemesterId(semester.semesterId);
    setSemesterForm({
      semesterNumber: String(semester.semesterNumber ?? ""),
      academicYear: semester.academicYear ?? "",
      startDate: semester.startDate ?? "",
      endDate: semester.endDate ?? ""
    });
    setSemesterMessage("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const deleteSemester = async (semester) => {
    const confirmed = window.confirm(
      `Delete Semester ${semester.semesterNumber} (${semester.academicYear})? This may fail if academic records are linked to it.`
    );
    if (!confirmed) return;

    setSemesterMessage("");
    try {
      await api.delete(`/api/semesters/${semester.semesterId}`);
      setSemesterMessage("Semester deleted successfully.");
      if (editingSemesterId === semester.semesterId) resetSemesterForm();
      await loadAdminData();
    } catch (error) {
      console.error("Delete semester error:", error);
      setSemesterMessage(
        error.response?.data?.message ||
        "Unable to delete semester. It may be referenced by student enrollments or other academic records."
      );
    }
  };

  const loadFacultyAssignments = async (facultyId = selectedFacultyForAssignments) => {
    if (!facultyId) {
      setFacultyAssignments([]);
      return;
    }
    setAssignmentsLoading(true);
    setAssignmentMessage("");
    try {
      const response = await api.get(`/api/admin/assignments/faculty/${facultyId}`);
      setFacultyAssignments(Array.isArray(response.data) ? response.data : []);
    } catch (error) {
      console.error("Faculty assignments loading error:", error);
      setFacultyAssignments([]);
      setAssignmentMessage(
        error.response?.data?.message || "Unable to load assignments for this faculty member."
      );
    } finally {
      setAssignmentsLoading(false);
    }
  };

  const assignFaculty = async (event) => {
    event.preventDefault();
    setAssignmentMessage("");
    try {
      await api.put(
        `/api/admin/assignments/${assignmentForm.enrollmentId}/faculty/${assignmentForm.facultyId}`
      );
      setAssignmentMessage("Faculty assigned successfully.");
      setAssignmentForm({ enrollmentId: "", facultyId: "" });
      if (selectedFacultyForAssignments === assignmentForm.facultyId) {
        await loadFacultyAssignments(assignmentForm.facultyId);
      }
    } catch (error) {
      console.error("Faculty assignment error:", error);
      setAssignmentMessage(
        error.response?.data?.message ||
        "Faculty assignment failed. Verify the enrollment and faculty IDs."
      );
    }
  };

  const removeFacultyAssignment = async (enrollmentId) => {
    if (!window.confirm(`Remove the faculty assignment for enrollment ${enrollmentId}?`)) return;
    setAssignmentMessage("");
    try {
      await api.delete(`/api/admin/assignments/${enrollmentId}/faculty`);
      setAssignmentMessage("Faculty assignment removed successfully.");
      await loadFacultyAssignments();
    } catch (error) {
      console.error("Remove faculty assignment error:", error);
      setAssignmentMessage(
        error.response?.data?.message || "Unable to remove this faculty assignment."
      );
    }
  };

  const previewImport = async (event) => {
    event.preventDefault();
    setImportMessage("");
    setImportResult(null);
    setImportCommitted(false);

    if (!importFile) {
      setImportMessage("Please select a CSV or Excel file.");
      return;
    }

    setImportLoading(true);
    try {
      const formData = new FormData();
      formData.append("file", importFile);
      formData.append("type", importType);

      const response = await api.post("/api/import/preview", formData);
      setImportResult(response.data);
      setImportMessage("File preview completed. No records have been saved to the database.");
    } catch (error) {
      console.error("Import preview error:", error);
      const responseMessage = error.response?.data?.message || error.response?.data;
      setImportMessage(
        typeof responseMessage === "string"
          ? responseMessage
          : "Unable to preview this file. Check the selected type, exact CSV headers and backend logs."
      );
    } finally {
      setImportLoading(false);
    }
  };

  const commitImport = async () => {
    if (!importFile || !importResult) {
      setImportMessage("Please preview and validate a file before importing.");
      return;
    }

    const totalRows = Number(importResult.totalRows ?? 0);
    const successfulRows = Number(importResult.successfulRows ?? 0);
    const failedRows = Number(importResult.failedRows ?? 0);

    if (totalRows === 0 || successfulRows === 0) {
      setImportMessage("There are no valid data rows to import.");
      return;
    }

    if (failedRows > 0) {
      setImportMessage("Import cancelled. Correct all invalid rows and preview the file again.");
      return;
    }

    const confirmed = window.confirm(
      `Import ${successfulRows} ${importType} row(s) into the database? This action will save records and cannot be automatically undone.`
    );
    if (!confirmed) return;

    setImportCommitLoading(true);
    setImportMessage("");

    try {
      const formData = new FormData();
      formData.append("file", importFile);
      formData.append("type", importType);

      const response = await api.post("/api/import/commit", formData);
      setImportResult(response.data || importResult);
      setImportCommitted(true);
      setImportMessage(
        `Import successful! ${response.data?.successfulRows ?? successfulRows} row(s) saved to the database.`
      );

      // Refresh dashboard data separately so a refresh failure cannot hide
      // the confirmed successful import response.
      try {
        await loadAdminData();
      } catch (refreshError) {
        console.warn("Import succeeded, but dashboard refresh failed:", refreshError);
      }
    } catch (error) {
      console.error("Academic data import commit error:", error);
      const responseMessage = error.response?.data?.message || error.response?.data;
      setImportMessage(
        typeof responseMessage === "string"
          ? responseMessage
          : "Import failed. Check the backend response and confirm that the file is still valid."
      );
    } finally {
      setImportCommitLoading(false);
    }
  };

  const currentTitle =
    menuItems.find((item) => item.id === activePage)?.label || "Dashboard";

  const openPage = (page) => {
    setActivePage(page);
    setSidebarOpen(false);
    setPageError("");
  };

  const renderDashboard = () => (
    <>
      <div className="admin-welcome">
        <div>
          <h2>Welcome back, {user?.fullName || "Administrator"}</h2>
          <p>Manage your academic institution from one place.</p>
        </div>
        <button className="admin-refresh" onClick={loadAdminData}>
          ↻ Refresh
        </button>
      </div>

      <div className="admin-stats">
        <StatCard title="Total Students" value={students.length} icon="♙" />
        <StatCard title="Faculty Members" value={faculty.length} icon="♟" />
        <StatCard title="Departments" value={departments.length} icon="▦" />
        <StatCard title="Subjects" value={subjects.length} icon="▣" />
      </div>

      <div className="admin-panel">
        <div className="admin-panel-heading">
          <div>
            <h3>Academic Management</h3>
            <p>Choose a module to manage its records.</p>
          </div>
        </div>

        <div className="admin-module-grid">
          {menuItems.filter((item) => item.id !== "dashboard").map((item) => (
            <button
              className="admin-module-card"
              key={item.id}
              onClick={() => openPage(item.id)}
            >
              <span className="admin-module-icon">{item.icon}</span>
              <span>{item.label}</span>
              <span className="admin-module-arrow">→</span>
            </button>
          ))}
        </div>
      </div>
    </>
  );

  const renderTable = (title, records, columns, emptyMessage) => (
    <div className="admin-panel">
      <div className="admin-panel-heading">
        <div>
          <h3>{title}</h3>
          <p>{records.length} records found</p>
        </div>
        <button className="admin-refresh" onClick={loadAdminData}>
          ↻ Refresh
        </button>
      </div>

      {records.length === 0 ? (
        <p className="admin-empty">{emptyMessage}</p>
      ) : (
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                {columns.map((column) => (
                  <th key={column.label}>{column.label}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {records.map((record, index) => (
                <tr key={record.studentId || record.facultyId ||
                  record.departmentId || record.subjectId || index}>
                  {columns.map((column) => (
                    <td key={column.label}>
                      {record[column.key] ?? "—"}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );

  const renderPage = () => {
    switch (activePage) {
      case "dashboard":
        return renderDashboard();

      case "students":
        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>{editingStudentId !== null ? "Edit Student" : "Add New Student"}</h3>
                  <p>Create a student login account and academic profile.</p>
                </div>
              </div>
              <form className="admin-form" onSubmit={saveStudent}>
                <label>Full Name</label>
                <input value={studentForm.fullName} onChange={(e) => setStudentForm({ ...studentForm, fullName: e.target.value })} required />
                <label>Email</label>
                <input type="email" value={studentForm.email} onChange={(e) => setStudentForm({ ...studentForm, email: e.target.value })} required />
                <label>{editingStudentId !== null ? "New Password (optional)" : "Initial Password"}</label>
                <input type="password" minLength="8" value={studentForm.password} onChange={(e) => setStudentForm({ ...studentForm, password: e.target.value })} placeholder={editingStudentId !== null ? "Leave blank to keep current password" : "At least 8 characters"} required={editingStudentId === null} />
                <label>Department</label>
                <select value={studentForm.departmentId} onChange={(e) => setStudentForm({ ...studentForm, departmentId: e.target.value })} required>
                  <option value="">Select department</option>
                  {departments.map((d) => <option key={d.departmentId} value={d.departmentId}>{d.departmentName} ({d.departmentCode})</option>)}
                </select>
                <label>Roll Number</label>
                <input value={studentForm.rollNumber} onChange={(e) => setStudentForm({ ...studentForm, rollNumber: e.target.value })} required />
                <label>Admission Year</label>
                <input type="number" min="2000" max="2100" value={studentForm.admissionYear} onChange={(e) => setStudentForm({ ...studentForm, admissionYear: e.target.value })} required />
                <label>Current Semester</label>
                <input type="number" min="1" max="12" value={studentForm.currentSemester} onChange={(e) => setStudentForm({ ...studentForm, currentSemester: e.target.value })} required />
                <div style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}>
                  <button className="admin-primary-button" type="submit" disabled={studentSaving}>{studentSaving ? "Saving..." : editingStudentId !== null ? "Update Student" : "Add Student"}</button>
                  {editingStudentId !== null && <button className="admin-refresh" type="button" onClick={resetStudentForm}>Cancel Edit</button>}
                </div>
              </form>
              {studentMessage && <p className="admin-message" role="status">{studentMessage}</p>}
            </div>
            <div className="admin-panel">
              <div className="admin-panel-heading"><div><h3>Student Management</h3><p>{students.length} records found</p></div><button className="admin-refresh" type="button" onClick={loadAdminData}>↻ Refresh</button></div>
              {students.length === 0 ? <p className="admin-empty">No student records found.</p> : (
                <div className="admin-table-wrap"><table className="admin-table"><thead><tr>
                  <th>Student ID</th><th>Full Name</th><th>Email</th><th>Roll Number</th><th>Department</th><th>Admission Year</th><th>Current Semester</th><th>Actions</th>
                </tr></thead><tbody>{students.map((student) => (
                  <tr key={student.studentId}><td>{student.studentId}</td><td>{student.fullName || "—"}</td><td>{student.email || "—"}</td><td>{student.rollNumber}</td>
                    <td>{departments.find((d) => d.departmentId === student.departmentId)?.departmentName || student.departmentId || "—"}</td>
                    <td>{student.admissionYear}</td><td>{student.currentSemester}</td><td><div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                      <button className="admin-refresh" type="button" onClick={() => editStudent(student)}>Edit</button>
                      <button type="button" onClick={() => deleteStudent(student)} style={{ background: "#fff1f2", color: "#be123c", border: "1px solid #fecdd3", borderRadius: "8px", padding: "8px 12px", cursor: "pointer" }}>Delete</button>
                    </div></td>
                  </tr>
                ))}</tbody></table></div>
              )}
            </div>
          </>
        );

      case "faculty":
        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading"><div><h3>{editingFacultyId !== null ? "Edit Faculty" : "Register Faculty"}</h3><p>Create or update a faculty login and academic profile.</p></div></div>
              <form className="admin-form" onSubmit={saveFaculty}>
                <label>Full Name</label>
                <input value={facultyForm.fullName} onChange={(e) => setFacultyForm({ ...facultyForm, fullName: e.target.value })} required />
                <label>Email</label>
                <input type="email" value={facultyForm.email} onChange={(e) => setFacultyForm({ ...facultyForm, email: e.target.value })} required />
                <label>{editingFacultyId !== null ? "New Password (optional)" : "Temporary Password"}</label>
                <input type="password" minLength="8" value={facultyForm.password} onChange={(e) => setFacultyForm({ ...facultyForm, password: e.target.value })} placeholder={editingFacultyId !== null ? "Leave blank to keep current password" : "At least 8 characters"} required={editingFacultyId === null} />
                <label>Employee Code</label>
                <input value={facultyForm.employeeCode} onChange={(e) => setFacultyForm({ ...facultyForm, employeeCode: e.target.value })} required />
                <label>Department</label>
                <select value={facultyForm.departmentId} onChange={(e) => setFacultyForm({ ...facultyForm, departmentId: e.target.value })} required>
                  <option value="">Select department</option>
                  {departments.map((d) => <option key={d.departmentId} value={d.departmentId}>{d.departmentName}</option>)}
                </select>
                <div style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}>
                  <button className="admin-primary-button" type="submit" disabled={facultySaving}>{facultySaving ? "Saving..." : editingFacultyId !== null ? "Update Faculty" : "Register Faculty"}</button>
                  {editingFacultyId !== null && <button className="admin-refresh" type="button" onClick={resetFacultyForm}>Cancel Edit</button>}
                </div>
              </form>
              {facultyMessage && <p className="admin-message" role="status">{facultyMessage}</p>}
            </div>
            <div className="admin-panel">
              <div className="admin-panel-heading"><div><h3>Registered Faculty</h3><p>{faculty.length} records found</p></div><button className="admin-refresh" type="button" onClick={loadAdminData}>↻ Refresh</button></div>
              {faculty.length === 0 ? <p className="admin-empty">No faculty members registered yet.</p> : (
                <div className="admin-table-wrap"><table className="admin-table"><thead><tr>
                  <th>Faculty ID</th><th>Full Name</th><th>Email</th><th>Employee Code</th><th>Department</th><th>Actions</th>
                </tr></thead><tbody>{faculty.map((member) => (
                  <tr key={member.facultyId}><td>{member.facultyId}</td><td>{member.fullName || "—"}</td><td>{member.email || "—"}</td><td>{member.employeeCode}</td>
                    <td>{departments.find((d) => d.departmentId === member.departmentId)?.departmentName || member.departmentId || "—"}</td><td><div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                      <button className="admin-refresh" type="button" onClick={() => editFaculty(member)}>Edit</button>
                      <button type="button" onClick={() => deleteFaculty(member)} style={{ background: "#fff1f2", color: "#be123c", border: "1px solid #fecdd3", borderRadius: "8px", padding: "8px 12px", cursor: "pointer" }}>Delete</button>
                    </div></td>
                  </tr>
                ))}</tbody></table></div>
              )}
            </div>
          </>
        );

      case "departments":
        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>{editingDepartmentId !== null ? "Edit Department" : "Add New Department"}</h3>
                  <p>Create and maintain department names and unique department codes.</p>
                </div>
              </div>

              <form className="admin-form" onSubmit={saveDepartment}>
                <label>Department Name</label>
                <input
                  type="text"
                  maxLength="100"
                  value={departmentForm.departmentName}
                  onChange={(e) => setDepartmentForm({ ...departmentForm, departmentName: e.target.value })}
                  placeholder="Example: Computer Science and Engineering"
                  required
                />

                <label>Department Code</label>
                <input
                  type="text"
                  maxLength="20"
                  value={departmentForm.departmentCode}
                  onChange={(e) => setDepartmentForm({ ...departmentForm, departmentCode: e.target.value.toUpperCase() })}
                  placeholder="Example: CSE"
                  required
                />

                <div style={{ display: "flex", gap: "10px", flexWrap: "wrap", alignItems: "center" }}>
                  <button className="admin-primary-button" type="submit" disabled={departmentSaving}>
                    {departmentSaving ? "Saving..." : editingDepartmentId !== null ? "Update Department" : "Add Department"}
                  </button>
                  {editingDepartmentId !== null && (
                    <button className="admin-refresh" type="button" onClick={resetDepartmentForm}>
                      Cancel Edit
                    </button>
                  )}
                </div>
              </form>

              {departmentMessage && <p className="admin-message" role="status">{departmentMessage}</p>}
            </div>

            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>Department Records</h3>
                  <p>{departments.length} departments found in the database.</p>
                </div>
                <button className="admin-refresh" type="button" onClick={loadAdminData}>↻ Refresh</button>
              </div>

              {departments.length === 0 ? (
                <p className="admin-empty">No departments found. Add your first department above.</p>
              ) : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>Department ID</th>
                        <th>Department Name</th>
                        <th>Department Code</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {departments.map((department) => (
                        <tr key={department.departmentId}>
                          <td>{department.departmentId}</td>
                          <td>{department.departmentName}</td>
                          <td>{department.departmentCode}</td>
                          <td>
                            <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                              <button className="admin-refresh" type="button" onClick={() => editDepartment(department)}>Edit</button>
                              <button
                                type="button"
                                onClick={() => deleteDepartment(department)}
                                style={{ background: "#fff1f2", color: "#be123c", border: "1px solid #fecdd3", borderRadius: "8px", padding: "8px 12px", cursor: "pointer" }}
                              >Delete</button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        );

      case "subjects":
        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>{editingSubjectId !== null ? "Edit Subject" : "Add New Subject"}</h3>
                  <p>Create and maintain subject details, credits and department allocation.</p>
                </div>
              </div>

              <form className="admin-form" onSubmit={saveSubject}>
                <label>Subject Code</label>
                <input
                  type="text"
                  maxLength="30"
                  value={subjectForm.subjectCode}
                  onChange={(e) => setSubjectForm({ ...subjectForm, subjectCode: e.target.value.toUpperCase() })}
                  placeholder="Example: CS701"
                  required
                />

                <label>Subject Name</label>
                <input
                  type="text"
                  maxLength="150"
                  value={subjectForm.subjectName}
                  onChange={(e) => setSubjectForm({ ...subjectForm, subjectName: e.target.value })}
                  placeholder="Example: Machine Learning"
                  required
                />

                <label>Credits</label>
                <input
                  type="number"
                  min="0.1"
                  max="99.9"
                  step="0.1"
                  value={subjectForm.credits}
                  onChange={(e) => setSubjectForm({ ...subjectForm, credits: e.target.value })}
                  placeholder="Example: 3"
                  required
                />

                <label>Department</label>
                <select
                  value={subjectForm.departmentId}
                  onChange={(e) => setSubjectForm({ ...subjectForm, departmentId: e.target.value })}
                  required
                >
                  <option value="">Select department</option>
                  {departments.map((department) => (
                    <option key={department.departmentId} value={department.departmentId}>
                      {department.departmentName} ({department.departmentCode})
                    </option>
                  ))}
                </select>

                <div style={{ display: "flex", gap: "10px", flexWrap: "wrap", alignItems: "center" }}>
                  <button className="admin-primary-button" type="submit" disabled={subjectSaving}>
                    {subjectSaving ? "Saving..." : editingSubjectId !== null ? "Update Subject" : "Add Subject"}
                  </button>
                  {editingSubjectId !== null && (
                    <button className="admin-refresh" type="button" onClick={resetSubjectForm}>
                      Cancel Edit
                    </button>
                  )}
                </div>
              </form>

              {subjectMessage && <p className="admin-message" role="status">{subjectMessage}</p>}
            </div>

            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>Subject Records</h3>
                  <p>{subjects.length} subjects found in the database.</p>
                </div>
                <button className="admin-refresh" type="button" onClick={loadAdminData}>↻ Refresh</button>
              </div>

              {subjects.length === 0 ? (
                <p className="admin-empty">No subjects found. Add your first subject above.</p>
              ) : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>Subject ID</th>
                        <th>Subject Code</th>
                        <th>Subject Name</th>
                        <th>Credits</th>
                        <th>Department ID</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {subjects.map((subject) => (
                        <tr key={subject.subjectId}>
                          <td>{subject.subjectId}</td>
                          <td>{subject.subjectCode}</td>
                          <td>{subject.subjectName}</td>
                          <td>{subject.credits}</td>
                          <td>{subject.departmentId}</td>
                          <td>
                            <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                              <button className="admin-refresh" type="button" onClick={() => editSubject(subject)}>Edit</button>
                              <button
                                type="button"
                                onClick={() => deleteSubject(subject)}
                                style={{ background: "#fff1f2", color: "#be123c", border: "1px solid #fecdd3", borderRadius: "8px", padding: "8px 12px", cursor: "pointer" }}
                              >Delete</button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        );

      case "semesters":
        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>{editingSemesterId ? "Edit Semester" : "Add New Semester"}</h3>
                  <p>Manage academic semester numbers, academic years and dates.</p>
                </div>
              </div>

              <form className="admin-form" onSubmit={saveSemester}>
                <label>Semester Number</label>
                <input
                  type="number"
                  min="1"
                  max="12"
                  step="1"
                  value={semesterForm.semesterNumber}
                  onChange={(e) => setSemesterForm({ ...semesterForm, semesterNumber: e.target.value })}
                  placeholder="Example: 7"
                  required
                />

                <label>Academic Year</label>
                <input
                  type="text"
                  maxLength="20"
                  value={semesterForm.academicYear}
                  onChange={(e) => setSemesterForm({ ...semesterForm, academicYear: e.target.value })}
                  placeholder="Example: 2026-2027"
                  required
                />

                <label>Start Date</label>
                <input
                  type="date"
                  value={semesterForm.startDate}
                  onChange={(e) => setSemesterForm({ ...semesterForm, startDate: e.target.value })}
                />

                <label>End Date</label>
                <input
                  type="date"
                  min={semesterForm.startDate || undefined}
                  value={semesterForm.endDate}
                  onChange={(e) => setSemesterForm({ ...semesterForm, endDate: e.target.value })}
                />

                <div style={{ display: "flex", gap: "10px", flexWrap: "wrap", alignItems: "center" }}>
                  <button className="admin-primary-button" type="submit" disabled={semesterSaving}>
                    {semesterSaving ? "Saving..." : editingSemesterId ? "Update Semester" : "Add Semester"}
                  </button>
                  {editingSemesterId && (
                    <button className="admin-refresh" type="button" onClick={resetSemesterForm}>
                      Cancel Edit
                    </button>
                  )}
                </div>
              </form>

              {semesterMessage && <p className="admin-message" role="status">{typeof semesterMessage === "string" ? semesterMessage : JSON.stringify(semesterMessage)}</p>}
            </div>

            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>Semester Records</h3>
                  <p>{semesters.length} semesters found in the database.</p>
                </div>
                <button className="admin-refresh" type="button" onClick={loadAdminData}>↻ Refresh</button>
              </div>

              {semesters.length === 0 ? (
                <p className="admin-empty">No semesters found. Add your first semester above.</p>
              ) : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>Semester ID</th>
                        <th>Semester Number</th>
                        <th>Academic Year</th>
                        <th>Start Date</th>
                        <th>End Date</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {semesters.map((semester) => (
                        <tr key={semester.semesterId}>
                          <td>{semester.semesterId}</td>
                          <td>{semester.semesterNumber}</td>
                          <td>{semester.academicYear}</td>
                          <td>{semester.startDate || "—"}</td>
                          <td>{semester.endDate || "—"}</td>
                          <td>
                            <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                              <button className="admin-refresh" type="button" onClick={() => editSemester(semester)}>Edit</button>
                              <button type="button" onClick={() => deleteSemester(semester)} style={{ background: "#fff1f2", color: "#be123c", border: "1px solid #fecdd3", borderRadius: "8px", padding: "8px 12px", cursor: "pointer" }}>Delete</button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        );

      case "assignment":
        return (
          <>
            <div className="admin-panel">
              <h3>Assign Faculty to Student Enrollment</h3>
              <p>Enter an existing enrollment ID and select the faculty member responsible for that enrollment.</p>

              <form className="admin-form" onSubmit={assignFaculty}>
                <label>Enrollment ID</label>
                <input
                  type="number"
                  min="1"
                  value={assignmentForm.enrollmentId}
                  onChange={(e) => setAssignmentForm({
                    ...assignmentForm, enrollmentId: e.target.value
                  })}
                  placeholder="Enter student enrollment ID"
                  required
                />

                <label>Faculty Member</label>
                <select
                  value={assignmentForm.facultyId}
                  onChange={(e) => setAssignmentForm({
                    ...assignmentForm, facultyId: e.target.value
                  })}
                  required
                >
                  <option value="">Select faculty</option>
                  {faculty.map((member) => (
                    <option key={member.facultyId} value={member.facultyId}>
                      {member.employeeCode || member.fullName || `Faculty ${member.facultyId}`} (ID: {member.facultyId})
                    </option>
                  ))}
                </select>

                <button className="admin-primary-button" type="submit">
                  Assign Faculty
                </button>
              </form>

              {assignmentMessage && <p className="admin-message">{assignmentMessage}</p>}
            </div>

            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>Existing Faculty Assignments</h3>
                  <p>Select a faculty member to view their assigned enrollments.</p>
                </div>
              </div>
              <div className="admin-form">
                <label>Faculty Member</label>
                <select
                  value={selectedFacultyForAssignments}
                  onChange={(e) => {
                    setSelectedFacultyForAssignments(e.target.value);
                    loadFacultyAssignments(e.target.value);
                  }}
                >
                  <option value="">Select faculty to view assignments</option>
                  {faculty.map((member) => (
                    <option key={member.facultyId} value={member.facultyId}>
                      {member.employeeCode || member.fullName || `Faculty ${member.facultyId}`} (ID: {member.facultyId})
                    </option>
                  ))}
                </select>
              </div>

              {assignmentsLoading ? (
                <p className="admin-empty">Loading faculty assignments...</p>
              ) : !selectedFacultyForAssignments ? (
                <p className="admin-empty">Select a faculty member to view their assignments.</p>
              ) : facultyAssignments.length === 0 ? (
                <p className="admin-empty">No assignments found for this faculty member.</p>
              ) : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>Enrollment ID</th>
                        <th>Student ID</th>
                        <th>Subject ID</th>
                        <th>Semester ID</th>
                        <th>Faculty ID</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {facultyAssignments.map((item) => (
                        <tr key={item.enrollmentId}>
                          <td>{item.enrollmentId}</td>
                          <td>{item.studentId}</td>
                          <td>{item.subjectId}</td>
                          <td>{item.semesterId}</td>
                          <td>{item.facultyId}</td>
                          <td>
                            <button
                              type="button"
                              onClick={() => removeFacultyAssignment(item.enrollmentId)}
                              style={{ background: "#fff1f2", color: "#be123c", border: "1px solid #fecdd3", borderRadius: "8px", padding: "8px 12px", cursor: "pointer" }}
                            >
                              Remove
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        );

      case "import":
        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>Academic Data Import</h3>
                  <p>Choose a dataset and preview CSV or Excel records before any import action.</p>
                </div>
              </div>

              <form className="admin-form" onSubmit={previewImport}>
                <label htmlFor="import-type">Import Category</label>
                <select
                  id="import-type"
                  value={importType}
                  onChange={(e) => {
                    setImportType(e.target.value);
                    setImportResult(null);
                    setImportCommitted(false);
                    setImportMessage("");
                  }}
                  required
                >
                  <option value="students">Students</option>
                  <option value="enrollments">Student Enrollments</option>
                  <option value="attendance">Attendance</option>
                  <option value="marks">Marks</option>
                  <option value="subject_grades">Final Subject Grades / Previous Academic History</option>
                </select>

                {importType === "subject_grades" && <div className="admin-note">Required headers: enrollment_id, grade_letter, grade_point, backlog. Backlog must be true or false. Existing grade records are not overwritten.</div>}
                <label htmlFor="academic-import-file">Select CSV or Excel File</label>
                <input
                  id="academic-import-file"
                  type="file"
                  accept=".csv,.xls,.xlsx"
                  onChange={(e) => {
                    setImportFile(e.target.files?.[0] || null);
                    setImportResult(null);
                    setImportCommitted(false);
                    setImportMessage("");
                  }}
                  required
                />

                <button className="admin-primary-button" type="submit" disabled={importLoading}>
                  {importLoading ? "Validating File..." : "Preview & Validate"}
                </button>
              </form>

              {importMessage && <p className="admin-message">{importMessage}</p>}
              <div className="admin-note" style={{ marginTop: "16px" }}>
                First preview the file to validate every row. Records are saved only after you click the Import button below the validation results.
                Use the exact column headers required by the selected category.
              </div>
            </div>

            {importResult && (
              <div className="admin-panel">
                <div className="admin-panel-heading">
                  <div>
                    <h3>Validation Summary</h3>
                    <p>Results returned by the academic import validator.</p>
                  </div>
                </div>

                <div className="admin-stats">
                  <StatCard title="Total Rows" value={importResult.totalRows ?? 0} icon="▤" />
                  <StatCard title="Valid Rows" value={importResult.successfulRows ?? 0} icon="✓" />
                  <StatCard title="Invalid Rows" value={importResult.failedRows ?? 0} icon="!" />
                </div>

                {Number(importResult.failedRows ?? 0) > 0 ? (
                  <div className="admin-note" style={{ marginTop: "16px" }}>
                    Import is disabled because this file contains invalid rows. Correct the errors and preview the file again.
                  </div>
                ) : Number(importResult.successfulRows ?? 0) > 0 && !importCommitted ? (
                  <div style={{ marginTop: "16px" }}>
                    <button
                      className="admin-primary-button"
                      type="button"
                      onClick={commitImport}
                      disabled={importCommitLoading || importLoading}
                    >
                      {importCommitLoading ? "Importing Records..." : `Import ${importResult.successfulRows} Valid Row(s)`}
                    </button>
                    <p className="admin-note" style={{ marginTop: "10px" }}>
                      This will save the validated records to the database. Check the file carefully before continuing.
                    </p>
                  </div>
                ) : importCommitted ? (
                  <div
                    className="admin-note"
                    role="status"
                    aria-live="polite"
                    style={{
                      marginTop: "16px",
                      padding: "14px 16px",
                      border: "1px solid #9bd5b0",
                      borderRadius: "10px",
                      background: "#edf9f0",
                      color: "#176534",
                      fontWeight: 600
                    }}
                  >
                    ✓ Import successful! {importMessage || "The validated records were saved to the database."}
                  </div>
                ) : (
                  <div className="admin-note" style={{ marginTop: "16px" }}>
                    No valid data rows are available to import.
                  </div>
                )}

                <div className="admin-table-wrap" style={{ marginTop: "20px" }}>
                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>File Row</th>
                        <th>Validation Status</th>
                        <th>Errors</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(importResult.rowResults || []).map((row, index) => (
                        <tr key={`${row.rowNumber}-${index}`}>
                          <td>{row.rowNumber}</td>
                          <td>
                            <span className={`badge ${row.valid ? "bg-success" : "bg-danger"}`}>
                              {row.valid ? "Valid" : "Invalid"}
                            </span>
                          </td>
                          <td>
                            {row.errors?.length
                              ? row.errors.join("; ")
                              : "No validation errors"}
                          </td>
                        </tr>
                      ))}
                      {(!importResult.rowResults || importResult.rowResults.length === 0) && (
                        <tr>
                          <td colSpan="3">No data rows were returned for validation.</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </>
        );

      case "grades":
        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading"><div><h3>Final Subject Grade Entry</h3><p>Record the institution-approved grade and grade point for each student subject enrollment.</p></div><button className="admin-refresh" type="button" onClick={loadGradebook}>↻ Refresh</button></div>
              <form className="admin-form" onSubmit={saveGrade}>
                <label>Student / Subject / Semester Enrollment</label>
                <select value={gradeForm.enrollmentId} onChange={(e) => setGradeForm({ ...gradeForm, enrollmentId: e.target.value })} required>
                  <option value="">Select enrollment</option>
                  {gradeEnrollments.map((enrollment) => {
                    const student = students.find((item) => Number(item.studentId) === Number(enrollment.studentId));
                    const subject = subjects.find((item) => Number(item.subjectId) === Number(enrollment.subjectId));
                    return <option key={enrollment.enrollmentId} value={enrollment.enrollmentId}>
                      {student?.fullName || `Student ${enrollment.studentId}`} ({student?.rollNumber || "No roll no."}) — {subject?.subjectCode || `Subject ${enrollment.subjectId}`} — Semester {enrollment.semesterId}
                    </option>;
                  })}
                </select>
                <label>Grade Letter</label>
                <input value={gradeForm.gradeLetter} maxLength="5" onChange={(e) => setGradeForm({ ...gradeForm, gradeLetter: e.target.value.toUpperCase() })} placeholder="Example: O, A+, A" required />
                <label>Grade Point (0–10)</label>
                <input type="number" min="0" max="10" step="0.01" value={gradeForm.gradePoint} onChange={(e) => setGradeForm({ ...gradeForm, gradePoint: e.target.value })} required />
                <label style={{ display: "flex", alignItems: "center", gap: "8px" }}><input type="checkbox" checked={gradeForm.backlog} onChange={(e) => setGradeForm({ ...gradeForm, backlog: e.target.checked })} /> Backlog / not cleared</label>
                <div style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}><button className="admin-primary-button" type="submit">{editingGradeId !== null ? "Update Final Grade" : "Save Final Grade"}</button>{editingGradeId !== null && <button className="admin-refresh" type="button" onClick={() => { setEditingGradeId(null); setGradeForm({ enrollmentId: "", gradeLetter: "", gradePoint: "", backlog: false }); setGradeMessage(""); }}>Cancel Edit</button>}</div>
              </form>
              {gradeMessage && <p className="admin-message" role="status">{gradeMessage}</p>}
              <div className="admin-note" style={{ marginTop: "12px" }}>Confirmed project mappings: O = 10, A+ = 9, A = 8. Enter other grade points only according to the university's official grading rules. CGPA is calculated as Σ(grade point × subject credits) ÷ Σ(subject credits).</div>
            </div>
            <div className="admin-panel">
              <div className="admin-panel-heading"><div><h3>Enrollment Overview</h3><p>{gradeEnrollments.length} student-subject enrollments available for grade entry.</p></div></div>
              {gradeLoading ? <p className="admin-empty">Loading gradebook...</p> : <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Enrollment</th><th>Student</th><th>Roll Number</th><th>Subject</th><th>Semester</th></tr></thead><tbody>
                {gradeEnrollments.map((enrollment) => {
                  const student = students.find((item) => Number(item.studentId) === Number(enrollment.studentId));
                  const subject = subjects.find((item) => Number(item.subjectId) === Number(enrollment.subjectId));
                  return <tr key={enrollment.enrollmentId}><td>{enrollment.enrollmentId}</td><td>{student?.fullName || `Student ${enrollment.studentId}`}</td><td>{student?.rollNumber || "—"}</td><td>{subject?.subjectName || `Subject ${enrollment.subjectId}`}</td><td>{enrollment.semesterId}</td></tr>;
                })}
                {gradeEnrollments.length === 0 && <tr><td colSpan="5">No enrollments found. Create student-subject enrollments first.</td></tr>}
              </tbody></table></div>}
              <h4 style={{ marginTop: "24px", color: "#17345f" }}>Saved Final Grades</h4>
              <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Student</th><th>Subject</th><th>Semester</th><th>Grade</th><th>Point</th><th>Backlog</th><th>Actions</th></tr></thead><tbody>
                {gradeRecords.map((record) => {
                  const enrollment = gradeEnrollments.find((item) => Number(item.enrollmentId) === Number(record.enrollmentId));
                  const student = students.find((item) => Number(item.studentId) === Number(enrollment?.studentId));
                  return <tr key={record.subjectGradeId}><td>{student?.fullName || `Student ${enrollment?.studentId || "—"}`}</td><td>{record.subjectName}</td><td>{record.semesterId}</td><td>{record.gradeLetter}</td><td>{Number(record.gradePoint).toFixed(2)}</td><td>{record.backlog ? "Yes" : "No"}</td><td><div style={{ display: "flex", gap: "6px" }}><button className="admin-refresh" type="button" onClick={() => editGrade(record)}>Edit</button><button type="button" onClick={() => deleteGrade(record)} style={{ background: "#fff1f2", color: "#be123c", border: "1px solid #fecdd3", borderRadius: "8px", padding: "7px 10px", cursor: "pointer" }}>Delete</button></div></td></tr>;
                })}
                {gradeRecords.length === 0 && <tr><td colSpan="7">No final grades have been entered yet.</td></tr>}
              </tbody></table></div>
            </div>
          </>
        );

      case "analytics": {
        const support = analytics?.supportDistribution || {};
        const departmentsData = analytics?.departmentDistribution || [];
        const semestersData = analytics?.semesterPerformance || [];
        const subjectsData = analytics?.subjectPerformance || [];
        const assignmentsData = analytics?.assignmentAnalytics || {};
        const qualityData = analytics?.dataQuality || {};

        const formatPercent = (value) =>
          Number.isFinite(Number(value)) ? `${Number(value).toFixed(1)}%` : "—";

        const performanceBar = (value) => {
          const numericValue = Number(value);
          const validValue = Number.isFinite(numericValue)
            ? Math.max(0, Math.min(100, numericValue))
            : 0;

          return (
            <div style={{ minWidth: "110px" }}>
              <div style={{
                height: "8px",
                background: "#e8edf5",
                borderRadius: "20px",
                overflow: "hidden",
                marginBottom: "5px"
              }}>
                <div style={{
                  width: `${validValue}%`,
                  height: "100%",
                  background: "#2563eb",
                  borderRadius: "20px"
                }} />
              </div>
              <small>{formatPercent(value)}</small>
            </div>
          );
        };

        return (
          <>
            <div className="admin-panel">
              <div className="admin-panel-heading">
                <div>
                  <h3>Institution-wide Academic Analytics</h3>
                  <p>Live calculations from student, enrollment, attendance and marks records.</p>
                </div>
                <button
                  className="admin-refresh"
                  type="button"
                  onClick={loadAnalytics}
                  disabled={analyticsLoading}
                >
                  {analyticsLoading ? "Refreshing..." : "↻ Refresh Analytics"}
                </button>
              </div>

              {analyticsError && (
                <div className="admin-error" role="alert">{analyticsError}</div>
              )}

              {analyticsLoading && !analytics && (
                <p className="admin-loading">Loading institutional analytics...</p>
              )}

              {analytics && (
                <>
                  <div className="admin-stats">
                    <StatCard title="Total Students" value={analytics.totalStudents ?? 0} icon="♙" />
                    <StatCard title="Faculty Members" value={analytics.totalFaculty ?? 0} icon="♟" />
                    <StatCard title="Departments" value={analytics.totalDepartments ?? 0} icon="▦" />
                    <StatCard title="Subjects" value={analytics.totalSubjects ?? 0} icon="▣" />
                    <StatCard title="Semesters" value={analytics.totalSemesters ?? 0} icon="▤" />
                    <StatCard title="Enrollments" value={analytics.totalEnrollments ?? 0} icon="⇄" />
                  </div>

                  <div className="admin-stats">
                    <StatCard
                      title="Overall Attendance"
                      value={formatPercent(analytics.overallAttendancePercentage)}
                      icon="✓"
                    />
                    <StatCard
                      title="Overall Marks"
                      value={formatPercent(analytics.overallMarksPercentage)}
                      icon="▥"
                    />
                    <StatCard
                      title="Total Assignments"
                      value={assignmentsData.totalAssignments ?? 0}
                      icon="▧"
                    />
                    <StatCard
                      title="Upcoming Assignments"
                      value={assignmentsData.upcomingAssignments ?? 0}
                      icon="◷"
                    />
                  </div>

                  <div className="admin-panel">
                    <div className="admin-panel-heading">
                      <div>
                        <h3>Student Support Distribution</h3>
                        <p>Classification uses the current provisional attendance and marks thresholds.</p>
                      </div>
                    </div>
                    <div className="admin-stats">
                      <StatCard title="High Support" value={support.HIGH ?? 0} icon="!" />
                      <StatCard title="Moderate Support" value={support.MODERATE ?? 0} icon="△" />
                      <StatCard title="Low Support" value={support.LOW ?? 0} icon="✓" />
                      <StatCard title="No Academic Data" value={support.NO_DATA ?? 0} icon="—" />
                    </div>
                    <p className="admin-note">
                      {analytics.thresholdNote || "Support thresholds should be approved by the institution."}
                    </p>
                  </div>

                  <div className="admin-panel">
                    <div className="admin-panel-heading">
                      <div>
                        <h3>Department-wise Student Distribution</h3>
                        <p>Number of student profiles assigned to each department.</p>
                      </div>
                    </div>
                    {departmentsData.length === 0 ? (
                      <p className="admin-empty">No department data available.</p>
                    ) : (
                      <div className="admin-table-wrap">
                        <table className="admin-table">
                          <thead>
                            <tr>
                              <th>Department</th>
                              <th>Code</th>
                              <th>Students</th>
                            </tr>
                          </thead>
                          <tbody>
                            {departmentsData.map((item) => (
                              <tr key={item.departmentId}>
                                <td>{item.departmentName}</td>
                                <td>{item.departmentCode}</td>
                                <td>{item.studentCount ?? 0}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    )}
                  </div>

                  <div className="admin-panel">
                    <div className="admin-panel-heading">
                      <div>
                        <h3>Semester Performance</h3>
                        <p>Attendance and assessment marks by academic semester.</p>
                      </div>
                    </div>
                    {semestersData.length === 0 ? (
                      <p className="admin-empty">No semester performance data available.</p>
                    ) : (
                      <div className="admin-table-wrap">
                        <table className="admin-table">
                          <thead>
                            <tr>
                              <th>Semester</th>
                              <th>Academic Year</th>
                              <th>Enrollments</th>
                              <th>Attendance</th>
                              <th>Marks</th>
                            </tr>
                          </thead>
                          <tbody>
                            {semestersData.map((item) => (
                              <tr key={item.semesterId}>
                                <td>Semester {item.semesterNumber}</td>
                                <td>{item.academicYear}</td>
                                <td>{item.enrollmentCount ?? 0}</td>
                                <td>{Number(item.enrollmentCount) > 0 ? performanceBar(item.attendancePercentage) : "No Data"}</td>
                                <td>{Number(item.enrollmentCount) > 0 ? performanceBar(item.marksPercentage) : "No Data"}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    )}
                  </div>

                  <div className="admin-panel">
                    <div className="admin-panel-heading">
                      <div>
                        <h3>Subject-wise Performance</h3>
                        <p>Performance is shown only where student enrollments exist.</p>
                      </div>
                    </div>
                    {subjectsData.length === 0 ? (
                      <p className="admin-empty">No subject performance data available.</p>
                    ) : (
                      <div className="admin-table-wrap">
                        <table className="admin-table">
                          <thead>
                            <tr>
                              <th>Subject Code</th>
                              <th>Subject Name</th>
                              <th>Enrollments</th>
                              <th>Attendance</th>
                              <th>Marks</th>
                            </tr>
                          </thead>
                          <tbody>
                            {subjectsData.map((item) => (
                              <tr key={item.subjectId}>
                                <td>{item.subjectCode}</td>
                                <td>{item.subjectName}</td>
                                <td>{item.enrollmentCount ?? 0}</td>
                                <td>{Number(item.enrollmentCount) > 0 ? performanceBar(item.attendancePercentage) : "No Data"}</td>
                                <td>{Number(item.enrollmentCount) > 0 ? performanceBar(item.marksPercentage) : "No Data"}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    )}
                  </div>

                  <div className="admin-panel">
                    <div className="admin-panel-heading">
                      <div>
                        <h3>Data Quality</h3>
                        <p>Enrollment records that do not yet have academic activity recorded.</p>
                      </div>
                    </div>
                    <div className="admin-stats">
                      <StatCard
                        title="Without Attendance"
                        value={qualityData.enrollmentsWithoutAttendance ?? 0}
                        icon="◷"
                      />
                      <StatCard
                        title="Without Marks"
                        value={qualityData.enrollmentsWithoutMarks ?? 0}
                        icon="▤"
                      />
                    </div>
                  </div>

                  <div className="admin-panel">
                    <div className="admin-panel-heading">
                      <div>
                        <h3>Assignment Overview</h3>
                        <p>Assignment records and due dates currently available in the system.</p>
                      </div>
                    </div>
                    <p>
                      Completion tracking: <strong>Not available</strong>
                    </p>
                    <p className="admin-note">
                      {assignmentsData.completionNote ||
                        "Student submission status is not currently stored, so completion percentage cannot be calculated."}
                    </p>
                  </div>
                </>
              )}

              {!analytics && !analyticsLoading && !analyticsError && (
                <p className="admin-empty">Open this page to load analytics from the backend.</p>
              )}
            </div>
          </>
        );
      }

      case "settings":
        return (
          <div className="admin-panel">
            <div className="admin-panel-heading">
              <div>
                <h3>Support Settings</h3>
                <p>Configure the attendance and marks thresholds used for student support classification.</p>
              </div>
              <button
                className="admin-refresh"
                type="button"
                onClick={loadSupportSettings}
                disabled={settingsLoading || settingsSaving}
              >
                {settingsLoading ? "Loading..." : "↻ Refresh"}
              </button>
            </div>

            {settingsLoading ? (
              <p className="admin-loading">Loading support settings...</p>
            ) : (
              <form className="admin-form" onSubmit={saveSupportSettings}>
                <label htmlFor="attendance-threshold">Attendance Threshold (%)</label>
                <input
                  id="attendance-threshold"
                  type="number"
                  min="0"
                  max="100"
                  step="0.01"
                  value={supportSettings.attendanceThreshold}
                  onChange={(event) => setSupportSettings({
                    ...supportSettings,
                    attendanceThreshold: event.target.value
                  })}
                  placeholder="Example: 75"
                  required
                />

                <label htmlFor="marks-threshold">Marks Threshold (%)</label>
                <input
                  id="marks-threshold"
                  type="number"
                  min="0"
                  max="100"
                  step="0.01"
                  value={supportSettings.marksThreshold}
                  onChange={(event) => setSupportSettings({
                    ...supportSettings,
                    marksThreshold: event.target.value
                  })}
                  placeholder="Example: 40"
                  required
                />

                <button
                  className="admin-primary-button"
                  type="submit"
                  disabled={settingsSaving || settingsLoading}
                >
                  {settingsSaving ? "Saving..." : "Save Support Settings"}
                </button>
              </form>
            )}

            {settingsMessage && (
              <p className="admin-message" role="status">{settingsMessage}</p>
            )}
            {settingsError && (
              <div className="admin-error" role="alert">{settingsError}</div>
            )}

            <div className="admin-note" style={{ marginTop: "16px" }}>
              Values must be between 0 and 100. Changes are saved in the database
              and used by both Student Early Warning and Admin Analytics.
              Institutional approval is recommended before operational use.
            </div>
          </div>
        );

      case "reports":
        return (
          <>
          <div className="admin-panel">
            <h3>Administrator Analytics Report</h3>
            <p>Generate a PDF containing overall academic analytics, student support distribution, department and semester performance, subject performance, assignment analytics, and data-quality information.</p>
            <button
              className="admin-primary-button"
              type="button"
              onClick={downloadAdminReport}
              disabled={adminReportLoading}
            >
              {adminReportLoading ? "Generating Admin PDF..." : "Download Admin Analytics PDF"}
            </button>
            {adminReportMessage && (
              <p className="admin-message" role="status">{adminReportMessage}</p>
            )}
          </div>

          <div className="admin-panel">
            <h3>Student Academic Reports</h3>
            <p>Select a student to generate and download their academic performance PDF report.</p>
            <form className="admin-form" onSubmit={downloadStudentReport}>
              <label>Select Student</label>
              <select value={reportStudentId} onChange={(e) => setReportStudentId(e.target.value)} required>
                <option value="">Choose a student</option>
                {students.map((student) => <option key={student.studentId} value={student.studentId}>{student.fullName || "Student"} — {student.rollNumber} (ID: {student.studentId})</option>)}
              </select>
              <button className="admin-primary-button" type="submit" disabled={reportLoading || students.length === 0}>
                {reportLoading ? "Generating PDF..." : "Download Student PDF Report"}
              </button>
            </form>
            {reportMessage && <p className="admin-message" role="status">{reportMessage}</p>}
            <div className="admin-note" style={{ marginTop: "16px" }}>The report is generated by the backend using the selected student's academic records. Only authorized Admin sessions can access this page.</div>
          </div>
          </>
        );

      default:
        return renderDashboard();
    }
  };

  return (
    <div className="admin-layout">
      {sidebarOpen && (
        <button
          className="admin-mobile-overlay"
          onClick={() => setSidebarOpen(false)}
          aria-label="Close navigation"
        />
      )}

      <aside className={`admin-sidebar ${sidebarOpen ? "open" : ""}`}>
        <div className="admin-brand">
          <div className="admin-brand-icon">T</div>
          <div>
            <h2>TREKVERSE</h2>
            <span>ADMIN PORTAL</span>
          </div>
        </div>

        <div className="admin-nav-label">MAIN MENU</div>

        <nav className="admin-navigation">
          {menuItems.map((item) => (
            <button
              key={item.id}
              className={`admin-nav-item ${
                activePage === item.id ? "active" : ""
              }`}
              onClick={() => openPage(item.id)}
            >
              <span className="admin-nav-icon">{item.icon}</span>
              <span>{item.label}</span>
              {activePage === item.id && <span className="admin-active-mark" />}
            </button>
          ))}
        </nav>

        <button className="admin-logout" onClick={onLogout}>
          ↪ <span>Logout</span>
        </button>
      </aside>

      <main className="admin-main">
        <header className="admin-topbar">
          <button
            className="admin-menu-toggle"
            onClick={() => setSidebarOpen(true)}
            aria-label="Open navigation"
          >
            ☰
          </button>

          <div>
            <h2>{currentTitle}</h2>
            <p>Academic Performance Monitoring System</p>
          </div>

          <div className="admin-user">
            <div className="admin-avatar">
              {(user?.fullName || "A").charAt(0).toUpperCase()}
            </div>
            <div className="admin-user-info">
              <strong>{user?.fullName}</strong>
              <span>Administrator</span>
            </div>
          </div>
        </header>

        <section className="admin-content">
          {pageError && <div className="admin-error">{pageError}</div>}
          {loading && (
            <div className="admin-loading">Loading academic records...</div>
          )}
          {renderPage()}
        </section>

        <footer className="admin-footer">
          TREKVERSE · Academic Performance Monitoring System
        </footer>
      </main>
    </div>
  );
}

function StatCard({ title, value, icon }) {
  return (
    <div className="admin-stat-card">
      <div className="admin-stat-top">
        <span>{title}</span>
        <span className="admin-stat-icon">{icon}</span>
      </div>
      <strong>{value}</strong>
      <small>Records in the system</small>
    </div>
  );
}

export default AdminDashboard;
