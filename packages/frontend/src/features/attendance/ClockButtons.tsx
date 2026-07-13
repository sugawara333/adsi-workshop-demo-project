"use client";

import { LogIn, LogOut } from "lucide-react";
import { useEffect, useState } from "react";
import { Skeleton } from "@/components/ui/skeleton";
import { formatTime } from "./format";
import { useClockIn, useClockOut, useTodayStatus } from "./useAttendance";

function CurrentTime() {
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);

  const timeStr = now.toLocaleTimeString("ja-JP", {
    timeZone: "Asia/Tokyo",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hour12: false,
  });

  const dateStr = now.toLocaleDateString("ja-JP", {
    timeZone: "Asia/Tokyo",
    year: "numeric",
    month: "long",
    day: "numeric",
    weekday: "long",
  });

  return (
    <div className="text-center">
      <p className="text-4xl font-bold tabular-nums tracking-tight">{timeStr}</p>
      <p className="text-sm text-muted-foreground mt-1">{dateStr}</p>
    </div>
  );
}

const VARIANT_CLASSES = {
  blue: "bg-blue-500 hover:bg-blue-600 active:bg-blue-700",
  orange: "bg-orange-500 hover:bg-orange-600 active:bg-orange-700",
} as const;

interface ClockButtonProps {
  icon: React.ReactNode;
  label: string;
  disabled: boolean;
  onClick: () => void;
  variant: keyof typeof VARIANT_CLASSES;
}

function ClockButton({ icon, label, disabled, onClick, variant }: ClockButtonProps) {
  return (
    <button
      type="button"
      disabled={disabled}
      onClick={onClick}
      className={`flex flex-col items-center justify-center gap-2 rounded-xl py-8 text-white transition-colors disabled:bg-gray-200 disabled:text-gray-400 ${VARIANT_CLASSES[variant]}`}
    >
      {icon}
      <span className="text-lg font-bold">{label}</span>
    </button>
  );
}

const STATUS_LABELS = {
  NOT_CLOCKED_IN: "未出勤",
  CLOCKED_IN: "勤務中",
  CLOCKED_OUT: "退勤済み",
} as const;

export function ClockButtons() {
  const { data: todayStatus, isLoading } = useTodayStatus();
  const clockInMutation = useClockIn();
  const clockOutMutation = useClockOut();
  const [memo, setMemo] = useState("");

  if (isLoading) {
    return (
      <div className="rounded-lg border p-6 space-y-4">
        <Skeleton className="h-12 w-48 mx-auto" />
        <Skeleton className="h-5 w-24 mx-auto" />
        <div className="flex justify-center gap-4">
          <Skeleton className="h-10 w-28" />
          <Skeleton className="h-10 w-28" />
        </div>
      </div>
    );
  }

  const status = todayStatus?.status ?? "NOT_CLOCKED_IN";
  const canClockIn = status === "NOT_CLOCKED_IN" || status !== "CLOCKED_OUT";
  const canClockOut = status === "CLOCKED_IN";
  const isPending = clockInMutation.isPending || clockOutMutation.isPending;

  const lastRecord = todayStatus?.records[todayStatus.records.length - 1];

  return (
    <div className="rounded-lg border p-6 space-y-4">
      <CurrentTime />
      <div className="flex items-center justify-center gap-2">
        <span className="text-sm text-muted-foreground">{STATUS_LABELS[status]}</span>
        {lastRecord && status === "CLOCKED_IN" && (
          <span className="text-sm text-muted-foreground">
            ({formatTime(lastRecord.clockIn)} ~)
          </span>
        )}
      </div>
      <div className="max-w-md mx-auto">
        <textarea
          placeholder="メモ（任意）"
          maxLength={200}
          value={memo}
          onChange={(e) => setMemo(e.target.value)}
          className="w-full rounded-lg border p-2 text-sm resize-none"
          rows={2}
        />
        <p className="text-xs text-muted-foreground text-right">{memo.length}/200</p>
      </div>
      <div className="grid grid-cols-2 gap-4 max-w-md mx-auto">
        <ClockButton
          icon={<LogIn className="h-8 w-8" />}
          label="出勤"
          disabled={!canClockIn || isPending}
          onClick={() => { clockInMutation.mutate(memo); setMemo(""); }}
          variant="blue"
        />
        <ClockButton
          icon={<LogOut className="h-8 w-8" />}
          label="退勤"
          disabled={!canClockOut || isPending}
          onClick={() => { clockOutMutation.mutate(memo); setMemo(""); }}
          variant="orange"
        />
      </div>
    </div>
  );
}
