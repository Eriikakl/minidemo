package fi.minidemo.planner.api;

import java.time.LocalDate;
import java.time.LocalTime;

public record ShiftRequest(
        String employeeId,
        String siteId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        String notes
) {}
