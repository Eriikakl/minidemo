# Siivousyrityksen työvuorosuunnittelu

MVP-verkkosovellus siivousyrityksen sisäiseen työvuorosuunnitteluun. Sovellus auttaa esihenkilöä yhdistämään työntekijöiden saatavuuden, poissaolot, osaamisen ja työtoiveet siivouskohteiden henkilöstötarpeisiin.

## Ratkaistava ongelma

Työvuorosuunnittelussa esihenkilön on käsiteltävä samanaikaisesti:

- työntekijöiden saatavuusajat ja esteet;
- työ- ja vapaapäivätoiveet;
- aamuvuoro-, iltavuoro- ja kohdekohtaiset toiveet;
- siivouskohteiden kellonajat, kestot ja osaamisvaatimukset;
- työaika- ja lepoaikarajat;
- päällekkäiset työvuorot;
- työntekijöiden työaikojen tasainen jakautuminen;
- täyttämättä jäävät vuorotarpeet;
- julkaistujen työvuorojen tarkistus ja muokkaus.

Sovelluksen päätarkoitus on muodostaa kelvollinen ehdotus, näyttää puutteet selvästi ja sallia esihenkilön tarkistaa sekä muokata ehdotuksen ennen julkaisua.

## Päätyökulku

1. **Työntekijä ilmoittaa tiedot**
   - Valitsee saatavilla olevat ajat ja poissaolo-/este-päivät.
   - Ilmoittaa haluamansa työpäivät ja vapaapäivätoiveet.
   - Ilmoittaa aamuvuoro- tai iltavuorotoiveen.
   - Saa vahvistuksen tiedon vastaanottamisesta.

2. **Esihenkilö määrittää lähtötiedot**
   - Tarkistaa työntekijöiden saatavuudet.
   - Määrittää kohteiden päivät, aloitus- ja lopetusajat sekä tarvittavan henkilöstömäärän.
   - Näkee puuttuvat saatavuustiedot.

3. **Sovellus muodostaa ehdotuksen**
   - Tarkistaa osaamisen, esteet, saatavuusajat, päällekkäisyydet ja perus työaikarajat.
   - Huomioi työntekijöiden toiveita soft constraint -pisteytyksenä.
   - Luo mahdollisimman tasaisen työvuoroehdotuksen.
   - Jättää kohteeseen täyttämättömät vuorot näkyviin.

4. **Esihenkilö tarkistaa ehdotuksen**
   - Näkee työntekijän, kohteen, päivän, alkamisen, lopetuksen ja tunnit.
   - Muuttaa työntekijää, vuoroaikaa tai poistaa vuoron.
   - Näkee työntekijän toiveet vuoron vieressä.
   - Näkee täyttämättömät tarveet, rajoitukset ja ristiriidat.
   - Saa virheestä välittömän valintaikkunan.

5. **Esihenkilö hyväksyy ja julkaisee**
   - Hyväksyy vasta, kun muuttokset läpäisevät validoinnin.
   - Julkaisee työntekijöille näkyvät työvuorot erillisellä toiminnolla.

6. **Työntekijä tarkistaa työvuoronsa**
   - Näkee mobiilissa tulevat, julkaistut työvuorot.
   - Näkee kohteen nimen, osoitteen, aloitus- ja lopetusajan sekä työohjeet.

## Demo: toimiva päätyökulku

1. Käynnistä backend ja frontend.
2. Avaa esihenkilönäkymä ja tarkista työntekijöiden saatavuudet.
3. Avaa siivouskohteiden tarpeet ja tee tarvittavat muutokset.
4. Paina **Muodosta työvuoroehdotus**.
5. Vaihda Ehdotus ja tarkistus -välilehdelle.
6. Muuta työntekijää, vuorokellonaikaa tai poista työvuoro.
7. Tarkista virheet ja täyttämättömät tarpeet.
8. Paina **Hyväksy suunnitelma**.
9. Paina julkaisuvaiheessa **Julkaise työvuorot**.
10. Vaihda työntekijänäkymään, valitse työntekijä ja tarkista julkaistu työvuoro.

## Teknologiat

### Backend

- Java 21
- Spring Boot 3
- REST API
- Muistissa toimivat repository-rajapinnat
- Java Collections testidatalle ja sovellustilalle
- JUnit ja Spring MockMvc testaukseen

