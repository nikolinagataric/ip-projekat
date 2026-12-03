# Fikcionalni prezentacioni podaci

Svi novi nazivi kompanija, osobe, CV-evi, oglasi, dnevnici, procjene i pristupni podaci ovog skupa su **fikcionalni**, namijenjeni lokalnoj prezentaciji. Ne predstavljaju stvarne poslodavce, kandidate ili ponude. Email adrese su pod `example.com`; telefoni i fotografije nisu dodavani. Nazivi novih zapisa nemaju demonstracione ili tehničke oznake.

## Priprema i ponovno pokretanje

Iz korijena projekta, sa postojećom Java 17 instalacijom i pripremljenom MySQL bazom:

```powershell
$env:JAVA_HOME = 'C:\Users\nikol\AppData\Local\Programs\Java\jdk-17.0.20.1+1'
& .\backend\presentation-data\load.ps1

# Samo provjera već učitanog skupa:
& .\backend\presentation-data\load.ps1 -VerifyOnly
```

Na drugom računaru postaviti `JAVA_HOME` na tamošnju Java 17 instalaciju. Skripta koristi postojeće backend zavisnosti iz lokalnog Maven repozitorija (JDBC, BCrypt i Jackson); ako nedostaju, prvo izgraditi backend prema README-u. Ništa se ne instalira niti preuzima prilikom pripreme.

`content.json` sadrži fikcionalni sadržaj; `PresentationData.java` izričito ga učitava, izvan aplikacionog source direktorija. Nema nove migracije, tabele, promjene šeme ni automatskog punjenja pri pokretanju aplikacije. Veza baze koristi samo `DB_URL`, `DB_USERNAME` i `DB_PASSWORD` iz postojeće lokalne konfiguracije ili okruženja. Vrijednosti se ne ispisuju, a postojeći hashovi, API ključevi i sesije se ne učitavaju u ovu skriptu. Novi hashovi nastaju postojećim BCrypt encoderom.

Prvo učitavanje je jedna transakcija sa INSERT operacijama. Prije njih se provjeravaju sva očekivana korisnička imena, indeksi i email adrese; zauzeta vrijednost prekida postupak jasnom porukom. Postojeći demo nalozi i ostali zapisi nisu mijenjani.

Vlasništvo prati lokalni `backend/presentation-data/local-manifest.json`: identifikatori, roditeljske veze, uloge, identitet baze, verzija sadržaja i datum prvog učitavanja. Ne sadrži lozinke ni hashove. Manifest, njegova privremena datoteka i lock izostavljeni su kroz `.gitignore`. **Sačuvati manifest uz ovu bazu; ne brisati ga radi ponovnog učitavanja.** Paralelno pokretanje istog skupa sprečava lokalni file lock. Manifest se upisuje atomarno prije commit-a i zatim označava kao spreman; nedovršeno stanje zahtijeva provjeru svih zabilježenih veza prije nastavka.

Ponovno pokretanje samo provjerava postojeće identifikatore i veze: ne pravi nove redove, ne pomjera datume i ne vraća izmijenjene lozinke, nazive, CV ili dnevnik na početne vrijednosti. Ako nedostaje zapis, manifest pripada drugoj bazi ili je izvorni sadržaj promijenjen, prekida se bez prepisivanja. Prenos postojeće baze na drugo okruženje zahtijeva svjesno usklađivanje manifesta; njegovo odsustvo uz već zauzeta imena izaziva bezbjedan prekid.

## Učitani skup

Prvi datum je **17. 11. 2026, Europe/Sarajevo**. Periodi oglasa, rokovi, odluke, dnevnici i procjene računati su u odnosu na taj dan; vremena događaja upisana su u UTC. Biografski datumi su fiksni fikcionalni podaci.

| Sadržaj | Broj novih zapisa |
| --- | ---: |
| Nalozi | 19: 1 fakultet, 6 kompanija, 12 studenata |
| Kompanije | 6: 5 aktivnih, 1 neaktivna |
| Studenti | 12 |
| Kvalifikacije / iskustva / vještine / interesovanja | 18 / 8 / 48 / 24 |
| Oglasi / veze s tehnologijama | 24 / 67 |
| Statusi oglasa | 4 DRAFT, 12 PUBLISHED, 8 CLOSED |
| Studentske prijave | 19: 8 PENDING, 7 ACCEPTED, 4 REJECTED |
| Realizacije | 7: 3 u toku, 4 završene |
| Sedmični dnevnici | 21, uključujući 7 zapisa za djelimične sedmice |
| Procjene kompanije / fakulteta | 3 / 3 |

