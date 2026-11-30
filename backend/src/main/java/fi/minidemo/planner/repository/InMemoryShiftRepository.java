package fi.minidemo.planner.repository;

import fi.minidemo.planner.domain.Shift;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryShiftRepository {
    private final Map<String, Shift> shifts = new ConcurrentHashMap<>();

    public List<Shift> findAll() { return new ArrayList<>(shifts.values()); }
    public List<Shift> findByStatus(fi.minidemo.planner.domain.ShiftStatus status) {
        return shifts.values().stream().filter(s -> s.status() == status).toList();
    }
    public Optional<Shift> findById(String id) { return Optional.ofNullable(shifts.get(id)); }
    public void save(Shift shift) { shifts.put(shift.id(), shift); }
    public void deleteById(String id) { shifts.remove(id); }
    public void replaceAll(List<Shift> replacements) {
        shifts.clear();
        replacements.forEach(s -> shifts.put(s.id(), s));
    }
}
