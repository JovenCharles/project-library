# Project Library: The Monolith

## Introduction

Project Library is a small library management system you run in your browser. It keeps track of the books in the collection, the members who borrow them, and the loans and reservations that connect the two.

As a user you can:

- Browse the catalog of books and add new titles.
- Register members.
- Check out a book to a member and return it when they're done.
- Reserve a book and fulfill the reservation once a copy is available.
- See which loans are overdue and what late fees apply.

Everything runs in a single web app backed by a local SQLite database.

## Using the app

The browser UI is a single page with four tabs. Each tab has a small form at the top to create records, and a table below that lists what already exists.

| Tab | What you can do |
|---|---|
| **Books** | Add a book (title, author, ISBN, number of copies) and see total vs. available copies. |
| **Members** | Register a member (name, email). |
| **Loans** | Check out a book to a member by their IDs; return a loan with its **Return** button. The table shows due date, return status, and overdue fee. |
| **Reservations** | Reserve a book by member and book IDs; turn a reservation into a loan with **Fulfill**. |

The page is plain HTML + Bulma CSS + a single `app.js`. It calls the REST endpoints documented below and re-renders the tables after each action, so there is no frontend build step.

## Stack

- **Backend**: [Javalin](https://javalin.io) 7.2.3 (Jetty 12)
- **Database**: SQLite (`org.xerial:sqlite-jdbc`)
- **ORM**: [ORMLite](https://ormlite.com) 6.1
- **JSON**: [Jackson](https://github.com/FasterXML/jackson-databind)
- **gRPC**: gRPC Java
- **Frontend**: [Bulma](https://bulma.io) CSS + vanilla JavaScript
- **Build**: Gradle (`application` plugin)
- **Load testing**: ApacheBench and Apache JMeter 5.6.3

## Architecture

The application uses a layered monolithic architecture.

```text
controller ──▶ service ──▶ dao ──▶ model
```

| Layer | Package | Responsibility |
|---|---|---|
| Controller | `...controller` | HTTP routes, JSON serialization/deserialization, status codes |
| Service | `...service` | Business rules such as checkout, returns, fees and reservations |
| DAO | `...dao` | ORMLite CRUD operations |
| Model | `...model` | Domain entities mapped to SQLite tables |
| Database | `...db` | Connection source, table creation and seed data |
| gRPC | `...grpc` | gRPC server adapter and client |
| Benchmark | `...bench` | Benchmark dataset generation |

Wiring is performed manually in `App.main`: DAOs → services → controllers, after which each controller registers its routes on a shared Javalin instance.

The application also starts the gRPC server for the member module.

Static frontend files are stored in:

```text
src/main/resources/public/
```

The class diagram is stored in:

```text
docs/class-diagram.puml
```

## Project structure

```text
src/main/java/cl/ucn/disc/arqsist/library/
├── App.java
├── MemberClientApp.java
├── bench/
│   └── BenchmarkSeed.java
├── controller/
├── dao/
├── db/
│   └── Database.java
├── grpc/
├── model/
└── service/
    └── Page.java

src/main/proto/
└── member.proto

src/main/resources/public/
├── index.html
└── app.js

src/test/java/...
└── BookPaginationTest.java

docs/
├── bench/
│   ├── book-ids.csv
│   ├── library.jmx
│   ├── baseline/
│   └── after/
├── benchmark-stage-4.md
├── class-diagram.puml
├── prompts-stage-2.md
├── prompts-stage-3.md
└── prompts-stage-4.md
```

## Domain

- **Book** — `title`, `author`, `isbn`, `totalCopies`, `availableCopies`.
- **Member** — `name`, `email`.
- **Loan** — links a member to a book with `loanDate`, `dueDate`, `returnDate`, `returned`, `overdueFee`.
- **Reservation** — links a member to a book with `reservedAt`, `fulfilled`.

### Business rules

- Checkout decrements `availableCopies` and assigns a due date.
- Returning a loan increments `availableCopies`.
- Overdue returns generate a late fee.
- A reservation can later be fulfilled, turning it into a loan.
- Operations that require multiple writes are executed transactionally.
- Invalid operations are exposed using explicit REST or gRPC error responses.

## Run

Run the application with:

```bash
./gradlew run
```

Then open:

```text
http://localhost:7070
```

By default, the application uses:

```text
jdbc:sqlite:database.db
```

The database URL can also be selected using the `DB_URL` environment variable.

For example, on PowerShell:

```powershell
$env:DB_URL = 'jdbc:sqlite:database-bench.db'
./gradlew run
```

For measured performance tests, the installed distribution should be used instead of `gradlew run`.

## REST API

| Method | Path | Description |
|---|---|---|
| GET | `/books?page=1&size=20` | List books using pagination. Defaults: `page=1`, `size=20`; maximum `size=100` |
| POST | `/books` | Add a book `{title, author, isbn, totalCopies}` |
| GET | `/books/{id}` | Get one book |
| GET | `/members` | List all members |
| POST | `/members` | Register a member `{name, email}` |
| GET | `/loans` | List all loans |
| POST | `/loans` | Checkout `?memberId=&bookId=` |
| POST | `/loans/{id}/return` | Return a loan |
| GET | `/loans/overdue` | List overdue loans |
| GET | `/reservations` | List all reservations |
| POST | `/reservations` | Reserve `?memberId=&bookId=` |
| POST | `/reservations/{id}/fulfill` | Fulfill a reservation |

All REST responses are JSON.

### Book pagination

`GET /books` supports pagination.

The parameters are:

- `page`: page number, starting at `1`. Default: `1`.
- `size`: number of books per page. Default: `20`.
- Maximum page size: `100`.

Example:

```text
GET /books?page=2&size=50
```

The response has the following structure:

```json
{
  "items": [],
  "page": 2,
  "size": 50,
  "total": 10000
}
```

Books are returned in ascending `id` order.

Invalid values such as `page < 1`, `size < 1`, or `size > 100` return HTTP 400.

A page after the last available page returns an empty `items` array while preserving the real `total`.

`GET /books/{id}` remains unchanged.

## gRPC API

The member module is also exposed through a gRPC service.

The contract is located at:

```text
src/main/proto/member.proto
```

The gRPC server listens on:

```text
127.0.0.1:50051
```

The browser continues using REST. `MemberClientApp` provides an example command-line gRPC client.

| RPC | Request | Reply |
|---|---|---|
| `RegisterMember` | `RegisterMemberRequest` | `MemberMessage` |
| `ListMembers` | `ListMembersRequest` | `ListMembersReply` |
| `GetMember` | `GetMemberRequest` | `MemberMessage` |
| `SearchMembers` | `SearchMembersRequest` | `SearchMembersReply` |

A missing member is mapped to the gRPC status `NOT_FOUND`.

The gRPC server only accepts local connections and does not provide TLS or authentication.

Run the application with:

```bash
./gradlew run
```

In another terminal, the example client can be executed with:

```bash
./gradlew runClient
```


## Docker

The library application runs in Docker with Java 21.
Docker Compose manages the application, network, and persistent database storage.

### Build and start

Build the image and start the library service:

```bash
docker compose up -d --build
```

Open the web interface at http://localhost:7070.

Check the container status:

```bash
docker compose ps
```

View the application logs:

```bash
docker compose logs -f library
```

Stop and remove the containers:

```bash
docker compose down
```

### Member gRPC client

List all registered members:

```bash
docker compose run --rm member-client
```

Retrieve a specific member:

```bash
docker compose run --rm member-client 1
```

The client connects to the library service at `library:50051`.
The client returns exit code 0 on success and exit code 1 on failure.

### Database persistence

The named volume `library-data` stores the SQLite database at `/data/database.db`.

Docker Compose preserves this volume when the containers stop or are removed.

To delete the volume and reset the database, run:

```bash
docker compose down -v
```

**Warning:** This command permanently deletes the database stored in the Docker volume.

The application inserts the initial sample data when it starts with an empty database.

### Environment variables

| Variable | Local default | Docker Compose value |
|---|---|---|
| `DB_PATH` | `database.db` | `/data/database.db` |
| `GRPC_BIND_HOST` | `127.0.0.1` | `0.0.0.0` |
| `GRPC_TARGET_HOST` | `127.0.0.1` | `library` |

The application logs the effective configuration during startup.

### Docker image

The Dockerfile uses a multi-stage build.
The builder stage uses a Java 21 JDK.
The runtime stage uses a Java 21 JRE.

The runtime image contains the application distribution.
The container runs as a non-root user with UID 10001.

The measured image sizes are:

| Measurement | Size |
|---|---:|
| Uncompressed root filesystem | 352.24 MB |
| Docker content size | 141 MB |
| Docker local disk usage | 493 MB |

The uncompressed root filesystem is below 400 MB.
The reported Docker local disk usage exceeds 400 MB.

The build caches Gradle dependencies separately from the application source code.

### Security limitations

The REST API and gRPC service use unencrypted connections.
Neither service implements authentication.

Docker Compose publishes the REST API on port 7070.
The gRPC port 50051 is published only on the host loopback interface.

Use this configuration only in a trusted development environment.

### Acceptance tests

The following results were recorded during Stage 5 validation.

| Test | Observed result |
|---|---|
| Docker build | Image built successfully |
| Web interface | Library interface loaded successfully |
| REST API | `/members` returned the initial members |
| gRPC client | Returned members with exit code 0 |
| Invalid member ID | Returned an error with exit code 1 |
| Database persistence | New member survived container recreation |
| Database reset | Volume removal restored the three initial members |
| Non-root execution | Container reported UID 10001 |
| Graceful shutdown | Services stopped in approximately 0.955 seconds |
| Build cache | Dependency layer remained cached after a Java comment change using `docker build` |
| Compose services | Only the library service ran by default |
| Image size | Uncompressed root filesystem measured 352.24 MB |

### C4 architecture diagrams

The architecture diagrams are available in [docs/c4-stage-5.md](docs/c4-stage-5.md).



## Notes & examples

Add a book:

```bash
curl -X POST http://localhost:7070/books \
  -H "Content-Type: application/json" \
  -d '{"title":"Clean Architecture","author":"Robert C. Martin","isbn":"9780134494166","totalCopies":2}'
```

List the first 20 books:

```bash
curl "http://localhost:7070/books"
```

List the second page with 50 books:

```bash
curl "http://localhost:7070/books?page=2&size=50"
```

Check out book `1` to member `1`:

```bash
curl -X POST "http://localhost:7070/loans?memberId=1&bookId=1"
```

Return loan `1`:

```bash
curl -X POST http://localhost:7070/loans/1/return
```

List overdue loans:

```bash
curl http://localhost:7070/loans/overdue
```

Reserve and fulfill a reservation:

```bash
curl -X POST "http://localhost:7070/reservations?memberId=1&bookId=1"
curl -X POST http://localhost:7070/reservations/1/fulfill
```

## Performance

Stage 4 introduces a reproducible performance benchmark for the REST API.

### Benchmark dataset

The benchmark uses a dedicated SQLite database containing:

- 10,000 books
- 1,000 members
- 5,000 loans
- 1,000 reservations

Generate the benchmark dataset with:

```bash
./gradlew seedBench
```

The task creates:

```text
database-bench.db
docs/bench/book-ids.csv
```

The benchmark database is intentionally separate from the normal application database.

### Running the benchmark server

First create the application distribution and stop the Gradle daemon:

```powershell
.\gradlew.bat installDist
.\gradlew.bat --stop
```

Then configure the benchmark database:

```powershell
$env:DB_URL = 'jdbc:sqlite:database-bench.db'
```

Start the installed application:

```powershell
build\install\library\bin\library.bat
```

The REST API runs on port `7070`.

### Benchmark endpoints

The benchmark evaluates:

- `GET /books`
- `GET /books/{id}`
- `GET /members`
- `GET /loans/overdue`

### Load tools

Two tools are used:

- **ApacheBench** for the quick load ladder.
- **Apache JMeter 5.6.3** for the main load measurements.

The tested concurrency levels are:

```text
1, 10, 50, 100
```

Each concurrency level uses one warm-up followed by three measured runs.

The load tests send:

```text
Accept-Encoding: gzip
```

### JMeter

The JMeter test plan is stored at:

```text
docs/bench/library.jmx
```

The plan reads benchmark book IDs from:

```text
docs/bench/book-ids.csv
```

JMeter is executed in command-line mode using `-n`.

Example:

```powershell
C:\apache-jmeter-5.6.3\bin\jmeter.bat -n `
  -t docs/bench/library.jmx `
  -Jthreads=10 `
  -Jramp=0 `
  -Jduration=60 `
  -l docs/bench/baseline/results-c10-run1.jtl `
  -e `
  -o docs/bench/baseline/report-c10-run1
```

Raw baseline evidence is stored in:

```text
docs/bench/baseline/
```

Raw measurements after the selected performance improvement are stored in:

```text
docs/bench/after/
```

The complete performance analysis is documented in:

```text
docs/benchmark-stage-4.md
```

### Baseline observations

The ApacheBench baseline showed that `GET /books` becomes significantly more expensive as concurrency increases.

Median measurements obtained during the baseline were approximately:

| Concurrency | Requests/s | p95 latency |
|---:|---:|---:|
| 1 | 47.15 | 23 ms |
| 10 | 16.62 | 661 ms |
| 50 | 15.42 | 3567 ms |
| 100 | 15.64 | 7037 ms |

ApacheBench completed these runs without failed requests.

During JMeter testing, concurrency levels 1, 10 and 50 were executed without errors.

At 100 threads, non-zero error rates were observed during the baseline. This indicates that the application approaches a stability limit under the benchmark workload.

### JVM configuration

The benchmark application uses a fixed heap:

```text
-Xms512m -Xmx512m
```

This keeps the environment consistent between baseline and after measurements.

### Selected improvement: Pagination

Stage 4 implements pagination for `GET /books`.

The endpoint accepts:

- `page`: page number, starting at `1`. Default: `1`.
- `size`: number of books per page. Default: `20`.
- Maximum page size: `100`.

The browser UI requests:

```text
GET /books?page=1&size=100
```

It displays the first 100 books and uses the `total` field returned by the server to display the total number of books in the database.

The implementation limits the number of records read and serialized for each request.

This directly addresses the unbounded result set present in the baseline implementation.

The primary performance metric for pagination is the p95 latency of `GET /books` at concurrency 50.

The required improvement is a reduction of at least 20%.

Response size is also reported as a secondary metric.

The detailed baseline, methodology, after measurements, comparison, and threats to validity are documented in:

```text
docs/benchmark-stage-4.md
```

## Build & tests

Run the complete build with:

```bash
./gradlew build
```

Run all tests with:

```bash
./gradlew test
```

Run the pagination test with:

```bash
./gradlew test --tests BookPaginationTest
```

Generate the benchmark data with:

```bash
./gradlew seedBench
```

Create the executable distribution with:

```bash
./gradlew installDist
```

---

&copy; 2026 Diego Urrutia-Astorga, Arquitectura de Software, Universidad Católica del Norte.