import { apiClient } from "./client";
import type { FrameworkDetail, FrameworkOption } from "./types";

/** The framework the organisation's new evaluations use. */
export async function getFramework(): Promise<FrameworkDetail> {
  const { data } = await apiClient.get<FrameworkDetail>("/api/frameworks/active");
  return data;
}

export async function listFrameworks(): Promise<FrameworkOption[]> {
  const { data } = await apiClient.get<FrameworkOption[]>("/api/frameworks");
  return data;
}

export async function selectFramework(frameworkId: string): Promise<FrameworkDetail> {
  const { data } = await apiClient.put<FrameworkDetail>("/api/frameworks/active", { frameworkId });
  return data;
}
