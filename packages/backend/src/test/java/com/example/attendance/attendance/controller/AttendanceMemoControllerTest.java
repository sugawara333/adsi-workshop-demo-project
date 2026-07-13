package com.example.attendance.attendance.controller;

import com.example.attendance.attendance.dto.AttendanceRecordResponse;
import com.example.attendance.attendance.service.AttendanceService;
import com.example.attendance.common.config.CorsConfig;
import com.example.attendance.common.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = AttendanceController.class,
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = {SecurityConfig.class, CorsConfig.class}
    )
)
@Import(AttendanceMemoControllerTest.TestSecurityConfig.class)
@ActiveProfiles("test")
class AttendanceMemoControllerTest {

    @org.springframework.boot.test.context.TestConfiguration
    static class TestSecurityConfig {
        @Bean
        public SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AttendanceService attendanceService;

    private static final UUID EMPLOYEE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID RECORD_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

    @Test
    @DisplayName("POST /api/attendance/clock-in メモ付きリクエストボディで201を返す")
    void clockIn_withMemoBody_returns201() throws Exception {
        // Arrange
        var response = new AttendanceRecordResponse(
                RECORD_ID,
                LocalDate.of(2025, 1, 15),
                Instant.parse("2025-01-15T00:00:00Z"),
                null,
                false,
                "電車遅延",
                null
        );
        when(attendanceService.clockIn(EMPLOYEE_ID, "電車遅延")).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/attendance/clock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"employeeId": "%s", "memo": "電車遅延"}
                            """.formatted(EMPLOYEE_ID)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clockInMemo").value("電車遅延"));
    }

    @Test
    @DisplayName("POST /api/attendance/clock-in メモなしで201を返す（後方互換）")
    void clockIn_withoutMemo_returns201() throws Exception {
        // Arrange
        var response = new AttendanceRecordResponse(
                RECORD_ID,
                LocalDate.of(2025, 1, 15),
                Instant.parse("2025-01-15T00:00:00Z"),
                null,
                false,
                null,
                null
        );
        when(attendanceService.clockIn(EMPLOYEE_ID, null)).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/attendance/clock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"employeeId": "%s"}
                            """.formatted(EMPLOYEE_ID)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clockInMemo").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/attendance/clock-out メモ付きで200を返す")
    void clockOut_withMemo_returns200() throws Exception {
        // Arrange
        var response = new AttendanceRecordResponse(
                RECORD_ID,
                LocalDate.of(2025, 1, 15),
                Instant.parse("2025-01-14T23:00:00Z"),
                Instant.parse("2025-01-15T08:00:00Z"),
                false,
                null,
                "作業完了"
        );
        when(attendanceService.clockOut(EMPLOYEE_ID, "作業完了")).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/attendance/clock-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"employeeId": "%s", "memo": "作業完了"}
                            """.formatted(EMPLOYEE_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clockOutMemo").value("作業完了"));
    }

    @Test
    @DisplayName("PUT /api/attendance/{recordId}/memo メモ編集で200を返す")
    void updateMemo_validRequest_returns200() throws Exception {
        // Arrange
        var response = new AttendanceRecordResponse(
                RECORD_ID,
                LocalDate.of(2025, 1, 15),
                Instant.parse("2025-01-14T23:00:00Z"),
                Instant.parse("2025-01-15T08:00:00Z"),
                false,
                "更新メモ",
                "退勤メモ"
        );
        when(attendanceService.updateMemo(RECORD_ID, EMPLOYEE_ID, "更新メモ", "退勤メモ"))
                .thenReturn(response);

        // Act & Assert
        mockMvc.perform(put("/api/attendance/{recordId}/memo", RECORD_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"employeeId": "%s", "clockInMemo": "更新メモ", "clockOutMemo": "退勤メモ"}
                            """.formatted(EMPLOYEE_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clockInMemo").value("更新メモ"))
                .andExpect(jsonPath("$.clockOutMemo").value("退勤メモ"));
    }

    @Test
    @DisplayName("POST /api/attendance/clock-in メモ200文字超で400を返す")
    void clockIn_memoTooLong_returns400() throws Exception {
        var longMemo = "あ".repeat(201);

        // Act & Assert
        mockMvc.perform(post("/api/attendance/clock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"employeeId": "%s", "memo": "%s"}
                            """.formatted(EMPLOYEE_ID, longMemo)))
                .andExpect(status().isBadRequest());
    }
}
