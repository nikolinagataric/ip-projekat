# Model podataka

## 1. Obim i osnovna pravila

Ovaj model podržava jedan fakultet, više njegovih ovlašćenih korisnika, više kompanija i više studenata. Fakultet nije posebna tabela: postoji samo jedan, a njegovi korisnici su nalozi sa ulogom `FACULTY`. Zato nema višefakultetske izolacije ni dodatnih uloga.

Svi identifikatori su `BIGINT UNSIGNED`. Tekstualni podaci koriste `utf8mb4`. `DATE` predstavlja kalendarski datum (na primjer početak prakse ili rok prijave) i nema vremensku zonu. `DATETIME` predstavlja trenutak događaja (na primjer podnošenje prijave) i prema konvenciji aplikacije i veze sa bazom čuva UTC vrijednost. Ta konvencija se sada samo dokumentuje; Java podešavanja nisu dio ovog koraka. Lozinka se čuva samo kao hash.

Model sadrži 15 tabela. Ne čuvaju se AI preporuke, RSS stavke, PDF datoteke CV-a ni CSV uvozi, jer su to izvedeni rezultati ili ulazni formati postojećih podataka.

## 2. Pregled tabela

| Tabela | Svrha |
| --- | --- |
| `account` | Zajednički pristupni nalog studenta, korisnika fakulteta ili kompanije. |
| `company` | Podaci o kompaniji i veza sa njenim jedinim pristupnim nalogom. |
| `student` | Podaci studenta koji čine opšti dio njegovog trenutnog CV-a. |
| `student_qualification` | Obrazovanje i usavršavanje studenta. |
| `student_experience` | Radno iskustvo i prethodne prakse studenta. |
| `student_skill` | Vještine studenta. |
| `student_interest` | Interesovanja studenta. |
| `technology` | Zajednički katalog tehnologija. |
| `internship` | Oglas kompanije za praksu. |
| `internship_technology` | Veza oglasa i tehnologija koje se za njega koriste ili traže. |
| `internship_application` | Prijava studenta na oglas i odluka kompanije. |
| `placement` | Konkretno obavljanje prakse nastalo prihvatanjem prijave. |
| `weekly_log` | Sedmični dnevnik rada tokom realizacije prakse. |
| `company_evaluation` | Završna procjena kompanije za realizovanu praksu. |
| `faculty_evaluation` | Završna ocjena fakulteta za realizovanu praksu. |

## 3. Tabele i ograničenja

### `account`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `account_id` | `BIGINT UNSIGNED` | da | PK, automatski generisan identifikator |
| `username` | `VARCHAR(100)` | da | UQ, nije prazan |
| `password_hash` | `VARCHAR(255)` | da | nije prazan; čuva se samo hash lozinke |
| `role` | `ENUM('STUDENT','FACULTY','COMPANY')` | da | dozvoljene su samo navedene uloge |
| `is_active` | `BOOLEAN` | da | podrazumijevano aktivan nalog |
| `created_at` | `DATETIME` | da | trenutak kreiranja naloga |

`username` je jedinstven. Ne uvodi se kolona za lozinku u izvornom obliku niti se aktivnost naloga ponavlja u tabelama `student` i `company`.

### `company`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `company_id` | `BIGINT UNSIGNED` | da | PK |
| `account_id` | `BIGINT UNSIGNED` | da | FK na `account.account_id`, UQ |
| `company_name` | `VARCHAR(200)` | da | nije prazan |

`account_id` je jedinstven jer u početnom obimu jedna kompanija ima jedan pristupni nalog. Backend mora potvrditi da povezani nalog ima ulogu `COMPANY`.

### `student`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `student_id` | `BIGINT UNSIGNED` | da | PK |
| `account_id` | `BIGINT UNSIGNED` | da | FK na `account.account_id`, UQ |
| `index_number` | `VARCHAR(30)` | da | UQ, nije prazan niti sastavljen samo od razmaka |
| `first_name` | `VARCHAR(100)` | da | nije prazan |
| `last_name` | `VARCHAR(100)` | da | nije prazan |
| `email` | `VARCHAR(254)` | da | UQ, nije prazan |
| `phone_number` | `VARCHAR(50)` | ne |  |
| `address` | `VARCHAR(300)` | ne |  |
| `date_of_birth` | `DATE` | ne | kalendarski datum |
| `photo_path` | `VARCHAR(500)` | ne | relativna referenca na lokalno sačuvanu datoteku |

