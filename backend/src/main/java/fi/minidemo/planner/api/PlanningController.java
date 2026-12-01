package fi.minidemo.planner.api;

import fi.minidemo.planner.domain.Employee;
import fi.minidemo.planner.domain.Shift;
import fi.minidemo.planner.domain.Site;
import fi.minidemo.planner.optimization.OptimizationResult;
import fi.minidemo.planner.optimization.PlanIssue;
import fi.minidemo.planner.repository.InMemoryEmployeeRepository;
import fi.minidemo.planner.repository.InMemoryShiftRepository;
import fi.minidemo.planner.repository.InMemorySiteRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** REST-rajapinta: muuntaa HTTP-pyynnöt palvelukerroksen operaatioiksi. */
@RestController
@RequestMapping("/api")
// Demo sallii pyynnöt kaikista alkuperistä; tuotantokäytössä sallitut alkuperät pitää rajata.
@CrossOrigin(origins = "*")
public class PlanningController {
    private final InMemoryEmployeeRepository employees;
    private final InMemorySiteRepository sites;
    private final InMemoryShiftRepository shifts;
    private final PlanningService planning;

    public PlanningController(InMemoryEmployeeRepository employees,
                              InMemorySiteRepository sites,
                              InMemoryShiftRepository shifts,
                              PlanningService planning) {
        this.employees = employees;
        this.sites = sites;
        this.shifts = shifts;
        this.planning = planning;
    }

    /** Palauttaa kaikki työntekijät käyttöliittymän lähtötiedoiksi. */
    @GetMapping("/employees")
    public List<Employee> employees() { return employees.findAll(); }

    /** Tallentaa työntekijän saatavuudet ja toiveet sekä merkitsee tiedot vahvistetuiksi. */
    @PutMapping("/employees/{id}/availability")
    public Employee availability(@PathVariable String id, @RequestBody AvailabilityRequest request) {
        Employee employee = employees.findById(id).orElseThrow();
        Employee updated = employee.withAvailability(request.availabilities(),
                request.preferences(), true);
        employees.save(updated);
        return updated;
    }

    /** Merkitsee työntekijän poissaolevaksi ja liputtaa hänen julkaistut vuoronsa. */
    @PostMapping("/employees/{id}/absence")
    public Employee absence(@PathVariable String id) { return planning.markAbsence(id); }

    /** Palauttaa kaikki suunnittelussa käytettävät siivouskohteet. */
    @GetMapping("/sites")
    public List<Site> sites() { return sites.findAll(); }

    /** Päivittää pyynnössä muokattavat kohdetiedot säilyttäen kohteen tunnisteen ja nimen. */
    @PutMapping("/sites/{id}")
    public Site updateSite(@PathVariable String id, @RequestBody SiteRequest request) {
        Site existing = sites.findById(id).orElseThrow();
        Site updated = new Site(existing.id(), existing.name(), existing.customer(), existing.address(),
                request.date(), request.startTime(), request.endTime(),
                request.estimatedDurationMinutes(), request.requiredEmployees(),
                request.requiredSkills(), request.instructions());
        sites.save(updated);
        return updated;
    }

    /** Palauttaa vuorot kaikissa tiloissa; frontend suodattaa näkymään sopivat vuorot. */
    @GetMapping("/shifts")
    public List<Shift> shifts() { return shifts.findAll(); }

    /** Luo uuden ehdotuksen työntekijöiden, saatavuuksien ja kohdetarpeiden perusteella. */
    @PostMapping("/optimize")
    public OptimizationResult optimize() { return planning.optimize(); }

    /** Palauttaa viimeisimmän ehdotuksen ja siihen tehdyt manuaaliset vuoromuutokset. */
    @GetMapping("/plan")
    public OptimizationResult plan() { return planning.getLastResult(); }

    /** Lisää vuoron vain, jos sen pakolliset säännöt läpäisevät validoinnin. */
    @PostMapping("/shifts")
    public ResponseEntity<?> addShift(@RequestBody ShiftRequest request) {
        List<PlanIssue> issues = planning.addShift(request);
        return issues.isEmpty() ? ResponseEntity.ok().build()
                : ResponseEntity.badRequest().body(Map.of("issues", issues));
    }

    /** Muuttaa olemassa olevaa vuoroa; virheet palautetaan HTTP 400 -vastauksessa. */
    @PutMapping("/shifts/{id}")
    public ResponseEntity<?> updateShift(@PathVariable String id, @RequestBody ShiftRequest request) {
        List<PlanIssue> issues = planning.updateShift(id, request);
        return issues.isEmpty() ? ResponseEntity.ok().build()
                : ResponseEntity.badRequest().body(Map.of("issues", issues));
    }

    /** Poistaa vuoron suunnitelmasta. */
    @DeleteMapping("/shifts/{id}")
    public void deleteShift(@PathVariable String id) { planning.deleteShift(id); }

    /** Tarkistaa kaikki vuorot ja siirtää kelvolliset vuorot hyväksytyiksi. */
    @PostMapping("/approve")
    public ResponseEntity<?> approve() {
        List<PlanIssue> issues = planning.approve();
        return issues.isEmpty() ? ResponseEntity.ok(Map.of("status", "APPROVED"))
                : ResponseEntity.badRequest().body(Map.of("issues", issues));
    }

    /** Hyväksyy suunnitelman tarvittaessa ja tekee vuorot työntekijöille näkyviksi. */
    @PostMapping("/publish")
    public ResponseEntity<?> publish() {
        List<PlanIssue> issues = planning.publish();
        return issues.isEmpty() ? ResponseEntity.ok(Map.of("status", "PUBLISHED"))
                : ResponseEntity.badRequest().body(Map.of("issues", issues));
    }
}
