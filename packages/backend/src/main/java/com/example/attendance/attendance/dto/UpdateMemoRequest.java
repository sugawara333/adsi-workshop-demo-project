package com.example.attendance.attendance.dto;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateMemoRequest(
    UUID employeeId,
    @Size(max = 200) String clockInMemo,
    @Size(max = 200) String clockOutMemo
) {
}
