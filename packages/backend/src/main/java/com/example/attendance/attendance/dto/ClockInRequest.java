package com.example.attendance.attendance.dto;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ClockInRequest(
    UUID employeeId,
    @Size(max = 200) String memo
) {
}
