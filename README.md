# Demo yrityksen työvuorosuunnitteluun

Demo näyttää, miten siivousyrityksen esihenkilö voi koota työvuorosuunnitelman työntekijöiden saatavuuksista, osaamisesta ja toiveista. Sovellus muodostaa ehdotuksen, kertoo näkyvästi jos kaikkia vuoroja ei saada täytettyä ja antaa esihenkilön tarkistaa suunnitelman ennen julkaisua.

## Ongelma, jota ratkaistaan

Työvuorojen suunnittelu vaatii usean asian yhteensovittamista: 
- kuka on käytettävissä minäkin päivänä, 
- kenellä on kohteessa tarvittava osaaminen, 
- milloin työ tehdään ja montako työntekijää tarvitaan.

Lisäksi pitää huomata:
- poissaolot, 
- päällekkäisyydet,
- työaikarajat. 

Kun tiedot ovat erillään, suunnitelman kokoaminen ja puutteiden huomaaminen vievät esihenkilöltä aikaa.

Demo kokoaa nämä lähtötiedot yhteen ja ehdottaa niihin perustuvia vuoroja. Se ei tee päätöstä esihenkilön puolesta, vaan ehdotus voidaan tarkistaa ja muokata.

## Esimerkkityönkulku

1. Avaa esihenkilönäkymä ja tarkista työntekijöiden saatavuudet sekä siivouskohteiden tarpeet.
2. Muuta tarvittaessa kohteen päivää, kellonaikaa tai tarvittavien työntekijöiden määrää.
3. Valitse **Muodosta työvuoroehdotus**. Sovellus sijoittaa työntekijöitä kohteisiin osaamisen, saatavuuden ja työaikarajojen perusteella.
4. Tarkista ehdotus. Puuttuvat henkilöstöpaikat näytetään erikseen kohteittain. Esimerkkidatassa esimerkiksi Sairaalatorni tarvitsee kolme saniteettitilojen osaajaa, mutta sopivia työntekijöitä on vähemmän.
5. Kokeile poikkeustilannetta vaihtamalla vuoroon työntekijä, jonka osaaminen ei vastaa kohdetta, tai muokkaamalla aikaa saatavuuden ulkopuolelle. Sovellus estää virheellisen muutoksen tallentamisen ja näyttää syyn.
6. Tarkista puutteet ja vuorot ennen **Hyväksy suunnitelma** -toimintoa ja julkaise sitten vuorot.
7. Vaihda työntekijänäkymään, valitse henkilö ja tarkista hänelle julkaistut vuorot.

Jos työntekijällä ei ole vahvistettuja saatavuustietoja, esihenkilö voi merkitä hänet poissaolevaksi. Tämä poistaa työntekijän kaikki suunnitelman vuorot, estää hänen käyttöönsä optimoinnissa ja estää hänen sijoittamisen uusiin vuoroihin manuaalisesti.

Optimointi raportoi jokaisen täyttämättä jääneen työntekijäpaikan omana ilmoituksenaan. Esimerkkidatassa Elinan saatavuutta ei ole vahvistettu: se näkyy varoituksena, eikä häntä käytetä automaattisesti ehdotuksessa.

**Huomio:** hyväksyntä tarkistaa olemassa olevien vuorojen kelvollisuuden, mutta ei estä hyväksymästä suunnitelmaa, jossa on yhä täyttämättömiä henkilöstöpaikkoja. Esihenkilön pitää siis lukea optimoinnin ilmoitukset ennen hyväksyntää ja julkaisua.

## Kuvitteelliset esimerkkitiedot

Kaikki sovelluksen työntekijä-, asiakas- ja kohdetiedot ovat demoa varten keksittyjä. Niitä ei pidä tulkita oikean yrityksen tai oikeiden henkilöiden tiedoiksi.

Backend luo käynnistyessään kahdeksan työntekijää ja viisi siivouskohdetta viikolle 7.–13. joulukuuta 2026. Esimerkkitiedoissa on erilaisia osaamisia, kuten lattia- ja toimistosiivous, teollisuussiivous, lasipinnat ja saniteettitilat. Mukana on vahvistettuja ja vahvistamattomia saatavuuksia, poissaoloja, työpäivä- ja vuorotoiveita sekä erisuuruisia viikko- ja päiväkohtaisia tuntirajoja.

Kohteiden tarpeet vaihtelevat yhdestä kolmeen työntekijään. Sairaalatornin esimerkki näyttää tilanteen, jossa osaamisvaatimuksen täyttäviä työntekijöitä ei ole tarpeeksi koko tarpeeseen. Tiedot ovat palvelimen muistissa: backendin uudelleenkäynnistys palauttaa esimerkkitiedot ja poistaa istunnon aikana tehdyt muutokset.

