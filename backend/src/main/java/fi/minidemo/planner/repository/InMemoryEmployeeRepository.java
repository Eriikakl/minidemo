package fi.minidemo.planner.repository;

import fi.minidemo.planner.domain.Availability;
import fi.minidemo.planner.domain.Employee;
import fi.minidemo.planner.domain.Preference;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryEmployeeRepository {
    private final Map<String, Employee> employees = new ConcurrentHashMap<>();

    public InMemoryEmployeeRepository() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        add(employee("emp-1", "Anna", "Korhonen", List.of("Lattiat", "Toimistosiivous"),
                40, 8, 11, true, monday, List.of("site-1"), List.of(
                new Preference(monday, "DAY", "Toiveena maanantai"),
                new Preference(monday.plusDays(4), "DAY_OFF", "Perjantai-vapaa"))));
        add(employee("emp-2", "Mikko", "Laaksonen", List.of("Lattiat", "Raskaansiivous"),
                40, 8, 11, true, monday, List.of("site-2"), List.of(
                new Preference(monday.plusDays(1), "SHIFT", "Aamuvuoro"),
                new Preference(monday.plusDays(3), "DAY_OFF", "Vapaapäivä"))));
        add(employee("emp-3", "Sara", "Niemi", List.of("Toimistosiivous", "Saniteettitilat"),
                36, 8, 11, true, monday, List.of("site-3"), List.of(
                new Preference(monday.plusDays(2), "DAY", "Keskiviikko"),
                new Preference(monday.plusDays(5), "DAY_OFF", "Lauantai"))));
        add(employee("emp-4", "Jukka", "Virtanen", List.of("Lasipinnat", "Toimistosiivous"),
                40, 8, 11, true, monday, List.of("site-4"), List.of()));
        add(employee("emp-5", "Liisa", "Mäkinen", List.of("Lattiat", "Saniteettitilat"),
                30, 7, 11, true, monday, List.of("site-1", "site-5"), List.of(
                new Preference(monday.plusDays(4), "SHIFT", "Iltavuoro"))));
        add(employee("emp-6", "Olli", "Heikkinen", List.of("Raskaansiivous", "Lasipinnat"),
                40, 9, 12, true, monday, List.of("site-2"), List.of(
                new Preference(monday.plusDays(1), "DAY_OFF", "Vapaapäivä"))));
        add(employee("emp-7", "Elina", "Rautiainen", List.of("Toimistosiivous"),
                20, 6, 11, false, monday, List.of("site-3"), List.of()));
        add(employee("emp-8", "Tuomas", "Koski", List.of("Lattiat", "Lasipinnat"),
                40, 8, 11, true, monday, List.of("site-5"), List.of()));
    }

    private Employee employee(String id, String first, String last, List<String> skills,
                              int weekly, int daily, int rest, boolean confirmed, LocalDate monday,
                              List<String> experienced, List<Preference> preferences) {
        List<Availability> availability = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            availability.add(new Availability(monday.plusDays(i), LocalTime.of(6, 0),
                    LocalTime.of(22, 0), i == 6));
        }
        if (id.equals("emp-4")) {
            availability.set(2, new Availability(monday.plusDays(2), LocalTime.of(6, 0),
                    LocalTime.of(22, 0), true));
        }
        if (id.equals("emp-6")) {
            availability.set(4, new Availability(monday.plusDays(4), LocalTime.of(6, 0),
                    LocalTime.of(22, 0), true));
        }
        return new Employee(id, first, last, skills, weekly, daily, rest, confirmed,
                availability, preferences, experienced);
    }

    public List<Employee> findAll() {
        return List.copyOf(employees.values());
    }
    public Optional<Employee> findById(String id) {
        return Optional.ofNullable(employees.get(id));
    }
    public void save(Employee employee) {
        employees.put(employee.id(), employee);
    }
    public void add(Employee employee) {
        employees.put(employee.id(), employee);
    }
}
