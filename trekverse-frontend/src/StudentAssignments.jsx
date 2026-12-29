import React, { useCallback, useEffect, useState } from "react";

const MAX_FILE_SIZE = 10 * 1024 * 1024;
const ALLOWED_EXTENSIONS = ["pdf", "doc", "docx"];

function getStatusClass(status) {
  const value = String(status || "PENDING").toUpperCase();
  if (value === "GRADED") return "bg-success";
  if (value === "LATE") return "bg-warning text-dark";
  if (value === "SUBMITTED") return "bg-primary";
  return "bg-secondary";
}

function formatDate(value) {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export default function StudentAssignments({ api }) {
  const [assignments, setAssignments] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [completion, setCompletion] = useState(null);
  const [selectedFiles, setSelectedFiles] = useState({});
  const [loading, setLoading] = useState(true);
  const [uploadingId, setUploadingId] = useState(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [assignmentResult, submissionResult, completionResult] = await Promise.all([
        api.get("/api/student/assignments/available"),
        api.get("/api/student/assignments/my-submissions"),
        api.get("/api/student/assignments/completion")
      ]);
      const available = Array.isArray(assignmentResult.data) ? assignmentResult.data : [];
      const submittedRows = Array.isArray(submissionResult.data) ? submissionResult.data : [];
      const submissionsByAssignment = new Map(
        submittedRows.map((row) => [String(row.assignmentId), row])
      );

      const mergedAssignments = available.map((assignment) => {
        const submission = submissionsByAssignment.get(String(assignment.assignmentId));
        return {
          ...assignment,
          ...(submission || {}),
          assignmentId: assignment.assignmentId,
          assignmentTitle: assignment.assignmentTitle,
          subjectId: assignment.subjectId,
          dueDate: assignment.dueDate,
          maximumMarks: assignment.maximumMarks,
          description: assignment.description,
          fileOriginalName: submission?.fileOriginalName || null
        };
      });

      setAssignments(mergedAssignments);
      setSubmissions(submittedRows);
      setCompletion(completionResult.data || null);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load your assignment information.");
    } finally {
      setLoading(false);
    }
  }, [api]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleFileChange = (assignmentId, file) => {
    setError("");
    setMessage("");
    if (!file) {
      setSelectedFiles((current) => ({ ...current, [assignmentId]: null }));
      return;
    }

    const extension = file.name.split(".").pop().toLowerCase();
    if (!ALLOWED_EXTENSIONS.includes(extension)) {
      setError("Please select a PDF, DOC or DOCX file.");
      setSelectedFiles((current) => ({ ...current, [assignmentId]: null }));
      return;
    }
    if (file.size > MAX_FILE_SIZE) {
      setError("File size must not exceed 10 MB.");
      setSelectedFiles((current) => ({ ...current, [assignmentId]: null }));
      return;
    }
    setSelectedFiles((current) => ({ ...current, [assignmentId]: file }));
  };

  const submitAssignment = async (assignmentId) => {
    const file = selectedFiles[assignmentId];
    if (!file) {
      setError("Choose a PDF, DOC or DOCX file before submitting.");
      return;
    }

    const formData = new FormData();
    formData.append("file", file);
    setUploadingId(assignmentId);
    setError("");
    setMessage("");
    try {
      await api.post(`/api/student/assignments/${assignmentId}/submit`, formData, {
        });
      setMessage("Assignment uploaded successfully.");
      setSelectedFiles((current) => ({ ...current, [assignmentId]: null }));
      await loadData();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to upload this assignment.");
    } finally {
      setUploadingId(null);
    }
  };

  const isSubmitted = (status) => ["SUBMITTED", "LATE", "GRADED", "COMPLETED"].includes(String(status || "").toUpperCase());

  return (
    <section className="mt-4 p-4 bg-white rounded-3 shadow-sm">
      <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
        <div>
          <h4 className="mb-1" style={{ color: "#17345f" }}>My Assignments</h4>
          <p className="text-secondary mb-0">View assignments from your enrolled subjects, upload your work and check your grades.</p>
        </div>
        <button className="btn btn-outline-primary btn-sm" type="button" onClick={loadData} disabled={loading}>
          {loading ? "Refreshing..." : "Refresh Assignments"}
        </button>
      </div>

      {completion && (
        <div className="row g-3 mb-4">
          <div className="col-12 col-md-4"><div className="border rounded-3 p-3 h-100"><div className="text-secondary small">Submission records</div><h3 className="mb-0">{completion.totalSubmissionRecords ?? 0}</h3></div></div>
          <div className="col-12 col-md-4"><div className="border rounded-3 p-3 h-100"><div className="text-secondary small">Completed assignments</div><h3 className="mb-0">{completion.completedAssignments ?? 0}</h3></div></div>
          <div className="col-12 col-md-4"><div className="border rounded-3 p-3 h-100"><div className="text-secondary small">Completion</div><h3 className="mb-0">{Number(completion.completionPercentage || 0).toFixed(1)}%</h3></div></div>
        </div>
      )}

      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {message && <div className="alert alert-success" role="status">{message}</div>}

      <h5 className="mb-3">Available assignments</h5>
      {loading ? (
        <p className="text-secondary">Loading assignments...</p>
      ) : assignments.length === 0 ? (
        <div className="alert alert-info">No assignments are available for your enrolled subjects yet.</div>
      ) : (
        <div className="row g-3">
          {assignments.map((assignment) => {
            const submitted = isSubmitted(assignment.status);
            const file = selectedFiles[assignment.assignmentId];
            return (
              <div className="col-12" key={assignment.assignmentId}>
                <div className="border rounded-3 p-3">
                  <div className="d-flex justify-content-between align-items-start flex-wrap gap-2">
                    <div>
                      <h5 className="mb-1">{assignment.assignmentTitle || `Assignment #${assignment.assignmentId}`}</h5>
                      <div className="small text-secondary">Assignment #{assignment.assignmentId} · Subject #{assignment.subjectId}</div>
                    </div>
                    <span className={`badge ${getStatusClass(assignment.status)}`}>{assignment.status || "PENDING"}</span>
                  </div>
                  {assignment.description && <p className="mt-2 mb-2">{assignment.description}</p>}
                  <div className="small text-secondary mb-3">
                    Due date: {assignment.dueDate || "Not specified"} · Maximum marks: {assignment.maximumMarks ?? "—"}
                  </div>

                  {submitted ? (
                    <div className="alert alert-light border mb-0">
                      <div><strong>Submission:</strong> {assignment.fileOriginalName || "Recorded"}</div>
                      <div><strong>Submitted on:</strong> {formatDate(assignment.submissionDate)}</div>
                      {assignment.marksObtained != null && <div><strong>Marks:</strong> {assignment.marksObtained} / {assignment.maximumMarks ?? "—"}</div>}
                      {assignment.feedback && <div><strong>Faculty feedback:</strong> {assignment.feedback}</div>}
                    </div>
                  ) : (
                    <div className="row g-2 align-items-end">
                      <div className="col-12 col-md-8">
                        <label className="form-label" htmlFor={`assignment-file-${assignment.assignmentId}`}>Upload PDF / DOC / DOCX (maximum 10 MB)</label>
                        <input
                          id={`assignment-file-${assignment.assignmentId}`}
                          className="form-control"
                          type="file"
                          accept=".pdf,.doc,.docx,application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                          onChange={(event) => handleFileChange(assignment.assignmentId, event.target.files?.[0] || null)}
                        />
                        {file && <div className="small text-secondary mt-1">Selected: {file.name}</div>}
                      </div>
                      <div className="col-12 col-md-4">
                        <button className="btn btn-primary w-100" type="button" disabled={!file || uploadingId === assignment.assignmentId} onClick={() => submitAssignment(assignment.assignmentId)}>
                          {uploadingId === assignment.assignmentId ? "Uploading..." : "Submit Assignment"}
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      <hr className="my-4" />
      <h5 className="mb-3">My submission history</h5>
      {loading ? <p className="text-secondary">Loading submission history...</p> : submissions.length === 0 ? (
        <div className="alert alert-light border">You have not submitted any assignments yet.</div>
      ) : (
        <div className="table-responsive">
          <table className="table table-hover align-middle">
            <thead className="table-light"><tr><th>Submission ID</th><th>Assignment ID</th><th>Submitted on</th><th>Status</th><th>Marks</th><th>Faculty feedback</th></tr></thead>
            <tbody>
              {submissions.map((submission) => (
                <tr key={submission.submissionId}>
                  <td>{submission.submissionId}</td>
                  <td>{submission.assignmentId}</td>
                  <td>{formatDate(submission.submissionDate)}</td>
                  <td><span className={`badge ${getStatusClass(submission.status)}`}>{submission.status || "SUBMITTED"}</span></td>
                  <td>{submission.marksObtained ?? "Not graded"}</td>
                  <td>{submission.feedback || "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