`index_number` nema nametnut format ili proizvoljan regex, ali backend i baza odbijaju praznu vrijednost i vrijednost koja sadrži samo razmake. Ova tabela je opšti dio CV-a, pa se ime, kontakt i fotografija ne kopiraju u drugu tabelu CV-a. `photo_path` nije javni URL; backend ga mora ograničiti na konfigurisan lokalni prostor za datoteke i provjeriti dozvoljeni tip datoteke pri uploadu. Backend potvrđuje i da povezani nalog ima ulogu `STUDENT`.

### `student_qualification`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `student_qualification_id` | `BIGINT UNSIGNED` | da | PK |
| `student_id` | `BIGINT UNSIGNED` | da | FK na `student.student_id` |
| `qualification_type` | `ENUM('EDUCATION','TRAINING')` | da | obrazovanje ili usavršavanje |
| `institution_name` | `VARCHAR(200)` | da | nije prazan |
| `title` | `VARCHAR(200)` | da | naziv programa, smjera ili obuke |
| `start_date` | `DATE` | da | kalendarski datum |
| `end_date` | `DATE` | ne | mora biti isti ili nakon `start_date` kada postoji |
| `description` | `TEXT` | ne | dodatni opis |

Jedna tabela je dovoljna jer obrazovanje i usavršavanje dijele isti osnovni skup podataka; razlikuju se kolonom `qualification_type`.

### `student_experience`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `student_experience_id` | `BIGINT UNSIGNED` | da | PK |
| `student_id` | `BIGINT UNSIGNED` | da | FK na `student.student_id` |
| `experience_type` | `ENUM('WORK','INTERNSHIP')` | da | radno iskustvo ili prethodna praksa |
| `organization_name` | `VARCHAR(200)` | da | nije prazan |
| `position_title` | `VARCHAR(200)` | da | nije prazan |
| `start_date` | `DATE` | da | kalendarski datum |
| `end_date` | `DATE` | ne | mora biti isti ili nakon `start_date` kada postoji |
| `description` | `TEXT` | ne | opis poslova ili stečenog iskustva |

Prethodne prakse unesene u CV nisu isto što i `placement`, koji predstavlja praksu realizovanu u ovom sistemu.

### `student_skill`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `student_skill_id` | `BIGINT UNSIGNED` | da | PK |
| `student_id` | `BIGINT UNSIGNED` | da | FK na `student.student_id` |
| `skill_name` | `VARCHAR(150)` | da | nije prazno; UQ sa `student_id` |
| `proficiency_level` | `VARCHAR(50)` | ne | slobodno opisan nivo znanja |

Vještine se ne spajaju sa katalogom `technology`: CV može sadržavati i opšte vještine koje nisu tehnologije iz oglasa.

### `student_interest`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `student_interest_id` | `BIGINT UNSIGNED` | da | PK |
| `student_id` | `BIGINT UNSIGNED` | da | FK na `student.student_id` |
| `interest_name` | `VARCHAR(150)` | da | nije prazno; UQ sa `student_id` |

### `technology`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `technology_id` | `BIGINT UNSIGNED` | da | PK |
| `technology_name` | `VARCHAR(100)` | da | UQ, nije prazno |

### `internship`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `internship_id` | `BIGINT UNSIGNED` | da | PK |
| `company_id` | `BIGINT UNSIGNED` | da | FK na `company.company_id` |
| `title` | `VARCHAR(200)` | da | nije prazan |
| `description` | `TEXT` | da | nije prazan |
| `period_start_date` | `DATE` | da | kalendarski datum |
| `period_end_date` | `DATE` | da | mora biti isti ili nakon `period_start_date` |
| `application_deadline` | `DATE` | da | mora biti na ili prije `period_start_date` |
| `requirements` | `TEXT` | ne | uslovi za prijavu |
| `restrictions` | `TEXT` | ne | dodatna ograničenja |
| `status` | `ENUM('DRAFT','PUBLISHED','CLOSED')` | da | podrazumijevano `DRAFT` |
| `published_at` | `DATETIME` | ne | obavezno kada je status `PUBLISHED` ili `CLOSED` |
| `created_at` | `DATETIME` | da | trenutak kreiranja |
| `updated_at` | `DATETIME` | da | trenutak posljednje izmjene |

