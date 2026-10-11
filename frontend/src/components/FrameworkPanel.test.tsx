import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { listFrameworks, selectFramework } from "../api/frameworks";
import type { FrameworkOption } from "../api/types";
import { FrameworkPanel } from "./FrameworkPanel";

vi.mock("../api/frameworks", () => ({
  listFrameworks: vi.fn(),
  selectFramework: vi.fn(),
}));

const mockedListFrameworks = vi.mocked(listFrameworks);
const mockedSelectFramework = vi.mocked(selectFramework);

const frameworks: FrameworkOption[] = [
  {
    id: "cbn",
    code: "CBN_2023",
    name: "CBN Corporate Governance Guidelines",
    version: "2023",
    description: "Guidelines for banks.",
    draft: true,
    selected: false,
    dimensionCount: 18,
    questionCounts: { BOARD: 46 },
  },
  {
    id: "nccg",
    code: "NCCG_2018",
    name: "Nigerian Code of Corporate Governance",
    version: "2018",
    description: null,
    draft: false,
    selected: true,
    dimensionCount: 18,
    questionCounts: { BOARD: 58 },
  },
];

function item(name: string) {
  return screen.getByRole("heading", { name: new RegExp(name) }).closest("li")!;
}

describe("FrameworkPanel", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockedListFrameworks.mockResolvedValue(frameworks);
  });

  it("shows which framework is in use and marks draft frameworks", async () => {
    render(<FrameworkPanel canChange />);

    await screen.findByText("Guidelines for banks.");
    expect(within(item("Nigerian Code")).getByText("In use")).toBeInTheDocument();
    expect(within(item("CBN")).getByText("Draft")).toBeInTheDocument();
    expect(within(item("CBN")).getByText("18 dimensions · 46 Board questions")).toBeInTheDocument();
    expect(within(item("Nigerian Code")).queryByRole("button")).not.toBeInTheDocument();
  });

  it("switches the framework used for new evaluations", async () => {
    mockedSelectFramework.mockResolvedValue({} as Awaited<ReturnType<typeof selectFramework>>);
    render(<FrameworkPanel canChange />);

    await userEvent.click(await screen.findByRole("button", { name: "Use for new evaluations" }));

    expect(mockedSelectFramework).toHaveBeenCalledWith("cbn");
    expect(await within(item("CBN")).findByText("In use")).toBeInTheDocument();
    expect(within(item("Nigerian Code")).getByRole("button", { name: "Use for new evaluations" })).toBeInTheDocument();
  });

  it("is read-only for users who can't manage the board", async () => {
    render(<FrameworkPanel canChange={false} />);

    await screen.findByText("Guidelines for banks.");
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });
});
