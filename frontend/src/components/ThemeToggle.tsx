import { useEffect, useRef, useState } from "react";
import { MonitorIcon, MoonIcon, SunIcon } from "./icons";

type ThemeMode = "light" | "dark" | "system";

const STORAGE_KEY = "be-gems:theme";

const OPTIONS: { mode: ThemeMode; label: string; Icon: typeof SunIcon }[] = [
  { mode: "light", label: "Light", Icon: SunIcon },
  { mode: "dark", label: "Dark", Icon: MoonIcon },
  { mode: "system", label: "System", Icon: MonitorIcon },
];

function prefersDark(): boolean {
  return typeof window.matchMedia === "function" && window.matchMedia("(prefers-color-scheme: dark)").matches;
}

function resolveTheme(mode: ThemeMode): "light" | "dark" {
  return mode === "system" ? (prefersDark() ? "dark" : "light") : mode;
}

function applyTheme(mode: ThemeMode) {
  document.body.dataset.theme = resolveTheme(mode);
}

function readStoredMode(): ThemeMode {
  const stored = localStorage.getItem(STORAGE_KEY);
  return stored === "light" || stored === "dark" || stored === "system" ? stored : "system";
}

export function ThemeToggle() {
  const containerRef = useRef<HTMLDivElement>(null);
  const [mode, setMode] = useState<ThemeMode>(readStoredMode);
  const [open, setOpen] = useState(false);

  useEffect(() => {
    applyTheme(mode);
    if (mode !== "system" || typeof window.matchMedia !== "function") return;
    const media = window.matchMedia("(prefers-color-scheme: dark)");
    const handleChange = () => applyTheme("system");
    media.addEventListener("change", handleChange);
    return () => media.removeEventListener("change", handleChange);
  }, [mode]);

  useEffect(() => {
    if (!open) return;
    function handlePointerDown(event: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) setOpen(false);
    }
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") setOpen(false);
    }
    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [open]);

  function select(nextMode: ThemeMode) {
    setMode(nextMode);
    localStorage.setItem(STORAGE_KEY, nextMode);
    setOpen(false);
  }

  const Current = OPTIONS.find((o) => o.mode === mode)?.Icon ?? SunIcon;

  return (
    <div className="theme-toggle" ref={containerRef}>
      <button
        type="button"
        className="secondary small theme-toggle-button"
        onClick={() => setOpen((v) => !v)}
        aria-haspopup="true"
        aria-expanded={open}
        aria-label="Change theme"
        title="Change theme"
      >
        <Current width={17} height={17} />
      </button>
      {open && (
        <div className="theme-toggle-panel" role="menu" aria-label="Theme">
          {OPTIONS.map(({ mode: optionMode, label, Icon }) => (
            <button
              type="button"
              key={optionMode}
              role="menuitemradio"
              aria-checked={mode === optionMode}
              className={`theme-toggle-option${mode === optionMode ? " selected" : ""}`}
              onClick={() => select(optionMode)}
            >
              <Icon width={16} height={16} />
              <span>{label}</span>
              {mode === optionMode && <CheckMark />}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function CheckMark() {
  return (
    <svg width={14} height={14} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2}
      strokeLinecap="round" strokeLinejoin="round" className="theme-toggle-check">
      <path d="M5 13l4 4L19 7" />
    </svg>
  );
}
