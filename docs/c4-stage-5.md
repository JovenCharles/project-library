# Stage 5 — C4 Architecture Diagrams

## A1. Level 1 — System Context

![C4 Level 1 — System Context](c4/level-1.png)

```plantuml
@startuml
!include <C4/C4_Context>

title C4 Level 1 — Library System Context

Person(librarian, "Librarian", "Manages books, members, loans and reservations.")

Person(operator, "CLI Operator", "Queries member information from the command line.")

System(library, "Project Library", "Manages the library collection, members, loans and reservations.")

System_Ext(jsdelivr, "jsDelivr", "Provides the styles for the browser interface.")

System_Ext(cdnjs, "cdnjs", "Provides icons for the browser interface.")

Rel(librarian, library, "Manages library operations")
Rel(operator, library, "Queries member information")
Rel(library, jsdelivr, "Loads interface styles")
Rel(library, cdnjs, "Loads interface icons")

SHOW_LEGEND()
@enduml
```

### Explanation

MemberClientApp is part of the library system because it is a client application that uses its member API. It is not a person or an independent external system.

SQLite is part of the system because it stores the application's data locally.

The browser interface uses jsDelivr for Bulma CSS and cdnjs for Font Awesome.

---

## A2. Level 2 — Container Diagram

![C4 Level 2 — Container Diagram](c4/level-2.png)

```plantuml
@startuml
!include <C4/C4_Container>

title C4 Level 2 — Library Containers

Person(librarian, "Librarian", "Manages the library.")
Person(operator, "CLI Operator", "Queries members.")

System_Ext(jsdelivr, "jsDelivr", "Bulma CSS provider.")
System_Ext(cdnjs, "cdnjs", "Font Awesome provider.")

System_Boundary(library, "Project Library") {

    Container(browser, "Browser UI", "HTML, Bulma, JavaScript", "Displays and manages library records.")

    Container(cli, "Member Client", "Java 21, gRPC", "Queries members from the command line.")

    Container_Boundary(jvm, "Shared Java JVM") {

        Container(rest, "REST Server", "Java 21, Javalin 7", "Serves static files and provides the REST API.")

        Container(grpc, "gRPC Server", "Java 21, gRPC", "Provides the member RPC operations.")
    }

    ContainerDb(database, "Library Database", "SQLite", "Stores books, members, loans and reservations.")
}

Rel(librarian, browser, "Uses", "Browser interaction")
Rel(operator, cli, "Executes", "Command line")

Rel(browser, rest, "Loads static files and calls REST endpoints", "HTTP/JSON :7070")

Rel(cli, grpc, "Calls member RPCs", "gRPC/Protobuf :50051")

Rel(rest, database, "Reads and writes through services and DAOs", "ORMLite/JDBC/SQL")

Rel(grpc, database, "Accesses members through shared services and DAOs", "ORMLite/JDBC/SQL")

Rel(browser, jsdelivr, "Downloads Bulma CSS", "HTTPS :443")
Rel(browser, cdnjs, "Downloads Font Awesome", "HTTPS :443")

SHOW_LEGEND()
@enduml
```

### Explanation

The REST and gRPC servers share one JVM and one database. This reduces duplication and allows services to be reused. However, both interfaces share resources and the same failure domain.

### Docker Compose mapping

| C4 container | Compose service or resource |
|---|---|
| Browser UI | No service; runs in the user's browser |
| REST Server | library |
| gRPC Server | library |
| Member Client | member-client |
| SQLite Database | library-data volume |

---

## A3. Level 3 — Component Diagram

![C4 Level 3 — Component Diagram](c4/level-3.png)

```plantuml
@startuml
!include <C4/C4_Component>

title C4 Level 3 — Java Application Components

Container(browser, "Browser UI", "HTML, JavaScript", "Uses the REST API.")

Container(cli, "Member Client", "Java, gRPC", "Calls the member RPCs.")

ContainerDb(database, "Library Database", "SQLite", "Stores library records.")

Container_Boundary(app, "Library Java Application") {

    Component(controllers, "REST Controllers", "Javalin handlers", "Handle HTTP requests for books, members, loans and reservations.")

    Component(grpc, "Member gRPC Adapter", "gRPC Java", "Handles member RPC requests.")

    Component(bookService, "Book Service", "Java", "Manages the book catalog, pagination and available copies.")

    Component(memberService, "Member Service", "Java", "Registers, retrieves and searches members.")

    Component(loanService, "Loan Service", "Java", "Manages loans, returns and overdue fees.")

    Component(reservationService, "Reservation Service", "Java", "Manages reservations and fulfillment.")

    Component(bookDao, "Book DAO", "ORMLite DAO", "Accesses book records.")

    Component(memberDao, "Member DAO", "ORMLite DAO", "Accesses member records.")

    Component(loanDao, "Loan DAO", "ORMLite DAO", "Accesses loan records.")

    Component(reservationDao, "Reservation DAO", "ORMLite DAO", "Accesses reservation records.")

    Component(dbAccess, "Database Access", "ORMLite, JDBC", "Manages the connection source and database initialization.")

    Component(policy, "Loan Policy", "Java", "Defines the loan period and overdue fee rules.")
}

Rel(browser, controllers, "Calls REST operations", "HTTP/JSON :7070")
Rel(cli, grpc, "Calls member operations", "gRPC/Protobuf :50051")

Rel(controllers, bookService, "Manages books", "Java calls")
Rel(controllers, memberService, "Manages members", "Java calls")
Rel(controllers, loanService, "Manages loans", "Java calls")
Rel(controllers, reservationService, "Manages reservations", "Java calls")

Rel(grpc, memberService, "Delegates member operations", "Java calls")

Rel(bookService, bookDao, "Reads and writes books", "Java calls")
Rel(memberService, memberDao, "Reads and writes members", "Java calls")

Rel(loanService, loanDao, "Reads and writes loans", "Java calls")
Rel(loanService, memberDao, "Retrieves members", "Java calls")
Rel(loanService, bookService, "Manages available copies", "Java calls")
Rel(loanService, policy, "Calculates dates and fees", "Java calls")

Rel(reservationService, reservationDao, "Reads and writes reservations", "Java calls")
Rel(reservationService, memberDao, "Retrieves members", "Java calls")
Rel(reservationService, loanDao, "Creates loans", "Java calls")
Rel(reservationService, bookService, "Retrieves and borrows books", "Java calls")
Rel(reservationService, policy, "Calculates loan due dates", "Java calls")

Rel(bookDao, dbAccess, "Uses connection source", "ORMLite")
Rel(memberDao, dbAccess, "Uses connection source", "ORMLite")
Rel(loanDao, dbAccess, "Uses connection source", "ORMLite")
Rel(reservationDao, dbAccess, "Uses connection source", "ORMLite")

Rel(dbAccess, database, "Executes database operations", "JDBC/SQL")

SHOW_LEGEND()
@enduml
```

### Explanation

ReservationService is the most coupled component in this diagram. It has one incoming relationship and five outgoing relationships, giving six relationships in total.

LoanService and ReservationService access member data directly through MemberDao. ReservationService also accesses LoanDao to create loans when fulfilling reservations.