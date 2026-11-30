package fi.minidemo.planner.domain;

import java.util.ArrayList;
import java.util.List;

public record Employee(
        String id,
        String firstName,
        String lastName,
        List<String> skills,
        int weeklyHourLimit,
        int dailyHourLimit,
        int minRestHours,
        boolean availabilityConfirmed,
        List<Availability> availabilities,
        List<Preference> preferences,
        List<String> experiencedSiteIds
) {
    public Employee {
        skills = skills == null ? List.of() : List.copyOf(skills);
        availabilities = availabilities == null ? List.of() : List.copyOf(availabilities);
        preferences = preferences == null ? List.of() : List.copyOf(preferences);
        experiencedSiteIds = experiencedSiteIds == null ? List.of() : List.copyOf(experiencedSiteIds);
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    public Employee withAvailability(List<Availability> availability, List<Preference> preferences, boolean confirmed) {
        return new Employee(id, firstName, lastName, skills, weeklyHourLimit, dailyHourLimit,
                minRestHours, confirmed, availability, preferences, experiencedSiteIds);
    }
}
