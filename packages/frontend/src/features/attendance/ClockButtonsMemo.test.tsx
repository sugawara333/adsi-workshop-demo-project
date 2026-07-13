import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ClockButtons } from "./ClockButtons";

vi.mock("./useAttendance", () => ({
  useTodayStatus: vi.fn(),
  useClockIn: vi.fn(),
  useClockOut: () => ({ mutate: vi.fn(), isPending: false }),
}));

import { useClockIn, useTodayStatus } from "./useAttendance";
const mockUseTodayStatus = vi.mocked(useTodayStatus);
const mockUseClockIn = vi.mocked(useClockIn);

describe("ClockButtons — メモ機能", () => {
  it("メモ入力欄が常時表示されている", () => {
    mockUseTodayStatus.mockReturnValue({
      data: {
        status: "NOT_CLOCKED_IN" as const,
        records: [],
      },
      isLoading: false,
    } as ReturnType<typeof useTodayStatus>);
    mockUseClockIn.mockReturnValue({
      mutate: vi.fn(),
      isPending: false,
    } as unknown as ReturnType<typeof useClockIn>);

    render(<ClockButtons />);

    const memoInput = screen.getByPlaceholderText("メモ（任意）");
    expect(memoInput).toBeInTheDocument();
  });

  it("メモ入力欄に200文字の上限表示がある", () => {
    mockUseTodayStatus.mockReturnValue({
      data: {
        status: "NOT_CLOCKED_IN" as const,
        records: [],
      },
      isLoading: false,
    } as ReturnType<typeof useTodayStatus>);
    mockUseClockIn.mockReturnValue({
      mutate: vi.fn(),
      isPending: false,
    } as unknown as ReturnType<typeof useClockIn>);

    render(<ClockButtons />);

    expect(screen.getByText(/0\/200/)).toBeInTheDocument();
  });

  it("出勤ボタン押下時にメモの内容がmutateに渡される", async () => {
    const mutateFn = vi.fn();
    mockUseTodayStatus.mockReturnValue({
      data: {
        status: "NOT_CLOCKED_IN" as const,
        records: [],
      },
      isLoading: false,
    } as ReturnType<typeof useTodayStatus>);
    mockUseClockIn.mockReturnValue({
      mutate: mutateFn,
      isPending: false,
    } as unknown as ReturnType<typeof useClockIn>);

    render(<ClockButtons />);

    const memoInput = screen.getByPlaceholderText("メモ（任意）");
    await userEvent.type(memoInput, "電車遅延");

    const clockInButton = screen.getByRole("button", { name: /出勤/ });
    await userEvent.click(clockInButton);

    expect(mutateFn).toHaveBeenCalledWith("電車遅延");
  });

  it("メモなしで出勤打刻できる", async () => {
    const mutateFn = vi.fn();
    mockUseTodayStatus.mockReturnValue({
      data: {
        status: "NOT_CLOCKED_IN" as const,
        records: [],
      },
      isLoading: false,
    } as ReturnType<typeof useTodayStatus>);
    mockUseClockIn.mockReturnValue({
      mutate: mutateFn,
      isPending: false,
    } as unknown as ReturnType<typeof useClockIn>);

    render(<ClockButtons />);

    const clockInButton = screen.getByRole("button", { name: /出勤/ });
    await userEvent.click(clockInButton);

    expect(mutateFn).toHaveBeenCalledWith("");
  });

  it("200文字を超える入力ができない", async () => {
    mockUseTodayStatus.mockReturnValue({
      data: {
        status: "NOT_CLOCKED_IN" as const,
        records: [],
      },
      isLoading: false,
    } as ReturnType<typeof useTodayStatus>);
    mockUseClockIn.mockReturnValue({
      mutate: vi.fn(),
      isPending: false,
    } as unknown as ReturnType<typeof useClockIn>);

    render(<ClockButtons />);

    const memoInput = screen.getByPlaceholderText("メモ（任意）") as HTMLTextAreaElement;
    expect(memoInput).toHaveAttribute("maxLength", "200");
  });
});
