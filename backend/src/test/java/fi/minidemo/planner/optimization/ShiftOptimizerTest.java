package fi.minidemo.planner.optimization;

import fi.minidemo.planner.domain.Availability;
import fi.minidemo.planner.domain.Employee;
import fi.minidemo.planner.domain.Shift;
import fi.minidemo.planner.domain.ShiftStatus;
import fi.minidemo.planner.domain.Site;
import fi.minidemo.planner.repository.InMemoryEmployeeRepository;
import fi.minidemo.planner.repository.InMemorySiteRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Yksikkötestit optimoinnin ehdotuksen muodostukselle ja pakollisille säännöille. */
class ShiftOptimizerTest {
    /** Optimointi luo ehdotusvuoroja ja jättää mahdottomat tarpeet näkyviin. */
    @Test
    void createsValidProposalAndShowsUnfilledNeed() {
        ShiftOptimizer optimizer = new ShiftOptimizer(
                new InMemoryEmployeeRepository(), new InMemorySiteRepository());

        OptimizationResult result = optimizer.optimize();

        assertFalse(result.shifts().isEmpty());
        assertNotNull(result.message());
        for (Shift shift : result.shifts()) {
            assertEquals(ShiftStatus.PROPOSAL, shift.status());
            assertNotNull(shift.employeeId());
            assertNotNull(shift.siteId());
        }
    }

    /** Raportoi jokaisen puuttuvan henkilöstöpaikan useammassa kohteessa erikseen. */
    @Test
    void reportsEveryUnfilledPositionAcrossMultipleSites() {
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        InMemorySiteRepository siteRepository = new InMemorySiteRepository();
        LocalDate date = LocalDate.of(2026, 12, 7);
        siteRepository.add(new Site("unfillable-1", "Testikohde 1", "Testi", "Testiosoite",
                date, LocalTime.of(7, 0), LocalTime.of(8, 0), 60, 2,
                List.of("Olematon osaaminen"), ""));
        siteRepository.add(new Site("unfillable-2", "Testikohde 2", "Testi", "Testiosoite",
                date, LocalTime.of(8, 0), LocalTime.of(9, 0), 60, 3,
                List.of("Toinen olematon osaaminen"), ""));
        ShiftOptimizer optimizer = new ShiftOptimizer(employeeRepository, siteRepository);

        OptimizationResult result = optimizer.optimize();

        List<PlanIssue> firstSiteIssues = result.issues().stream()
                .filter(issue -> "unfillable-1".equals(issue.siteId()))
                .toList();
        List<PlanIssue> secondSiteIssues = result.issues().stream()
                .filter(issue -> "unfillable-2".equals(issue.siteId()))
                .toList();
        assertEquals(2, firstSiteIssues.size());
        assertEquals(3, secondSiteIssues.size());
        assertTrue(firstSiteIssues.stream().anyMatch(issue -> issue.description().contains("1/2")));
        assertTrue(firstSiteIssues.stream().anyMatch(issue -> issue.description().contains("2/2")));
        assertTrue(secondSiteIssues.stream().anyMatch(issue -> issue.description().contains("3/3")));
    }

    /** Estemerkintä estää manuaalisesti lisättävän vuoron. */
    @Test
    void blockedEmployeeIsRejectedByManualValidation() {
        Employee employee = new Employee("test-1", "Testi", "Henkilö",
                List.of("Lattiat"), 40, 8, 11, true,
                List.of(new Availability(LocalDate.of(2026, 12, 7),
                        LocalTime.of(6, 0), LocalTime.of(22, 0), true)),
                List.of(), List.of());
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        employeeRepository.save(employee);
        ShiftOptimizer optimizer = new ShiftOptimizer(
                employeeRepository, new InMemorySiteRepository());
        Shift shift = new Shift("shift-1", "test-1", "site-1",
                LocalDate.of(2026, 12, 7), LocalTime.of(7, 0),
                LocalTime.of(11, 0), ShiftStatus.PROPOSAL, null, false);

        List<PlanIssue> issues = optimizer.validateShift(shift);

        assertTrue(issues.stream().anyMatch(i -> i.code().equals("BLOCKED")));
    }

    /** Työntekijältä puuttuva kohteen osaaminen tuottaa validointivirheen. */
    @Test
    void skillMismatchIsRejected() {
        Employee employee = new Employee("test-2", "Taidoton", "Työntekijä",
                List.of("Lasipinnat"), 40, 8, 11, true,
                List.of(new Availability(LocalDate.of(2026, 12, 7),
                        LocalTime.of(6, 0), LocalTime.of(22, 0), false)),
                List.of(), List.of());
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        employeeRepository.save(employee);
        ShiftOptimizer optimizer = new ShiftOptimizer(
                employeeRepository, new InMemorySiteRepository());
        Shift shift = new Shift("shift-2", "test-2", "site-1",
                LocalDate.of(2026, 12, 7), LocalTime.of(7, 0),
                LocalTime.of(11, 0), ShiftStatus.PROPOSAL, null, false);

        assertTrue(optimizer.validateShift(shift).stream()
                .anyMatch(i -> i.code().equals("SKILL_MISSING")));
    }

