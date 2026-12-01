package fi.minidemo.planner.domain;

/** Työvuoron tila esihenkilön tarkistus- ja julkaisuprosessissa. */
public enum ShiftStatus {
    /** Optimoinnin tai manuaalisen lisäyksen muodostama tarkistamaton vuoro. */
    PROPOSAL,
    /** Esihenkilön hyväksymä vuoro, jota ei vielä näytetä työntekijälle. */
    APPROVED,
    /** Työntekijälle näkyvä julkaistu vuoro. */
    PUBLISHED,
    /** Peruttu vuoro. */
    CANCELLED
}
