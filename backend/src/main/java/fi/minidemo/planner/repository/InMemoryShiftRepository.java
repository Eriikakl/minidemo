package fi.minidemo.planner.repository;

import fi.minidemo.planner.domain.Shift;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Vuorojen muistivarasto; sisältö tyhjenee palvelimen käynnistyessä uudelleen. */
@Repository
public class InMemoryShiftRepository {
    private final Map<String, Shift> shifts = new ConcurrentHashMap<>();

    /** Palauttaa kaikki vuorot uutena listana. */
    public List<Shift> findAll() { return new ArrayList<>(shifts.values()); }

    /** Palauttaa vain pyydetyssä elinkaaritilassa olevat vuorot. */
    public List<Shift> findByStatus(fi.minidemo.planner.domain.ShiftStatus status) {
        return shifts.values().stream().filter(s -> s.status() == status).toList();
    }

    /** Hakee vuoron tunnisteella ilman, että puuttuva tunniste aiheuttaa poikkeusta. */
    public Optional<Shift> findById(String id) { return Optional.ofNullable(shifts.get(id)); }

    /** Lisää tai korvaa vuoron tunnisteen perusteella. */
    public void save(Shift shift) { shifts.put(shift.id(), shift); }

    /** Poistaa vuoron; tuntematon tunniste ei aiheuta virhettä. */
    public void deleteById(String id) { shifts.remove(id); }

    /** Korvaa koko vuorokannan esimerkiksi uuden optimointituloksen tallennuksen yhteydessä. */
    public void replaceAll(List<Shift> replacements) {
        shifts.clear();
        replacements.forEach(s -> shifts.put(s.id(), s));
    }
}