`DRAFT`, `PUBLISHED` i `CLOSED` su jedini statusi oglasa. Kompanija svoj oglas može prevesti samo iz `DRAFT` u `PUBLISHED`, pa iz `PUBLISHED` u `CLOSED`; `CLOSED` je konačno stanje. Neobjavljen nacrt se ne zatvara, a objavljen oglas se ne vraća u nacrt. Kompanija ga smije ručno zatvoriti prije roka. Stanje `PUBLISHED` ili `CLOSED` zahtijeva `published_at`; za `DRAFT` je `published_at` prazan.

Oglas je dostupan samo kada je `PUBLISHED`, rok prijave nije istekao i nalog njegove kompanije je aktivan. `application_deadline` kao `DATE` važi zaključno sa tim danom u vremenskoj zoni `Europe/Sarajevo`. Nakon isteka roka backend ne prima nove prijave niti preporučuje oglas, čak i ako je u bazi i dalje `PUBLISHED`. Nema schedulera ni automatskog upisivanja `CLOSED`. Zatvaranje ne briše prijave, ne zaustavlja realizacije i ne sprečava kompaniju da odluči o već podnesenim `PENDING` prijavama. Pravilo da je rok prijave najkasnije na početku prakse je poslovna provjera modela, a ne izričiti zahtjev PDF-a.

Objava i API izmjena datuma već objavljenog oglasa zahtijevaju rok prijave danas ili kasnije. Dozvoljeno je sačuvati stariji nacrt, npr. za kasniju korekciju termina. Kod izmjene istorijskog oglasa postojećem rasporedu s isteklim rokom mogu ostati isti datumi. Izmjena perioda i dalje je nedozvoljena kada za oglas postoji realizacija.

### `internship_technology`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `internship_id` | `BIGINT UNSIGNED` | da | PK dio, FK na `internship.internship_id` |
| `technology_id` | `BIGINT UNSIGNED` | da | PK dio, FK na `technology.technology_id` |

Složeni primarni ključ (`internship_id`, `technology_id`) sprečava ponavljanje iste tehnologije na istom oglasu.

### `internship_application`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `internship_application_id` | `BIGINT UNSIGNED` | da | PK |
| `internship_id` | `BIGINT UNSIGNED` | da | FK na `internship.internship_id` |
| `student_id` | `BIGINT UNSIGNED` | da | FK na `student.student_id` |
| `status` | `ENUM('PENDING','ACCEPTED','REJECTED')` | da | podrazumijevano `PENDING` |
| `applied_at` | `DATETIME` | da | trenutak podnošenja prijave |
| `decision_at` | `DATETIME` | ne | obavezno za `ACCEPTED` i `REJECTED` |

Jedinstveno ograničenje nad (`internship_id`, `student_id`) dozvoljava najviše jednu prijavu studenta na isti oglas. Za `PENDING` je `decision_at` prazan; za preostala dva statusa nije prazan.

### `placement`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `placement_id` | `BIGINT UNSIGNED` | da | PK |
| `internship_application_id` | `BIGINT UNSIGNED` | da | FK na `internship_application.internship_application_id`, UQ |
| `created_at` | `DATETIME` | da | trenutak nastanka realizacije |

Jedinstveni strani ključ znači da iz jedne prihvaćene prijave nastaje najviše jedna realizacija. Period realizacije se preuzima iz povezanog oglasa i zato se ne duplira. Ako za oglas postoji makar jedan `placement`, backend više ne dozvoljava izmjenu `period_start_date` ni `period_end_date`; ne uvodi se snimak oglasa ni dodatni datumi u `placement`.

### `weekly_log`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `weekly_log_id` | `BIGINT UNSIGNED` | da | PK |
| `placement_id` | `BIGINT UNSIGNED` | da | FK na `placement.placement_id` |
| `week_start_date` | `DATE` | da | početak sedmice |
| `activities` | `TEXT` | da | nije prazan |
| `learnings` | `TEXT` | ne | naučeno tokom sedmice |
| `obstacles` | `TEXT` | ne | prepreke tokom sedmice |
| `created_at` | `DATETIME` | da | trenutak unosa |
| `updated_at` | `DATETIME` | da | trenutak posljednje izmjene |

