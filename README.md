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

```text id="3zlhhs"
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

```text id="y5m2lx"
src/main/resources/public/
```

The class diagram is stored in:

```text id="yi12b5"
docs/class-diagram.puml
```

## Project structure

```text id="2b9zn9"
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

src/main/proto/
└── member.proto

src/main/resources/public/
├── index.html
└── app.js

src/test/java/...
docs/
├── bench/
│   ├── book-ids.csv
│   ├── library.jmx
│   └── baseline/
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

```text id="wukqc8"
http://localhost:7070
```

By default, the application uses:

```text id="nz5rnx"
jdbc:sqlite:database.db
```

The database URL can also be selected using the `DB_URL` environment variable.

For example, on PowerShell:

```powershell id="gzmek6"
$env:DB_URL = 'jdbc:sqlite:database-bench.db'
./gradlew run
```

For measured performance tests, the installed distribution should be used instead of `gradlew run`.

## REST API

| Method | Path | Description |
|---|---|---|
| GET | `/books` | List all books |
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

## gRPC API

The member module is also exposed through a gRPC service.

The contract is located at:

```text id="do1xmx"
src/main/proto/member.proto
```

The gRPC server listens on:

```text id="g1k5dw"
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

## Notes & examples

Add a book:

```bash
curl -X POST http://localhost:7070/books \
  -H "Content-Type: application/json" \
  -d '{"title":"Clean Architecture","author":"Robert C. Martin","isbn":"9780134494166","totalCopies":2}'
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

```text id="syp6n3"
database-bench.db
docs/bench/book-ids.csv
```

The benchmark database is intentionally separate from the normal application database.

### Running the benchmark server

First create the application distribution and stop the Gradle daemon:

```powershell id="qbfkr4"
.\gradlew.bat installDist
.\gradlew.bat --stop
```

Then configure the benchmark database:

```powershell id="btl92s"
$env:DB_URL = 'jdbc:sqlite:database-bench.db'
```

Start the installed application:

```powershell id="36qoqi"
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

```text id="crdcjs"
1, 10, 50, 100
```

Each concurrency level uses a warm-up followed by three measured runs.

The load tests send:

```text id="fay85q"
Accept-Encoding: gzip
```

### JMeter

The JMeter test plan is stored at:

```text id="9yraqr"
docs/bench/library.jmx
```

The plan reads benchmark book IDs from:

```text id="hjwqsx"
docs/bench/book-ids.csv
```

JMeter is executed in command-line mode using `-n`.

Example:

```powershell id="u3r3cn"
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

```text id="882d5e"
docs/bench/baseline/
```

The complete performance analysis is documented in:

```text id="qni5ak"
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

During JMeter testing, concurrency levels 1, 10 and 50 were executed without errors. At 100 threads, non-zero error rates were observed, indicating that the application begins to reach a stability limit under this benchmark workload.

### JVM configuration

The application benchmark configuration uses a fixed heap:

```text id="xlp9zq"
-Xms512m -Xmx512m
```

This configuration is intended to keep the environment consistent between benchmark executions.

### Selected improvement

The baseline indicates that `GET /books` is expensive because the complete collection of 10,000 books is returned and serialized for every request.

Pagination was identified as the proposed improvement technique because limiting the result set should reduce response size and p95 latency.

The detailed baseline, methodology, limitations and comparison are documented in `docs/benchmark-stage-4.md`.

## Build & tests

Run the complete build with:

```bash
./gradlew build
```

Run the tests with:

```bash
./gradlew test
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