# City Library Management System

A working library management system built with a Java stack: **Java 17, Spring Boot 3, Spring Data JPA,
Thymeleaf and an embedded H2 database**. It ships with a seeded catalogue of **669 real titles** -
general books, academic textbooks, manga and manhwa - and lets you run the everyday library desk work:
search the shelf, register members, issue a copy, take it back, and track overdue fines.

## Live demo

<https://library-management-system-km0l.onrender.com> - this build, running on Render's free plan.

It sleeps after 15 minutes with no visitors, so the first visit after a quiet spell takes about a minute
to wake, and the free instance has no persistent disk, so the library data reseeds on every restart.

## Quick start

You need Java 17 or newer. Nothing else - the Maven wrapper is included.

```bash
./mvnw spring-boot:run
```

Then open <http://localhost:8080>.

The first run creates `./data/librarydb`, builds the schema and seeds the catalogue and six demo members.
Stop the app with `Ctrl+C`.

If you already have Maven installed, `mvn spring-boot:run` works the same way.

Other ways to run it:

```bash
./mvnw clean package            # build target/library-management-system-1.0.0.jar
java -jar target/library-management-system-1.0.0.jar
./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=9090   # different port
```

With Docker (the image is a two-stage build: Maven compiles, a JRE image runs the jar):

```bash
docker build -t library-management-system .
docker run -p 8080:8080 library-management-system
```

## Screens

| Dashboard | Catalogue |
| --- | --- |
| ![Dashboard](docs/screenshots/01-dashboard.png) | ![Catalogue](docs/screenshots/02-catalogue-manga.png) |

| Book detail and issue | On loan |
| --- | --- |
| ![Book detail](docs/screenshots/03-book-detail.png) | ![On loan](docs/screenshots/04-loans.png) |

| Overdue and fines | Borrowing history |
| --- | --- |
| ![Overdue](docs/screenshots/05-overdue.png) | ![History](docs/screenshots/06-history.png) |

## What it does

- **Catalogue** - 669 titles with title, author, category, shelf kind, catalogue code and copy counts.
  Search across title, author and code, filter by shelf (book / academic / manga / manhwa) and by category,
  paginated 20 to a page.
- **Add a title** - new titles get the next free catalogue code on their shelf; duplicate title + author
  pairs are refused.
- **Members** - register borrowers and see each member's current loans and full borrowing history.
- **Issue** - pick a member on a book page and issue a copy; the due date is 14 days out and availability
  drops immediately. A member cannot hold two copies of the same title, and nothing is issued when every
  copy is out.
- **Return** - close a loan from the loans list, the overdue list or the member page; availability goes back
  up and any fine is recorded on the loan.
- **Overdue and fines** - a dedicated overdue view with days late and the fine accrued so far, at
  **Rs 5 per day** past the due date.
- **History** - every loan ever recorded, filterable by member, with issue date, due date, return date,
  fine and status.

## Seed catalogue

669 distinct titles, loaded from `src/main/resources/data/catalogue.tsv` on first run:

| Shelf | Titles | Examples |
| --- | --- | --- |
| Book | 372 | *The God of Small Things*, *Dune*, *Harry Potter and the Philosopher's Stone*, *Sapiens*, *Clean Code* |
| Academic | 107 | *Fundamentals of Physics* (Halliday, Resnick & Walker), *Physical Chemistry* (Atkins), *Introduction to Algorithms* (Cormen et al.), *Campbell Biology* |
| Manga | 160 | *One Piece* (Eiichiro Oda), *Berserk* (Kentaro Miura), *Monster* (Naoki Urasawa), *Frieren: Beyond Journey's End* |
| Manhwa | 30 | *Solo Leveling* (Chugong & DUBU), *Tower of God* (SIU), *Omniscient Reader's Viewpoint*, *The Remarried Empress* |

Every entry is a real title with its actual author or creator team. Categories cover literary and popular
fiction, classics, fantasy, science fiction, mystery, thriller, history, biography, business, self-help, and
the academic subjects physics, chemistry, mathematics, biology, computer science and engineering, plus manga
demographics (shonen, seinen, shojo, josei, kodomo) and manhwa genres.

Catalogue codes (`BK-0001`, `AC-0107`, `MG-0160`, `MH-0030`) are internal shelf identifiers assigned by this
app - they are **not** ISBNs. Copies per title are set deterministically between 2 and 5 when seeding.