Jedinstveno ograničenje nad (`placement_id`, `week_start_date`) sprečava više dnevnika za istu sedmicu iste realizacije. `week_start_date` uvijek je ponedjeljak. Backend, bez triggera, prihvata sedmicu samo ako se njen interval od ponedjeljka do nedjelje preklapa s periodom povezanog oglasa; sam ponedjeljak ne mora biti u periodu prakse.

### `company_evaluation`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `company_evaluation_id` | `BIGINT UNSIGNED` | da | PK |
| `placement_id` | `BIGINT UNSIGNED` | da | FK na `placement.placement_id`, UQ |
| `grade` | `TINYINT UNSIGNED` | da | vrijednost od 1 do 5 |
| `comment` | `TEXT` | da | nije prazan |
| `created_at` | `DATETIME` | da | trenutak prvog unosa |
| `updated_at` | `DATETIME` | da | trenutak posljednje izmjene |

### `faculty_evaluation`

| Kolona | MySQL tip | Obavezno | Ograničenja |
| --- | --- | --- | --- |
| `faculty_evaluation_id` | `BIGINT UNSIGNED` | da | PK |
| `placement_id` | `BIGINT UNSIGNED` | da | FK na `placement.placement_id`, UQ |
| `grade` | `TINYINT UNSIGNED` | da | vrijednost od 5 do 10 |
| `comment` | `TEXT` | ne | opcioni komentar |
| `created_at` | `DATETIME` | da | trenutak prvog unosa |
| `updated_at` | `DATETIME` | da | trenutak posljednje izmjene |

Jedinstveni `placement_id` u obje tabele omogućava najviše jednu završnu procjenu kompanije i jednu završnu ocjenu fakulteta po realizaciji. Obje se mogu ažurirati; zato imaju `updated_at`.

## 4. Veze i kardinalnosti

```mermaid
erDiagram
    ACCOUNT ||--o| STUDENT : "is account for"
    ACCOUNT ||--o| COMPANY : "is account for"
    COMPANY ||--o{ INTERNSHIP : publishes
    STUDENT ||--o{ STUDENT_QUALIFICATION : has
    STUDENT ||--o{ STUDENT_EXPERIENCE : has
    STUDENT ||--o{ STUDENT_SKILL : has
    STUDENT ||--o{ STUDENT_INTEREST : has
    INTERNSHIP ||--o{ INTERNSHIP_TECHNOLOGY : requires
    TECHNOLOGY ||--o{ INTERNSHIP_TECHNOLOGY : classifies
    STUDENT ||--o{ INTERNSHIP_APPLICATION : submits
    INTERNSHIP ||--o{ INTERNSHIP_APPLICATION : receives
    INTERNSHIP_APPLICATION ||--o| PLACEMENT : becomes
    PLACEMENT ||--o{ WEEKLY_LOG : contains
    PLACEMENT ||--o| COMPANY_EVALUATION : receives
    PLACEMENT ||--o| FACULTY_EVALUATION : receives
```

- Jedan nalog može biti povezan sa najviše jednim studentom ili najviše jednom kompanijom; uloga naloga određuje koja veza je dozvoljena. Nalog `FACULTY` nema dodatni profil.
- Jedna kompanija objavljuje više oglasa, a svaki oglas pripada jednoj kompaniji.
- `internship` i `technology` su veza više-prema-više preko `internship_technology`.
- Jedan student može imati više prijava, uključujući prihvaćene prijave na više oglasa; model namjerno ne uvodi ograničenje na jednu praksu u sistemu.
- Jedna prijava pripada jednom studentu i jednom oglasu. Samo prihvaćena prijava smije dobiti jednu realizaciju.
- Jedan `placement` ima više sedmičnih dnevnika i najviše po jednu procjenu svakog tipa.

Korisni dodatni indeksi su `internship(company_id, status)`, `internship(status, application_deadline)` i `internship_application(student_id, status)`. Složeno jedinstveno ograničenje `weekly_log(placement_id, week_start_date)` već podržava pregled dnevnika po realizaciji, pa se ne dodaje njegov duplikat.

## 5. Poslovna pravila i ovlašćenja backenda

Ova pravila zahtijevaju backend provjeru jer nisu sva izraživa stranim ključem ili jednostavnim ograničenjem:

