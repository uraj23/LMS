package com.example.hrclient.chat;

import java.time.LocalDate;

public record LeaveIntent(
        LocalDate startDate,
        Integer numberOfDays,
        String reason) {
}
