package fi.minidemo.planner.domain;

import java.time.LocalDate;
import java.time.LocalTime;

/** Yhden työntekijän työvuoro, jonka tila etenee ehdotuksesta julkaisuun. */
public record Shift(
        String id,
        String employeeId,
        String siteId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        ShiftStatus status,
        String notes,
        boolean rearrangementRequired
) {
    /** Luo saman vuoron uudella elinkaaritilalla muuttamatta muita tietoja. */
    public Shift withStatus(ShiftStatus status) {
        return new Shift(id, employeeId, siteId, date, startTime, endTime, status, notes, rearrangementRequired);
    }

    /** Laskee vuoron keston minuutteina aloitus- ja lopetusajan erotuksesta. */
    public long durationMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }
}
