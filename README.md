# Sistem za upravljanje studentskim praksama

Sistem upravlja studentskim praksama kroz četiri povezana dijela:

- `backend` - zajednički Spring Boot REST API
- `student-web` - React aplikacija za studente
- `faculty-web` - JSP Model 2 aplikacija za fakultet
- `company-web` - JSP aplikacija sa servletima za kompanije

Svi dijelovi koriste jednu zajedničku MySQL bazu preko backenda. Backend koristi Spring JDBC sa JdbcClient-om i eksplicitnim parametrizovanim SQL upitima; JPA/Hibernate se ne koristi. Flyway pri pokretanju primjenjuje migracije iz backend/src/main/resources/db/migration.

## Priprema i redoslijed pokretanja

Potrebni su Java 17, Maven 3.9, MySQL 8, Node.js i npm te Tomcat 10.1. Lokalno su provjereni Java 17.0.20.1, Maven 3.9.16, MySQL 8.4, Node 24.16.0 i npm 11.13.0. Pokrenuti MySQL, pripremiti praznu bazu `studentske_prakse` sa `utf8mb4` i korisnika sa pravom pristupa toj bazi. U `backend/application-local.properties`, kopiranom iz primjera, lokalno unijeti `DB_URL`, `DB_USERNAME` i `DB_PASSWORD`; ne predavati ovaj fajl. Backend pri pokretanju primjenjuje Flyway V1 (šema) i V2 (tehnologije); već primijenjene migracije se ne mijenjaju.

Na novom okruženju administrator MySQL-a može pripremiti bazu ovim komandama. Zamijeniti `ZAMIJENI_LOKALNOM_LOZINKOM` vlastitom lozinkom i istu vrijednost unijeti u lokalni `DB_PASSWORD`.

```sql
CREATE DATABASE studentske_prakse CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'prakse_app'@'localhost' IDENTIFIED BY 'ZAMIJENI_LOKALNOM_LOZINKOM';
GRANT ALL PRIVILEGES ON studentske_prakse.* TO 'prakse_app'@'localhost';
```

Redoslijed je MySQL → backend i Flyway → [prezentacioni podaci](docs/prezentacioni-podaci.md) → Tomcat portali → React. Adrese su student `http://localhost:5173/`, fakultet `http://localhost:8081/faculty-web/`, kompanija `http://localhost:8081/company-web/` i backend `http://localhost:8080/api/status`. Za navedene JSP adrese podesiti HTTP Connector Tomcata 10.1 na 8081. Konteksti `/faculty-web` i `/company-web` odgovaraju putanjama kolačića. Port 8080 treba biti dostupan projektu prije pokretanja backenda.

Za preporuke podesiti Gemini ili Groq u lokalnom `backend/application-local.properties`. Gemini je podrazumijevan i koristi `app.ai.gemini.api-key`. Za Groq postaviti `app.ai.recommendations.provider=groq` i upisati vlastiti ključ u `app.ai.groq.api-key`. Nakon izmjene ponovo pokrenuti backend. Drugi servis služi kao rezerva ako i on ima podešen ključ. Bez ključa ostatak sistema radi, a preporuke prikazuju poruku da AI servis nije podešen.

## Pokretanje backenda

Potrebni su Java 17, Maven i pokrenut lokalni MySQL server. Backend se mora pokretati iz foldera backend, jer se lokalna konfiguracija učitava iz ./application-local.properties.

```powershell
Set-Location backend
if (-not (Test-Path application-local.properties)) {
    Copy-Item application-local.properties.example application-local.properties
}
# Pri prvom podešavanju u application-local.properties unijeti DB_URL, DB_USERNAME i DB_PASSWORD.
mvn spring-boot:run
```

Nakon pokretanja, status je dostupan na http://localhost:8080/api/status.

Za ovu lokalnu postavku DB_URL treba da sadrži bazu studentske_prakse i UTC/JDBC parametre iz primjera. Pristupne podatke ne dodavati u verzionisane datoteke.

## Lokalna demonstracija na odbrani

Na Windowsu `scripts/defense-desktop.vbs` provjerava projektne servise, pokreće ih po potrebi i otvara tri portala u uobičajenom browseru. U raspakovanom projektu skriptu možeš pokrenuti dvoklikom. Za zaustavljanje evidentiranih projektnih procesa pokreni `wscript.exe .\scripts\defense-desktop.vbs Stop` iz korijena projekta. MySQL servis ostaje pokrenut. Ako pokretanje ne uspije, kratka poruka navodi putanju do zapisnika `tmp/defense/desktop.log`, a izlazi servisa su u `tmp/defense/logs`.

