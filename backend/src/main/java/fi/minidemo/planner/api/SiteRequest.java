package fi.minidemo.planner.api;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record SiteRequest(
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        int requiredEmployees,
        int estimatedDurationMinutes,
        List<String> requiredSkills,
        String instructions
) {}