Tietokantaa ei käytetä. Kaikki tiedot ja työvuorot tallennetaan palvelimen muistiin. Sovelluksen uudelleenkäynnistyksessä testidata luodaan uudelleen.

### Frontend

- React
- TypeScript
- Vite
- Tailwind CSS
- Lucide React -ikonit

## Projektin rakenne

```text
.
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/fi/minidemo/planner/
│       │   ├── api/
│       │   ├── domain/
│       │   ├── optimization/
│       │   └── repository/
│       └── test/java/fi/minidemo/planner/
├── frontend/
│   ├── src/
│   │   ├── api.ts
│   │   ├── App.tsx
│   │   └── index.css
│   └── package.json
└── README.md
```

### Backendin kokonaisuudet

- `domain`: työntekijä, saatavuus, toive, siivouskohde, työvuoro ja työvuoron tila.
- `repository`: muistitoteutukset työntekijöille, kohteille ja työvuoroille.
- `optimization`: ehdotuksen muodostaminen ja shiftien validointi.
- `api`: REST-controller, palvelu ja HTTP-pyyntöjen tietomallit.

Muistitoteutukset erottavat sovelluslogiikan pysyvän tallennuksen toteutuksesta. Tietokannan voi lisätä myöhemmin toteuttamalla samat repository-rajapinnat tietokantaan.

## Käynnistyminen

### Vaatimukset

- Java 21 tai uudempi
- Maven
- Node.js ja npm

### Käynnistä backend

```bash
cd backend
mvn spring-boot:run
```

Backend käynnistyy osoitteeseen `http://localhost:8080`.

### Käynnistä frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend käynnistyy oletuksena osoitteeseen `http://localhost:5173`. Kehityspalvelimen Vite-konfiguraatio välittää `/api`-pyynnöt backendin porttiin 8080.

## Testaus

### Backendtestit

```bash
cd backend
mvn test
```

### Frontendbuild

```bash
cd frontend
npm run build
```

Testit kattavat muun muassa kelvollisen ehdotuksen, esteen, osaamisvaatimuksen, manuaalisen validoinnin ja REST-käynnistymisen perustapaukset.

## Testidata

Sovelluksen käynnistyksessä luodaan:

- 8 työntekijää;
- 5 siivouskohdetta;
- eri osaamisalueita;
- vahvistettuja ja puuttuvia saatavuuksia;
- esteitä;
- vapaapäivä-, työpäivä- ja vuorotoiveita;
- erilaisia työaikarajoja;
- kohteita, joille tarvitaan yksi tai useampi työntekijä;
- esimerkki tilanteesta, jossa kaikkia tarpeita ei voida täyttää.

Suunnittelujaksona käytetään 7.–13. joulukuuta 2026.

## Optimointimalli

Nykyinen MVP-optimointi on paikallinen greedy-algoritmi.

### Pakolliset ehdot

- Työntekijää ei sijoiteta päivään tai aikaan, johon hän on merkinnyt poissaolon.
- Päällekkäisiä työvuoroja ei muodosteta samalle työntekijälle.
- Työntekijällä pitää olla kohteen vaadittu osaaminen.
- Vuoron on sovittava saatavuusikkunaan.
- Vuoro ei saa ylittää työntekijän päivittäistä työaikarajaa.
- Vuoron on pysyttävä työntekijän viikkotuntirajan sisällä.

### Toiveet soft constraintina

Optimointi antaa pisteitä:

- toivotusta työpäivästä;
- toivotusta aamuvuorosta;
- toivotusta iltavuorosta;
- aiemmasta kokemuksesta kohteessa.

Vapaapäivätoive vähentää sijoittamisen todennäköisyyttä. Toive on ohitettavissa, jos kohteen henkilöstötarve vaatii sen. Vapaapäivätoive ei ole estettävä hard constraint, kun taas poissaolo tai este estävät vuoron.

Toteutuneet toiveet näkyvät tarkistusnäkymässä. Jokaisen vuoron yhteydessä näkyy myös työntekijän kyseisenä päivänä antama toive.

## Manuaalinen tarkistus

Työntekijän vaihtaminen ja vuoronajan muokkaaminen validoidaan samoilla perussäännöillä. Uutta työvuoroa ei voi tällä hetkellä lisätä käyttöliittymästä.