Osnovni redoslijed je baza, backend, Tomcat i React. Ovaj postupak koristi backend na **8082** da ne zavisi od drugog servisa na 8080. MySQL i lokalna konfiguracija baze moraju biti spremni. Na novom računaru, poslije prvog pokretanja backenda i Flyway migracija, učitati [prezentacione podatke](docs/prezentacioni-podaci.md). Već pripremljenu bazu nije potrebno ponovo puniti.

Prije prvog pokretanja ili poslije izmjena iz korijena projekta izgraditi pakete uz Java 17 i Maven:

```powershell
mvn -f backend/pom.xml verify
mvn -f company-web/pom.xml verify
mvn -f faculty-web/pom.xml verify
npm --prefix student-web ci
```

U tri odvojena PowerShell prozora otvorena u korijenu projekta:

1. Backend. Ostaviti prozor otvoren i sačekati da `http://localhost:8082/api/status` vrati `{"status":"UP"}`.

   ```powershell
   Set-Location backend
   java -jar target/backend-0.0.1.jar --server.port=8082
   ```

2. Kompanijski i fakultetski portal. Skripta raspoređuje njihove WAR pakete na postojeći Tomcat 10.1 i pokreće ga na 8081. Koristi lokalnu kopiju `server.xml` bez zasebnog porta za zaustavljanje. Po potrebi proslijediti `-TomcatRoot 'putanja-do-tomcata'`.

   ```powershell
   & .\scripts\start-defense-portals.ps1
   ```

3. Studentski portal.

   ```powershell
   $env:VITE_API_BASE_URL = 'http://localhost:8082'
   $env:VITE_PRAKSE_DEMO_LOGIN = 'true'
   npm --prefix student-web run dev
   ```

Otvori student `http://localhost:5173/`, kompanija `http://localhost:8081/company-web/` i fakultet `http://localhost:8081/faculty-web/`. Na svakom ekranu izaberi **Popuni podatke za odbranu**, pa **Prijava**. Dugme unosi fikcionalnog korisnika za taj portal: Hanu, Tokoru ili fakultetski nalog Milene. Uključuje se za lokalnu demonstraciju, a prijavu obrađuje redovna autentifikacija. Za RSS u Postmanu koristi `GET http://localhost:8082/api/rss`.

## Fotografije studentskog CV-a

Backend fotografije čuva izvan javnog web prostora. Podrazumijevani lokalni direktorij je
`backend/student-cv-photos`, a može se promijeniti varijablom `STUDENT_CV_PHOTO_DIRECTORY`.
Prihvataju se samo stvarne JPEG i PNG slike do 5 MiB, najviše 16 miliona piksela; sačuvana
fotografija se ponovo kodira u PNG i smanjuje na najviše 1600 piksela po dužoj strani.
Direktorij, veličina, broj piksela i dimenzija mogu se podesiti odgovarajućim
`STUDENT_CV_PHOTO_*` varijablama iz `application.properties`.

## Pokretanje studentske React aplikacije

Prvo pokrenuti backend na `http://localhost:8080`, zatim iz korijena projekta:

```powershell
Set-Location student-web
if (-not (Test-Path .env)) {
    Copy-Item .env.example .env
}
npm ci
npm run dev
```

Vite aplikacija je dostupna na `http://localhost:5173`. Varijabla `VITE_API_BASE_URL` u `.env` podrazumijevano koristi `http://localhost:8080`; to odgovara dozvoljenom lokalnom CORS porijeklu i sesijskom cookieju. Za provjeru produkcijskog paketa koristi se `npm run build`.

## Ponovljivi browser smoke testovi

Skripte `npm run smoke:browser`, `npm run smoke:cv`, `npm run smoke:cv-regression`, `npm run smoke:cv-pdf` i `npm run smoke:jsp` koriste postojeći Chromium naveden kroz `PLAYWRIGHT_CHROMIUM_PATH` te označene pristupne podatke kroz varijable okruženja. React skripte očekuju unaprijed pripremljene označene fixture oglase i identifikatore kompanije/tehnologije; ne kreiraju ih niti ih čiste. JSP skripta kreira označene podatke tokom toka, ali čišćenje nakon provjere se izvršava zasebno. Lozinke i putanje preglednika ne upisuju se u verzionisane datoteke.