- Fakultet kreira i mijenja studente, kompanije i njihove naloge. Kreiranje kompanije i aktiviranje njenog naloga predstavlja odobravanje kompanije u početnom obimu.
- Student nema javnu registraciju. Može mijenjati samo vlastiti CV, podnijeti prijavu samo u svoje ime i mijenjati samo vlastite sedmične dnevnike.
- Kompanija može upravljati samo oglasima za koje je `internship.company_id` njena kompanija. Smije vidjeti samo prijave, trenutne CV-e i realizacije vezane za te oglase, te unijeti samo svoje završne procjene.
- Fakultetski korisnici mogu pregledati oglase, dnevnike i obje vrste završnih procjena. Svi nalaze se u okviru jednog fakulteta.
- Podnosilac prijave mora biti aktivan student, oglas mora biti `PUBLISHED`, rok prijave ne smije biti istekao prema `Europe/Sarajevo`, a nalog kompanije mora biti aktivan. Istek roka blokira nove prijave i AI preporuke bez promjene statusa oglasa u bazi.
- Kompanija smije pokrenuti samo prelaze oglasa `DRAFT` → `PUBLISHED` i `PUBLISHED` → `CLOSED`. Može ručno zatvoriti objavljen oglas prije isteka roka. Zatvoren oglas ne prima nove prijave, ali kompanija i dalje može odlučivati o postojećim `PENDING` prijavama.
- Odluka o prijavi je moguća samo iz `PENDING`. Prihvatanje atomarno postavlja `ACCEPTED`, `decision_at` i stvara `placement`. Naknadna promjena odluke nakon prihvatanja nije dio početnog obima.
- `placement` smije nastati samo iz prijave sa statusom `ACCEPTED`. Ove dvije tabele se ne mogu povezati tako da sama baza provjeri status, zato je provjera obavezna u backendu.
- Kada oglas ima makar jedan `placement`, backend odbija izmjenu njegovog perioda. Backend provjerava raspone datuma, statusne prelaze, ocjene 1-5 odnosno 5-10, jedinstvenost sedmice dnevnika, da je `week_start_date` ponedjeljak i da se sedmica preklapa s periodom prakse, te vlasništvo nad svim izmjenama.
- Kompanija vidi trenutni CV prijavljenog studenta. Pošto nema verzionisanja ni snimka CV-a uz prijavu, kasnija izmjena CV-a mijenja ono što kompanija vidi i za ranije podnesenu prijavu.
- AI rangiranje učitava trenutni strukturirani CV i objavljene oglase. Rezultat je prolazan, rangiran najviše do pet preporuka, bez trajnog zapisa.

## 6. Pravila brisanja i deaktivacije

Strani ključevi koriste ograničavajuće brisanje (`RESTRICT` ili ekvivalent bez kaskade). Ne koristi se kaskadno brisanje prijava, realizacija, dnevnika ni procjena.

| Zapis | Pravilo |
| --- | --- |
| `student` bez prijave | Backend u jednoj transakciji eksplicitno briše njegove CV stavke, zapis `student` i pripadajući `account`. |
| `student` sa prijavom ili realizacijom | Backend odbija fizičko brisanje, daje fakultetu objašnjenje i zasebnu mogućnost deaktivacije. Zahtjev za brisanje ne pretvara se neprimjetno u deaktivaciju. |
| `company` bez oglasa | Backend može u jednoj transakciji eksplicitno obrisati kompaniju i njen pristupni nalog. |
| `company` sa oglasom | Backend odbija fizičko brisanje. Fakultet može deaktivirati njen pristupni nalog; istorija ostaje. |
| `internship` bez prijave | Backend može obrisati samo nacrt, eksplicitno uklanjajući njegove veze u `internship_technology`. |
| `internship` sa prijavom | Backend odbija brisanje; oglas se zatvara kada više nije dostupan. |
| `technology` korištena na oglasu | Backend odbija brisanje dok postoje veze. |
| CV stavka (`student_qualification`, `student_experience`, `student_skill`, `student_interest`) | Student može obrisati samo vlastitu stavku; nema istorijske veze koja bi se izgubila. |
| `internship_application`, `placement`, `weekly_log`, završne procjene | U početnom obimu backend odbija fizičko brisanje. Ispravke se rade dozvoljenim izmjenama, a završne procjene se ažuriraju. |

## 7. Zašto su oglas, prijava i realizacija odvojeni

`internship` opisuje ponudu kompanije i može postojati bez prijava. `internship_application` čuva odnos jednog studenta i jednog oglasa, trenutak prijave i odluku. `placement` postoji tek kada je prijava prihvaćena i postaje stabilan nosilac dnevnika i završnih procjena. Ovo sprečava da zatvaranje ili izmjena oglasa izbriše istoriju rada studenta.