Virheistä näytetään käyttäjälle näkyvä pop-up:

- osaamisvaatimus puuttuu;
- pakollinen este;
- saatavuus ei kata vuoroa;
- päivä- tai työaikaraja ylittyy;
- vuoro menee päällekkäin.

Epäkelpo muutos estetään tallentamasta.

## Poikkeustilanteet

- Puuttuva saatavuus näkyy esihenkilölle selkeänä varoituksena.
- Puuttuva henkilöstö jää täyttämättömänä tarpeena.
- Puuttuvan osaamisen syy näkyy suunnitelman ongelmana.
- Manuaaliset päällekkäisyydet estetään.
- Epäkelpo työvuoro ei hyväksytä.
- Optimointivirheeseen käytetään ymmärrettävää virheilmoitusta.
- Poissaolo voidaan merkitä ja julkaistut vuorot merkitään uudelleenjärjestelyä vaativiksi.

## MVP:n toteutustaso

| Osa-alue | Toteutustaso |
|---|---|
| Työntekijän saatavuus- ja poissaolonäkymä | Toteutettu |
| Työpäivä-, vapaapäivä- ja vuorotoiveet | Toteutettu |
| Siivouskohteiden tarpeiden muokkaus | Toteutettu |
| Greedy-ehdotuksen muodostaminen | Toteutettu |
| Osaaminen, esteet ja saatavuus ehdotuksessa | Toteutettu |
| Täyttämättömien tarveiden näkyminen | Toteutettu |
| Manuaalinen työntekijän ja ajan muokkaus | Toteutettu |
| Validointivirheiden pop-up | Toteutettu |
| Hyväksyntä ja julkaisu | Toteutettu |
| Työntekijän julkaistut työvuorot | Toteutettu |
| Kokonaisoptimointi OR-Toolsilla | Ei toteutettu MVP:nä |
| Lepoaikojen täydellinen globaali validointi | Ei toteutettu MVP:nä |
| Uuden työvuoron lisäys manuaalisesti | Ei toteutettu käyttöliittymässä |
| Julkaistun vuoron vahvistusdialogi | Ei toteutettu MVP:nä |
| Poissaolo julkaisun jälkeen ja uudelleenjärjestely | Toteutettu osittain |
| Suunnittelutilan pysyvä tallennus | Ei toteutettu; tieto säilyy muistissa |
| Lakisääteinen työehtovalidointi | Ei kovakoodattu; rajoja tulee konfiguroida |

## Ajankohtaiset MVP-rajoitukset

- Optimointi on greedy-algoritmi, eikä se minimoi koko viikon ratkaisua OR-Toolsilla tai kokonaisoptimoinnilla.
- Viikon tasainen tuntijakauma on heuristinen, ei globaali optimointiratkaisu.
- Lepoaika eri vuoropäivien välillä ei ole toteutettu globaalina validointisääntönä.
- Julkaistun vuoron muutos vaatii vielä backendin vahvistus- ja vastaanotto-tilan.
- Suunnittelutila säilytetään vain palvelimen muistissa.
- Testidata latautuu uudelleen palvelimen uudelleenkäynnistyksessä.
- Lakisääteiset ja työehtosopimusten työaikarajat on määritettävä erikseen ennen tuotantokäyttöä.
- Käyttöliittymässä ei ole “Lisää työvuoro” -painiketta.
- Julkaistun vuoron muokkaus ei käytä erillistä vahvistusdialogia.

## MVP:n seuraavat kehitysaskeleet

1. Korvata greedy-logiikka kokonaisoptimointilla, esimerkiksi Google OR-Toolsilla.
2. Lisätä työntekijäkohtaisten työviikkojen ja lepoaikojen globaali validointi.
3. Lisätä vahvistus julkaistun työvuoron muutokselle.
4. Suojata julkaistut vuorot uudelleenoptimoinnin yhteydessä.
5. Lisätä poissaolon jälkeinen ehdotettu uudelleenjärjestely.
6. Lisätä suunnittelutilan säilytys ja tietokantaan siirrettävä repository-toteutus.
7. Lisätä laajemmat yksikkö- ja selainpohjaiset integraatiotestit.
