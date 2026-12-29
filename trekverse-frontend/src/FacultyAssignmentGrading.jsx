import React, { useEffect, useMemo, useState } from "react";

function FacultyAssignmentGrading({ api }) {
  const [assignments, setAssignments] = useState([]);
  const [selectedAssignmentId, setSelectedAssignmentId] = useState("");
  const [submissions, setSubmissions] = useState([]);
  const [loadingAssignments, setLoadingAssignments] = useState(true);
  const [loadingSubmissions, setLoadingSubmissions] = useState(false);
  const [savingId, setSavingId] = useState(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [grades, setGrades] = useState({});
  const [assignedSubjects, setAssignedSubjects] = useState([]);
  const [newAssignment, setNewAssignment] = useState({ subjectId: "", assignmentTitle: "", description: "", dueDate: "", maximumMarks: "" });
  const [creatingAssignment, setCreatingAssignment] = useState(false);

  const selectedAssignment = useMemo(
    () => assignments.find((item) => String(item.assignmentId) === String(selectedAssignmentId)),
    [assignments, selectedAssignmentId]
  );

  const subjectLabelById = useMemo(() => {
    const labels = {};
    assignedSubjects.forEach((subject) => {
      labels[String(subject.subjectId)] =
        `${subject.subjectName || `Subject #${subject.subjectId}`} — Semester ${subject.semesterNumber ?? "—"}${subject.academicYear ? ` (${subject.academicYear})` : ""}`;
    });
    return labels;
  }, [assignedSubjects]);

  const loadAssignments = async () => {
    setError("");
    try {
      const response = await api.get("/api/faculty/assignment-submissions/assignments");
      const rows = Array.isArray(response.data) ? response.data : [];
      setAssignments(rows);
      if (rows.length && !selectedAssignmentId) {
        setSelectedAssignmentId(String(rows[0].assignmentId));
      }
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load your assignments.");
    } finally {
      setLoadingAssignments(false);
    }
  };

  const loadSubmissions = async (assignmentId) => {
    if (!assignmentId) {
      setSubmissions([]);
      return;
    }
    setLoadingSubmissions(true);
    setError("");
    setMessage("");
    try {
      const response = await api.get(`/api/faculty/assignment-submissions/${assignmentId}`);
      const rows = Array.isArray(response.data) ? response.data : [];
      setSubmissions(rows);
      const nextGrades = {};
      rows.forEach((row) => {
        nextGrades[row.submissionId] = {
          marksObtained: row.marksObtained ?? "",
          feedback: row.feedback ?? ""
        };
      });
      setGrades(nextGrades);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load assignment submissions.");
      setSubmissions([]);
    } finally {
      setLoadingSubmissions(false);
    }
  };

  useEffect(() => {
    loadAssignments();
    api.get("/api/faculty/assignment-submissions/subjects")
      .then(response => setAssignedSubjects(Array.isArray(response.data) ? response.data : []))
      .catch((err) => {
        setAssignedSubjects([]);
        setError(err.response?.data?.message || "Unable to load assigned subjects.");
      });
  }, []);

  useEffect(() => {
    if (selectedAssignmentId) loadSubmissions(selectedAssignmentId);
  }, [selectedAssignmentId]);

  const updateGradeField = (submissionId, field, value) => {
    setGrades((current) => ({
      ...current,
      [submissionId]: { ...(current[submissionId] || {}), [field]: value }
    }));
  };

  const saveGrade = async (submission) => {
    const grade = grades[submission.submissionId] || {};
    const marks = Number(grade.marksObtained);
    const maximum = Number(selectedAssignment?.maximumMarks);

    if (grade.marksObtained === "" || !Number.isFinite(marks) || marks < 0) {
      setError("Enter valid marks greater than or equal to zero.");
      return;
    }
    if (Number.isFinite(maximum) && marks > maximum) {
      setError(`Marks cannot be greater than ${maximum}.`);
      return;
    }
    if ((grade.feedback || "").length > 1000) {
      setError("Feedback cannot exceed 1000 characters.");
      return;
    }

    setSavingId(submission.submissionId);
    setError("");
    setMessage("");
    try {
      await api.put(
        `/api/faculty/assignment-submissions/${submission.submissionId}/grade`,
        { marksObtained: marks, feedback: (grade.feedback || "").trim() }
      );
      setMessage(`Grade saved for submission #${submission.submissionId}.`);
      await loadSubmissions(selectedAssignmentId);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to save this grade.");
    } finally {
      setSavingId(null);
    }
  };

  const createAssignment = async (event) => {
    event.preventDefault(); setError(""); setMessage(""); setCreatingAssignment(true);
    try {
      await api.post("/api/faculty/assignment-submissions/assignments", {
        subjectId: Number(newAssignment.subjectId), assignmentTitle: newAssignment.assignmentTitle,
        description: newAssignment.description, dueDate: newAssignment.dueDate || null,
        maximumMarks: Number(newAssignment.maximumMarks)
      });
      setMessage("Assignment created successfully.");
      setNewAssignment({ subjectId: "", assignmentTitle: "", description: "", dueDate: "", maximumMarks: "" });
      await loadAssignments();
    } catch (err) { setError(err.response?.data?.message || "Unable to create assignment."); }
    finally { setCreatingAssignment(false); }
  };

  const formatDate = (value) => {
    if (!value) return "—";
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
  };

  return (
    <section className="mt-4 p-4 bg-white rounded-4 shadow-sm" style={{ border: "1px solid #e7edf5" }}>
      <div className="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-3">
        <div>
          <h4 className="mb-1" style={{ color: "#17345f", fontWeight: 700 }}>Assignment Grading</h4>
          <p className="text-secondary mb-0">Review submitted work, enter marks, and provide faculty feedback.</p>
        </div>
        <button className="btn btn-outline-primary btn-sm" type="button" onClick={() => selectedAssignmentId ? loadSubmissions(selectedAssignmentId) : loadAssignments()} disabled={loadingAssignments || loadingSubmissions}>
          Refresh
        </button>
      </div>

      <form onSubmit={createAssignment} className="border rounded-3 p-3 mb-4">
        <h5 className="mb-3">Create Assignment</h5>
        <div className="row g-2">
          <div className="col-md-3"><label className="form-label">Assigned subject</label><select className="form-select" required value={newAssignment.subjectId} onChange={e=>setNewAssignment(v=>({...v,subjectId:e.target.value}))}><option value="">Select subject</option>{assignedSubjects.map((subject) => (
              <option key={`${subject.subjectId}-${subject.semesterId}`} value={subject.subjectId}>
                {subjectLabelById[String(subject.subjectId)]}
              </option>
            ))}</select></div>
          <div className="col-md-5"><label className="form-label">Title</label><input className="form-control" maxLength="150" required value={newAssignment.assignmentTitle} onChange={e=>setNewAssignment(v=>({...v,assignmentTitle:e.target.value}))}/></div>
          <div className="col-md-2"><label className="form-label">Due date</label><input className="form-control" type="date" value={newAssignment.dueDate} onChange={e=>setNewAssignment(v=>({...v,dueDate:e.target.value}))}/></div>
          <div className="col-md-2"><label className="form-label">Maximum marks</label><input className="form-control" type="number" min="0.01" step="0.01" required value={newAssignment.maximumMarks} onChange={e=>setNewAssignment(v=>({...v,maximumMarks:e.target.value}))}/></div>
          <div className="col-12"><label className="form-label">Description / instructions</label><textarea className="form-control" rows="2" maxLength="2000" value={newAssignment.description} onChange={e=>setNewAssignment(v=>({...v,description:e.target.value}))}/></div>
          <div className="col-12"><button className="btn btn-primary" disabled={creatingAssignment || assignedSubjects.length === 0}>{creatingAssignment?"Creating...":"Create Assignment"}</button>{assignedSubjects.length === 0 && <small className="text-secondary ms-2">No assigned subjects found.</small>}</div>
        </div>
      </form>
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {message && <div className="alert alert-success" role="status">{message}</div>}

      {loadingAssignments ? (
        <p className="text-secondary">Loading assignments...</p>
      ) : assignments.length === 0 ? (
        <div className="alert alert-light border mb-0">No assignments are currently linked to your assigned subjects.</div>
      ) : (
        <>
          <div className="row g-3 align-items-end mb-3">
            <div className="col-md-8">
              <label className="form-label fw-semibold" htmlFor="faculty-assignment-select">Select assignment</label>
              <select id="faculty-assignment-select" className="form-select" value={selectedAssignmentId} onChange={(event) => setSelectedAssignmentId(event.target.value)}>
                {assignments.map((assignment) => (
                  <option key={assignment.assignmentId} value={assignment.assignmentId}>
                    {assignment.assignmentTitle} ({subjectLabelById[String(assignment.subjectId)] || `Subject #${assignment.subjectId}`})
                  </option>
                ))}
              </select>
            </div>
            <div className="col-md-4">
              <div className="small text-secondary">Maximum marks</div>
              <div className="fw-bold">{selectedAssignment?.maximumMarks ?? "Not specified"}</div>
            </div>
          </div>

          {loadingSubmissions ? (
            <p className="text-secondary">Loading submissions...</p>
          ) : submissions.length === 0 ? (
            <div className="alert alert-light border mb-0">No submissions have been received for this assignment yet.</div>
          ) : (
            <div className="table-responsive">
              <table className="table table-hover align-middle">
                <thead className="table-light">
                  <tr>
                    <th>Submission</th>
                    <th>Uploaded file</th>
                    <th>Student ID</th>
                    <th>Submitted on</th>
                    <th>Status</th>
                    <th style={{ minWidth: 130 }}>Marks</th>
                    <th style={{ minWidth: 230 }}>Faculty feedback</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {submissions.map((submission) => {
                    const grade = grades[submission.submissionId] || {};
                    const isGraded = String(submission.status || "").toUpperCase() === "GRADED";
                    return (
                      <tr key={submission.submissionId}>
                        <td>#{submission.submissionId}</td>
                        <td>{submission.fileOriginalName ? <a href={`http://localhost:8080/api/faculty/assignment-submissions/submission/${submission.submissionId}/file`} target="_blank" rel="noreferrer">{submission.fileOriginalName}</a> : "No file"}</td>
                        <td>{submission.studentId}</td>
                        <td>{formatDate(submission.submissionDate)}</td>
                        <td><span className={`badge ${isGraded ? "bg-success" : "bg-warning text-dark"}`}>{submission.status || "SUBMITTED"}</span></td>
                        <td>
                          <input className="form-control form-control-sm" type="number" min="0" max={selectedAssignment?.maximumMarks ?? undefined} step="0.01" value={grade.marksObtained} onChange={(event) => updateGradeField(submission.submissionId, "marksObtained", event.target.value)} aria-label={`Marks for submission ${submission.submissionId}`} />
                        </td>
                        <td>
                          <textarea className="form-control form-control-sm" rows="2" maxLength={1000} value={grade.feedback} onChange={(event) => updateGradeField(submission.submissionId, "feedback", event.target.value)} placeholder="Optional feedback" aria-label={`Feedback for submission ${submission.submissionId}`} />
                          <small className="text-secondary">{(grade.feedback || "").length}/1000</small>
                        </td>
                        <td>
                          <button className="btn btn-primary btn-sm" type="button" onClick={() => saveGrade(submission)} disabled={savingId === submission.submissionId || !submission.submissionDate}>
                            {savingId === submission.submissionId ? "Saving..." : isGraded ? "Update grade" : "Save grade"}
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
      <p className="small text-secondary mt-3 mb-0">Only students enrolled in the selected subject and assigned to you are returned by the faculty grading service.</p>
    </section>
  );
}

export default FacultyAssignmentGrading;