The file is plain text, one title per line, `title|author|category|kind`, so the catalogue is easy to extend:

```
Dune|Frank Herbert|Science Fiction|BOOK
One Piece|Eiichiro Oda|Shonen|MANGA
```

Edit the file, delete the `data/` folder and restart to reseed.

## Library rules

| Rule | Default | Where to change it |
| --- | --- | --- |
| Loan period | 14 days | `library.loan.days` in `application.properties` |
| Fine | Rs 5 per day late | `library.fine.per-day` in `application.properties` |
| Copies per title | 2-5 on seed, editable in the data file | `catalogue.tsv` |
| Copies per member per title | 1 at a time | `LibraryService.issue` |

## Pages

| Route | Page |
| --- | --- |
| `/` | Dashboard: title, copy, member and overdue counts, collection mix, loans due soonest |
| `/books` | Catalogue with search, shelf and category filters (`?q=`, `?kind=`, `?category=`, `?page=`) |
| `/books/{id}` | Book detail with copy availability and an issue form |
| `/books/new` | Add a title |
| `/members` | Member list |
| `/members/{id}` | Member detail with borrowing history |
| `/members/new` | Register a member |
| `/loans` | Copies currently out, with overdue badges and a return button |
| `/overdue` | Overdue copies with days late and fine so far |
| `/history` | All loans, filterable by member |
| `/h2-console` | H2 database console (JDBC URL `jdbc:h2:file:./data/librarydb`, user `sa`, empty password) |

## Project layout

```
library-management-system/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/                  Maven wrapper
├── docs/screenshots/                      screenshots used above
└── src/main/
    ├── java/com/vishal/library/
    │   ├── LibraryApplication.java         Spring Boot entry point
    │   ├── model/                          Book, BookKind, Member, Loan
    │   ├── repo/                           Spring Data JPA repositories
    │   ├── service/LibraryService.java     catalogue, member, issue/return and fine logic
    │   ├── seed/DataSeeder.java            loads catalogue.tsv and demo members on first run
    │   └── web/                            MVC controllers for dashboard, books, members, loans
    └── resources/
        ├── application.properties
        ├── data/catalogue.tsv              the 669-title seed catalogue
        ├── static/style.css
        └── templates/                      Thymeleaf pages
```

## Data and configuration

The database is a local H2 file at `./data/librarydb`, created automatically on first run and ignored by
git. Delete the `data/` folder to start from a clean seed. `target/` and `data/` are in `.gitignore`.

Useful properties in `src/main/resources/application.properties`:

```properties
server.port=${PORT:8080}
spring.datasource.url=jdbc:h2:file:./data/librarydb;DB_CLOSE_ON_EXIT=FALSE
library.loan.days=14
library.fine.per-day=5
```

The port comes from the `PORT` environment variable when it is set (hosting platforms set it), and falls
back to 8080 locally.

## Deploy

The repo ships a `Dockerfile`, so any container host can run it without extra setup. On a free
[Render](https://render.com) web service:

1. New -> Web Service -> **Public Git repository**, paste `https://github.com/shravan069/library-management-system`.
2. Render detects the `Dockerfile`; pick the **Free** instance type and create the service.

Two things to know about the free instance, both by design of a free plan rather than the app:

- It spins down after 15 minutes idle, so the first visit after a quiet spell takes about a minute.
- The filesystem is ephemeral, so the H2 database is rebuilt and reseeded on every restart or deploy.
  That is fine for a demo; a real deployment would point `spring.datasource.url` at a managed database.

The container sets `SPRING_H2_CONSOLE_ENABLED=false` so the unauthenticated H2 console is not exposed on a
public URL, and caps the JVM at `-Xmx256m` to fit a 512 MB instance.

## Verified behaviour

These flows were exercised against a running instance of the built jar:

- search `dune` returns the three Frank Herbert titles; shelf filter `MANGA` returns 160 of 669
- adding a title returns it with the next shelf code (`AC-0108`) and 3 available copies
- issuing a copy takes availability from 3 to 2 and sets a due date 14 days out
- returning it puts availability back to 3 and marks the loan returned in history
- a loan backdated six days shows up on `/overdue` as 6 days late with a Rs 30 fine, and the dashboard
  overdue counter goes to 1
- returning that overdue copy records the Rs 30 fine on the loan
- adding a title that already exists is refused with an "already in the catalogue" message
