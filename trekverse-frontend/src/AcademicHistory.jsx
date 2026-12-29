
import React, { useEffect, useState } from "react";

export default function AcademicHistory({ api }) {
  const [history, setHistory] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    const loadHistory = async () => {
      try {
        setLoading(true);
        setError("");

        const response = await api.get(
          "/api/academic-history/my-history"
        );

        if (active) setHistory(response.data);
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
            "Unable to load academic history."
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    };

    if (api) loadHistory();

    return () => {
      active = false;
    };
  }, [api]);

  const number = (value) =>
    value === null || value === undefined
      ? "—"
      : Number(value).toFixed(2);

  if (loading) {
    return <div className="card p-4 mt-4">Loading academic history...</div>;
  }

  if (error) {
    return <div className="alert alert-danger mt-4">{error}</div>;
  }

  if (!history) {
    return <div className="alert alert-info mt-4">No academic history available.</div>;
  }

  const currentSemester = history.currentSemester ||
    history.semesters?.[history.semesters.length - 1];

  const subjects = history.registeredSubjects ||
    currentSemester?.subjects || [];

  const studentName =
    history.studentName ||
    history.name ||
    history.fullName ||
    "—";

  const studentId =
    history.studentId ||
    history.rollNumber ||
    history.registrationNumber ||
    "—";

  const cgpa =
    history.overallCgpa ?? history.cgpa;

  const sgpa =
    history.currentSgpa ?? currentSemester?.sgpa ?? history.sgpa;

  const semesterNumber =
    history.currentSemesterNumber ??
    currentSemester?.semesterNumber ??
    "—";

  const academicYear =
    history.currentAcademicYear ??
    currentSemester?.academicYear ??
    "—";

  const infoCard = {
    background: "#ffffff",
    borderRadius: "14px",
    padding: "20px",
    border: "1px solid #e8edf5",
    boxShadow: "0 3px 12px rgba(20,45,80,0.05)"
  };

  return (
    <section className="mt-4" style={{ color: "#17345f" }}>
      <div className="mb-4">
        <h3 className="fw-bold mb-1">Academic History</h3>
        <p className="text-secondary mb-0">
          Your current academic information and registered subjects.
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-md-4 col-sm-6">
          <div style={infoCard}>
            <div className="text-secondary small">Student ID Number</div>
            <h5 className="fw-bold mt-2 mb-0">{studentId}</h5>
          </div>
        </div>

        <div className="col-md-4 col-sm-6">
          <div style={infoCard}>
            <div className="text-secondary small">Student Name</div>
            <h5 className="fw-bold mt-2 mb-0">{studentName}</h5>
          </div>
        </div>

        <div className="col-md-4 col-sm-6">
          <div style={infoCard}>
            <div className="text-secondary small">Current Semester</div>
            <h5 className="fw-bold mt-2 mb-0">
              {semesterNumber === "—" ? "—" : `Semester ${semesterNumber}`}
            </h5>
          </div>
        </div>

        <div className="col-md-3 col-sm-6">
          <div style={infoCard}>
            <div className="text-secondary small">Academic Year</div>
            <h5 className="fw-bold mt-2 mb-0">{academicYear}</h5>
          </div>
        </div>

        <div className="col-md-3 col-sm-6">
          <div style={infoCard}>
            <div className="text-secondary small">CGPA</div>
            <h4 className="fw-bold mt-2 mb-0">{number(cgpa)}</h4>
          </div>
        </div>

        <div className="col-md-3 col-sm-6">
          <div style={infoCard}>
            <div className="text-secondary small">SGPA</div>
            <h4 className="fw-bold mt-2 mb-0">{number(sgpa)}</h4>
          </div>
        </div>
      </div>

      <div className="card border-0 shadow-sm">
        <div className="card-body">
          <h5 className="fw-bold mb-3">Registered Subjects</h5>

          {subjects.length === 0 ? (
            <div className="alert alert-info mb-0">
              No registered subjects found for the current semester.
            </div>
          ) : (
            <div className="table-responsive">
              <table className="table table-hover align-middle mb-0">
                <thead className="table-light">
                  <tr>
                    <th>Subject Code</th>
                    <th>Subject Name</th>
                    <th>Credits</th>
                  </tr>
                </thead>
                <tbody>
                  {subjects.map((subject, index) => (
                    <tr key={subject.subjectId ?? index}>
                      <td>{subject.subjectCode || "—"}</td>
                      <td>{subject.subjectName || subject.name || "—"}</td>
                      <td>{subject.credits ?? "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