## Pokretanje JSP portala na postojećem Tomcatu

Fakultetski i kompanijski portali su zasebne JSP/Servlet aplikacije za Tomcat 10.1. Oba pristupaju jedinstvenoj MySQL bazi isključivo preko pokrenutog backenda; ne čuvaju sopstvenu vezu prema bazi.

Iz korijena projekta, uz Java 17 i Maven, napravi oba WAR paketa:

```powershell
Set-Location 'C:\Users\nikol\Desktop\IP Projekat'
mvn -f faculty-web\pom.xml verify
mvn -f company-web\pom.xml verify
```

Za postojeću lokalnu instalaciju Tomcata 10.1.61 postavi samo te WAR datoteke u `webapps`. Ne mijenjaj postojeću Tomcat konfiguraciju niti lokalne konfiguracione datoteke aplikacija:

```powershell
$tomcatRoot = 'C:\Users\nikol\AppData\Local\Programs\ApacheTomcat\apache-tomcat-10.1.61'
Copy-Item -LiteralPath 'C:\Users\nikol\Desktop\IP Projekat\faculty-web\target\faculty-web.war' -Destination "$tomcatRoot\webapps\faculty-web.war" -Force
Copy-Item -LiteralPath 'C:\Users\nikol\Desktop\IP Projekat\company-web\target\company-web.war' -Destination "$tomcatRoot\webapps\company-web.war" -Force
```

Ako Tomcat nije pokrenut, postavi `JAVA_HOME` na postojeći Java 17 direktorij i pokreni njegovu postojeću skriptu:

```powershell
$tomcatRoot = 'C:\Users\nikol\AppData\Local\Programs\ApacheTomcat\apache-tomcat-10.1.61'
$env:JAVA_HOME = 'C:\Users\nikol\AppData\Local\Programs\Java\jdk-17.0.20.1+1'
& "$tomcatRoot\bin\startup.bat"
```

Nakon kopiranja ili pokretanja sačekaj nekoliko sekundi da Tomcat završi redeploy, pa otvori:

- Fakultet: `http://localhost:8081/faculty-web/`
- Kompanija: `http://localhost:8081/company-web/`

Pokrenuti backend ostaje na `http://localhost:8080`, a studentska React aplikacija na `http://localhost:5173`.

## Autentifikacija API-ja

API koristi sesiju, CSRF zaštitu i JSON odgovore. Prije svake POST prijave ili odjave klijent treba pozvati GET /api/auth/csrf i poslati vraćeni token pod vraćenim imenom zaglavlja. Nakon uspješne prijave ili odjave token treba pribaviti ponovo.

- GET /api/auth/csrf je javan i vraća token, headerName i parameterName.
- POST /api/auth/login prima form polja username i password uz CSRF token.
- GET /api/auth/me vraća accountId, username, role i displayName aktivnog naloga.
- POST /api/auth/logout uz CSRF token poništava sesiju.
- GET /api/status ostaje javan.

Za lokalni razvoj React može koristiti samo origin-e http://localhost:5173 i http://127.0.0.1:5173 uz credentials. Aplikacija sluša samo 127.0.0.1:8080.

## Lokalni demo nalozi

Za prezentaciju koristiti [zaseban fikcionalni skup](docs/prezentacioni-podaci.md) sa 6 kompanija, 12 studenata i 24 oglasa. Poslije Flyway migracija pokrenuti `& .\backend\presentation-data\load.ps1` iz korijena projekta uz Java 17 i lokalnu konfiguraciju baze. Za ponovno pokretanje sačuvati lokalni manifest uz tu bazu. `-VerifyOnly` provjerava već učitani skup.

| Portal | Fikcionalni nalog | Početna lozinka | Šta otvoriti |
| --- | --- | --- | --- |
| Student | `hana.kovacevic` | `Student!2026` | Oglasi, Moj CV, Moje prijave, Dnevnik |
| Kompanija | `tokora` | `Praksa!2026` | Kandidati, Hanin CV, Dnevnici |
| Fakultet | `milena.radovic` | `Fakultet!2026` | Kompanije, Studenti, Oglasi, Dnevnici i obje procjene |

