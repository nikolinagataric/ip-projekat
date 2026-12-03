# Dijagram baze studentskih praksi

ER dijagram prikazuje svih **15 tabela** iz migracije `backend/src/main/resources/db/migration/V1__create_schema.sql`, u skladu sa [modelom podataka](model-podataka.md). Migracija V2 popunjava katalog tehnologija.

**Oznake:** PK — primarni ključ; FK — strani ključ; UK — pojedinačno jedinstven ključ. `||` znači tačno jedan, `o|` nula ili jedan, a `o{` nula ili više zapisa. Sve kolone su obavezne osim onih označenih sa `NULL`. Svi `bigint` identifikatori i `tinyint` ocjene su `UNSIGNED`.

```mermaid
erDiagram
    direction TB

    account {
        bigint account_id PK
        varchar(100) username UK
        varchar(255) password_hash
        enum role "STUDENT / FACULTY / COMPANY"
        boolean is_active
        datetime created_at
    }
    company {
        bigint company_id PK
        bigint account_id FK,UK
        varchar(200) company_name
    }
    student {
        bigint student_id PK
        bigint account_id FK,UK
        varchar(30) index_number UK
        varchar(100) first_name
        varchar(100) last_name
        varchar(254) email UK
        varchar(50) phone_number "NULL"
        varchar(300) address "NULL"
        date date_of_birth "NULL"
        varchar(500) photo_path "NULL"
    }
    student_qualification {
        bigint student_qualification_id PK
        bigint student_id FK
        enum qualification_type "EDUCATION / TRAINING"
        varchar(200) institution_name
        varchar(200) title
        date start_date
        date end_date "NULL"
        text description "NULL"
    }
    student_experience {
        bigint student_experience_id PK
        bigint student_id FK
        enum experience_type "WORK / INTERNSHIP"
        varchar(200) organization_name
        varchar(200) position_title
        date start_date
        date end_date "NULL"
        text description "NULL"
    }
    student_skill {
        bigint student_skill_id PK
        bigint student_id FK
        varchar(150) skill_name
        varchar(50) proficiency_level "NULL"
    }
    student_interest {
        bigint student_interest_id PK
        bigint student_id FK
        varchar(150) interest_name
    }
    technology {
        bigint technology_id PK
        varchar(100) technology_name UK
    }
    internship {
        bigint internship_id PK
        bigint company_id FK
        varchar(200) title
        text description
        date period_start_date
        date period_end_date
        date application_deadline
        text requirements "NULL"
        text restrictions "NULL"
        enum status "DRAFT / PUBLISHED / CLOSED"
        datetime published_at "NULL samo za DRAFT"
        datetime created_at
        datetime updated_at
    }
    internship_technology {
        bigint internship_id PK,FK
        bigint technology_id PK,FK
    }
    internship_application {
        bigint internship_application_id PK
        bigint internship_id FK
        bigint student_id FK
        enum status "PENDING / ACCEPTED / REJECTED"
        datetime applied_at
        datetime decision_at "NULL samo za PENDING"
    }
    placement {
        bigint placement_id PK
        bigint internship_application_id FK,UK
        datetime created_at
    }
    weekly_log {
        bigint weekly_log_id PK
        bigint placement_id FK
        date week_start_date
        text activities
        text learnings "NULL"
        text obstacles "NULL"
        datetime created_at
        datetime updated_at
    }
    company_evaluation {
        bigint company_evaluation_id PK
        bigint placement_id FK,UK
        tinyint grade "1 do 5"
        text comment
        datetime created_at
        datetime updated_at
    }
    faculty_evaluation {
        bigint faculty_evaluation_id PK
        bigint placement_id FK,UK
        tinyint grade "5 do 10"
        text comment "NULL"
        datetime created_at
        datetime updated_at
    }

    account ||..o| student : "nalog studenta"
    account ||..o| company : "nalog kompanije"
    student ||..o{ student_qualification : "kvalifikacije"
    student ||..o{ student_experience : "iskustva"
    student ||..o{ student_skill : "vjestine"
    student ||..o{ student_interest : "interesovanja"
    company ||..o{ internship : "objavljuje"
    internship ||--o{ internship_technology : "koristi"
    technology ||--o{ internship_technology : "zastupljena u"
    student ||..o{ internship_application : "podnosi"
    internship ||..o{ internship_application : "prima"
    internship_application ||..o| placement : "prihvatanje"
    placement ||..o{ weekly_log : "sedmicni zapisi"
    placement ||..o| company_evaluation : "procjena kompanije"
    placement ||..o| faculty_evaluation : "ocjena fakulteta"
```

Puna linija označava vezu kod koje je FK dio primarnog ključa povezničke tabele; isprekidana linija ostale FK veze.

## Složeni ključevi i važne napomene

| Tabela | Složeno ograničenje |
| --- | --- |
| `internship_technology` | PK (`internship_id`, `technology_id`) |
| `internship_application` | UNIQUE (`internship_id`, `student_id`) — jedna prijava studenta po oglasu |
| `weekly_log` | UNIQUE (`placement_id`, `week_start_date`) — jedan zapis po sedmici realizacije |
| `student_skill` | UNIQUE (`student_id`, `skill_name`) |
| `student_interest` | UNIQUE (`student_id`, `interest_name`) |

- Fakultet nema zasebnu tabelu: njegovi korisnici su `account` zapisi sa ulogom `FACULTY`. Uloga određuje da li nalog ima profil studenta ili kompanije; to provjerava backend.
- `placement` predstavlja realizaciju prihvaćene prijave. Svaka realizacija ima tačno jednu prijavu, a prijava najviše jednu realizaciju. Backend atomarno prihvata prijavu i kreira realizaciju.
- Veza oglasa i tehnologija je više-prema-više preko `internship_technology`. Vještine iz CV-a nisu povezane sa katalogom tehnologija.
- Period realizacije preuzima se iz oglasa. CV čine `student` i njegove četiri tabele stavki; prethodna praksa u CV-u nije `placement`.
- Fotografija se čuva kao datoteka, a `photo_path` je njena interna referenca. PDF i RSS se generišu, CSV služi za uvoz, a AI preporuke se ne čuvaju u posebnim tabelama.
- Svi strani ključevi imaju `ON DELETE RESTRICT ON UPDATE RESTRICT`; nema kaskadnog brisanja.

Detaljna poslovna pravila i ostala CHECK ograničenja navedena su u [modelu podataka](model-podataka.md) i izvornoj migraciji.
