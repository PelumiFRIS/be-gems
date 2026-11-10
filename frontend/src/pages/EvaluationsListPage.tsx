import { useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { listBoards } from "../api/boards";
import { extractErrorMessage } from "../api/client";
import { listCommittees } from "../api/committees";
import { listDirectors } from "../api/directors";
import { createEvaluation, listEvaluations } from "../api/evaluations";
import { getFramework, listFrameworks } from "../api/frameworks";
import type {
  BoardSummary,
  CommitteeSummary,
  DirectorSummary,
  EvaluationSummary,
  EvaluationType,
  FrameworkDetail,
  FrameworkOption,
} from "../api/types";
import { Sidebar } from "../components/Sidebar";
import { TopBar } from "../components/TopBar";
import { EVALUATION_TYPE_LABELS, evaluationTitle } from "../constants/evaluations";
import { REPORT_STAGE_LABELS } from "../constants/reports";
import { canManageEvaluations } from "../constants/roles";
import { useAuth } from "../context/AuthContext";

export function EvaluationsListPage() {
  const { user } = useAuth();
  const canCreate = canManageEvaluations(user);
  const [board, setBoard] = useState<BoardSummary | null>(null);
  const [directors, setDirectors] = useState<DirectorSummary[]>([]);
  const [evaluations, setEvaluations] = useState<EvaluationSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [evaluationType, setEvaluationType] = useState<EvaluationType>("BOARD");
  const [subjectDirectorId, setSubjectDirectorId] = useState("");
  const [subjectCommitteeId, setSubjectCommitteeId] = useState("");
  const [committees, setCommittees] = useState<CommitteeSummary[]>([]);
  const [framework, setFramework] = useState<FrameworkDetail | null>(null);
  const [frameworks, setFrameworks] = useState<FrameworkOption[]>([]);
  const [frameworkId, setFrameworkId] = useState("");
  const chairman = directors.find((d) => d.classification === "CHAIRMAN");
  const [year, setYear] = useState(new Date().getFullYear());
  const [creating, setCreating] = useState(false);

  useEffect(() => {
    listBoards()
      .then(async (boards) => {
        if (boards.length === 0) {
          setLoading(false);
          return;
        }
        setBoard(boards[0]);
        const [directorList, evaluationList, committeeList, activeFramework, frameworkOptions] = await Promise.all([
          listDirectors(boards[0].id),
          listEvaluations(boards[0].id),
          listCommittees(boards[0].id),
          getFramework(),
          listFrameworks(),
        ]);
        setDirectors(directorList);
        setCommittees(committeeList);
        setFramework(activeFramework);
        setFrameworks(frameworkOptions);
        setFrameworkId(activeFramework.id);
        setEvaluations(evaluationList);
      })
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  async function handleCreate(event: FormEvent) {
    event.preventDefault();
    if (!board) return;
    setError(null);
    setCreating(true);
    try {
      const created = await createEvaluation({
        boardId: board.id,
        evaluationType,
        subjectDirectorId: evaluationType === "DIRECTOR_PEER" ? subjectDirectorId : undefined,
        subjectCommitteeId: evaluationType === "COMMITTEE" ? subjectCommitteeId : undefined,
        year,
        frameworkId: frameworkId && frameworkId !== framework?.id ? frameworkId : undefined,
      });
      setEvaluations((prev) => [created, ...prev]);
      setSubjectDirectorId("");
      setSubjectCommitteeId("");
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setCreating(false);
    }
  }

  return (
    <div className="app-shell">
      <Sidebar />
      <main className="main-content">
        <TopBar />
        <div className="page-header">
          <h1>Evaluations</h1>
        </div>

        {error && <p className="form-error">{error}</p>}
        {loading && <p>Loading...</p>}

        {!loading && !board && <p>Set up your board first on the Board Setup page.</p>}

        {board && (
          <>
            <section className="dashboard-section">
              <ul className="simple-list">
                {evaluations.map((evaluation) => (
                  <li key={evaluation.id}>
                    <Link to={`/evaluations/${evaluation.id}`}>
                      {evaluationTitle(evaluation.evaluationType, evaluation.subjectName)}{" "}
                      &mdash; {evaluation.year}
                    </Link>
                    <span className="table-hint">
                      {evaluation.status}
                      {evaluation.reportStage &&
                        ` · Report: ${evaluation.reportStage === "FINAL" ? "Final" : `Draft (${REPORT_STAGE_LABELS[evaluation.reportStage]})`}`}
                    </span>
                  </li>
                ))}
                {evaluations.length === 0 && <li>No evaluations yet.</li>}
              </ul>
            </section>

            <section className="dashboard-section">
              <h2>Create an evaluation</h2>
              {!canCreate ? (
                <p className="table-hint">
                  Evaluations are created by a Company Secretary or Evaluator.
                  {user?.role === "ORG_ADMIN" && (
                    <>
                      {" "}
                      If you also act as Company Secretary, turn on Company Secretary access for your account on the{" "}
                      <Link className="text-link" to="/users">
                        Users
                      </Link>{" "}
                      page.
                    </>
                  )}
                </p>
              ) : (
              <form className="add-form" onSubmit={handleCreate}>
                <label>
                  Type
                  <select value={evaluationType} onChange={(e) => setEvaluationType(e.target.value as EvaluationType)}>
                    {(Object.keys(EVALUATION_TYPE_LABELS) as EvaluationType[]).map((type) => (
                      <option key={type} value={type}>
                        {EVALUATION_TYPE_LABELS[type]}
                      </option>
                    ))}
                  </select>
                </label>
                {evaluationType === "COMMITTEE" && (
                  <label>
                    Committee
                    <select value={subjectCommitteeId} onChange={(e) => setSubjectCommitteeId(e.target.value)} required>
                      <option value="" disabled>
                        {committees.length === 0 ? "No committees set up yet" : "Choose a committee..."}
                      </option>
                      {committees.map((c) => (
                        <option key={c.id} value={c.id}>
                          {c.name}
                        </option>
                      ))}
                    </select>
                  </label>
                )}
                {evaluationType === "CHAIRMAN" && (
                  <p className="table-hint">
                    {chairman
                      ? `Directors will evaluate ${chairman.name} as Chairman.`
                      : "Mark a director as Chairman in Board Setup first."}
                  </p>
                )}
                {evaluationType === "DIRECTOR_PEER" && (
                  <label>
                    Subject director
                    <select value={subjectDirectorId} onChange={(e) => setSubjectDirectorId(e.target.value)} required>
                      <option value="" disabled>
                        Choose a director...
                      </option>
                      {directors.map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.name}
                        </option>
                      ))}
                    </select>
                  </label>
                )}
                <label>
                  Year
                  <input
                    type="number"
                    value={year}
                    onChange={(e) => setYear(Number(e.target.value))}
                    min={2000}
                    required
                  />
                </label>
                {frameworks.length > 1 && (
                  <label>
                    Governance framework
                    <select value={frameworkId} onChange={(e) => setFrameworkId(e.target.value)}>
                      {frameworks.map((f) => (
                        <option key={f.id} value={f.id}>
                          {f.name} ({f.version}){f.draft ? " — draft" : ""}
                        </option>
                      ))}
                    </select>
                  </label>
                )}
                <button type="submit" disabled={creating}>
                  {creating ? "Creating..." : "Create evaluation"}
                </button>
              </form>
              )}
              {canCreate && framework && frameworks.length <= 1 && (
                <p className="table-hint form-hint">
                  New evaluations use the {framework.name} ({framework.version})
                  {framework.draft && ", a draft question set awaiting review"}. Change this in{" "}
                  <Link className="text-link" to="/board-setup">
                    Board Setup
                  </Link>
                  .
                </p>
              )}
            </section>
          </>
        )}
      </main>
    </div>
  );
}