CV je podijeljen na opšti dio u `student` i ponovljive dijelove za kvalifikacije, iskustva, vještine i interesovanja. Tako se može uređivati i izvesti u Europass/PDF oblik bez tekstualnog sabijanja nepovezanih podataka, a zajednički podaci nisu duplirani.

## 8. Mapiranje zahtjeva iz projektnog zadatka

| Zahtjev | Dio modela |
| --- | --- |
| Jedna baza za sve aplikacije i REST backend | Sve tabele su zajednički izvor podataka backenda. |
| Studentski nalozi su u bazi, bez javne registracije | `account`, `student`; naloge kreira fakultet. |
| Europass CV sa opštim podacima, slikom, obrazovanjem, usavršavanjem, iskustvom, praksama, vještinama i interesovanjima | `student`, `student_qualification`, `student_experience`, `student_skill`, `student_interest`. Europass i PDF su izvedeni prikazi. |
| Oglasi, period, uslovi, ograničenja i tehnologije | `internship`, `technology`, `internship_technology`. |
| Prijava i prihvatanje/odbijanje kandidata | `internship_application` sa statusima `PENDING`, `ACCEPTED`, `REJECTED`. |
| Dnevnik rada na sedmičnom nivou | `placement`, `weekly_log`. |
| Pregled dnevnika, komentara i ocjenjivanje studenta | `weekly_log`, `company_evaluation`, `faculty_evaluation`. |
| AI preporuke do pet praksi | Učitavanje CV-a i objavljenih oglasa; nema tabele za prolazni rezultat. |
| RSS feed o praksama | Izvodi se iz objavljenih oglasa; nema posebne RSS tabele. |
| CSV unos studenata | Uvozi se u `account` i `student`; nema posebne tabele za uvoz. |
| Pretraga, filtriranje, straničenje ili virtualni scroll | Upiti nad postojećim tabelama i navedeni indeksi; ne zahtijevaju posebnu tabelu. |
| Bez procedura, funkcija i triggera u bazi | Pravila procesa provodi backend; baza sadrži tabele, ključeve i ograničenja. |

Pretpostavke koje PDF izričito ne zadaje, a dogovorene su za ovaj model, jesu: jedna kompanija ima jedan nalog, statusi oglasa su `DRAFT`, `PUBLISHED` i `CLOSED`, statusi prijave su `PENDING`, `ACCEPTED` i `REJECTED`, nema verzionisanja CV-a, jedna procjena kompanije ima ocjenu 1-5 uz obavezan komentar, a jedna ocjena fakulteta ima vrijednost 5-10 uz opcioni komentar. Takođe je dogovoreno da student može imati više praksi u sistemu.

## 9. Provjera kroz primjer procesa

1. Fakultetski korisnik kreira aktivan `COMPANY` nalog i povezanu kompaniju, zatim aktivan `STUDENT` nalog i povezani zapis studenta.
2. Kompanija unosi oglas kao `DRAFT`, veže ga za postojeće tehnologije, popunjava period, rok, opis, uslove i ograničenja, pa ga objavljuje kao `PUBLISHED` uz `published_at`.
3. Student unosi ili ažurira opšte podatke, fotografiju kao lokalnu putanju, kvalifikacije, iskustva, vještine i interesovanja. Zatim stvara jednu `PENDING` prijavu za taj oglas.
4. Kompanija pregleda prijavu i trenutni CV, donosi odluku `ACCEPTED`, upisuje `decision_at` i backend stvara jedini dozvoljeni `placement` za tu prijavu.
5. Student za svaku sedmicu realizacije unosi po jedan `weekly_log` sa obaveznim aktivnostima i po potrebi naučenim i preprekama.
6. Nakon realizacije kompanija unosi ili ažurira jednu ocjenu 1-5 sa komentarom, a fakultet jednu ocjenu 5-10 sa opcionim komentarom.

## 10. Neriješena pitanja i konflikti

Nema konflikta između dogovorenih odluka i projektnog zadatka. Pravilo zatvaranja je riješeno: kompanija ručno prevodi svoj oglas iz `PUBLISHED` u konačno stanje `CLOSED`; istek roka samo utiče na dostupnost, prijave i preporuke. Scheduler, automatsko zatvaranje i triggeri se ne uvode.
