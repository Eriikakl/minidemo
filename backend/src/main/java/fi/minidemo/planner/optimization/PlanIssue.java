package fi.minidemo.planner.optimization;

import java.time.LocalDate;
import java.time.LocalTime;

/** Käyttöliittymään palautettava virhe tai varoitus ja siihen liittyvä kohde/vuoro. */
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
