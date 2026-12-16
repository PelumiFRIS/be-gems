import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from "react";
import { Link, useLocation } from "react-router-dom";
import { createCommittee, deleteCommittee, listCommittees, updateCommittee } from "../api/committees";
import { createBoard, listBoards } from "../api/boards";
import { extractErrorMessage } from "../api/client";
import {
  bulkUploadDirectors,
  deleteDirector,
  downloadDirectorBulkUploadTemplate,
  inviteDirector,
  listDirectors,
} from "../api/directors";
import type { BoardSummary, BulkUploadDirectorsResult, CommitteeSummary, DirectorSummary } from "../api/types";
import { FrameworkPanel } from "../components/FrameworkPanel";
import { Sidebar } from "../components/Sidebar";
import { TopBar } from "../components/TopBar";
import { CLASSIFICATION_LABELS, canManageBoard } from "../constants/directors";
import { canManageEvaluations } from "../constants/roles";
import { useAuth } from "../context/AuthContext";

export function BoardSetupPage() {
  const { user } = useAuth();
  const location = useLocation();
  const canManage = canManageBoard(user?.role);
  const canInvite = canManageEvaluations(user);

  const [board, setBoard] = useState<BoardSummary | null>(null);
  const [directors, setDirectors] = useState<DirectorSummary[]>([]);
  const [committees, setCommittees] = useState<CommitteeSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const notice = (location.state as { notice?: string } | null)?.notice;

  const [boardName, setBoardName] = useState("");
  const [committeeName, setCommitteeName] = useState("");
  const [saving, setSaving] = useState(false);
  const savingRef = useRef(false);
  const [invitingId, setInvitingId] = useState<string | null>(null);
  const [confirmingDeleteId, setConfirmingDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [editingCommitteeId, setEditingCommitteeId] = useState<string | null>(null);
  const [editingCommitteeName, setEditingCommitteeName] = useState("");
  const [confirmingDeleteCommitteeId, setConfirmingDeleteCommitteeId] = useState<string | null>(null);
  const [committeeError, setCommitteeError] = useState<string | null>(null);
  const [revealedInvite, setRevealedInvite] = useState<{
    name: string;
    email: string;
    password: string | null;
  } | null>(
    null,
  );
  const [uploading, setUploading] = useState(false);
  const [uploadResult, setUploadResult] = useState<BulkUploadDirectorsResult | null>(null);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    listBoards()
      .then(async (boards) => {
        if (boards.length === 0) return;
        setBoard(boards[0]);
        const [directorList, committeeList] = await Promise.all([
          listDirectors(boards[0].id),
          listCommittees(boards[0].id),
        ]);
        setDirectors(directorList);
        setCommittees(committeeList);
      })
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  async function guardedSave(action: () => Promise<void>) {
    if (savingRef.current) return;
    savingRef.current = true;
    setSaving(true);
    setError(null);
    try {
      await action();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      savingRef.current = false;
      setSaving(false);
    }
  }

  function handleCreateBoard(event: FormEvent) {
    event.preventDefault();
    guardedSave(async () => {
      const created = await createBoard({ name: boardName.trim() });
      setBoard(created);
      setBoardName("");
    });
  }

  function handleAddCommittee(event: FormEvent) {
    event.preventDefault();
    if (!board) return;
    guardedSave(async () => {
      const created = await createCommittee({ boardId: board.id, name: committeeName.trim() });
      setCommittees((prev) => [...prev, created]);
      setCommitteeName("");
    });
  }

  function startEditCommittee(committee: CommitteeSummary) {
    setCommitteeError(null);
    setEditingCommitteeId(committee.id);
    setEditingCommitteeName(committee.name);
  }

  async function handleSaveCommittee(committee: CommitteeSummary) {
    setCommitteeError(null);
    try {
      const updated = await updateCommittee(committee.id, {
        name: editingCommitteeName.trim(),
        meetingFrequency: committee.meetingFrequency ?? undefined,
        mandate: committee.mandate ?? undefined,
      });
      setCommittees((prev) => prev.map((c) => (c.id === committee.id ? updated : c)));
      setEditingCommitteeId(null);
    } catch (err) {
      setCommitteeError(extractErrorMessage(err));
    }
  }

  async function handleDeleteCommittee(committeeId: string) {
    setCommitteeError(null);
    try {
      await deleteCommittee(committeeId);
      setCommittees((prev) => prev.filter((c) => c.id !== committeeId));
      setConfirmingDeleteCommitteeId(null);
    } catch (err) {
      setCommitteeError(extractErrorMessage(err));
    }
  }

  async function handleInvite(director: DirectorSummary) {
    if (invitingId) return;
    setError(null);
    setInvitingId(director.id);
    try {
      const result = await inviteDirector(director.id);
      setDirectors((prev) => prev.map((d) => (d.id === director.id ? { ...d, hasPortalAccess: true } : d)));
      setRevealedInvite({ name: director.name, email: result.email, password: result.temporaryPassword });
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setInvitingId(null);
    }
  }

  async function handleDelete(director: DirectorSummary) {
    if (deletingId) return;
    setError(null);
    setDeletingId(director.id);
    try {
      await deleteDirector(director.id);
      setDirectors((prev) => prev.filter((d) => d.id !== director.id));
      setCommittees((prev) =>
        prev.map((c) => ({ ...c, members: c.members.filter((m) => m.directorId !== director.id) })),
      );
      setConfirmingDeleteId(null);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setDeletingId(null);
    }
  }

  async function handleBulkUploadFile(event: ChangeEvent<HTMLInputElement>) {
    const input = event.currentTarget;
    const file = input.files?.[0];
    if (!file || !board) return;
    setUploadError(null);
    setUploadResult(null);
    setUploading(true);
    try {
      const result = await bulkUploadDirectors(board.id, file);
      setDirectors((prev) => [...prev, ...result.created]);
      setUploadResult(result);
    } catch (err) {
      setUploadError(extractErrorMessage(err));
    } finally {
      setUploading(false);
      input.value = "";
    }
  }

  const directorNames = new Map(directors.map((d) => [d.id, d.name]));
  const committeesByDirector = new Map<string, string[]>();
  for (const committee of committees) {
    for (const member of committee.members) {
      const label = member.role === "CHAIR" ? `${committee.name} (Chair)` : committee.name;
      committeesByDirector.set(member.directorId, [...(committeesByDirector.get(member.directorId) ?? []), label]);
    }
  }

  return (
    <div className="app-shell">
      <Sidebar />
      <main className="main-content">
        <TopBar />
        <div className="page-header">
          <h1>Board Setup</h1>
          <p>Directors, their biodata and committee roles.</p>
        </div>

        {error && <p className="form-error">{error}</p>}
        {notice && <p className="session-notice">{notice}</p>}
        {loading && <p className="page-status">Loading...</p>}

        {revealedInvite && (
          <section className="dashboard-section key-reveal">
            <h2>Portal login for {revealedInvite.name}</h2>
            {revealedInvite.password ? (
              <>
                <p className="form-error">
                  Copy this now &mdash; it won&apos;t be shown again. Share it with them directly.
                </p>
                <p>
                  Email: <code>{revealedInvite.email}</code>
                  <br />
                  Temporary password: <code>{revealedInvite.password}</code>
                </p>
              </>
            ) : (
              <p>
                {revealedInvite.name} already had a portal login (<code>{revealedInvite.email}</code>) — it's now
                linked to this director profile too. They can sign in with their existing password to see this
                evaluation.
              </p>
            )}
            <button type="button" className="secondary small" onClick={() => setRevealedInvite(null)}>
              Done
            </button>
          </section>
        )}

        {!loading && !board && (
          <section className="dashboard-section">
            <h2>Create your board</h2>
            {canManage ? (
              <form className="add-form" onSubmit={handleCreateBoard}>
                <label>
                  Board name
                  <input value={boardName} onChange={(e) => setBoardName(e.target.value)} required />
                </label>
                <button type="submit" disabled={saving}>
                  {saving ? "Creating..." : "Create board"}
                </button>
              </form>
            ) : (
              <p className="table-hint">Your Company Secretary hasn&apos;t set up the board yet.</p>
            )}
          </section>
        )}

        {board && (
          <>
            <section className="dashboard-section">
              <div className="section-heading-row">
                <div>
                  <h2>Directors</h2>
                  <p className="table-hint section-subtitle">{board.name}</p>
                </div>
                {canManage && (
                  <div className="section-heading-actions">
                    <button
                      type="button"
                      className="secondary small"
                      onClick={() => downloadDirectorBulkUploadTemplate()}
                    >
                      Download Excel template
                    </button>
                    <button
                      type="button"
                      className="secondary small"
                      disabled={uploading}
                      onClick={() => fileInputRef.current?.click()}
                    >
                      {uploading ? "Uploading..." : "Upload from Excel"}
                    </button>
                    <input
                      ref={fileInputRef}
                      type="file"
                      accept=".xlsx,.xls"
                      className="visually-hidden"
                      onChange={handleBulkUploadFile}
                    />
                    <Link className="button-link" to="/board-setup/directors/new">
                      Add director
                    </Link>
                  </div>
                )}
              </div>

              {uploadError && <p className="form-error">{uploadError}</p>}
              {uploadResult && (
                <div className="dashboard-section key-reveal">
                  <p>
                    Added {uploadResult.created.length} director{uploadResult.created.length === 1 ? "" : "s"} from
                    the file.
                  </p>
                  {uploadResult.errors.length > 0 && (
                    <>
                      <p className="form-error">
                        {uploadResult.errors.length} row{uploadResult.errors.length === 1 ? "" : "s"} couldn&apos;t be
                        added:
                      </p>
                      <ul className="simple-list">
                        {uploadResult.errors.map((e) => (
                          <li key={e.row}>
                            Row {e.row}: {e.message}
                          </li>
                        ))}
                      </ul>
                    </>
                  )}
                  <button type="button" className="secondary small" onClick={() => setUploadResult(null)}>
                    Dismiss
                  </button>
                </div>
              )}

              {directors.length === 0 ? (
                <p className="table-hint">No directors yet.</p>
              ) : (
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Name</th>
                      <th>Classification</th>
                      <th>Email</th>
                      <th>Committees</th>
                      <th>Portal</th>
                      {canManage && <th aria-label="Actions" />}
                    </tr>
                  </thead>
                  <tbody>
                    {directors.map((d) => (
                      <tr key={d.id}>
                        <td>
                          <Link className="row-link" to={`/board-setup/directors/${d.id}`}>
                            {d.name}
                          </Link>
                        </td>
                        <td>{CLASSIFICATION_LABELS[d.classification]}</td>
                        <td>{d.email ?? <span className="table-hint">Missing &mdash; please add</span>}</td>
                        <td>{committeesByDirector.get(d.id)?.join(", ") ?? <span className="table-hint">&mdash;</span>}</td>
                        <td>
                          {d.hasPortalAccess ? (
                            <span className="table-hint">Access granted</span>
                          ) : canInvite ? (
                            <button
                              type="button"
                              className="secondary small"
                              disabled={!d.email || invitingId !== null}
                              onClick={() => handleInvite(d)}
                              title={d.email ? undefined : "Add an email first"}
                            >
                              {invitingId === d.id ? "Inviting..." : "Invite"}
                            </button>
                          ) : (
                            <span className="table-hint">Not invited</span>
                          )}
                        </td>
                        {canManage && (
                          <td className="cell-actions">
                            {confirmingDeleteId === d.id ? (
                              <span className="inline-confirm">
                                <span>Delete {d.name}?</span>
                                <button
                                  type="button"
                                  className="danger small"
                                  onClick={() => handleDelete(d)}
                                  disabled={deletingId !== null}
                                >
                                  {deletingId === d.id ? "Deleting..." : "Delete"}
                                </button>
                                <button
                                  type="button"
                                  className="secondary small"
                                  onClick={() => setConfirmingDeleteId(null)}
                                  disabled={deletingId !== null}
                                >
                                  Cancel
                                </button>
                              </span>
                            ) : (
                              <>
                                <Link className="text-link" to={`/board-setup/directors/${d.id}/edit`}>
                                  Edit
                                </Link>
                                <button
                                  type="button"
                                  className="link-button danger-link"
                                  onClick={() => {
                                    setError(null);
                                    setConfirmingDeleteId(d.id);
                                  }}
                                >
                                  Delete
                                </button>
                              </>
                            )}
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
              {user?.role === "ORG_ADMIN" && !canInvite && directors.some((d) => !d.hasPortalAccess) && (
                <p className="table-hint form-hint">
                  Portal invitations are sent by a Company Secretary or Evaluator. If you also act as Company
                  Secretary, turn on Company Secretary access for your account on the{" "}
                  <Link className="text-link" to="/users">
                    Users
                  </Link>{" "}
                  page.
                </p>
              )}
            </section>

            <section className="dashboard-section">
              <h2>Committees</h2>
              {committeeError && <p className="form-error">{committeeError}</p>}
              {committees.length === 0 ? (
                <p className="table-hint">No committees yet.</p>
              ) : (
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Committee</th>
                      <th>Chair</th>
                      <th>Members</th>
                      {canManage && <th>Actions</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {committees.map((c) => {
                      const chair = c.members.find((m) => m.role === "CHAIR");
                      const members = c.members.filter((m) => m.role !== "CHAIR");
                      const isEditing = editingCommitteeId === c.id;
                      return (
                        <tr key={c.id}>
                          <td>
                            {isEditing ? (
                              <input
                                value={editingCommitteeName}
                                onChange={(e) => setEditingCommitteeName(e.target.value)}
                                autoFocus
                              />
                            ) : (
                              c.name
                            )}
                          </td>
                          <td>
                            {chair ? directorNames.get(chair.directorId) : <span className="table-hint">Not set</span>}
                          </td>
                          <td>
                            {members.length > 0 ? (
                              members.map((m) => directorNames.get(m.directorId)).join(", ")
                            ) : (
                              <span className="table-hint">None</span>
                            )}
                          </td>
                          {canManage && (
                            <td>
                              {isEditing ? (
                                <div className="button-row">
                                  <button type="button" onClick={() => handleSaveCommittee(c)}>
                                    Save
                                  </button>
                                  <button type="button" className="secondary" onClick={() => setEditingCommitteeId(null)}>
                                    Cancel
                                  </button>
                                </div>
                              ) : confirmingDeleteCommitteeId === c.id ? (
                                <div className="button-row">
                                  <span className="table-hint">Delete this committee?</span>
                                  <button type="button" onClick={() => handleDeleteCommittee(c.id)}>
                                    Confirm
                                  </button>
                                  <button
                                    type="button"
                                    className="secondary"
                                    onClick={() => setConfirmingDeleteCommitteeId(null)}
                                  >
                                    Cancel
                                  </button>
                                </div>
                              ) : (
                                <div className="button-row">
                                  <button type="button" className="secondary" onClick={() => startEditCommittee(c)}>
                                    Edit
                                  </button>
                                  <button
                                    type="button"
                                    className="secondary"
                                    onClick={() => setConfirmingDeleteCommitteeId(c.id)}
                                  >
                                    Delete
                                  </button>
                                </div>
                              )}
                            </td>
                          )}
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              )}
              {canManage && (
                <>
                  <form className="add-form" onSubmit={handleAddCommittee}>
                    <label>
                      Committee name
                      <input value={committeeName} onChange={(e) => setCommitteeName(e.target.value)} required />
                    </label>
                    <button type="submit" disabled={saving}>
                      {saving ? "Adding..." : "Add committee"}
                    </button>
                  </form>
                  <p className="table-hint form-hint">
                    To put a director on a committee or set their role, open the director&apos;s profile.
                  </p>
                </>
              )}
            </section>

            <FrameworkPanel canChange={canManage} />
          </>
        )}
      </main>
    </div>
  );
}
