package fi.minidemo.planner.optimization;

import fi.minidemo.planner.domain.Availability;
import fi.minidemo.planner.domain.Employee;
import fi.minidemo.planner.domain.Preference;
import fi.minidemo.planner.domain.Shift;
import fi.minidemo.planner.domain.ShiftStatus;
import fi.minidemo.planner.domain.Site;
import fi.minidemo.planner.repository.InMemoryEmployeeRepository;
import fi.minidemo.planner.repository.InMemorySiteRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Valitsee vuoroihin työntekijöitä kohde kerrallaan; ei etsi koko viikon globaalia optimia. */
@Service
public class ShiftOptimizer {
    private final InMemoryEmployeeRepository employees;
    private final InMemorySiteRepository sites;

    public ShiftOptimizer(InMemoryEmployeeRepository employees, InMemorySiteRepository sites) {
        this.employees = employees;
        this.sites = sites;
    }

    /**
     * Käsittelee kohteet yksi kerrallaan ja valitsee kuhunkin sopivat työntekijät.
     * Pakolliset ehdot pudottavat ehdokkaan pois; toivepisteet vaikuttavat vain valintajärjestykseen.
     */
    public OptimizationResult optimize() {
        List<Shift> proposed = new ArrayList<>();
        List<PlanIssue> issues = new ArrayList<>();
        Map<String, Long> hours = new LinkedHashMap<>();
        Map<String, Integer> preferences = new LinkedHashMap<>();
        employees.findAll().forEach(e -> {
            hours.put(e.id(), 0L);
            preferences.put(e.fullName(), 0);
        });

        for (Employee employee : employees.findAll()) {
            if (!employee.availabilityConfirmed()) {
                issues.add(new PlanIssue("MISSING_AVAILABILITY", "WARNING",
                        "Saatavuus puuttuu", employee.fullName() + " ei ole vahvistanut saatavuuksiaan.",
                        null, employee.id(), null, null, null));
            }
        }

        for (Site site : sites.findAll()) {
            for (List<LocalTime> segment : splitSiteIntoSegments(site)) {
                int assigned = 0;
                // Toiveet ratkaisevat tasatilanteet, ja tuntimäärä jakaa työtä tasaisemmin.
                List<Employee> candidates = employees.findAll().stream()
                        .sorted((left, right) -> {
                            int preferenceComparison = Integer.compare(
                                    preferenceScore(right, site, segment.get(0)),
                                    preferenceScore(left, site, segment.get(0)));
                            if (preferenceComparison != 0) return preferenceComparison;
                            return Long.compare(
                                    hours.getOrDefault(left.id(), 0L),
                                    hours.getOrDefault(right.id(), 0L));
                        })
                        .toList();
                long segmentMinutes = Duration.between(segment.get(0), segment.get(1)).toMinutes();
                for (Employee employee : candidates) {
                    if (assigned >= site.requiredEmployees()) break;
                    if (!employee.availabilityConfirmed()) continue;
                    if (!employee.skills().containsAll(site.requiredSkills())) continue;
                    if (isBlocked(employee, site)) continue;
                    if (!fitsSegmentAvailability(employee, site, segment)) continue;
                    if (wouldOverlapSegment(proposed, employee, site, segment)) continue;
                    if (hours.get(employee.id()) * 60L + segmentMinutes
                            > employee.weeklyHourLimit() * 60L) continue;
                    if (exceedsExistingDailyLimit(proposed, employee, site, segmentMinutes)) continue;

                    Shift shift = new Shift(UUID.randomUUID().toString(), employee.id(), site.id(),
                            site.date(), segment.get(0), segment.get(1), ShiftStatus.PROPOSAL,
                            employee.experiencedSiteIds().contains(site.id())
                                    ? "Kokemusta kohteesta." : null, false);
                    proposed.add(shift);
                    hours.put(employee.id(), hours.get(employee.id()) + segmentMinutes / 60);
                    assigned++;

                    if (hasMatchingPreference(employee, site, segment.get(0), segment.get(1))) {
                        preferences.put(employee.fullName(), preferences.get(employee.fullName()) + 1);
                    }
                }
                if (assigned < site.requiredEmployees()) {
                    String reason = findMissingReason(site);
                    for (int position = assigned + 1; position <= site.requiredEmployees(); position++) {
                        issues.add(new PlanIssue("UNFILLED_SHIFT", "ERROR",
                                "Vuoroa ei täytetty", "Henkilöstöpaikka " + position + "/"
                                        + site.requiredEmployees() + " kohteessa " + site.name() + " "
                                        + segment.get(0) + "–" + segment.get(1) + " jäi täyttämättä. " + reason,
                                site.id(), null, site.date(), segment.get(0), segment.get(1)));
                    }
                }
            }
        }
        boolean complete = issues.stream().noneMatch(i -> i.code().equals("UNFILLED_SHIFT"));
        return new OptimizationResult(proposed, issues, Map.copyOf(hours), Map.copyOf(preferences),
                complete,
                complete ? "Kokonainen työvuoroehdotus muodostettiin."
                        : "Osittainen työvuoroehdotus muodostettiin. Täyttämättömät vuorot näkyvät alla.");
    }

