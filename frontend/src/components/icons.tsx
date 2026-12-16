import type { SVGProps } from "react";

type IconProps = SVGProps<SVGSVGElement>;

function base(props: IconProps) {
  return {
    width: 20,
    height: 20,
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 1.75,
    strokeLinecap: "round" as const,
    strokeLinejoin: "round" as const,
    ...props,
  };
}

export function DashboardIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <rect x="3.5" y="3.5" width="7.5" height="7.5" rx="1.5" />
      <rect x="13" y="3.5" width="7.5" height="4.5" rx="1.5" />
      <rect x="13" y="10.5" width="7.5" height="10" rx="1.5" />
      <rect x="3.5" y="13.5" width="7.5" height="7" rx="1.5" />
    </svg>
  );
}

export function BoardIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <rect x="3.5" y="4.5" width="17" height="14" rx="2" />
      <path d="M3.5 9.5h17" />
      <circle cx="7.5" cy="7" r="0.9" fill="currentColor" stroke="none" />
      <circle cx="10.5" cy="7" r="0.9" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function EvaluationsIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M8 3.5h8a1.5 1.5 0 0 1 1.5 1.5v14a1.5 1.5 0 0 1-1.5 1.5H8A1.5 1.5 0 0 1 6.5 19V5A1.5 1.5 0 0 1 8 3.5Z" />
      <path d="M9.5 3.5V6h5V3.5" />
      <path d="m9.5 12.5 1.8 1.8L15 10.5" />
    </svg>
  );
}

export function MyEvaluationsIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <circle cx="12" cy="8" r="3.2" />
      <path d="M5.5 20c0-3.6 2.9-6.2 6.5-6.2s6.5 2.6 6.5 6.2" />
    </svg>
  );
}

export function ActionsIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <circle cx="12" cy="12" r="8.5" />
      <path d="m8.5 12.3 2.4 2.4 4.6-5.2" />
    </svg>
  );
}

export function FindingsIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M12 3.5 21 19H3L12 3.5Z" />
      <path d="M12 10v3.6" />
      <circle cx="12" cy="16.3" r="0.9" fill="currentColor" stroke="none" />
    </svg>
  );
}

export function RecommendationsIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M12 3.5a5.5 5.5 0 0 0-3 10.1c.6.4 1 .9 1 1.6v.8h4v-.8c0-.7.4-1.2 1-1.6A5.5 5.5 0 0 0 12 3.5Z" />
      <path d="M10 19h4" />
      <path d="M10.5 21h3" />
    </svg>
  );
}

export function ScoringIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M4 20V10.5" />
      <path d="M10 20V4" />
      <path d="M16 20v-7" />
      <path d="M20 20v-3.5" />
    </svg>
  );
}

export function CommitteeIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <circle cx="8.5" cy="8" r="2.6" />
      <circle cx="16.5" cy="8" r="2.6" />
      <path d="M3.5 19c0-2.9 2.3-5 5-5s5 2.1 5 5" />
      <path d="M12.5 14.3c.7-.2 1.4-.3 2-.3 2.7 0 5 2.1 5 5" />
    </svg>
  );
}

export function LogoutIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M9 4.5H6a1.5 1.5 0 0 0-1.5 1.5v12A1.5 1.5 0 0 0 6 19.5h3" />
      <path d="M14.5 16 19 12l-4.5-4" />
      <path d="M19 12H9" />
    </svg>
  );
}

export function OverdueIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <circle cx="12" cy="13" r="8" />
      <path d="M12 9.3V13l2.4 1.8" />
      <path d="M9 3.5h6" />
    </svg>
  );
}

export function ChevronRightIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="m9 5 7 7-7 7" />
    </svg>
  );
}

export function PaperclipIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M8 12.5 15.5 5a3 3 0 0 1 4.2 4.2l-9 9a1.7 1.7 0 0 1-2.4-2.4l8-8" />
    </svg>
  );
}

