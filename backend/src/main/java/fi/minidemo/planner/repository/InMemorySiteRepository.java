package fi.minidemo.planner.repository;

import fi.minidemo.planner.domain.Site;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Muistissa oleva kohdevarasto ja sovelluksen demokohteet. */
@Repository
public class InMemorySiteRepository {
    private final Map<String, Site> sites = new ConcurrentHashMap<>();

    /** Alustaa kohteet ja niiden viikoittaiset henkilöstötarpeet demojaksolle. */
    public InMemorySiteRepository() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        add(new Site("site-1", "Pohjoistalo", "Nordic Oy", "Kauppakatu 12, Helsinki",
                monday, LocalTime.of(7, 0), LocalTime.of(11, 0), 240, 2,
                List.of("Lattiat"), "Tyhjennä roskat, pese lattiat ja tarkista avainkaappi."));
        add(new Site("site-2", "Merenkatu 8", "Meri Invest", "Merenkatu 8, Helsinki",
                monday.plusDays(1), LocalTime.of(8, 0), LocalTime.of(13, 0), 300, 2,
                List.of("Teollisuussiivous"), "Käytä märkätilan suojavarusteita."));
        add(new Site("site-3", "Kivitalo toimisto", "Kivi Consulting", "Kivitie 4, Espoo",
                monday.plusDays(2), LocalTime.of(6, 30), LocalTime.of(10, 30), 240, 2,
                List.of("Toimistosiivous"), "Siivoa neukkari viimeisenä."));
        add(new Site("site-4", "Aurinkokeskus", "Aurinko Oy", "Auringonkatu 21, Vantaa",
                monday.plusDays(3), LocalTime.of(16, 0), LocalTime.of(20, 0), 240, 2,
                List.of("Lasipinnat"), "Lasipinnat ja ulko-ovet."));
        add(new Site("site-5", "Sairaalatorni", "Care Group", "Sairaala-alue 2, Helsinki",
                monday.plusDays(4), LocalTime.of(14, 0), LocalTime.of(19, 0), 300, 3,
                List.of("Saniteettitilat"), "Tarkista puhdistusaineiden käyttöohjeet."));
    }

    /** Palauttaa kopion kohdelistasta. */
    public List<Site> findAll() { return List.copyOf(sites.values()); }

    /** Hakee kohteen tunnisteella. */
    public Optional<Site> findById(String id) { return Optional.ofNullable(sites.get(id)); }

    /** Lisää tai korvaa kohteen tunnisteen perusteella. */
    public void save(Site site) { sites.put(site.id(), site); }

    /** Lisää kohteen demodatan alustuksessa. */
    public void add(Site site) { sites.put(site.id(), site); }
}
