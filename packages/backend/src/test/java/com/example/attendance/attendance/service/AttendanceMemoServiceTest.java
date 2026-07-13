package com.example.attendance.attendance.service;

import com.example.attendance.attendance.entity.AttendanceRecord;
import com.example.attendance.attendance.repository.AttendanceRecordRepository;
import com.example.attendance.department.entity.Department;
import com.example.attendance.employee.entity.Employee;
import com.example.attendance.employee.entity.Role;
import com.example.attendance.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceMemoServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2025-01-15T00:00:00Z");
    private static final ZoneId ZONE_TOKYO = ZoneId.of("Asia/Tokyo");
    private static final LocalDate TODAY_TOKYO = LocalDate.of(2025, 1, 15);

    @Mock
    private AttendanceRecordRepository attendanceRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    private AttendanceServiceImpl service;

    private Employee employee;
    private Employee otherEmployee;

    @BeforeEach
    void setUp() {
        var clock = Clock.fixed(FIXED_INSTANT, ZONE_TOKYO);
        service = new AttendanceServiceImpl(attendanceRepository, employeeRepository, clock);

        var department = Department.builder()
                .id(UUID.randomUUID())
                .name("Engineering")
                .build();

        employee = Employee.builder()
                .id(UUID.randomUUID())
                .name("田中太郎")
                .email("tanaka@example.com")
                .password("hashed")
                .department(department)
                .role(Role.EMPLOYEE)
                .isManager(false)
                .hireDate(LocalDate.of(2024, 4, 1))
                .build();

        otherEmployee = Employee.builder()
                .id(UUID.randomUUID())
                .name("鈴木花子")
                .email("suzuki@example.com")
                .password("hashed")
                .department(department)
                .role(Role.EMPLOYEE)
                .isManager(false)
                .hireDate(LocalDate.of(2024, 4, 1))
                .build();
    }

    @Nested
    @DisplayName("出勤打刻 — メモ付き")
    class ClockInWithMemo {

        @Test
        @DisplayName("メモ付きで出勤打刻するとメモが保存される")
        void clockIn_withMemo_savesMemo() {
            // Arrange
            when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.clockIn(employee.getId(), "電車遅延のため");

            // Assert
            assertThat(result.clockInMemo()).isEqualTo("電車遅延のため");

            var captor = ArgumentCaptor.forClass(AttendanceRecord.class);
            verify(attendanceRepository).save(captor.capture());
            assertThat(captor.getValue().getClockInMemo()).isEqualTo("電車遅延のため");
        }

        @Test
        @DisplayName("メモなしで出勤打刻できる（後方互換）")
        void clockIn_withoutMemo_savesNullMemo() {
            // Arrange
            when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.clockIn(employee.getId(), null);

            // Assert
            assertThat(result.clockInMemo()).isNull();
        }
    }

    @Nested
    @DisplayName("退勤打刻 — メモ付き")
    class ClockOutWithMemo {

        @Test
        @DisplayName("メモ付きで退勤打刻するとメモが保存される")
        void clockOut_withMemo_savesMemo() {
            // Arrange
            var openRecord = AttendanceRecord.builder()
                    .id(UUID.randomUUID())
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(Instant.parse("2025-01-14T23:00:00Z"))
                    .build();
            when(attendanceRepository.findByEmployeeIdAndWorkDateAndClockOutIsNull(employee.getId(), TODAY_TOKYO))
                    .thenReturn(Optional.of(openRecord));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.clockOut(employee.getId(), "作業完了");

            // Assert
            assertThat(result.clockOutMemo()).isEqualTo("作業完了");

            var captor = ArgumentCaptor.forClass(AttendanceRecord.class);
            verify(attendanceRepository).save(captor.capture());
            assertThat(captor.getValue().getClockOutMemo()).isEqualTo("作業完了");
        }

        @Test
        @DisplayName("メモなしで退勤打刻できる（後方互換）")
        void clockOut_withoutMemo_savesNullMemo() {
            // Arrange
            var openRecord = AttendanceRecord.builder()
                    .id(UUID.randomUUID())
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(Instant.parse("2025-01-14T23:00:00Z"))
                    .build();
            when(attendanceRepository.findByEmployeeIdAndWorkDateAndClockOutIsNull(employee.getId(), TODAY_TOKYO))
                    .thenReturn(Optional.of(openRecord));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.clockOut(employee.getId(), null);

            // Assert
            assertThat(result.clockOutMemo()).isNull();
        }
    }

    @Nested
    @DisplayName("メモ編集")
    class UpdateMemo {

        @Test
        @DisplayName("本人が当月レコードのメモを編集できる")
        void updateMemo_ownRecord_currentMonth_updatesSuccessfully() {
            // Arrange
            var recordId = UUID.randomUUID();
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(Instant.parse("2025-01-14T23:00:00Z"))
                    .clockOut(Instant.parse("2025-01-15T08:00:00Z"))
                    .clockInMemo("元のメモ")
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.updateMemo(recordId, employee.getId(), "更新メモ", "退勤メモ");

            // Assert
            assertThat(result.clockInMemo()).isEqualTo("更新メモ");
            assertThat(result.clockOutMemo()).isEqualTo("退勤メモ");
        }

        @Test
        @DisplayName("他人のレコードのメモ編集は403エラー")
        void updateMemo_otherEmployeeRecord_throwsForbidden() {
            // Arrange
            var recordId = UUID.randomUUID();
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(Instant.parse("2025-01-14T23:00:00Z"))
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));

            // Act & Assert
            assertThatThrownBy(() -> service.updateMemo(recordId, otherEmployee.getId(), "不正な編集", null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("403");
        }

        @Test
        @DisplayName("当月外のレコードのメモ編集は400エラー")
        void updateMemo_pastMonth_throwsBadRequest() {
            // Arrange
            var recordId = UUID.randomUUID();
            var lastMonth = LocalDate.of(2024, 12, 15);
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(lastMonth)
                    .clockIn(Instant.parse("2024-12-14T23:00:00Z"))
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));

            // Act & Assert
            assertThatThrownBy(() -> service.updateMemo(recordId, employee.getId(), "期限切れ編集", null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("400");
        }

        @Test
        @DisplayName("メモが200文字を超える場合は400エラー")
        void updateMemo_memoTooLong_throwsBadRequest() {
            // Arrange
            var recordId = UUID.randomUUID();
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(Instant.parse("2025-01-14T23:00:00Z"))
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));

            var longMemo = "あ".repeat(201);

            // Act & Assert
            assertThatThrownBy(() -> service.updateMemo(recordId, employee.getId(), longMemo, null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("400");
        }
    }

    @Nested
    @DisplayName("履歴取得 — メモ含む")
    class HistoryWithMemo {

        @Test
        @DisplayName("履歴レスポンスにメモが含まれる")
        void getHistory_recordsWithMemo_includesMemoInResponse() {
            // Arrange
            var record = AttendanceRecord.builder()
                    .id(UUID.randomUUID())
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(Instant.parse("2025-01-14T23:00:00Z"))
                    .clockOut(Instant.parse("2025-01-15T08:00:00Z"))
                    .clockInMemo("出勤メモ")
                    .clockOutMemo("退勤メモ")
                    .corrected(false)
                    .build();
            when(attendanceRepository.findByEmployeeIdAndWorkDateBetween(
                    employee.getId(),
                    LocalDate.of(2025, 1, 1),
                    LocalDate.of(2025, 1, 31)
            )).thenReturn(java.util.List.of(record));

            // Act
            var result = service.getHistory(employee.getId(), "2025-01");

            // Assert
            var dayRecord = result.days().get(0).records().get(0);
            assertThat(dayRecord.clockInMemo()).isEqualTo("出勤メモ");
            assertThat(dayRecord.clockOutMemo()).isEqualTo("退勤メモ");
        }
    }
}