export function DownloadIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M12 4v10.5" />
      <path d="m8 11 4 4 4-4" />
      <path d="M5 18.5h14" />
    </svg>
  );
}

export function TrashIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M5 7h14" />
      <path d="M9 7V5.5A1.5 1.5 0 0 1 10.5 4h3A1.5 1.5 0 0 1 15 5.5V7" />
      <path d="M7 7v11.5A1.5 1.5 0 0 0 8.5 20h7a1.5 1.5 0 0 0 1.5-1.5V7" />
      <path d="M10.5 11v5.5" />
      <path d="M13.5 11v5.5" />
    </svg>
  );
}

export function KeyIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <circle cx="8" cy="14" r="4" />
      <path d="m11 11 8.5-8.5" />
      <path d="m16.5 5.5 2.5 2.5" />
      <path d="m14 8 2 2" />
    </svg>
  );
}

export function DirectorsIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <circle cx="9" cy="8" r="3" />
      <path d="M3.5 20c0-3.6 2.5-6.2 5.5-6.2s5.5 2.6 5.5 6.2" />
      <path d="M16 5.2c1.4.4 2.5 1.7 2.5 3.3 0 1.6-1.1 2.9-2.5 3.3" />
      <path d="M16.5 13.8c2.2.6 4 2.7 4 5.2" />
    </svg>
  );
}

export function SkillsIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <rect x="3.5" y="3.5" width="7" height="7" rx="1.5" />
      <rect x="13.5" y="3.5" width="7" height="7" rx="1.5" />
      <rect x="3.5" y="13.5" width="7" height="7" rx="1.5" />
      <path d="m14 17 2 2 4-4.5" />
    </svg>
  );
}

export function BenchmarkIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M4 20h16" />
      <rect x="5.5" y="11" width="3" height="7" rx="0.8" />
      <rect x="10.5" y="7" width="3" height="11" rx="0.8" />
      <rect x="15.5" y="13" width="3" height="5" rx="0.8" />
      <path d="M3.5 9.5h17" strokeDasharray="2 2" />
    </svg>
  );
}

export function ReportIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M7 3.5h7l4 4V20a.5.5 0 0 1-.5.5h-10.5a.5.5 0 0 1-.5-.5V4a.5.5 0 0 1 .5-.5z" />
      <path d="M14 3.5V8h4" />
      <path d="M9.5 12.5l1.8 1.8 3.4-3.6" />
      <path d="M9.5 17h5" />
    </svg>
  );
}

export function BellIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M6 9.5a6 6 0 0 1 12 0c0 4.5 1.8 6.5 2.5 7.5h-17c.7-1 2.5-3 2.5-7.5Z" />
      <path d="M10 20a2.2 2.2 0 0 0 4 0" />
    </svg>
  );
}

export function ChevronLeftIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M14.5 5.5 8 12l6.5 6.5" />
    </svg>
  );
}

export function PanelIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <rect x="3.5" y="4.5" width="17" height="15" rx="2.5" />
      <path d="M9.5 4.5v15" />
    </svg>
  );
}

export function SunIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <circle cx="12" cy="12" r="4.2" />
      <path d="M12 2.8v2.6M12 18.6v2.6M4.2 12H1.6M22.4 12h-2.6M5.9 5.9l1.8 1.8M16.3 16.3l1.8 1.8M18.1 5.9l-1.8 1.8M7.7 16.3l-1.8 1.8" />
    </svg>
  );
}

export function MoonIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <path d="M20 14.3A8.5 8.5 0 1 1 9.7 4a6.7 6.7 0 0 0 10.3 10.3Z" />
    </svg>
  );
}

export function MonitorIcon(props: IconProps) {
  return (
    <svg {...base(props)}>
      <rect x="3" y="4.5" width="18" height="12" rx="1.8" />
      <path d="M8.5 20h7M12 16.5V20" />
    </svg>
  );
}
