package fi.minidemo.planner.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Siivouskohteen tiedot ja yhden työvuoron henkilöstötarve. */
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
        // Puuttuva osaamislista tulkitaan kohteeksi, jolla ei ole erityisvaatimuksia.
        requiredSkills = requiredSkills == null ? List.of() : List.copyOf(requiredSkills);
    }

    /** Palauttaa aikavälin kokonaiset tunnit; optimointi käyttää tätä tuntirajoissa. */
    public long durationHours() {
        return Duration.between(startTime, endTime).toMinutes() / 60;
    }
}
