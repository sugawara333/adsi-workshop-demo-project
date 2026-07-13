import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import type { DailyAttendanceResponse } from "./attendance-api";
import { AttendanceTable } from "./AttendanceTable";

describe("AttendanceTable — メモ表示", () => {
  const baseDays: DailyAttendanceResponse[] = [
    {
      date: "2025-01-15",
      records: [
        {
          id: "rec-1",
          workDate: "2025-01-15",
          clockIn: "2025-01-14T23:00:00Z",
          clockOut: "2025-01-15T08:00:00Z",
          corrected: false,
          clockInMemo: "電車遅延",
          clockOutMemo: "作業完了",
        },
      ],
      totalWorkMinutes: 540,
      breakMinutes: 60,
      workMinutes: 480,
      overtimeMinutes: 0,
    },
  ];

  it("備考列ヘッダーが表示される", () => {
    render(<AttendanceTable days={baseDays} />);
    expect(screen.getByText("備考")).toBeInTheDocument();
  });

  it("出勤メモと退勤メモが1列にまとめて表示される", () => {
    render(<AttendanceTable days={baseDays} />);
    expect(screen.getByText(/電車遅延/)).toBeInTheDocument();
    expect(screen.getByText(/作業完了/)).toBeInTheDocument();
  });

  it("メモがない場合は空欄で表示される", () => {
    const daysWithoutMemo: DailyAttendanceResponse[] = [
      {
        date: "2025-01-16",
        records: [
          {
            id: "rec-2",
            workDate: "2025-01-16",
            clockIn: "2025-01-15T23:00:00Z",
            clockOut: "2025-01-16T08:00:00Z",
            corrected: false,
            clockInMemo: null,
            clockOutMemo: null,
          },
        ],
        totalWorkMinutes: 540,
        breakMinutes: 60,
        workMinutes: 480,
        overtimeMinutes: 0,
      },
    ];
    render(<AttendanceTable days={daysWithoutMemo} />);
    expect(screen.getByText("備考")).toBeInTheDocument();
  });

  it("片方のメモだけの場合はそのまま表示される", () => {
    const daysPartialMemo: DailyAttendanceResponse[] = [
      {
        date: "2025-01-17",
        records: [
          {
            id: "rec-3",
            workDate: "2025-01-17",
            clockIn: "2025-01-16T23:00:00Z",
            clockOut: "2025-01-17T08:00:00Z",
            corrected: false,
            clockInMemo: "直行",
            clockOutMemo: null,
          },
        ],
        totalWorkMinutes: 540,
        breakMinutes: 60,
        workMinutes: 480,
        overtimeMinutes: 0,
      },
    ];
    render(<AttendanceTable days={daysPartialMemo} />);
    expect(screen.getByText(/直行/)).toBeInTheDocument();
  });
});
