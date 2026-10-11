import type { EvaluationType } from "../api/types";

export const EVALUATION_TYPE_LABELS: Record<EvaluationType, string> = {
  BOARD: "Board",
  DIRECTOR_PEER: "Director Peer-to-Peer",
  COMMITTEE: "Committee",
  CHAIRMAN: "Chairman",
};

export function evaluationTitle(type: EvaluationType, subjectName: string | null): string {
  switch (type) {
    case "BOARD":
      return "Board Evaluation";
    case "DIRECTOR_PEER":
      return `Peer Evaluation of ${subjectName ?? "?"}`;
    case "COMMITTEE":
      return `Committee Evaluation: ${subjectName ?? "?"}`;
    case "CHAIRMAN":
      return subjectName ? `Chairman Evaluation (${subjectName})` : "Chairman Evaluation";
  }
}
