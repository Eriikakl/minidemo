package fi.minidemo.planner.domain;

import java.time.LocalDate;
import java.time.LocalTime;

/** Työntekijän yhden päivän saatavuusaika tai koko päivän este. */
public record Availability(
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        // Estää vuoron sijoittamisen tälle päivälle, vaikka kellonajat täsmäisivät.
        boolean blocked
) {}
