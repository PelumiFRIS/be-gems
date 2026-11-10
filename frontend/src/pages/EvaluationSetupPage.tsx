import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { extractErrorMessage } from "../api/client";
import { listDirectors } from "../api/directors";
import {
  addRespondent,
  closeEvaluation,
  getEvaluation,
  getEvaluationQuestions,
  launchEvaluation,
  removeRespondent,
  sendEvaluationReminders,
  setEvaluationDueDate,
} from "../api/evaluations";
import type { ConfidentialityMode, DirectorSummary, EvaluationDetail, QuestionSummary } from "../api/types";
import { Sidebar } from "../components/Sidebar";
import { TopBar } from "../components/TopBar";
import { evaluationTitle } from "../constants/evaluations";
import { canManageEvaluations } from "../constants/roles";
import { useAuth } from "../context/AuthContext";

const CONFIDENTIALITY_MODES: ConfidentialityMode[] = ["IDENTIFIED", "CONFIDENTIAL", "ANONYMOUS"];

export function EvaluationSetupPage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const canManage = canManageEvaluations(user);
  const navigate = useNavigate();
  const [detail, setDetail] = useState<EvaluationDetail | null>(null);
  const [directors, setDirectors] = useState<DirectorSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [reminding, setReminding] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

  const [respondentDirectorId, setRespondentDirectorId] = useState("");
  const [confidentialityMode, setConfidentialityMode] = useState<ConfidentialityMode>("CONFIDENTIAL");
  const [removingDirectorId, setRemovingDirectorId] = useState<string | null>(null);
  const [dueDate, setDueDate] = useState("");
  const [savingDueDate, setSavingDueDate] = useState(false);
  const [questions, setQuestions] = useState<QuestionSummary[] | null>(null);
  const [showSurvey, setShowSurvey] = useState(false);
  const [loadingSurvey, setLoadingSurvey] = useState(false);

  useEffect(() => {
    if (!id) return;
    getEvaluation(id)
      .then(async (d) => {
        setDetail(d);
        setDueDate(d.evaluation.dueDate ?? "");
        const directorList = await listDirectors(d.evaluation.boardId);
        setDirectors(directorList);
      })
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [id]);

  const respondentDirectorIds = new Set(detail?.respondents.map((r) => r.directorId));
  const eligibleDirectors = directors.filter((d) => !respondentDirectorIds.has(d.id));
  const outstandingCount = detail?.respondents.filter((r) => r.status !== "SUBMITTED").length ?? 0;

  async function handleAddRespondent(event: FormEvent) {
    event.preventDefault();
    if (!id || !respondentDirectorId) return;
    setError(null);
    try {
      const updated = await addRespondent(id, { directorId: respondentDirectorId, confidentialityMode });
      setDetail(updated);
      setRespondentDirectorId("");
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  }

  async function handleRemoveRespondent(directorId: string) {
    if (!id || removingDirectorId) return;
    setError(null);
    setRemovingDirectorId(directorId);
    try {
      const updated = await removeRespondent(id, directorId);
      setDetail(updated);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setRemovingDirectorId(null);
    }
  }

  async function handleSaveDueDate() {
    if (!id) return;
    setError(null);
    setSavingDueDate(true);
    try {
      const evaluation = await setEvaluationDueDate(id, dueDate || null);
      setDetail((prev) => (prev ? { ...prev, evaluation } : prev));
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSavingDueDate(false);
    }
  }

  async function handleToggleSurvey() {
    if (!id) return;
    setShowSurvey((prev) => !prev);
    if (questions === null) {
      setLoadingSurvey(true);
      try {
        setQuestions(await getEvaluationQuestions(id));
      } catch (err) {
        setError(extractErrorMessage(err));
      } finally {
        setLoadingSurvey(false);
      }
    }
  }

  async function handleLaunch() {
    if (!id) return;
    setError(null);
    setBusy(true);
    try {
      const evaluation = await launchEvaluation(id);
      setDetail((prev) => (prev ? { ...prev, evaluation } : prev));
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function handleSendReminders() {
    if (!id) return;
    setError(null);
    setNotice(null);
    setReminding(true);
    try {
      const { remindersSent, withoutPortalAccess } = await sendEvaluationReminders(id);
      const sent =
        remindersSent === 0
          ? "No reminders were sent."
          : `Reminder sent to ${remindersSent} respondent${remindersSent === 1 ? "" : "s"}.`;
      const skipped =
        withoutPortalAccess === 0
          ? ""
          : ` ${withoutPortalAccess} outstanding respondent${withoutPortalAccess === 1 ? " hasn't" : "s haven't"} been invited to the portal yet, so couldn't be reminded.`;
      setNotice(sent + skipped);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setReminding(false);
    }
  }

  async function handleClose() {
    if (!id) return;
    setError(null);
    setBusy(true);
    try {
      const evaluation = await closeEvaluation(id);
      setDetail((prev) => (prev ? { ...prev, evaluation } : prev));
      navigate(`/evaluations/${id}/results`);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="app-shell">
      <Sidebar />
      <main className="main-content">
        <TopBar />
        <div className="page-header">
          <h1>Evaluation Setup</h1>
        </div>

        {error && <p className="form-error">{error}</p>}
        {notice && <p className="session-notice">{notice}</p>}
        {loading && <p>Loading...</p>}

        {detail && (
          <>
            <section className="dashboard-section">
              <h2>
                {evaluationTitle(detail.evaluation.evaluationType, detail.evaluation.subjectName)}{" "}
                &mdash; {detail.evaluation.year}
              </h2>
              <p className="table-hint">Status: {detail.evaluation.status}</p>

              {canManage && (detail.evaluation.status === "DRAFT" || detail.evaluation.status === "LAUNCHED") && (
                <div className="add-form">
                  <label>
                    Response deadline
                    <input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
                  </label>
                  <button type="button" onClick={handleSaveDueDate} disabled={savingDueDate}>
                    {savingDueDate ? "Saving..." : "Save deadline"}
                  </button>
                </div>
              )}
              {!canManage && detail.evaluation.dueDate && (
                <p className="table-hint">Respondents are asked to submit by {detail.evaluation.dueDate}.</p>
              )}

              <h3>Respondents</h3>
              <ul className="simple-list">
                {detail.respondents.map((r) => (
                  <li key={r.id}>
                    {r.directorName} &mdash; {r.confidentialityMode}
                    <span className="table-hint">{r.status}</span>
                    {canManage && r.status !== "SUBMITTED" && (
                      <button
                        type="button"
                        className="secondary"
                        onClick={() => handleRemoveRespondent(r.directorId)}
                        disabled={removingDirectorId === r.directorId}
                      >
                        {removingDirectorId === r.directorId ? "Uninviting..." : "Uninvite"}
                      </button>
                    )}
                  </li>
                ))}
                {detail.respondents.length === 0 && <li>No respondents yet.</li>}
              </ul>

              <button type="button" className="secondary" onClick={handleToggleSurvey}>
                {showSurvey ? "Hide survey preview" : "Preview survey"}
              </button>
              {showSurvey && (
                <div className="dashboard-section">
                  {loadingSurvey && <p>Loading survey...</p>}
                  {!loadingSurvey && questions && questions.length === 0 && <p className="table-hint">No questions found.</p>}
                  {!loadingSurvey && questions && questions.length > 0 && (
                    <ol className="simple-list">
                      {questions.map((q) => (
                        <li key={q.id}>
                          {q.text}
                          {q.mandatory && <span className="table-hint"> (required)</span>}
                        </li>
                      ))}
                    </ol>
                  )}
                </div>
              )}

              {canManage && (detail.evaluation.status === "DRAFT" || detail.evaluation.status === "LAUNCHED") && (
                <form className="add-form" onSubmit={handleAddRespondent}>
                  <label>
                    Director
                    <select value={respondentDirectorId} onChange={(e) => setRespondentDirectorId(e.target.value)}>
                      <option value="" disabled>
                        Choose a director...
                      </option>
                      {eligibleDirectors.map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.name}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Confidentiality
                    <select
                      value={confidentialityMode}
                      onChange={(e) => setConfidentialityMode(e.target.value as ConfidentialityMode)}
                    >
                      {CONFIDENTIALITY_MODES.map((mode) => (
                        <option key={mode} value={mode}>
                          {mode}
                        </option>
                      ))}
                    </select>
                  </label>
                  <button type="submit" disabled={!respondentDirectorId}>
                    Add respondent
                  </button>
                </form>
              )}

              {canManage && detail.evaluation.status === "DRAFT" && (
                <button type="button" onClick={handleLaunch} disabled={busy || detail.respondents.length === 0}>
                  {busy ? "Launching..." : "Launch evaluation"}
                </button>
              )}
              {canManage && detail.evaluation.status === "LAUNCHED" && (
                <div className="button-row">
                  {outstandingCount > 0 && (
                    <button type="button" className="secondary" onClick={handleSendReminders} disabled={reminding}>
                      {reminding
                        ? "Sending..."
                        : `Send reminder to ${outstandingCount} outstanding respondent${outstandingCount === 1 ? "" : "s"}`}
                    </button>
                  )}
                  <button type="button" onClick={handleClose} disabled={busy}>
                    {busy ? "Closing..." : "Close evaluation"}
                  </button>
                </div>
              )}
              {(detail.evaluation.status === "CLOSED" || detail.evaluation.status === "SCORED") && (
                <Link to={`/evaluations/${id}/results`}>
                  <button type="button">View results</button>
                </Link>
              )}
            </section>
          </>
        )}
      </main>
    </div>
  );
}
