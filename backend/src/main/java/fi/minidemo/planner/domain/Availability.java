package fi.minidemo.planner.domain;

import java.time.LocalDate;
import java.time.LocalTime;

public record Availability(
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        boolean blocked
) {}