Na dan učitavanja studentima je dostupno **8 novih oglasa**. Preostali objavljeni oglasi imaju istekao rok ili pripadaju neaktivnoj kompaniji. Dvije završene realizacije imaju obje procjene; kod Luke nedostaje fakultetska, a kod Sare kompanijska. Una i Adnan nemaju prijave. Ostali studenti predstavljaju različite razvojne, poslovne, mrežne, analitičke i dizajnerske profile.

**Dostupni oglasi vremenom ističu.** Prvi budući rok je 1. 12. 2026, a period 8. 12. 2026–26. 1. 2027. Ponovno pokretanje ih ne produžava; nove oglase kasnije unositi kroz postojeću kompanijsku aplikaciju. Status CLOSED nije automatski mijenjan pri isteku. Neki oglasi neaktivne kompanije imaju ranije prijave; deaktivacija čuva istoriju.

## Fikcionalni pristupni podaci

Ove lozinke služe samo lokalnoj prezentaciji, a ne stvarnom sistemu. Tabela opisuje početne vrijednosti; kasnije korisničke izmjene se ne poništavaju.

| Uloga / profil | Korisničko ime | Početna lozinka |
| --- | --- | --- |
| Fakultet | `milena.radovic` | `Fakultet!2026` |
| Tokora softver | `tokora` | `Praksa!2026` |
| Svod poslovni sistemi | `svod` | `Praksa!2026` |
| Nitok mreže | `nitok` | `Praksa!2026` |
| Jezgro podataka | `jezgro` | `Praksa!2026` |
| Korak digitalni proizvodi | `korak` | `Praksa!2026` |
| Obris studio — neaktivan nalog | `obris` | `Praksa!2026` |
| Hana Kovačević | `hana.kovacevic` | `Student!2026` |
| Luka Vuković | `luka.vukovic` | `Student!2026` |
| Ena Babić | `ena.babic` | `Student!2026` |
| Amar Jurić | `amar.juric` | `Student!2026` |
| Sara Đukić | `sara.djukic` | `Student!2026` |
| Nikola Pavlović | `nikola.pavlovic` | `Student!2026` |
| Iva Marković | `iva.markovic` | `Student!2026` |
| Tarik Savić | `tarik.savic` | `Student!2026` |
| Mila Petrović | `mila.petrovic` | `Student!2026` |
| David Božić | `david.bozic` | `Student!2026` |
| Una Mitrović | `una.mitrovic` | `Student!2026` |
| Adnan Marić | `adnan.maric` | `Student!2026` |

Postojeći `student`, `kompanija` i `fakultet` i njihove lozinke ostaju netaknuti.

## Kratak tok demonstracije

1. Na `http://localhost:5173/` prijaviti Hanu. Otvoriti oglase i detalj „Razvoj servisa za raspored laboratorija“, zatim „Moj CV“. „Moje prijave“ podrazumijevano prikazuje njene dvije prihvaćene, jednu poslanu i jednu odbijenu prijavu. U „Dnevniku“ otvoriti završeni katalog nastavnih materijala za tri zapisa i obje procjene; druga realizacija je u toku.
2. Prijaviti Luku za završeni servisni pregled sa procjenom kompanije i još praznom fakultetskom ocjenom. Sara ima suprotan slučaj; Ena završenu analitičku praksu sa obje procjene. Una pokazuje studentski profil bez prijava.
3. Na `http://localhost:8081/company-web/` prijaviti `tokora`: četiri oglasa, kandidati različitih statusa, Hanin CV i dvije realizacije. U „Dnevnicima“ otvoriti završenu realizaciju i postojeću procjenu. `svod` nudi drugo poslovno okruženje i Lukinu završenu praksu.
4. Na `http://localhost:8081/faculty-web/` prijaviti `milena.radovic`: pregledati kompanije i neaktivni Obris, studente, nacrte/zatvorene oglase te dnevnike i procjene. Fakultetska lista oglasa ima i drugu stranicu; nema tekstualne pretrage.

## Lokalna dopuna za prikaz straničenja

U lokalnu bazu 27. 11. 2026. kroz redovni API dodato je 16 oglasa Tokore, od kojih je 12 objavljeno, i sedam novih prijava Hane na te oglase. Ranije prijave i odluke ostale su iste. API i browser potvrdili su prelazak na drugu stranicu na studentskim ekranima **Oglasi** i **Moje prijave**, kompanijskom ekranu **Moji oglasi** i fakultetskom ekranu **Oglasi za praksu**. Liste su u trenutku provjere imale redom 21, 11, 21 i 48 zapisa. Ova dopuna je u lokalnoj bazi. Skripta za osnovni prezentacioni skup i pripadajući manifest koriste isti početni skup.