    /** Vapaapäivätoive on pehmeä toive, ei työvuoron estävä sääntö. */
    @Test
    void dayOffPreferenceIsNotUsedAsABlockingConstraint() {
        Employee employee = new Employee("test-3", "Vapaa", "Henkilö",
                List.of("Lattiat"), 40, 8, 11, true,
                List.of(new Availability(LocalDate.of(2026, 12, 7),
                        LocalTime.of(6, 0), LocalTime.of(22, 0), false)),
                List.of(new fi.minidemo.planner.domain.Preference(
                        LocalDate.of(2026, 12, 7), "DAY_OFF", "Vapaapäivä")),
                List.of());
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        employeeRepository.save(employee);
        ShiftOptimizer optimizer = new ShiftOptimizer(
                employeeRepository, new InMemorySiteRepository());
        Shift shift = new Shift("shift-3", "test-3", "site-1",
                LocalDate.of(2026, 12, 7), LocalTime.of(7, 0),
                LocalTime.of(11, 0), ShiftStatus.PROPOSAL, null, false);

        assertFalse(optimizer.validateShift(shift).stream()
                .anyMatch(i -> i.code().equals("BLOCKED")));
    }

    /** Poissaolevaksi merkitty työntekijä ei voi saada uutta vuoroa manuaalisesti. */
    @Test
    void unconfirmedEmployeeIsRejectedByManualValidation() {
        Employee employee = new Employee("test-4", "Poissa", "Henkilö",
                List.of("Lattiat"), 40, 8, 11, false,
                List.of(new Availability(LocalDate.of(2026, 12, 7),
                        LocalTime.of(6, 0), LocalTime.of(22, 0), false)),
                List.of(), List.of());
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        employeeRepository.save(employee);
        ShiftOptimizer optimizer = new ShiftOptimizer(
                employeeRepository, new InMemorySiteRepository());
        Shift shift = new Shift("shift-4", "test-4", "site-1",
                LocalDate.of(2026, 12, 7), LocalTime.of(7, 0),
                LocalTime.of(11, 0), ShiftStatus.PROPOSAL, null, false);

        assertTrue(optimizer.validateShift(shift).stream()
                .anyMatch(i -> i.code().equals("AVAILABILITY_NOT_CONFIRMED")));
    }

    /** Optimointi ei ylitä työntekijän samaan päivään asetettua tuntirajaa. */
    @Test
    void optimizerHonorsDailyHourLimit() {
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        Employee employee = new Employee("test-daily", "Päiväraja", "Testi",
                List.of("Päivärajaosaaminen"), 40, 6, 11, true,
                List.of(new Availability(LocalDate.of(2026, 12, 7),
                        LocalTime.of(6, 0), LocalTime.of(22, 0), false)),
                List.of(), List.of());
        employeeRepository.save(employee);

        InMemorySiteRepository siteRepository = new InMemorySiteRepository();
        LocalDate date = LocalDate.of(2026, 12, 7);
        siteRepository.add(new Site("daily-1", "Päiväraja 1", "Testi", "Testiosoite",
                date, LocalTime.of(7, 0), LocalTime.of(11, 0), 240, 1,
                List.of("Päivärajaosaaminen"), ""));
        siteRepository.add(new Site("daily-2", "Päiväraja 2", "Testi", "Testiosoite",
                date, LocalTime.of(12, 0), LocalTime.of(16, 0), 240, 1,
                List.of("Päivärajaosaaminen"), ""));

        OptimizationResult result = new ShiftOptimizer(
                employeeRepository, siteRepository).optimize();

        assertEquals(1, result.shifts().stream()
                .filter(s -> s.employeeId().equals("test-daily")
                        && s.date().equals(date))
                .count());
    }