## Tärkeimmät toteutusvalinnat

Backend on Java 21:llä ja Spring Bootilla toteutettu REST-palvelu. Frontend käyttää Reactia, TypeScriptiä ja Viteä. Tietokannan sijaan tiedot pidetään muistissa, jotta demo on helppo käynnistää ilman erillistä tietokantapalvelua.

Vuoroehdotus muodostetaan yksinkertaisella kohde kerrallaan etenevällä greedy-algoritmilla. Se tarkistaa työntekijän osaamisen, vahvistetun saatavuuden, esteet, päällekkäisyydet sekä viikko- ja päiväkohtaisen tuntirajan. Työpäivä- ja vuorotoiveet sekä kohdeosaaminen vaikuttavat valintaan, mutta vapaapäivätoive ei estä sijoittamista. Menetelmä on tarkoitettu demon havainnollistamiseen eikä takaa koko viikon parasta mahdollista vuorolistaa.

Manuaalista vuoroa lisättäessä tai muokattaessa backend tarkistaa työntekijän, osaamisen, esteen, saatavuuden, päällekkäisyyden ja yksittäisen vuoron sekä saman päivän vuorojen yhteenlasketun tuntirajan. Jos muutettava vuoro menee päällekkäin toisen vuoron kanssa, päällekkäisyys ilmoitetaan erillisenä virheenä eikä samaa tilannetta tulkita pelkästään tuntirajan ylittymiseksi. Validointivirhe palautetaan käyttöliittymään, joka näyttää sen käyttäjälle.

Vuoron kellonaikoja muokattaessa molemmat kentät tallennetaan yhdessä validointioperaatiossa. Näin välivaiheen virheelliset kellonajat eivät välity backendille yksittäisinä muutoksina. Työntekijän voi vaihtaa vuorolla erillisellä työntekijävalinnalla.

### Testaus

Backendissä on yksikkötestejä optimoinnille ja vuorojen säännöille sekä Spring MockMvc -integraatiotestejä REST-rajapinnalle. Testeissä tarkistetaan esimerkiksi esteen, osaamisen ja poissaolon vaikutus, pehmeät vuorotoiveet, jaetut pitkät tarveajat, usean kohteen täyttämättömät henkilöstöpaikat sekä keskeisiä API-toimintoja. Nykyinen testikokonaisuus sisältää 14 backend-testiä.

```bash
cd backend
./mvnw test
```

Frontendin TypeScript-tarkistus ja tuotantobuild:

```bash
cd frontend
npm ci
npm run build
```

Lint-tarkistus:

```bash
cd frontend
npm run lint
```

## Keskeneräiset asiat ja rajaukset

- **Optimointi on suuntaa-antava.** Algoritmi käsittelee kohteet yksi kerrallaan; se ei ratkaise koko viikon yhdistelmää globaalisti eikä takaa tuntien tasaista jakautumista.
- **Kaikkia työaikasääntöjä ei tarkisteta.** Optimointi tarkistaa viikko- ja päiväkohtaisen tuntirajan, mutta ei vuorojen välistä lepoaikaa. Lakia tai työehtosopimusta ei validoida.
- **Puuttuva henkilöstö ei automaattisesti estä julkaisua.** Hyväksyntä validoi vuorot, ei kohteiden henkilöstötarpeiden täyttymistä.
- **Työvuoron lisääminen ei onnistu käyttöliittymästä.** Backendissä on lisäysrajapinta, mutta käyttöliittymässä ei ole lomaketta tai painiketta.
- **Poissaolomerkinnän seurauksena työntekijän vuorot poistetaan.** Painike näkyy esihenkilönäkymässä vain työntekijälle, jolla ei ole vahvistettua saatavuutta. Painamisen jälkeen kortissa näytetään tila “Merkitty poissaolevaksi”. Optimointi ei käytä poissaolevaa työntekijää, manuaalinen vuoron validointi estää hänen vuoronsa ja hänen kaikki vuoronsa poistetaan suunnitelmasta. Korvaavaa työntekijää ei ehdoteta automaattisesti.
- **Sovelluksessa ei ole kirjautumista tai käyttöoikeuksia.** Esihenkilö- ja työntekijänäkymät ovat demonäkymiä, ja työntekijänäkymässä voi valita minkä tahansa demotyöntekijän.
- **Tiedot eivät säily backendin uudelleenkäynnistyksen yli.** Pysyvää tallennusta tai tietokantaa ei ole.

