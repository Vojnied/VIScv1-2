# Movie Rental

A movie-rental application with a console and a JavaFX UI, written in Java 21
with Maven and no application frameworks (no Spring, Hibernate, MyBatis,
Lombok, ...). The only additional libraries are the JDBC driver, JUnit and
OpenJFX for the GUI. Both UIs can run on two interchangeable storage backends
selected by configuration:

- **SQL Server** (`storage=sql`) using plain JDBC,
- **CSV files** (`storage=csv`) using `java.nio.file`.

The domain model and the services are completely independent of the storage
implementation and of the UI.

## Requirements

- JDK 21+ for the console UI (`maven.compiler.release=21`); the JavaFX UI
  additionally needs JDK 24+ at runtime (bundled OpenJFX 26.0.2)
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

An optional, read-only SQL integration test is skipped by default. To run it
after applying the schema and seed data:

```sh
mvn test -Dsql.test=true
```

Credentials come from `config.properties` / `DB_PASSWORD`, or from `-Ddb.user`
and `-Ddb.password` for a one-off run. The SQL test checks the shape of the
joined reads, so it works with any populated `MovieRental` database.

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
first if needed.

## JavaFX UI

A window UI with the same features lives in `presentation.javafx`. On Windows
run it through the Maven plugin (it manages the JavaFX module path):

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

The window has three tabs: **Movies** (list, detail with cast/genres/copies,
add-movie form), **Customers** (list, register form with an optional immediate
rent), and **Rentals** (active rentals, rent dialog, return, cancel, customer
history). The title bar shows the active storage backend. JavaFX 26.0.2 needs
JDK 24+ at runtime; the console UI keeps working on JDK 21. On JDK 24+/25
JavaFX may print benign native-access warnings when started from the
classpath.

## Configuration

| key | default | meaning |
| --- | --- | --- |
| `storage` | `csv` | `sql` or `csv` |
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

3. Set `storage=sql` and the `db.*` values in `config.properties`.
4. Run the application.

### CSV backend

This is the default and needs no setup. Every table is one `;`-separated file
with a header row in `data/csv`; an empty value means `NULL`, values containing
`;`, quotes or line breaks are quoted (a doubled quote is an escape). New rows
receive `max(id) + 1` because CSV has no identity columns.

## Architecture

```
presentation.console.ConsoleApp            presentation.javafx.*
        |                                  (FxApp bootstrap, tabs, dialogs)
        |                                  /
        v                                 /
service.CatalogService / CustomerService / RentalService
        |
        v
repository.*  (RepositoryFactory, *Repository, TransactionManager)
        ^                    ^
        |                    |
infrastructure.sql     infrastructure.csv
(Jdbc, mappers,        (CsvTable, CsvLoader,
 *SqlRepository)        *CsvRepository)
        \                    /
         \                  /
          App + infrastructure.RepositoryFactories  (composition root)

config.AppConfig            domain.*  (records, enums, PriceList, exceptions)
```

Dependency rules enforced by the project:

- `domain` imports only `java.*` and knows nothing about other packages.
- `repository` contains interfaces only and never imports `infrastructure`.
- `service` depends on `repository` interfaces and `domain`.
- `presentation` depends on `service` and `domain`.
- `java.sql` appears only in `infrastructure.sql`; file I/O for data only in
  `infrastructure.csv`.
- The concrete factory (SQL or CSV) is selected once, in
  `infrastructure.RepositoryFactories`; the rest of the application sees only
  `RepositoryFactory`.

### Reads with joins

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

## Features

Console menu:

1. List movies (with the number of currently available copies)
2. Movie detail (cast, genres, copies and their availability)
3. List customers
4. Register customer (validated form; optionally rents copies right away)
5. Rent copies
6. Return item
7. Cancel rental
8. Show active rentals
9. Customer rental history
0. Exit

Business rules:

- A rental needs at least one copy, each copy must exist, be `Good` and have no
  open rental item; the same copy cannot appear twice in one rental.
- The rental date is today, the due date is seven days later. Prices come from
  `domain.PriceList`: DVD 3.50, Blu-ray 4.50, VHS 2.00.
- Returning the last open item completes the rental; a rental with several
  items stays active until all of them are returned.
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
  `CustomerRepositoryContractTest` - repository behaviour on temporary CSV
  copies (joins, availability, inserts, updates, quoting).
- `CatalogServiceTest`, `CustomerServiceTest`, `RentalServiceTest` - business
  rules with a fixed `Clock`, including return completion, cancel semantics,
  duplicate/damaged/unavailable copy rejection.
- `SqlIntegrationTest` - opt-in read-only SQL smoke test.

## Known limitations

- The CSV backend has no real transactions; `NoOpTransactionManager` executes
  work directly. Concurrent writers are not coordinated. SQL Server gets real
  transactions, and the unique open-copy index protects against a race between
  two rentals of the same copy.
- The console is intentionally simple; every action is entered by id. The
  JavaFX UI covers the same actions with forms and dialogs; service calls run
  synchronously on the FX thread (fine at this data scale), and the UI itself
  has no automated tests.
- The SQL scripts use `GO`, so they must be run with `sqlcmd` or SSMS.
