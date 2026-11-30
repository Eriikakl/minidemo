package fi.minidemo.planner.domain;

import java.time.LocalDate;
import java.time.LocalTime;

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
    public Shift withStatus(ShiftStatus status) {
        return new Shift(id, employeeId, siteId, date, startTime, endTime, status, notes, rearrangementRequired);
    }

    public long durationMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }
}
