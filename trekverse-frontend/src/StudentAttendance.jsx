
import React, { useEffect, useState } from "react";

export default function StudentAttendance({ api }) {
  const [attendance, setAttendance] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    const loadAttendance = async () => {
      try {
        setLoading(true);
        setError("");

        const response = await api.get(
          "/api/student-attendance/my-records"
        );

        if (active) setAttendance(response.data);
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
            "Unable to load attendance records."
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    };

    if (api) loadAttendance();

    return () => {
      active = false;
    };
  }, [api]);

  if (loading) {
    return <div className="card p-4 mt-4">Loading attendance...</div>;
  }

  if (error) {
    return <div className="alert alert-danger mt-4">{error}</div>;
  }

  if (!attendance) {
    return <div className="alert alert-info mt-4">No attendance information available.</div>;
  }

  const subjects = Array.isArray(attendance)
    ? attendance
    : attendance.subjects || attendance.records || [];

  const totalClasses = Number(attendance.totalClasses ?? 0);
  const presentDays = Number(attendance.presentDays ?? attendance.totalPresent ?? 0);
  const absentDays = Number(attendance.absentDays ?? attendance.totalAbsent ?? 0);

  const overallPercentage =
    attendance.overallPercentage ??
    attendance.attendancePercentage ??
    (totalClasses > 0
      ? (presentDays / totalClasses) * 100
      : 0);

  const percentage = Number(overallPercentage) || 0;

  const cardStyle = {
    background: "#ffffff",
    border: "1px solid #e8edf5",
    borderRadius: "14px",
    padding: "20px",
    boxShadow: "0 3px 12px rgba(20,45,80,0.05)"
  };

  const getPercentage = (subject) => {
    const value =
      subject.attendancePercentage ??
      subject.percentage ??
      subject.attendancePercent;

    if (value !== undefined && value !== null) {
      return Number(value) || 0;
    }

    const total = Number(subject.totalClasses ?? 0);
    const present = Number(subject.presentDays ?? subject.presentCount ?? 0);

    return total > 0 ? (present / total) * 100 : 0;
  };

  return (
    <section className="mt-4" style={{ color: "#17345f" }}>
      <div className="mb-4">
        <h3 className="fw-bold mb-1">My Attendance</h3>
        <p className="text-secondary mb-0">
          Overall and subject-wise attendance records.
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-md-3 col-sm-6">
          <div style={cardStyle}>
            <div className="text-secondary small">Overall Attendance</div>
            <h3 className="fw-bold mt-2 mb-0">
              {percentage.toFixed(1)}%
            </h3>
          </div>
        </div>

        <div className="col-md-3 col-sm-6">
          <div style={cardStyle}>
            <div className="text-secondary small">Total Classes</div>
            <h3 className="fw-bold mt-2 mb-0">{totalClasses}</h3>
          </div>
        </div>

        <div className="col-md-3 col-sm-6">
          <div style={cardStyle}>
            <div className="text-secondary small">Present</div>
            <h3 className="fw-bold text-success mt-2 mb-0">
              {presentDays}
            </h3>
          </div>
        </div>

        <div className="col-md-3 col-sm-6">
          <div style={cardStyle}>
            <div className="text-secondary small">Absent</div>
            <h3 className="fw-bold text-danger mt-2 mb-0">
              {absentDays}
            </h3>
          </div>
        </div>
      </div>

      <div className="card border-0 shadow-sm">
        <div className="card-body">
          <h5 className="fw-bold mb-3">Subject-wise Attendance</h5>

          {subjects.length === 0 ? (
            <div className="alert alert-info mb-0">
              No subject-wise attendance records found.
            </div>
          ) : (
            <div className="table-responsive">
              <table className="table table-hover align-middle">
                <thead className="table-light">
                  <tr>
                    <th>Subject Code</th>
                    <th>Subject Name</th>
                    <th>Total Classes</th>
                    <th>Present</th>
                    <th>Absent</th>
                    <th>Attendance</th>
                  </tr>
                </thead>
                <tbody>
                  {subjects.map((subject, index) => {
                    const total = Number(subject.totalClasses ?? 0);
                    const present = Number(
                      subject.presentDays ?? subject.presentCount ?? 0
                    );
                    const absent = Number(
                      subject.absentDays ?? subject.absentCount ??
                      Math.max(0, total - present)
                    );
                    const percent = getPercentage(subject);

                    return (
                      <tr key={subject.subjectId ?? index}>
                        <td>{subject.subjectCode || "—"}</td>
                        <td>{subject.subjectName || subject.name || "—"}</td>
                        <td>{total}</td>
                        <td className="text-success fw-semibold">{present}</td>
                        <td className="text-danger fw-semibold">{absent}</td>
                        <td style={{ minWidth: "150px" }}>
                          <div className="d-flex justify-content-between mb-1">
                            <strong>{percent.toFixed(1)}%</strong>
                            <span className="small text-secondary">
                              {percent >= 75 ? "Good" : "Low"}
                            </span>
                          </div>
                          <div
                            className="progress"
                            style={{ height: "8px" }}
                          >
                            <div
                              className={`progress-bar ${
                                percent >= 75 ? "bg-success" : "bg-danger"
                              }`}
                              role="progressbar"
                              style={{
                                width: `${Math.min(100, Math.max(0, percent))}%`
                              }}
                              aria-valuenow={percent}
                              aria-valuemin="0"
                              aria-valuemax="100"
                            />
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
