package fi.minidemo.planner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Sovelluksen käynnistyspiste ja Spring-komponenttien automaattisen etsinnän juuri. */
@SpringBootApplication
public class PlannerApplication {
    /** Luo Spring-sovelluskontekstin ja käynnistää HTTP-palvelimen. */
    public static void main(String[] args) {
        SpringApplication.run(PlannerApplication.class, args);
    }
}
