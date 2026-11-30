package fi.minidemo.planner.api;

import fi.minidemo.planner.domain.Availability;
import fi.minidemo.planner.domain.Preference;
import java.util.List;

public record AvailabilityRequest(
        List<Availability> availabilities,
        List<Preference> preferences
) {}
