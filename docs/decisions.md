# Decision log

Each entry records what was chosen, why, and what it costs.

## 1. Modular monolith, packaged by feature

One deployable application, with packages named after features and layers kept inside them.
A change to one feature stays in one place, and there is no network between modules.
**Cost:** boundaries rely on review, since the compiler does not enforce them.

## 2. Flyway owns the schema

Migrations are reviewable SQL and can use PostgreSQL constraints directly. Hibernate runs in
`validate` mode, so a mismatch between entities and tables stops the application at startup.
**Cost:** every entity change also needs a hand-written migration.

## 3. Tests run on real PostgreSQL

Testcontainers starts the same PostgreSQL major version used in Compose. An in-memory database
would not behave the same for arrays and constraints.
**Cost:** tests need Docker and take a few seconds longer to start.

## 4. Open-in-view is disabled

All queries must complete in the service layer, so accidental lazy loading fails visibly
instead of adding hidden queries.
**Cost:** services must fetch everything the response needs.
