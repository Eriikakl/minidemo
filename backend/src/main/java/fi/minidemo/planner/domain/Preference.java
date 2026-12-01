package fi.minidemo.planner.domain;

import java.time.LocalDate;

/** Työntekijän pehmeä toive; esimerkiksi DAY, DAY_OFF tai SHIFT tietylle päivälle. */
public record Preference(
        LocalDate date,
        String kind,
        String value
) {}
