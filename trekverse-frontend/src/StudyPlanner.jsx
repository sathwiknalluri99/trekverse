import React, { useCallback, useEffect, useMemo, useState } from "react";

const EMPTY_FORM = {
  goalTitle: "",
  description: "",
  plannedDate: new Date().toISOString().slice(0, 10),
  plannedHours: "",
};

const STATUS_OPTIONS = ["PENDING", "IN_PROGRESS", "COMPLETED"];

export default function StudyPlanner({ api }) {
  const [plans, setPlans] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [filter, setFilter] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const loadPlans = useCallback(async () => {
    if (!api) {
      setError("The shared API client was not provided to StudyPlanner.");
      setLoading(false);
      return;
    }
    setLoading(true);
    setError("");
    try {
      const response = await api.get("/api/study-plans/my-plans");
      setPlans(Array.isArray(response.data) ? response.data : []);
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data || "Unable to load your study plans.");
    } finally {
      setLoading(false);
    }
  }, [api]);

  useEffect(() => { loadPlans(); }, [loadPlans]);

  const visiblePlans = useMemo(() => {
    const filtered = filter === "ALL" ? plans : plans.filter((p) => p.status === filter);
    return [...filtered].sort((a, b) => (a.plannedDate || "").localeCompare(b.plannedDate || ""));
  }, [plans, filter]);

  const counts = useMemo(() => ({
    total: plans.length,
    pending: plans.filter((p) => p.status === "PENDING").length,
    progress: plans.filter((p) => p.status === "IN_PROGRESS").length,
    completed: plans.filter((p) => p.status === "COMPLETED").length,
  }), [plans]);

  const changeField = (event) => setForm((current) => ({ ...current, [event.target.name]: event.target.value }));

  const resetForm = () => {
    setForm(EMPTY_FORM);
    setEditingId(null);
  };

  const savePlan = async (event) => {
    event.preventDefault();
    setError("");
    setMessage("");
    if (!form.goalTitle.trim() || !form.plannedDate) {
      setError("Goal title and planned date are required.");
      return;
    }
    const hours = form.plannedHours === "" ? null : Number(form.plannedHours);
    if (hours !== null && (!Number.isFinite(hours) || hours <= 0 || hours > 24)) {
      setError("Planned hours must be greater than 0 and at most 24.");
      return;
    }
    const payload = {
      goalTitle: form.goalTitle.trim(),
      description: form.description.trim(),
      plannedDate: form.plannedDate,
      plannedHours: hours,
    };
    setSaving(true);
    try {
      if (editingId) {
        await api.put(`/api/study-plans/my-plans/${editingId}`, payload);
        setMessage("Study plan updated successfully.");
      } else {
        await api.post("/api/study-plans/my-plans", payload);
        setMessage("Study plan created successfully.");
      }
      resetForm();
      await loadPlans();
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data || "Unable to save the study plan.");
    } finally {
      setSaving(false);
    }
  };

  const editPlan = (plan) => {
    setEditingId(plan.planId);
    setForm({
      goalTitle: plan.goalTitle || "",
      description: plan.description || "",
      plannedDate: plan.plannedDate || "",
      plannedHours: plan.plannedHours ?? "",
    });
    setMessage("");
    setError("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const updateStatus = async (planId, status) => {
    setError("");
    setMessage("");
    try {
      await api.patch(`/api/study-plans/my-plans/${planId}/status`, null, { params: { status } });
      setMessage("Study plan status updated.");
      await loadPlans();
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data || "Unable to update plan status.");
    }
  };

  const deletePlan = async (planId) => {
    if (!window.confirm("Delete this study plan? This action cannot be undone.")) return;
    setError("");
    setMessage("");
    try {
      await api.delete(`/api/study-plans/my-plans/${planId}`);
      setMessage("Study plan deleted.");
      if (editingId === planId) resetForm();
      await loadPlans();
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data || "Unable to delete the study plan.");
    }
  };

  const styles = {
    page: { color: "#17243b", fontFamily: "inherit" },
    panel: { background: "#fff", border: "1px solid #e5eaf2", borderRadius: 14, padding: 20, boxShadow: "0 4px 16px rgba(20,40,80,.04)" },
    input: { width: "100%", boxSizing: "border-box", border: "1px solid #cfd8e6", borderRadius: 8, padding: "10px 12px", font: "inherit", marginTop: 6 },
    button: { border: 0, borderRadius: 8, padding: "10px 14px", cursor: "pointer", fontWeight: 600 },
    muted: { color: "#64748b", fontSize: 13 },
  };

  return (
    <section style={styles.page}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12, flexWrap: "wrap", marginBottom: 18 }}>
        <div>
          <h2 style={{ margin: 0, color: "#17345f" }}>My Study Planner</h2>
          <p style={{ ...styles.muted, margin: "6px 0 0" }}>Create study goals and track your progress.</p>
        </div>
        <button type="button" onClick={loadPlans} style={{ ...styles.button, background: "#eaf1fb", color: "#17345f" }}>Refresh</button>
      </div>

      <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit,minmax(130px,1fr))", gap: 12, marginBottom: 18 }}>
        {[ ["Total plans", counts.total], ["Pending", counts.pending], ["In progress", counts.progress], ["Completed", counts.completed] ].map(([label, value]) => (
          <div key={label} style={{ ...styles.panel, padding: 15 }}><div style={styles.muted}>{label}</div><div style={{ fontSize: 26, fontWeight: 700, marginTop: 5 }}>{value}</div></div>
        ))}
      </div>

      {error && <div role="alert" style={{ background: "#fff1f0", color: "#a32620", border: "1px solid #ffd1cc", borderRadius: 8, padding: 12, marginBottom: 14 }}>{String(error)}</div>}
      {message && <div role="status" style={{ background: "#effaf3", color: "#17663a", border: "1px solid #c8eed4", borderRadius: 8, padding: 12, marginBottom: 14 }}>{message}</div>}

      <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit,minmax(min(100%,320px),1fr))", gap: 18, alignItems: "start" }}>
        <form onSubmit={savePlan} style={styles.panel}>
          <h3 style={{ marginTop: 0 }}>{editingId ? "Edit study goal" : "Create study goal"}</h3>
          <label>Goal title<input name="goalTitle" maxLength={150} value={form.goalTitle} onChange={changeField} placeholder="Example: Complete Data Structures revision" style={styles.input} required /></label>
          <label style={{ display: "block", marginTop: 13 }}>Description<textarea name="description" maxLength={500} value={form.description} onChange={changeField} placeholder="Topics or tasks to complete" rows={3} style={{ ...styles.input, resize: "vertical" }} /></label>
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12, marginTop: 13 }}>
            <label>Planned date<input type="date" name="plannedDate" value={form.plannedDate} onChange={changeField} style={styles.input} required /></label>
            <label>Hours<input type="number" name="plannedHours" min="0.1" max="24" step="0.1" value={form.plannedHours} onChange={changeField} placeholder="Optional" style={styles.input} /></label>
          </div>
          <div style={{ display: "flex", gap: 8, marginTop: 17, flexWrap: "wrap" }}>
            <button type="submit" disabled={saving} style={{ ...styles.button, background: "#173f76", color: "white", opacity: saving ? .65 : 1 }}>{saving ? "Saving..." : editingId ? "Update plan" : "Add study plan"}</button>
            {editingId && <button type="button" onClick={resetForm} style={{ ...styles.button, background: "#edf1f6", color: "#334155" }}>Cancel edit</button>}
          </div>
        </form>

        <div style={styles.panel}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
            <h3 style={{ margin: 0 }}>Your study goals</h3>
            <select aria-label="Filter study plans" value={filter} onChange={(e) => setFilter(e.target.value)} style={{ ...styles.input, width: "auto", margin: 0 }}>
              <option value="ALL">All plans</option>
              {STATUS_OPTIONS.map((status) => <option key={status} value={status}>{status.replace("_", " ")}</option>)}
            </select>
          </div>
          {loading ? <p style={styles.muted}>Loading study plans...</p> : visiblePlans.length === 0 ? <p style={styles.muted}>No study plans found. Add your first goal using the form.</p> : (
            <div style={{ display: "grid", gap: 12, marginTop: 15 }}>
              {visiblePlans.map((plan) => (
                <article key={plan.planId} style={{ border: "1px solid #e5eaf2", borderRadius: 10, padding: 14 }}>
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "start", gap: 10 }}>
                    <div><h4 style={{ margin: "0 0 5px", overflowWrap: "anywhere" }}>{plan.goalTitle}</h4><div style={styles.muted}>{plan.plannedDate || "No date"}{plan.plannedHours ? ` · ${plan.plannedHours} hour(s)` : ""}</div></div>
                    <span style={{ background: plan.status === "COMPLETED" ? "#e7f7ed" : plan.status === "IN_PROGRESS" ? "#fff5df" : "#edf2f8", color: "#334155", borderRadius: 20, padding: "5px 9px", fontSize: 11, fontWeight: 700, whiteSpace: "nowrap" }}>{(plan.status || "PENDING").replace("_", " ")}</span>
                  </div>
                  {plan.description && <p style={{ margin: "10px 0", whiteSpace: "pre-wrap", overflowWrap: "anywhere" }}>{plan.description}</p>}
                  <div style={{ display: "flex", gap: 7, flexWrap: "wrap", marginTop: 12 }}>
                    <button type="button" onClick={() => editPlan(plan)} style={{ ...styles.button, background: "#eaf1fb", color: "#17345f", padding: "7px 10px" }}>Edit</button>
                    <select aria-label={`Change status for ${plan.goalTitle}`} value={plan.status || "PENDING"} onChange={(e) => updateStatus(plan.planId, e.target.value)} style={{ border: "1px solid #cfd8e6", borderRadius: 7, padding: "6px 8px", background: "white" }}>
                      {STATUS_OPTIONS.map((status) => <option key={status} value={status}>{status.replace("_", " ")}</option>)}
                    </select>
                    <button type="button" onClick={() => deletePlan(plan.planId)} style={{ ...styles.button, background: "#fff0ef", color: "#a32620", padding: "7px 10px" }}>Delete</button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
