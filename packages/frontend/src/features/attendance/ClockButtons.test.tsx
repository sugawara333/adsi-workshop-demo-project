import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { ClockButtons } from "./ClockButtons";

vi.mock("./useAttendance", () => ({
  useTodayStatus: vi.fn(),
  useClockIn: () => ({ mutate: vi.fn(), isPending: false }),
  useClockOut: () => ({ mutate: vi.fn(), isPending: false }),
}));

import { useTodayStatus } from "./useAttendance";
const mockUseTodayStatus = vi.mocked(useTodayStatus);

describe("ClockButtons", () => {
  it("CLOCKED_IN状態で出勤ボタンが無効になる", () => {
    mockUseTodayStatus.mockReturnValue({
      data: {
        status: "CLOCKED_IN" as const,
        records: [{ id: "1", workDate: "2025-01-15", clockIn: "2025-01-15T00:00:00Z", clockOut: null, corrected: false }],
      },
      isLoading: false,
    } as ReturnType<typeof useTodayStatus>);

    render(<ClockButtons />);

    const clockInButton = screen.getByRole("button", { name: /出勤/ });
    expect(clockInButton).toBeDisabled();
  });
});
