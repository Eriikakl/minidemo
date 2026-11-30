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

class ShiftOptimizerTest {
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
}
