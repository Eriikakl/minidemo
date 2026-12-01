package fi.minidemo.planner.api;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** API:n syötemalli kohteen päivämäärän, aikojen ja henkilöstötarpeen muuttamiseen. */
public record SiteRequest(
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        int requiredEmployees,
        int estimatedDurationMinutes,
        List<String> requiredSkills,
        String instructions
) {}
