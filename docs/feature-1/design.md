# 打刻メモ機能 — 基本設計

## 確定仕様（qa.md より）

| 項目 | 決定事項 |
|------|---------|
| 対象 | 出勤・退勤それぞれにメモを記入・保存 |
| 必須/任意 | 任意（空欄で打刻可能） |
| 文字数上限 | 200文字 |
| 編集 | 本人のみ、当月の締め日まで編集・追記可能 |
| 表示範囲 | 本人＋管理者（チーム勤怠画面にも表示） |
| 履歴テーブル | 1列にまとめて常時表示 |
| 打刻UI | 入力欄を常時表示 |

---

## 1. DB 設計

### マイグレーション: `V5__add_memo_to_attendance_records.sql`

```sql
ALTER TABLE attendance_records
    ADD COLUMN clock_in_memo VARCHAR(200),
    ADD COLUMN clock_out_memo VARCHAR(200);
```

- 既存レコードは `NULL`（メモなし）
- `NOT NULL` 制約は付けない（任意入力のため）

---

## 2. Entity 変更

### `AttendanceRecord.java`

```java
@Column(length = 200)
private String clockInMemo;

@Column(length = 200)
private String clockOutMemo;
```

---

## 3. API 設計

### 3.1 打刻 API の変更（メモ付き打刻）

#### POST `/api/attendance/clock-in`

**リクエスト変更**: クエリパラメータ → JSON ボディ

```json
{
  "employeeId": "uuid",
  "memo": "出勤メモ（任意、最大200文字）"
}
```

#### POST `/api/attendance/clock-out`

```json
{
  "employeeId": "uuid",
  "memo": "退勤メモ（任意、最大200文字）"
}
```

> **後方互換**: `memo` フィールドは nullable。省略時は従来と同じ動作。

### 3.2 メモ編集 API（新規）

#### PUT `/api/attendance/{recordId}/memo`

```json
{
  "employeeId": "uuid",
  "clockInMemo": "出勤メモ（任意）",
  "clockOutMemo": "退勤メモ（任意）"
}
```

**レスポンス**: `AttendanceRecordResponse`（更新後）

**バリデーション**:
- `employeeId` がレコードの本人であること（403 Forbidden）
- レコードの `workDate` が当月であること（400 Bad Request: "編集期限を過ぎています"）
- 各メモが 200文字以内であること（400 Bad Request）

### 3.3 レスポンス DTO の変更

#### `AttendanceRecordResponse`

```json
{
  "id": "uuid",
  "workDate": "2026-07-13",
  "clockIn": "2026-07-13T00:00:00Z",
  "clockOut": "2026-07-13T09:00:00Z",
  "corrected": false,
  "clockInMemo": "電車遅延のため",
  "clockOutMemo": null
}
```

全レスポンス（today, history, team 等）に `clockInMemo` / `clockOutMemo` が含まれる。

---

## 4. Backend 実装方針

### DTO（新規/変更）

| ファイル | 変更内容 |
|---------|---------|
| `ClockInRequest.java` (新規) | `record(UUID employeeId, @Size(max=200) String memo)` |
| `ClockOutRequest.java` (新規) | `record(UUID employeeId, @Size(max=200) String memo)` |
| `UpdateMemoRequest.java` (新規) | `record(UUID employeeId, @Size(max=200) String clockInMemo, @Size(max=200) String clockOutMemo)` |
| `AttendanceRecordResponse.java` | `clockInMemo`, `clockOutMemo` フィールド追加 |

### Service

| メソッド | 変更内容 |
|---------|---------|
| `clockIn(UUID, String memo)` | memo を Entity に保存 |
| `clockOut(UUID, String memo)` | memo を Entity に保存 |
| `updateMemo(UUID recordId, UUID employeeId, String clockInMemo, String clockOutMemo)` | 新規。本人確認＋当月チェック＋更新 |

### Controller

| エンドポイント | 変更内容 |
|--------------|---------|
| `POST /clock-in` | `@RequestParam` → `@RequestBody ClockInRequest` |
| `POST /clock-out` | `@RequestParam` → `@RequestBody ClockOutRequest` |
| `PUT /{recordId}/memo` | 新規 |

---

## 5. Frontend 実装方針

### 5.1 打刻画面（`ClockButtons.tsx`）

- 打刻ボタンの上に `<textarea>` を常時表示（プレースホルダー: "メモ（任意）"）
- 文字数カウンター表示（`0/200`）
- 打刻ボタン押下時にメモの内容を API に送信
- 打刻成功後にメモ欄をクリア

### 5.2 履歴テーブル（`AttendanceTable.tsx`）

- 「備考」列を追加（残業列の右）
- 表示形式: `出勤: ○○ / 退勤: ○○`（片方だけの場合はそのまま表示）
- 本人の場合はクリックで編集モーダル（または inline 編集）を開く

### 5.3 API クライアント（`attendance-api.ts`）

- `clockIn` / `clockOut` を POST body 方式に変更
- `updateMemo` 関数を追加
- `AttendanceRecordResponse` に `clockInMemo` / `clockOutMemo` を追加

### 5.4 型定義変更

```typescript
export interface AttendanceRecordResponse {
  id: string;
  workDate: string;
  clockIn: string;
  clockOut: string | null;
  corrected: boolean;
  clockInMemo: string | null;   // 追加
  clockOutMemo: string | null;  // 追加
}
```

---

## 6. 変更ファイル一覧

### Backend

| パス | 操作 |
|------|------|
| `db/migration/V5__add_memo_to_attendance_records.sql` | 新規 |
| `attendance/entity/AttendanceRecord.java` | 変更 |
| `attendance/dto/ClockInRequest.java` | 新規 |
| `attendance/dto/ClockOutRequest.java` | 新規 |
| `attendance/dto/UpdateMemoRequest.java` | 新規 |
| `attendance/dto/AttendanceRecordResponse.java` | 変更 |
| `attendance/service/AttendanceService.java` | 変更 |
| `attendance/service/AttendanceServiceImpl.java` | 変更 |
| `attendance/controller/AttendanceController.java` | 変更 |

### Frontend

| パス | 操作 |
|------|------|
| `features/attendance/attendance-api.ts` | 変更 |
| `features/attendance/useAttendance.ts` | 変更 |
| `features/attendance/ClockButtons.tsx` | 変更 |
| `features/attendance/AttendanceTable.tsx` | 変更 |

---

## 7. テスト観点

### Backend

- 打刻時にメモが保存されること（出勤/退勤）
- メモなしで打刻できること（後方互換）
- メモ200文字超でバリデーションエラー
- メモ編集が本人のみ成功すること
- 当月外のレコードのメモ編集が拒否されること
- 履歴 API のレスポンスにメモが含まれること

### Frontend

- 打刻ボタン近くにメモ入力欄が表示されること
- メモなしで打刻できること
- 200文字を超える入力が制限されること
- 打刻成功後にメモ欄がクリアされること
- 履歴テーブルにメモ列が表示されること
