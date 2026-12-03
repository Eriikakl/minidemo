package fi.minidemo.planner.api;

import fi.minidemo.planner.domain.Employee;
import fi.minidemo.planner.domain.Shift;
import fi.minidemo.planner.domain.ShiftStatus;
import fi.minidemo.planner.domain.Site;
import fi.minidemo.planner.optimization.OptimizationResult;
import fi.minidemo.planner.optimization.PlanIssue;
import fi.minidemo.planner.optimization.ShiftOptimizer;
import fi.minidemo.planner.repository.InMemoryEmployeeRepository;
import fi.minidemo.planner.repository.InMemoryShiftRepository;
import fi.minidemo.planner.repository.InMemorySiteRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Koordinoi optimointia, vuorojen validointia ja suunnitelman tilasiirtymiä. */
@Service
public class PlanningService {
    private final InMemoryEmployeeRepository employees;
    private final InMemorySiteRepository sites;
    private final InMemoryShiftRepository shifts;
    private final ShiftOptimizer optimizer;
    private OptimizationResult lastResult;

    public PlanningService(InMemoryEmployeeRepository employees, InMemorySiteRepository sites,
                           InMemoryShiftRepository shifts, ShiftOptimizer optimizer) {
        this.employees = employees;
        this.sites = sites;
        this.shifts = shifts;
        this.optimizer = optimizer;
    }

    /** Laskee uuden ehdotuksen ja korvaa sillä muistissa olevat aiemmat vuorot. */
    public OptimizationResult optimize() {
        lastResult = optimizer.optimize();
        shifts.replaceAll(lastResult.shifts());
        return lastResult;
    }

    /**
     * Palauttaa viimeisimmän tuloksen; jos optimointia ei ole vielä ajettu, muodostaa sen.
     * Vuorolista luetaan muistivarastosta, jotta käyttöliittymän manuaaliset muutokset näkyvät.
     */
    public OptimizationResult getLastResult() {
        if (lastResult == null) return optimize();
        List<PlanIssue> issues = new ArrayList<>(lastResult.issues());
        return new OptimizationResult(shifts.findAll(), issues, lastResult.employeeHours(),
                lastResult.fulfilledPreferences(), lastResult.complete(), lastResult.message());
    }

    /** Päivittää vuoron ja hyväksyy muutoksen vain, jos samat säännöt kuin luonnissa täyttyvät. */
    public List<PlanIssue> updateShift(String id, ShiftRequest request) {
        Shift existing = shifts.findById(id).orElse(null);
        if (existing == null) return List.of(new PlanIssue("NOT_FOUND", "ERROR",
                "Vuoroa ei löytynyt", "Vuoro on poistettu tai sitä ei ole vielä luotu.",
                request.siteId(), request.employeeId(), request.date(), request.startTime(), request.endTime()));
        if (existing.status() == ShiftStatus.PUBLISHED) {
            // MVP: tila säilytetään, mutta julkaistun vuoron muutokselle ei vielä vaadita erillistä vahvistusta.
        }
        Shift changed = new Shift(existing.id(), request.employeeId(), request.siteId(),
                request.date(), request.startTime(), request.endTime(), existing.status(),
                request.notes(), existing.rearrangementRequired());
        List<PlanIssue> issues = validate(changed, id);
        if (issues.isEmpty()) shifts.save(changed);
        return issues;
    }

    /** Luo ehdotustilaisen vuoron ja tallentaa sen vasta onnistuneen validoinnin jälkeen. */
    public List<PlanIssue> addShift(ShiftRequest request) {
        Shift shift = new Shift(UUID.randomUUID().toString(), request.employeeId(), request.siteId(),
                request.date(), request.startTime(), request.endTime(), ShiftStatus.PROPOSAL,
                request.notes(), false);
        List<PlanIssue> issues = validate(shift, null);
        if (issues.isEmpty()) shifts.save(shift);
        return issues;
    }