    /** Palauttaa true, jos työntekijälle on merkitty kyseiselle päivälle estävä poissaolo. */
    private boolean isBlocked(Employee employee, Site site) {
        return employee.availabilities().stream()
                .anyMatch(a -> a.date().equals(site.date()) && a.blocked());
    }

    /** Tarkistaa, että koko kohteen työaika mahtuu yhteen työntekijän saatavuusikkunaan. */
    private boolean fitsAvailability(Employee employee, Site site) {
        return employee.availabilities().stream().anyMatch(a ->
                a.date().equals(site.date()) && !a.blocked()
                        && !site.startTime().isBefore(a.startTime())
                        && !site.endTime().isAfter(a.endTime()));
    }

    /** Estää saman työntekijän päällekkäiset saman päivän vuorot jo ehdotusta rakennettaessa. */
    private boolean wouldOverlap(List<Shift> shifts, Employee employee, Site site) {
        return shifts.stream().filter(s -> s.employeeId().equals(employee.id()))
                .anyMatch(s -> s.date().equals(site.date())
                        && site.startTime().isBefore(s.endTime())
                        && s.startTime().isBefore(site.endTime()));
    }

    /** Jakaa pitkän kohteen kahdeksan tunnin vuoron pituisiin työjaksoihin. */
    private List<List<LocalTime>> splitSiteIntoSegments(Site site) {
        List<List<LocalTime>> segments = new ArrayList<>();
        long totalMinutes = Duration.between(site.startTime(), site.endTime()).toMinutes();
        long segmentMinutes = 8L * 60L;
        LocalTime segmentStart = site.startTime();

        while (totalMinutes > 0) {
            long currentMinutes = Math.min(totalMinutes, segmentMinutes);
            LocalTime segmentEnd = segmentStart.plusMinutes(currentMinutes);
            segments.add(List.of(segmentStart, segmentEnd));
            segmentStart = segmentEnd;
            totalMinutes -= currentMinutes;
        }
        return segments;
    }

    /** Vaatii yhden vahvistetun saatavuusikkunan kattamaan jaetun vuoron segmentin. */
    private boolean fitsSegmentAvailability(Employee employee, Site site, List<LocalTime> segment) {
        return employee.availabilities().stream().anyMatch(a ->
                a.date().equals(site.date()) && !a.blocked()
                        && !segment.get(0).isBefore(a.startTime())
                        && !segment.get(1).isAfter(a.endTime()));
    }

    /** Tarkistaa päällekkäisyydet yhdelle jaetulle vuoro-osalle. */
    private boolean wouldOverlapSegment(List<Shift> shifts, Employee employee, Site site,
                                       List<LocalTime> segment) {
        return shifts.stream()
                .filter(s -> s.employeeId().equals(employee.id()))
                .filter(s -> s.date().equals(site.date()))
                .anyMatch(s -> segment.get(0).isBefore(s.endTime())
                        && s.startTime().isBefore(segment.get(1)));
    }

    /** Estää jaetut vuorot, jos ne yhdessä aiempien saman päivän vuorojen kanssa ylittävät päivärajan. */
    private boolean exceedsExistingDailyLimit(List<Shift> shifts, Employee employee, Site site,
                                               long candidateMinutes) {
        long existingMinutes = shifts.stream()
                .filter(s -> s.employeeId().equals(employee.id()))
                .filter(s -> s.date().equals(site.date()))
                .mapToLong(Shift::durationMinutes)
                .sum();
        return existingMinutes + candidateMinutes > employee.dailyHourLimit() * 60L;
    }

    /** Selvittää, onko työntekijällä samalle päivälle ja vuoro-osalle sopiva työpäivä- tai vuorotoive. */
    private boolean hasMatchingPreference(Employee employee, Site site, LocalTime segmentStart,
                                          LocalTime segmentEnd) {
        return employee.preferences().stream().anyMatch(p ->
                p.date().equals(site.date()) && (
                        "DAY".equals(p.kind())
                        || ("SHIFT".equals(p.kind())
                                && preferenceMatchesShift(p, segmentStart, segmentEnd))));
    }

    private boolean preferenceMatchesShift(Preference preference, LocalTime segmentStart,
                                           LocalTime segmentEnd) {
        String value = preference.value() == null ? "" : preference.value().toLowerCase();
        boolean evening = !segmentStart.isBefore(LocalTime.of(12, 0));
        if (value.contains("aamu")) return !evening;
        if (value.contains("ilta")) return evening;
        return false;
    }

