package fi.minidemo.planner.api;

import java.time.LocalDate;
import java.time.LocalTime;

/** API:n syötemalli vuoron lisäämistä tai muokkaamista varten. */
public record ShiftRequest(
        String employeeId,
        String siteId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        String notes
) {}
