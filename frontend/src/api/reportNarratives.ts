import { apiClient } from "./client";
import type { NarrativeSection, ReportNarratives } from "./types";

export async function getReportNarratives(evaluationId: string): Promise<ReportNarratives> {
  const { data } = await apiClient.get<ReportNarratives>(`/api/evaluations/${evaluationId}/report-narratives`);
  return data;
}

export async function saveReportNarrative(
  evaluationId: string,
  section: NarrativeSection,
  text: string,
): Promise<ReportNarratives> {
  const { data } = await apiClient.put<ReportNarratives>(
    `/api/evaluations/${evaluationId}/report-narratives/${section}`,
    { text },
  );
  return data;
}

export async function resetReportNarrative(evaluationId: string, section: NarrativeSection): Promise<ReportNarratives> {
  const { data } = await apiClient.delete<ReportNarratives>(
    `/api/evaluations/${evaluationId}/report-narratives/${section}`,
  );
  return data;
}