Demo podaci se stvaraju samo kada su oba uslova eksplicitno postavljena:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'demo'
$env:APP_DEMO_SEED_ENABLED = 'true'
mvn spring-boot:run
```

Fikcionalni pristupni podaci za lokalnu demonstraciju:

| Uloga | Korisničko ime | Lozinka |
| --- | --- | --- |
| Student | `student` | `student123` |
| Kompanija | `kompanija` | `kompanija123` |
| Fakultet | `fakultet` | `fakultet123` |

Dodatni fikcionalni nalozi ostaju `demo.company.beta` / `CompanyBetaDemo!2026` i deaktivirani `demo.inactive` / `InactiveDemo!2026`. Ove lozinke služe samo lokalnoj demonstraciji. Demo pokretanje ne kreira oglase. Kod ponovljenog pokretanja provjerava identitete, uloge i povezanost profila, ali zadržava legitimne promjene aktivnosti, lozinke i podataka profila.

Za povezane demonstracione oglase, prihvaćenu prijavu, realizaciju, dnevnik i dvije procjene nakon prvog pokretanja demo seed-a zasebno izvršiti `backend/demo-data.sql` nad istom bazom. Na primjer, u MySQL klijentu prijavljenom kao lokalni korisnik i sa izabranom bazom `studentske_prakse`:

```sql
source C:/Users/nikol/Desktop/IP Projekat/backend/demo-data.sql
```

Skripta je namijenjena lokalnoj demonstraciji, ne pokreće se automatski i ponovnim izvršavanjem ne prepisuje postojeće unose. Rok novog oglasa postavlja se pri njegovom prvom kreiranju; nakon isteka za novu demonstraciju fakultet/kompanija treba kreirati novi oglas kroz aplikaciju. Ako je neko prethodno promijenio demo lozinku ili deaktivirao demo nalog, seed je ne vraća na početnu vrijednost.

## Provjera i paket za predaju

Iz korijena projekta pokrenuti `mvn -f backend/pom.xml verify`, `mvn -f company-web/pom.xml verify`, `mvn -f faculty-web/pom.xml verify` i `npm --prefix student-web run build` nakon `npm ci` u studentskom direktoriju. Završna izgradnja prošla je za sva četiri modula. Backend je imao 83 prolazna testa, kompanijska aplikacija 3 i fakultetska 6.

[Model podataka](docs/model-podataka.md) i [ER dijagram](docs/dijagram-baze.md) opisuju zajedničku bazu.

Iz korijena pokrenuti `& .\scripts\package-submission.ps1`. Za vlastiti naziv ZIP-a proslijediti `-ArchiveName` i naziv bez nastavka `.zip`. Skripta pravi novi ZIP u `predaja/` iz dozvoljenih projektnih datoteka i provjerava popis unosa. Lokalna konfiguracija, fotografije, manifest baze, postojeći arhivi, zavisnosti, izlazi izgradnje, logovi i privremeni dokazi ostaju izvan paketa.

Flyway trenutno upozorava da njegova verzija upravljana Spring Boot-om još nema testiranu podršku za MySQL 8.4. Migracija je lokalno uspješno primijenjena; verzija se ne mijenja proizvoljno u ovom koraku.

## Studentski CV API

Sve rute ispod zahtijevaju prijavljenog studenta; za `POST`, `PUT` i `DELETE` obavezan je važeći CSRF token.

- GET `/api/student/cv` vraća profil, kvalifikacije, iskustva, vještine, interesovanja i `hasPhoto` bez interne putanje datoteke.
- GET `/api/student/cv/photo` vraća samo vlastitu fotografiju kao privatni PNG odgovor uz `Cache-Control: no-store`; kada je nema vraća 404.
- PUT `/api/student/cv/photo` prima multipart polje `file` i dodaje ili zamjenjuje fotografiju; DELETE iste rute je uklanja. Obje izmjene zahtijevaju CSRF token.
- GET `/api/student/cv/pdf` preuzima trenutni vlastiti CV kao privatni PDF; ne zahtijeva CSRF token, ali zahtijeva prijavljenog studenta.
- PUT `/api/student/cv/profile` mijenja `firstName`, `lastName`, `email`, `phoneNumber`, `address` i `dateOfBirth`.
- POST, PUT `/{id}` i DELETE `/{id}` postoje za `/api/student/cv/qualifications`, `/experiences`, `/skills` i `/interests`.

Profil ne izlaže niti prima `photoPath`; broj indeksa je samo za čitanje. Kvalifikacije koriste `EDUCATION` ili `TRAINING`, a iskustva `WORK` ili `INTERNSHIP`. Duplikat emaila, vještine ili interesovanja vraća 409; tuđa ili nepostojeća CV stavka vraća 404.

U React prikazu „Moj CV“ dugme „Preuzmi PDF“ preuzima samo posljednje sačuvano stanje. Ne mijenja neposlate forme niti lokalni pregled fotografije, a tokom snimanja CV izmjene i samog preuzimanja je onemogućeno.

## Fakultetski API za kompanije

Sve rute zahtijevaju prijavljenog korisnika sa ulogom FACULTY i CSRF token za POST/PATCH zahtjeve.

- GET /api/faculty/companies?q=&page=0&size=20 vraća paginirane kompanije.
- POST /api/faculty/companies prima companyName, username, password i opcioni active.
- PATCH /api/faculty/companies/{companyId}/activation prima obavezni active.

Odgovori ne sadrže lozinku ni hash. Pretraga doslovno tretira znakove % i _; oni ne postaju SQL wildcard iz korisničkog unosa.

## Katalog tehnologija i oglasi kompanije

GET /api/technologies zahtijeva prijavljeni nalog bilo koje uloge i vraća stabilno sortirane stavke `technologyId` i `name`. Katalog se početno puni Flyway V2 migracijom; ovaj API nema CRUD rute za katalog.

Sve naredne rute zahtijevaju prijavljenu kompaniju. Za POST, PUT i DELETE, kao i za objavu i zatvaranje, potreban je CSRF token.

- GET /api/company/internships?q=&page=0&size=20 vraća samo oglase prijavljene kompanije, uz podrazumijevanu stranicu 0 i veličinu 20. Pretraga je doslovna i statusi se vraćaju redoslijedom kreiranja od novijeg ka starijem.
- GET /api/company/internships/{internshipId} vraća samo vlastiti oglas sa njegovim tehnologijama; tuđi i nepostojeći identifikatori oba vraćaju 404.
- POST /api/company/internships i PUT /api/company/internships/{internshipId} primaju title, description, periodStartDate, periodEndDate, applicationDeadline, requirements, restrictions i technologyIds. Kompanija, status i trenutci nisu ulazni podaci.
- POST /api/company/internships/{internshipId}/publish objavljuje samo nacrt s najmanje jednom postojećom tehnologijom i rokom koji nije prije današnjeg datuma u zoni Europe/Sarajevo.
- POST /api/company/internships/{internshipId}/close zatvara samo objavljen oglas.
- DELETE /api/company/internships/{internshipId} briše samo vlastiti nacrt bez prijava.
- GET /api/company/applications filtrira vlastite prijave po oglasu i statusu. Detalj, fotografija i PDF dostupni su samo kroz vlastitu prijavu, a POST /api/company/applications/{applicationId}/decision prihvata `ACCEPTED` ili `REJECTED` za PENDING prijavu.

Naslov i opis su obavezni; naslov ima najviše 200 znakova, a opis, uslovi i ograničenja najviše 10000 znakova (podesivo kroz INTERNSHIP_TEXT_MAX_LENGTH). Prazni opcioni tekstovi postaju null. Kraj perioda ne smije biti prije početka, a rok prijave ne smije biti poslije početka. Duplikati u technologyIds se normalizuju, dok nepostojeći identifikator odbija cijeli zahtjev. Zatvoren oglas se ne mijenja, a period oglasa s realizacijom se ne mijenja.

## Studentski i fakultetski pregled oglasa

Sve ove rute su samo za čitanje i ne zahtijevaju CSRF token.

- GET /api/student/internships?q=&companyId=&technologyId=&page=0&size=20 zahtijeva ulogu STUDENT. Vraća samo objavljene oglase aktivnih kompanija čiji rok prijave nije prije današnjeg datuma u zoni Europe/Sarajevo. Pretražuje doslovno naslov i naziv kompanije; svi opcioni filteri se kombinuju sa AND. Nepostojeći pozitivni identifikator filtera daje praznu listu.
- GET /api/student/internships/{internshipId} vraća detalje samo trenutno dostupnog oglasa. Nacrt, zatvoren, istekao ili oglas neaktivne kompanije vraća 404.
- POST /api/student/internships/{internshipId}/applications podnosi prijavu prijavljenog studenta. GET /api/student/applications i GET /api/student/applications/{applicationId} vraćaju samo njegovu istoriju i nastalu realizaciju kada postoji.
- GET /api/student/companies vraća samo `companyId` i `companyName` kompanija koje imaju najmanje jedan trenutno dostupan oglas.
- GET /api/faculty/internships?q=&companyId=&technologyId=&status=&page=0&size=20 zahtijeva ulogu FACULTY. Vraća sve oglase, uključujući nacrte, zatvorene, istekle i oglase neaktivnih kompanija. `status` je opcioni DRAFT, PUBLISHED ili CLOSED.
- GET /api/faculty/internships/{internshipId} vraća puni detalj oglasa za fakultet, uključujući status i `companyActive`.

Studentski rezultati su sortirani po `publishedAt` opadajuće, a fakultetski po `createdAt` opadajuće; u oba slučaja `internshipId` je stabilni drugi kriterijum. Liste koriste server-side stranicenje i za svaki oglas vraćaju povezane tehnologije bez dupliranja oglasa.

## Sedmični dnevnik realizacije

Student preko `GET /api/student/placements` bira vlastitu realizaciju, čita njene zapise i koristi `POST /api/student/placements/{placementId}/weekly-logs` ili `PUT /api/student/placements/weekly-logs/{weeklyLogId}`. Kompanija i fakultet imaju samo čitalačke preglede realizacija i dnevnikâ pod svojim API rutama. Za svaku realizaciju može postojati najviše jedan zapis po ponedjeljku; datum se pri izmjeni ne mijenja. API prihvata sedmicu koja se preklapa s periodom prakse, uključujući početnu i završnu djelimičnu sedmicu. Svako tekstualno polje dnevnika ima tehnički limit od 10.000 znakova.

## Završne procjene

Poslije završetka perioda prakse kompanija koristi `GET` i `PUT /api/company/placements/{placementId}/evaluation` za ocjenu 1–5 uz obavezan komentar. Fakultet preko `GET /api/faculty/placements/{placementId}/evaluations` čita obje procjene i koristi `PUT /api/faculty/placements/{placementId}/evaluation` za vlastitu ocjenu 5–10 uz opcioni komentar. Student obje procjene čita preko `GET /api/student/placements/{placementId}/evaluations`. PUT zahtjevi zahtijevaju CSRF, tuđa realizacija vraća 404, a izmjena čuva prvobitni `created_at`.

## RSS i lozinka kompanije

RSS feed je na `GET /api/rss`, na primjer `http://localhost:8080/api/rss`. Adresa studentske aplikacije u feedu podešava se kroz `RSS_STUDENT_PAGE_URL` (podrazumijevano `http://localhost:5173/`); stavke vode na početnu stranicu jer detalj oglasa nema trajnu zasebnu URL rutu. Kompanija može promijeniti lozinku kroz svoj meni ili `POST /api/company/password` uz trenutnu sesiju i CSRF. Poslije promjene potrebna je nova prijava.

