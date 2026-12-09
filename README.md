# Movie Rental

A movie-rental application with a console and a JavaFX UI, written in Java 21
with Maven and no application frameworks (no Spring, Hibernate, MyBatis,
Lombok, ...). The only additional libraries are the JDBC driver, JUnit and
OpenJFX for the GUI. Both UIs can run on two interchangeable storage backends
selected by configuration:

- **SQL Server** (`storage=sql`) using plain JDBC,
- **CSV files** (`storage=csv`, or the alias `storage=text`) using `java.nio.file`.

The domain model and the services are completely independent of the storage
implementation and of the UI.

## Requirements

- JDK 21+ for both UIs (`maven.compiler.release=21`, bundled OpenJFX 23)
- Maven 3.9+ (the wrapper `mvnw` / `mvnw.cmd` is included)
- SQL Server 2019+ only if you want the SQL backend
- JavaFX UI runs on Windows out of the box (native libraries ship via the
  `win`-classified OpenJFX artifacts)

## Build and test

```sh
mvn clean test
```

The default test suite uses the CSV backend on temporary copies of
`data/csv`, so **no database is needed**. It covers the repositories, the
services and the console-independent business rules.

An optional set of SQL integration tests is skipped by default because it
needs a real, populated `MovieRental` database. To run it after applying the
schema and seed data (and `db/auth.sql` if the database already existed):

```sh
mvn test -Dsql.test=true
```

Two opt-in tests are included: a read-only smoke test of the joined queries
and a shared-connection test that proves the repositories of one unit of work
reference each other's yet-uncommitted writes (the row becomes visible to the
foreign key check of a second insert on the same connection) and that
`rollback()` removes them. The SQL tests never assert exact data, so they work
with any populated database. Credentials come from `config.properties` /
`DB_PASSWORD`, or from `-Ddb.user` and `-Ddb.password` for a one-off run.

## Run

The application reads `config.properties` from the working directory. Create it
from the example first:

```sh
copy config.example.properties config.properties
```

Build and run (PowerShell):

```powershell
mvn -q compile
mvn -q dependency:build-classpath "-Dmdep.outputFile=cp.txt"
java "-Dstdout.encoding=UTF-8" -cp "target\classes;$(Get-Content cp.txt)" cz.vsb.fei.jat.App
```