    /**
     * Yhdistää optimointisäännöt ja päällekkäisyystarkistuksen.
     * ignoreId jätetään tarkastamatta, kun olemassa olevaa vuoroa validoidaan itseään vasten.
     */
    private List<PlanIssue> validate(Shift candidate, String ignoreId) {
        List<PlanIssue> issues = new ArrayList<>(optimizer.validateShift(candidate));
        Employee employee = employees.findById(candidate.employeeId()).orElse(null);
        boolean overlapFound = false;
        long existingMinutes = 0;
        for (Shift other : shifts.findAll()) {
            if (other.id().equals(ignoreId) || other.employeeId() == null
                    || !other.employeeId().equals(candidate.employeeId())
                    || !other.date().equals(candidate.date())) continue;
            existingMinutes += other.durationMinutes();
            if (candidate.startTime().isBefore(other.endTime())
                    && other.startTime().isBefore(candidate.endTime())) {
                overlapFound = true;
                issues.add(new PlanIssue("OVERLAP", "ERROR", "Päällekkäinen työvuoro",
                        "Vuoro menee päällekkäin toisen työvuoron kanssa.",
                        candidate.siteId(), candidate.employeeId(), candidate.date(),
                        candidate.startTime().isAfter(other.startTime()) ? candidate.startTime() : other.startTime(),
                        candidate.endTime().isBefore(other.endTime()) ? candidate.endTime() : other.endTime()));
            }
        }
        if (employee != null && !overlapFound) {
            long candidateMinutes = candidate.durationMinutes();
            if (candidateMinutes > 0
                    && existingMinutes + candidateMinutes > employee.dailyHourLimit() * 60L) {
                issues.add(new PlanIssue("DAILY_TOTAL_LIMIT", "ERROR", "Päivän työaikaraja ylittyy",
                        employee.fullName() + " saisisi saman päivän vuoroista yhteensä "
                                + (existingMinutes + candidateMinutes) / 60.0 + " tuntia.",
                        candidate.siteId(), candidate.employeeId(), candidate.date(),
                        candidate.startTime(), candidate.endTime()));
            }
        }
        return issues;
    }

    /** Poistaa vuoron; puuttuva tunniste ei muuta muistivarastoa. */
    public void deleteShift(String id) {
        shifts.deleteById(id);
    }

    /** Validoi julkaisemattomat vuorot ja asettaa kaikki vuorot hyväksytyiksi, jos virheitä ei löydy. */
    public List<PlanIssue> approve() {
        List<PlanIssue> issues = new ArrayList<>();
        for (Shift shift : shifts.findAll()) {
            if (shift.status() == ShiftStatus.PUBLISHED) continue;
            issues.addAll(validate(shift, shift.id()));
        }
        if (!issues.isEmpty()) return issues;
        shifts.findAll().forEach(s -> shifts.save(s.withStatus(ShiftStatus.APPROVED)));
        return List.of();
    }

    /** Hyväksyy suunnitelman ja julkaisee vuorot, jos suunnitelmassa on julkaistavaa. */
    public List<PlanIssue> publish() {
        List<PlanIssue> issues = approve();
        if (!issues.isEmpty()) return issues;
        boolean hasApproved = shifts.findAll().stream()
                .anyMatch(s -> s.status() == ShiftStatus.APPROVED || s.status() == ShiftStatus.PUBLISHED);
        if (!hasApproved) {
            issues.add(new PlanIssue("EMPTY_PLAN", "ERROR", "Ei hyväksyttäviä vuoroja",
                    "Suunnitelmassa ei ole työvuoroja.", null, null, null, null, null));
            return issues;
        }
        shifts.findAll().forEach(s -> shifts.save(s.withStatus(ShiftStatus.PUBLISHED)));
        return List.of();
    }

    /**
     * Merkitsee työntekijän poissaolevaksi ja poistaa kaikki hänen vuoronsa suunnitelmasta.
     * Poissaolevaa työntekijää ei myöskään oteta enää mukaan optimointiin tai manuaaliseen validointiin.
     */
    public Employee markAbsence(String employeeId) {
        Employee employee = employees.findById(employeeId).orElseThrow();
        Employee updated = employee.withAvailability(employee.availabilities(), employee.preferences(), false);
        employees.save(updated);
        shifts.findAll().stream()
                .filter(s -> s.employeeId().equals(employeeId))
                .forEach(s -> shifts.deleteById(s.id()));
        return updated;
    }

    /** Asettaa olemassa olevalle vuorolle uudelleenjärjestelylipun, jos vuoro löytyy. */
    public void markPublishedChange(String id) {
        shifts.findById(id).ifPresent(s -> shifts.save(new Shift(s.id(), s.employeeId(), s.siteId(),
                s.date(), s.startTime(), s.endTime(), s.status(), s.notes(), true)));
    }
}
