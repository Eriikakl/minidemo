package fi.minidemo.planner.domain;

import java.time.LocalDate;

public record Preference(
        LocalDate date,
        String kind,
        String value
) {}