    /**
     * Laskee valintajärjestykseen vaikuttavat pehmeät pisteet.
     * Vapaapäivätoive laskee pisteitä, mutta ei estä sijoittamista.
     */
    private int preferenceScore(Employee employee, Site site, LocalTime segmentStart) {
        int score = 0;
        for (Preference preference : employee.preferences()) {
            if (!preference.date().equals(site.date())) continue;
            if ("DAY_OFF".equals(preference.kind())) return -100;
            if ("DAY".equals(preference.kind())) score += 50;
            if ("SHIFT".equals(preference.kind())) {
                String value = preference.value() == null ? "" : preference.value().toLowerCase();
                boolean morning = segmentStart.isBefore(LocalTime.of(12, 0));
                if (value.contains("aamu") && morning) score += 30;
                if (value.contains("ilta") && !morning) score += 30;
                if (value.contains("aamu") && !morning) score -= 500;
                if (value.contains("ilta") && morning) score -= 500;
            }
        }
        if (employee.experiencedSiteIds().contains(site.id())) score += 10;
        return score;
    }

    /** Päättelee ensimmäisen selittävän syyn, miksi kohteen tarve jäi osittain täyttymättä. */
    private String findMissingReason(Site site) {
        long skillMatches = employees.findAll().stream()
                .filter(e -> e.availabilityConfirmed())
                .filter(e -> e.skills().containsAll(site.requiredSkills())).count();
        if (skillMatches == 0) return "Sopivaa osaamista ei ole saatavilla.";
        long availableMatches = employees.findAll().stream()
                .filter(e -> e.availabilityConfirmed())
                .filter(e -> e.skills().containsAll(site.requiredSkills()))
                .filter(e -> !isBlocked(e, site))
                .filter(e -> fitsAvailability(e, site))
                .count();
        if (availableMatches == 0) return "Saatavuus este tai kellonaika estää sijoituksen.";
        return "Työaika-, päällekkäisyys- tai henkilöstörajoitus.";
    }

    /**
     * Tarkistaa yksittäisen vuoron osaamisen, esteen, saatavuuden ja päivittäisen tuntirajan.
     * Päällekkäisyydet tarkistetaan palvelukerroksessa, joka näkee muut tallennetut vuorot.
     */
    public List<PlanIssue> validateShift(Shift shift) {
        List<PlanIssue> issues = new ArrayList<>();
        Employee employee = employees.findById(shift.employeeId()).orElse(null);
        Site site = null;
        if (shift.siteId() != null) site = sites.findById(shift.siteId()).orElse(null);
        if (employee == null) {
            issues.add(new PlanIssue("EMPLOYEE_MISSING", "ERROR", "Työntekijä puuttuu",
                    "Valitse työntekijä.", shift.siteId(), shift.employeeId(),
                    shift.date(), shift.startTime(), shift.endTime()));
            return issues;
        }
        if (!employee.availabilityConfirmed()) {
            issues.add(new PlanIssue("AVAILABILITY_NOT_CONFIRMED", "ERROR", "Saatavuus vahvistamatta",
                    employee.fullName() + " on merkitty poissaolevaksi.",
                    shift.siteId(), employee.id(), shift.date(), shift.startTime(), shift.endTime()));
        }
        if (site != null && !employee.skills().containsAll(site.requiredSkills())) {
            issues.add(new PlanIssue("SKILL_MISSING", "ERROR", "Osaamisvaatimus puuttuu",
                    employee.fullName() + " ei täytä kohteen vaadittua osaamista.",
                    shift.siteId(), employee.id(), shift.date(), shift.startTime(), shift.endTime()));
        }
        if (isBlockedEmployee(employee, shift)) {
            issues.add(new PlanIssue("BLOCKED", "ERROR", "Pakollinen este",
                    employee.fullName() + " on estynyt kyseisenä aikana.",
                    shift.siteId(), employee.id(), shift.date(), shift.startTime(), shift.endTime()));
        }
        if (!isInAvailability(employee, shift)) {
            issues.add(new PlanIssue("AVAILABILITY", "ERROR", "Kellonaika ei sovi",
                    "Työvuoro on työntekijän ilmoitettujen saatavuusaukkojen ulkopuolella.",
                    shift.siteId(), employee.id(), shift.date(), shift.startTime(), shift.endTime()));
        }
        long duration = Duration.between(shift.startTime(), shift.endTime()).toMinutes();
        if (duration <= 0 || duration / 60.0 > employee.dailyHourLimit()) {
            issues.add(new PlanIssue("DAILY_LIMIT", "ERROR", "Työaikaraja ylittyy",
                    "Vuoro ylittää työntekijän päivän työaikarajan.",
                    shift.siteId(), employee.id(), shift.date(), shift.startTime(), shift.endTime()));
        }
        return issues;
    }

    /** Tarkistaa, leikkaako vuoro saman päivän estävän saatavuusmerkinnän kanssa. */
    private boolean isBlockedEmployee(Employee employee, Shift shift) {
        return employee.availabilities().stream().anyMatch(a ->
                a.date().equals(shift.date()) && a.blocked()
                        && shift.startTime().isBefore(a.endTime())
                        && a.startTime().isBefore(shift.endTime()));
    }

    /** Vaatii yhden vahvistetun saatavuusikkunan kattamaan koko vuoron. */
    private boolean isInAvailability(Employee employee, Shift shift) {
        return employee.availabilities().stream().anyMatch(a ->
                a.date().equals(shift.date()) && !a.blocked()
                        && !shift.startTime().isBefore(a.startTime())
                        && !shift.endTime().isAfter(a.endTime()));
    }
}
