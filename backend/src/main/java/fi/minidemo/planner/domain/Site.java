package fi.minidemo.planner.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record Site(
        String id,
        String name,
        String customer,
        String address,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        int estimatedDurationMinutes,
        int requiredEmployees,
        List<String> requiredSkills,
        String instructions
) {
    public Site {
        requiredSkills = requiredSkills == null ? List.of() : List.copyOf(requiredSkills);
    }

    public long durationHours() {
        return Duration.between(startTime, endTime).toMinutes() / 60;
    }
}