## Käynnistäminen

Tarvitset JDK 21:n tai uudemman sekä Node.js-version 20.19+ tai 22.12+:n ja npm:n. Mavenia ei tarvitse asentaa erikseen, sillä backendissä on Maven Wrapper.

Käynnistä backend omassa terminaalissaan:

```bash
cd backend
./mvnw spring-boot:run
```

Windowsissa aja samassa kansiossa `mvnw.cmd spring-boot:run`. Backend käynnistyy porttiin 8080.

Käynnistä frontend toisessa terminaalissa:

```bash
cd frontend
npm ci
npm run dev
```

Frontendin osoite on `http://localhost:5173`.

## API lyhyesti

Kaikki backendin reitit alkavat `/api`-etuliitteellä. Rajapinta ei vaadi kirjautumista, ja CORS sallii demossa pyynnöt kaikista alkuperistä.

| Reitit | Käyttö |
|---|---|
| `GET /api/employees`, `GET /api/sites`, `GET /api/shifts` | Hae työntekijät, kohteet ja vuorot. |
| `PUT /api/employees/{id}/availability` | Tallenna työntekijän saatavuudet ja toiveet. |
| `PUT /api/sites/{id}` | Päivitä kohteen tarve ja aikataulu. |
| `POST /api/optimize` | Muodosta ehdotus; aiemmat vuorot korvataan. |
| `PUT /api/shifts/{id}`, `DELETE /api/shifts/{id}` | Muuta tai poista vuoro. |
| `POST /api/approve`, `POST /api/publish` | Hyväksy ja julkaise suunnitelma. |
| `POST /api/employees/{id}/absence` | Merkitse työntekijän poissaolo ja poista hänen vuorot. |
| `GET /api/plan` | Hae viimeisin optimointitulos; ensimmäisellä pyynnöllä optimointi ajetaan. |
| `POST /api/shifts` | Lisää vuoro API:n kautta; käyttöliittymässä ei ole tähän toimintoa. |

Päivämäärän muoto on `YYYY-MM-DD` ja kellonajan `HH:mm:ss`. Esimerkiksi saatavuus tallennetaan näin:

```json
{
  "availabilities": [
    {"date": "2026-12-07", "startTime": "06:00:00", "endTime": "22:00:00", "blocked": false}
  ],
  "preferences": [
    {"date": "2026-12-07", "kind": "DAY", "value": "Toivottu työpäivä"}
  ]
}
```

Kun vuoron validointi, hyväksyntä tai julkaisu epäonnistuu, API palauttaa yleensä HTTP `400` -vastauksen, jonka `issues`-listassa on virhekoodi ja luettava kuvaus. Optimoinnin täyttämättömät paikat puolestaan palautuvat optimoinnin tuloksen osana, eivät HTTP-virheenä.

Backendissä ei ole omaa keskitettyä poikkeuskäsittelijää tai pyyntöjen kenttien erillistä validointikerrosta. Spring palauttaa esimerkiksi virheellisen JSONin yleensä HTTP `400` -vastauksena. Kaikkia tuntemattomia tunnisteita ei käsitellä `404`-vastauksina, eikä vuoron validointi erikseen tarkista tuntematonta kohdetta.

Omaa poikkeuskäsittelijää ei ole toteutettu, koska kyseessä on MVP/pikademo. Keskeiset käyttäjän korjattavissa olevat virhetilat on käsitelty suoraan vuorojen validoinnilla ja `issues`-vastauksilla, joten erillistä keskitettyä käsittelijää ei tarvittu. Tuntemattomat tunnisteet ja odottamattomat poikkeukset on jätetty Spring Bootin oletuskäsittelyyn, jotta toteutus pysyy yksinkertaisena. Demo keskittyy suunnittelutyönkulkuun, ei tuotantotason virhekoodien, lokituksen, tietoturvan tai kaikkien poikkeustilojen kattavaan käsittelyyn.

## Teknologiat ja rakenne

```text
backend/
  .mvn/wrapper/       Maven Wrapperin asetukset
  mvnw, mvnw.cmd      Maven Wrapper macOS/Linuxille ja Windowsille
  src/main/java/      API, domain-mallit, optimointi ja muistivarastot
  src/test/java/      Backendin testit
frontend/
  src/App.tsx         Käyttöliittymä
  src/api.ts          API-kutsut ja vastaustyypit
  vite.config.ts      Kehityspalvelimen API-proxy
```