The UTF-8 flag keeps non-ASCII output readable. The application also wraps
`System.out` in a UTF-8 `PrintStream`; on legacy consoles run `chcp 65001`
first if needed. The console starts with a login/register menu; the demo
accounts are `admin/admin` (ADMIN) and `user/user` (USER, customer 1); see
[Authentication and roles](#authentication-and-roles) for the per-customer and
per-employee accounts.

## JavaFX UI

A window UI lives in `presentation.javafx`. On Windows run it through the
Maven plugin (it manages the JavaFX module path):

```sh
mvn javafx:run
```

For IntelliJ / plain `java`, run the root class `cz.vsb.fei.jat.FxApp` with a
normal classpath (it is a launcher class that calls `Application.launch`, so
no extra VM options are needed):

```powershell
mvn -q compile
mvn -q dependency:build-classpath "-Dmdep.outputFile=cp.txt"
java -cp "target\classes;$(Get-Content cp.txt)" cz.vsb.fei.jat.FxApp
```

The window starts with a sign-in page (with a "Create an account" link for
self-registration). After signing in, a sidebar shows the pages the role may
use and the signed-in account with a log-out button:

- **Dashboard** (ADMIN, start page) - tiles for revenue and rentals this
  month, active rentals, overdue items, customers and available copies; a
  bar chart of revenue in the last six months, the most rented movies, the
  list of overdue items with the customer's phone, and rented items by format
  and branch (`ReportService.dashboard`).
- **Catalog** (both roles) - movie cards with a placeholder poster, genres and
  the number of available copies; full-text search over titles and cast,
  filters by genre, format, branch and "available only". The detail panel
  lists genres, cast and every copy with its state (Available / Rented /
  Damaged / Retired) and price, and has a "Rent this movie" shortcut. ADMIN
  adds, edits and deletes movies in a dialog where genres are chips and the
  cast is a searchable checklist (no ids are typed); new genres and actors can
  be created right in the dialog. ADMIN also adds copies (format, branch) and
  edits a copy's branch and condition (Good / Damaged / Retired) by clicking
  it. A movie that still has copies cannot be deleted.
- **Customers** (ADMIN only) - searchable customer list, registration form
  (optionally followed directly by a rental), and "New rental" / "History"
  for the selected customer (double-click a row to rent).
- **Rentals** / **My rentals** - summary tiles (active rentals, items out,
  overdue items, value), search and an "overdue only" filter; overdue rentals
  and items are highlighted. Items of the selected rental can be returned and
  the rental can be cancelled (with a confirmation). When ADMIN returns an
  item, the dialog asks whether the copy came back damaged; a damaged copy is
  set to `Damaged` and leaves circulation.
- **Reports** (ADMIN) - rented items and revenue of a date range (presets:
  this month, last month, last 30 days, this year, all time) grouped by movie,
  customer, employee and branch, with an **Export CSV** button that saves the
  report through a file chooser (`ReportService.report` / `toCsv`).
- **Account** / **My profile** - account card and password change; a USER
  also edits their own name and phone.
- **New rental** dialog - ADMIN picks the customer and the employee (an
  ADMIN linked to an employee always rents as that employee); a USER
  only picks the pick-up branch, sees the copies stored there and the
  rental is processed by that branch's staff (`RentalService.rentAtBranch`).
  The dialog shows the number of copies, the total price and the due date.
- **History** dialog - all rentals of a customer, newest first, with status
  pills and a summary (rentals, items, money spent).

Form errors are shown inline in the form; successful actions show a short
toast in the corner of the window. The look comes from one stylesheet,
`src/main/resources/cz/vsb/fei/jat/presentation/javafx/app.css`, applied on
top of the default Modena theme (no extra libraries). JavaFX 23 is built for
Java 21, so the UI and the console both run on JDK 21+. On newer JDKs JavaFX
may print benign native-access warnings when started from the classpath.

## Configuration

| key | default | meaning |
| --- | --- | --- |
| `storage` | `csv` | `sql`, `csv` or `text` (alias of `csv`) |
| `db.host` | `localhost` | SQL Server host |
| `db.port` | `1433` | SQL Server port |
| `db.name` | `MovieRental` | database name |
| `db.user` | `sa` | SQL login |
| `db.password` | empty | SQL password |
| `csv.dir` | `./data/csv` | directory with the CSV tables |

Precedence: `-Dkey=value` system property > `config.properties` > default.
The password can also come from the `DB_PASSWORD` environment variable, which
wins over the file. `config.properties` is git-ignored; no real credentials are
committed.

### SQL backend

1. Create an empty database named `MovieRental`.
2. Apply the schema and the sample data (the scripts contain `GO` batches, so
   use `sqlcmd` or SSMS, not the JDBC driver):

   ```sh
   sqlcmd -S localhost -U sa -d MovieRental -i db/schema.sql
   sqlcmd -S localhost -U sa -d MovieRental -i db/seed.sql
   ```

   To reset an existing database to exactly this state in one step (drops
   all tables and data, then runs the schema and the sample data again; safe
   to run repeatedly):

   ```sh
   sqlcmd -S localhost -U sa -d MovieRental -i db/reset.sql
   ```

   To keep the data of a database from an older version, do
   **not** re-run `seed.sql` (it would duplicate rows); apply only the login
   table and demo accounts:

   ```sh
   sqlcmd -S localhost -U sa -d MovieRental -i db/auth.sql
   sqlcmd -S localhost -U sa -d MovieRental -i db/accounts.sql
   ```

   `accounts.sql` is idempotent: it adds the `AppUser.employee_id` column (with
   its foreign key and check constraint) if it is missing and creates a
   `user<customer_id>` / `user` account for every customer and an
   `admin<employee_id>` / `admin` account for every employee that has none yet.
   It can be run again after adding customers or employees.

3. Set `storage=sql` and the `db.*` values in `config.properties`.
4. Run the application.

### CSV backend

This is the default and needs no setup. Every table is one `;`-separated file
with a header row in `data/csv`; an empty value means `NULL`, values containing
`;`, quotes or line breaks are quoted (a doubled quote is an escape). New rows
receive `max(id) + 1` because CSV has no identity columns - and the id is
allocated counting rows already buffered in the current unit, so two inserts
of the same table in one unit never collide.

## Unit of work

Repositories are exposed through a unit of work
(`repository.UnitOfWorkFactory` / `repository.UnitOfWork`). A unit of work
represents one use case: every public service method opens one unit, performs
its reads and writes and ends with `commit()`. A failure makes the closing
`close()` roll back - no use case ever persists a partial state. The unit is
created with one shared connection, so writes made through one repository are
visible to the other repositories of the same unit even before the commit
(needed for inserting a freshly registered customer together with a rental
header that references it). The factory is the only type aware of the concrete
backend; it is selected once in `infrastructure.UnitOfWorkFactories`:

- **SQL:** `SqlUnitOfWorkFactory` opens a JDBC connection per unit with
  auto-commit off; `commit()`/`rollback()` map to the SQL transaction, all
  repositories share the connection.
- **CSV:** `TextUnitOfWork` stages both inserts and full-table rewrites in one
  ordered buffer and replays them onto the files on `commit()`; `rollback()`
  and `close()` discard the buffer, so nothing is written on a failed use
  case. Reads through the repositories always see committed data only, and a
  unit must not depend on its own updates being readable afterwards (the
  services never do that - each use case is one unit and finishes it).

### Identity map

Each unit creates one `infrastructure.IdentityMap` and hands it to all of its
repositories and mappers. It maps `(entity class, primary key)` to exactly one
instance, so within a use case an entity is never loaded into memory twice:
`findById` returns the cached instance without querying, inserts register the
returned object (except the rental header, which has no items yet), and parents
reached through different queries are the same object (`rental.customer()` is
the same instance as `customers().findById(...)`). The map is never static and
never shared between units; it is discarded with the unit, which keeps memory
bounded. Rental updates (`markItemReturned`, `updateStatus`, `deleteOpenItems`)
invalidate the affected rental aggregate so it is rebuilt on the next read.
The identity map does not replace the local de-duplication in `findDetail`: the
cast/genre cartesian product still repeats rows, so the collections are still
de-duplicated by id.

```
presentation.console.ConsoleApp            presentation.javafx.*
        |                                  (FxApp bootstrap, tabs, dialogs)
        |                                  /
        v                                 /
service.AuthService / CatalogService / CustomerService / RentalService
        |     (one UnitOfWork + commit() per public method)
        v
repository.*  (UnitOfWorkFactory, UnitOfWork, *Repository, Connector)
        ^                    ^
        |                    |
infrastructure.sql     infrastructure.csv
(Jdbc, mappers,        (CsvTable, CsvLoader,
 SqlUnitOfWork,         TextUnitOfWork,
 *SqlRepository)        *CsvRepository)
         \                    /
          \                  /
  infrastructure.UnitOfWorkFactories  (composition root)

config.AppConfig            domain            (entities, enums, PriceList, read models)
                            domain.exception  (application exceptions)
                            domain.report     (Dashboard, Report, CountRow, OverdueItem)
```

Dependency rules enforced by the project:

- `domain` imports only `java.*` and knows nothing about other packages.
- `repository` contains interfaces only and never imports `infrastructure`.
- `service` depends on `repository` interfaces and `domain`.
- `presentation` depends on `service` and `domain`.
- `java.sql` appears only in `infrastructure.sql`; file I/O for data only in
  `infrastructure.csv`.
- The concrete unit-of-work factory (SQL or CSV) is selected once, in
  `infrastructure.UnitOfWorkFactories`; the rest of the application sees only
  `UnitOfWorkFactory`.

## Reads with joins

Repositories do not stitch lazy collections together in the presentation. The
rental query joins `Rental`, `Customer`, `Employee`, the employee's branch, the
rental branch, and `RentalItem`/`MovieCopy`/`Movie`/copy branch. Rows are
grouped by rental id (`LinkedHashMap`) before an immutable `Rental` is built.
The movie detail query joins the cast and the genres; because that produces a
cartesian product, both lists are de-duplicated by id.

`vw_CopyAvailability` is part of the schema and can be used by other database
clients. The application computes availability itself
(`condition = 'Good' AND NOT EXISTS (open rental item)`) so the same logic is
exercised on both backends and the SQL implementation stays testable.

## Authentication and roles

Both UIs start with login/register. Accounts are stored in `AppUser` (SQL) or
`User.csv` (CSV); the password is plain text on purpose (school project, not a
real authentication system). Demo accounts:

| username | password | role | linked to |
| --- | --- | --- | --- |
| `admin` | `admin` | ADMIN | - (not linked to an employee) |
| `admin1` .. `admin4` | `admin` | ADMIN | employee 1 .. 4 |
| `user` | `user` | USER | customer 1 (Jan Novak) |
| `user1` .. `user4` | `user` | USER | customer 1 .. 4 |

There are two roles only. A USER account is linked to a customer
(`customer_id`), an ADMIN account may be linked to an employee
(`employee_id`, the one column added to the original schema; a check
constraint keeps USER rows without an employee and ADMIN rows without a
customer). A linked ADMIN represents that employee: their rentals are always
processed by them and the sidebar shows their branch. The unlinked `admin`
picks the employee in the rental dialog.

Self-registration creates a USER account and its `Customer` row in one unit of
work, so a new user immediately has a customer id to rent for. ADMIN accounts
are seeded (or created by `db/accounts.sql`), not creatable from the UI.

| action | USER | ADMIN |
| --- | --- | --- |
| browse movies, details, copies | yes | yes |
| list all customers | no | yes |
| register a customer (admin form) | no | yes |
| rent copies | own customer only (JavaFX: picks the pick-up branch) | any customer, chosen employee |
| active rentals | own only | all |
| rental history | own only | any customer |
| return item / cancel rental | own rentals only | any rental |
| add / edit / delete movie, add actor or genre | no | yes |
| add copy, change copy branch or condition | no | yes |
| return a copy as damaged | no | yes |
| dashboard, reports, CSV export | no | yes |
| edit customer details | own only | any customer |
| change own password | yes | yes |
| self-register an account | yes (pre-login) | n/a |

The checks live in the services (`service.Authorization`); the console and the
JavaFX UI only choose which controls to show. A denied call throws
`domain.exception.AccessDeniedException`.

## Features

Console menus:

Before login:

1. Log in
2. Register (creates a USER account and its customer record)
0. Exit

ADMIN menu:

1. List movies (with the number of currently available copies)
2. Movie detail (cast, genres, copies and their availability)
3. List customers
4. Register customer (validated form; optionally rents copies right away)
5. Rent copies
6. Return item
7. Cancel rental
8. Show active rentals
9. Customer rental history
L. Log out
0. Exit

USER menu:

1. List movies
2. Movie detail
3. Rent copies (for the signed-in customer; employee is still selected)
4. Return my item
5. Cancel my rental
6. Show my active rentals
7. My rental history
L. Log out
0. Exit

Business rules:

- A rental needs at least one copy, each copy must exist, be `Good` and have no
  open rental item; the same copy cannot appear twice in one rental.
- A self-service rental (`rentAtBranch`) is processed by the employee with the
  lowest id at the chosen branch, and every copy must be stored at that
  branch.
- The rental date is today, the due date is seven days later. Prices come from
  `domain.PriceList`: DVD 3.50, Blu-ray 4.50, VHS 2.00.
- Returning the last open item completes the rental; a rental with several
  items stays active until all of them are returned.
- A movie can be deleted only when it has no copies (its cast and genre links
  are removed with it). Actor names and genre names must not be blank; genre
  names are unique (case-insensitive).
- A copy that is rented out cannot be moved or have its condition changed
  until it is returned.
- Reports and the dashboard bill every item row that still exists: items of
  cancelled rentals are deleted when the rental is cancelled, so they are not
  counted. The revenue of a month is the price of the items rented in it.
- Cancelling is allowed only for an active rental. Open item rows are deleted
  and the rental is marked `Cancelled`. Returned rows, if any, are kept for
  history. Deleting the open rows is what frees the copies again, because the
  unique filtered index `UX_RentalItem_OpenCopy` only covers
  `return_date IS NULL`.

The first release of the application had no user-facing cancel action. Two
persistence primitives were therefore added to the `RentalRepository`
contract, and they are intentionally documented here:

- `updateStatus(int rentalId, RentalStatus status)` - used when the last item is
  returned and when a rental is cancelled.
- `deleteOpenItems(int rentalId)` - used by cancel.

They are persistence primitives, not separate user features.

## Seed data

The SQL seed and the CSV files contain the same data:

| table | rows |
| --- | --- |
| RentalBranch | 2 (Ostrava, Olomouc) |
| Employee | 4 |
| Customer | 4 |
| AppUser | 10 (admin, user, user1-4, admin1-4) |
| Movie | 5 |
| Actor | 10 |
| Genre | 6 |
| MovieCopy | 9 (one rented, one damaged, one retired) |
| Rental | 2 (one active, one completed) |
| RentalItem | 3 |
| MovieActor / MovieGenre | 10 each |

Movie 1 (`The Matrix`) has two actors and two genres, which makes it a useful
check for the cartesian-product de-duplication in the movie detail query.

## Tests

- `CsvCatalogRepositoryTest`, `CsvRentalRepositoryTest`,
  `CustomerRepositoryContractTest`, `UserRepositoryContractTest` - repository
  behaviour on temporary CSV copies (joins, availability, inserts, updates,
  quoting, login lookup).
- `TextRollbackTest` - staged inserts and updates stay invisible on the files
  unless the unit commits (CSV rollback semantics).
- `IdentityMapTest`, `IdentityMapCsvTest` - identity-map semantics (canonical
  instance per type and id, insert registration, invalidation) and the per-unit
  scope on the CSV backend.
- `AuthServiceTest` - login success/failure, duplicate username, atomic
  customer+user registration, the seeded per-customer/per-employee accounts and
  password change.
- `ReportServiceTest` - dashboard figures (month revenue, active rentals,
  available copies, top movies, overdue items) and the period report with
  its CSV export, with a fixed `Clock`.
- `CatalogServiceTest`, `CustomerServiceTest`, `RentalServiceTest` - business
  rules with a fixed `Clock`, including movie edit/delete, copy management,
  new actors/genres, customer edit, damaged returns, an employee-linked admin,
  the catalog read model
  (`listCatalog`), self-service rental at a branch, and role/ownership checks: a USER sees only
  their own rentals and cannot rent/return/cancel for someone else, add movies
  or list customers.
- `SqlIntegrationTest` - opt-in read-only SQL smoke test, including identity-map
  checks: shared parent instances across repositories and a cached `findById`
  issuing no query.
- `SqlSharedConnectionTest` - opt-in test proving one unit of work runs on one
  shared connection (uncommitted rows are cross-repository visible) and
  rollback discards them.

## Known limitations

- Concurrent writers are not coordinated. SQL Server protects against a race
  between two rentals of the same copy with the unique open-copy index; the
  CSV backend relies on whole-file rewrites and has no locking.
- The identity map is per unit, so two service calls load their own instances
  by design. A rental header inserted in a unit must not be re-read in that
  same unit (it is deliberately not cached and would have no items yet); rent()
  returns the assembled rental instead.
- The console is intentionally simple; every action is entered by id. The
  JavaFX UI covers the same actions with forms and dialogs; service calls run
  synchronously on the FX thread (fine at this data scale), and the UI itself
  has no automated tests.
- Authentication is deliberately minimal: passwords are stored and compared in
  plain text, there is no account deletion or admin account creation screen, and the login session lives only in memory until the
  application closes.
- The SQL scripts use `GO`, so they must be run with `sqlcmd` or SSMS.
