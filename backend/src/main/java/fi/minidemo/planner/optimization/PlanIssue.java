package fi.minidemo.planner.optimization;

import java.time.LocalDate;
import java.time.LocalTime;

public record PlanIssue(
        String code,
        String severity,
        String title,
        String description,
        String siteId,
        String employeeId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime
) {}
