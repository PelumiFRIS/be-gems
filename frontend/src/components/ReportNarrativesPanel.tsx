import { useEffect, useState } from "react";
import { extractErrorMessage } from "../api/client";
import { getReportNarratives, resetReportNarrative, saveReportNarrative } from "../api/reportNarratives";
import type { NarrativeSection, NarrativeSummary, ReportNarratives, ReportStage } from "../api/types";

const PREVIEW_LENGTH = 220;

function preview(text: string): string {
  const flat = text.replace(/\s+/g, " ").trim();
  return flat.length > PREVIEW_LENGTH ? `${flat.slice(0, PREVIEW_LENGTH).trimEnd()}…` : flat;
}

interface ReportNarrativesPanelProps {
  evaluationId: string;
  /** Reloads when the approval stage changes, so the text locks as soon as the report is approved. */
  stage: ReportStage | null;
}

/** Lets staff rewrite the narrative sections of the Board Evaluation Report while it is a draft. */
export function ReportNarrativesPanel({ evaluationId, stage }: ReportNarrativesPanelProps) {
  const [narratives, setNarratives] = useState<ReportNarratives | null>(null);
  const [editing, setEditing] = useState<NarrativeSection | null>(null);
  const [draft, setDraft] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getReportNarratives(evaluationId)
      .then((loaded) => {
        setNarratives(loaded);
        if (!loaded.editable) setEditing(null);
      })
      .catch((err) => setError(extractErrorMessage(err)));
  }, [evaluationId, stage]);

  function startEditing(section: NarrativeSummary) {
    setError(null);
    setEditing(section.section);
    setDraft(section.editedText ?? section.generatedText);
  }

  async function run(action: () => Promise<ReportNarratives>) {
    setError(null);
    setBusy(true);
    try {
      setNarratives(await action());
      setEditing(null);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  if (!narratives) {
    return error ? <p className="form-error">{error}</p> : null;
  }

  return (
    <section className="dashboard-section">
      <h2>Report text</h2>
      <p className="table-hint section-subtitle">
        {narratives.editable
          ? "Rewrite any of these sections before the report is approved. Separate paragraphs with a blank line; start lines with \"- \" for a bulleted list."
          : narratives.lockedReason}
      </p>
      {error && <p className="form-error">{error}</p>}

      <div className="narrative-list">
        {narratives.sections.map((section) => {
          const edited = section.editedText !== null;
          return (
            <div className="narrative-item" key={section.section}>
              <div className="narrative-item-header">
                <h3>{section.title}</h3>
                <span className={`badge ${edited ? "badge-in_progress" : "badge-not_started"}`}>
                  {edited ? "Edited" : "Generated"}
                </span>
                {edited && section.updatedByName && <span className="table-hint">by {section.updatedByName}</span>}
                {narratives.editable && editing !== section.section && (
                  <span className="narrative-item-actions">
                    <button type="button" className="link-button" onClick={() => startEditing(section)}>
                      Edit
                    </button>
                    {edited && (
                      <button
                        type="button"
                        className="link-button"
                        disabled={busy}
                        onClick={() => run(() => resetReportNarrative(evaluationId, section.section))}
                      >
                        Restore generated text
                      </button>
                    )}
                  </span>
                )}
              </div>

              {editing === section.section ? (
                <div className="narrative-editor">
                  <textarea
                    aria-label={`${section.title} text`}
                    value={draft}
                    onChange={(e) => setDraft(e.target.value)}
                    rows={10}
                    maxLength={10000}
                  />
                  <div className="button-row">
                    <button
                      type="button"
                      disabled={busy || draft.trim().length === 0}
                      onClick={() => run(() => saveReportNarrative(evaluationId, section.section, draft))}
                    >
                      {busy ? "Saving..." : "Save"}
                    </button>
                    <button type="button" className="secondary" disabled={busy} onClick={() => setEditing(null)}>
                      Cancel
                    </button>
                  </div>
                </div>
              ) : (
                <p className="narrative-preview">{preview(section.editedText ?? section.generatedText)}</p>
              )}
            </div>
          );
        })}
      </div>
    </section>
  );
}