## AI preporuke

Student pokreće preporuke dugmetom u React aplikaciji ili preko `POST /api/student/recommendations` uz CSRF. Obrada koristi sačuvani CV i dostupne oglase, a backend rangira najviše pet rezultata.

## Fakultetsko upravljanje studentima

Rute pod `/api/faculty/students` omogućavaju fakultetu paginiranu listu i filter aktivnosti, detalj, kreiranje, izmjenu profila, aktivaciju, deaktivaciju i dozvoljeno fizičko brisanje. Student sa prijavom se ne briše nego dobija odgovor 409; deaktivacija je zasebna radnja. Lozinka se prima samo pri kreiranju, BCrypt hash se ne vraća, a obična izmjena profila ne mijenja pristupne podatke.

Prema dopunskoj napomeni profesora, tekstualna korisnička pretraga dostupna je samo u studentskoj aplikaciji. Kompanijski i fakultetski portali zadržavaju straničenje i postojeće filtere; backend API podrška za `q` ostaje radi kompatibilnosti i postojećih zajedničkih upita.

Student može pretraživati dostupne oglase, svoje prijave i realizacije. `GET /api/student/applications` prima opcioni `q` za naslov oglasa uz postojeći filter `status`. Početni prikaz „Moje prijave“ uključuje sve statuse. `GET /api/student/placements` prima opcioni `q` za naslov ili kompaniju. Oba upita primjenjuju pretragu na cijelu listu prije straničenja.

CSV uvoz koristi `POST /api/faculty/students/import` i zaglavlje `username,password,indexNumber,firstName,lastName,email`. Datoteka mora biti UTF-8, može imati BOM i standardna CSV citirana polja, a ograničena je na 1 MiB i 1.000 studenata. Uvoz je atomski i ne ažurira postojeće studente. Fikcionalni primjer je u `docs/studenti-primjer.csv`.
