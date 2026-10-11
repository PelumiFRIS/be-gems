import { useEffect, useState } from "react";
import { extractErrorMessage } from "../api/client";
import { listFrameworks, selectFramework } from "../api/frameworks";
import type { FrameworkOption } from "../api/types";
import { Badge } from "./Badge";

interface FrameworkPanelProps {
  canChange: boolean;
}

export function FrameworkPanel({ canChange }: FrameworkPanelProps) {
  const [frameworks, setFrameworks] = useState<FrameworkOption[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [savingId, setSavingId] = useState<string | null>(null);

  useEffect(() => {
    listFrameworks()
      .then(setFrameworks)
      .catch((err) => setError(extractErrorMessage(err)));
  }, []);

  async function handleSelect(framework: FrameworkOption) {
    setError(null);
    setSavingId(framework.id);
    try {
      await selectFramework(framework.id);
      setFrameworks((prev) => prev.map((f) => ({ ...f, selected: f.id === framework.id })));
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSavingId(null);
    }
  }

  return (
    <section className="dashboard-section">
      <h2>Governance framework</h2>
      <p className="table-hint">
        New evaluations use the framework selected here. Evaluations you have already created keep the framework they
        started with.
      </p>
      {error && <p className="form-error">{error}</p>}
      <ul className="framework-list">
        {frameworks.map((framework) => (
          <li key={framework.id} className={framework.selected ? "framework-item selected" : "framework-item"}>
            <div className="framework-item-body">
              <h3>
                {framework.name} ({framework.version}) {framework.selected && <Badge value="in_use" label="In use" />}{" "}
                {framework.draft && <Badge value="draft" label="Draft" />}
              </h3>
              {framework.description && <p>{framework.description}</p>}
              <p className="table-hint">
                {framework.dimensionCount} dimensions · {framework.questionCounts.BOARD ?? 0} Board questions
              </p>
            </div>
            {canChange && !framework.selected && (
              <button
                type="button"
                className="secondary small"
                onClick={() => handleSelect(framework)}
                disabled={savingId !== null}
              >
                {savingId === framework.id ? "Switching..." : "Use for new evaluations"}
              </button>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}