    /** Pitkä päivän tarve jaetaan työntekijän päiväkohtaisen tuntirajan mukaisiin peräkkäisiin vuoroihin. */
    @Test
    void optimizerSplitsLongSiteAcrossDailyLimit() {
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        Employee employee = new Employee("test-split", "Jaettava", "Henkilö",
                List.of("Jaettava osaaminen"), 40, 8, 11, true,
                List.of(new Availability(LocalDate.of(2026, 12, 7),
                        LocalTime.of(6, 0), LocalTime.of(22, 0), false)),
                List.of(), List.of());
        employeeRepository.save(employee);
        Employee employeeTwo = new Employee("test-split-2", "Jaettava 2", "Henkilö",
                List.of("Jaettava osaaminen"), 40, 8, 11, true,
                List.of(new Availability(LocalDate.of(2026, 12, 7),
                        LocalTime.of(6, 0), LocalTime.of(22, 0), false)),
                List.of(new fi.minidemo.planner.domain.Preference(
                        LocalDate.of(2026, 12, 7), "SHIFT", "Iltavuoro")),
                List.of());
        employeeRepository.save(employeeTwo);

        InMemorySiteRepository siteRepository = new InMemorySiteRepository();
        siteRepository.add(new Site("split-1", "Pitkä kohde", "Testi", "Testiosoite",
                LocalDate.of(2026, 12, 7), LocalTime.of(6, 0), LocalTime.of(22, 0),
                960, 1, List.of("Jaettava osaaminen"), ""));

        OptimizationResult result = new ShiftOptimizer(
                employeeRepository, siteRepository).optimize();

        List<Shift> employeeShifts = result.shifts().stream()
                .filter(s -> s.siteId().equals("split-1"))
                .toList();
        assertEquals(2, employeeShifts.size());
        assertEquals(LocalTime.of(6, 0), employeeShifts.get(0).startTime());
        assertEquals(LocalTime.of(14, 0), employeeShifts.get(0).endTime());
        assertEquals(LocalTime.of(14, 0), employeeShifts.get(1).startTime());
        assertEquals(LocalTime.of(22, 0), employeeShifts.get(1).endTime());
        assertTrue(employeeShifts.stream().anyMatch(s ->
                s.employeeId().equals("test-split-2")
                        && s.startTime().equals(LocalTime.of(14, 0))
                        && s.endTime().equals(LocalTime.of(22, 0))));
    }

    /** Iltatoivetta omaava työntekijä valitaan pitkän kohteen iltasegmenttiin. */
    @Test
    void eveningPreferenceGetsEveningSegment() {
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        LocalDate date = LocalDate.of(2026, 12, 8);
        employeeRepository.save(new Employee("mikko", "Mikko", "Testi",
                        List.of("Teollisuussiivous"), 40, 8, 11, true,
                        List.of(new Availability(date, LocalTime.of(6, 0),
                                LocalTime.of(22, 0), false)),
                        List.of(new fi.minidemo.planner.domain.Preference(date, "SHIFT", "Iltavuoro")),
                        List.of()));
        employeeRepository.save(new Employee("olli", "Olli", "Testi",
                        List.of("Teollisuussiivous"), 40, 8, 11, true,
                        List.of(new Availability(date, LocalTime.of(6, 0),
                                LocalTime.of(22, 0), false)),
                        List.of(), List.of()));

        InMemorySiteRepository siteRepository = new InMemorySiteRepository();
        siteRepository.add(new Site("merenkatu-evening", "Merenkatu 8", "Testi", "Testiosoite",
                        date, LocalTime.of(6, 0), LocalTime.of(22, 0),
                        960, 2, List.of("Teollisuussiivous"), ""));

        OptimizationResult result = new ShiftOptimizer(
                        employeeRepository, siteRepository).optimize();

        assertTrue(result.shifts().stream().anyMatch(s ->
                        s.employeeId().equals("mikko")
                                && s.siteId().equals("merenkatu-evening")
                                && s.startTime().equals(LocalTime.of(14, 0))
                                && s.endTime().equals(LocalTime.of(22, 0))));
        assertFalse(result.shifts().stream().anyMatch(s ->
                        s.employeeId().equals("mikko")
                                && s.startTime().equals(LocalTime.of(6, 0))));
    }

    /** Kahdeksan tunnin iltavuoro täyttää Mikon päiväkohtaisen rajan täsmälleen. */
    @Test
    void mikkoCanGetEightHourEveningShift() {
        InMemoryEmployeeRepository employeeRepository = new InMemoryEmployeeRepository();
        InMemorySiteRepository siteRepository = new InMemorySiteRepository();
        Shift shift = new Shift("mikko-evening", "emp-2", "site-2",
                                LocalDate.of(2026, 12, 8), LocalTime.of(14, 0),
                                LocalTime.of(22, 0), ShiftStatus.PROPOSAL, null, false);

        List<PlanIssue> issues = new ShiftOptimizer(
                                employeeRepository, siteRepository).validateShift(shift);

        assertFalse(issues.stream().anyMatch(i -> i.code().equals("DAILY_LIMIT")));
    }
}
