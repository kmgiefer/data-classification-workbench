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

## 5. The database enforces review state

A CHECK constraint ties `review_status` to `final_classification`: accepted means equal to the
recommendation, modified means different from it, and pending or rejected means none. A bug in
the service, or a manual SQL update, cannot leave a contradictory record.
**Cost:** the rule exists in SQL as well as Java, and allowed enum values are listed in both.
Tests insert every enum constant to catch any drift.

## 6. Samples and reasons are PostgreSQL arrays

They are only ever read together with their column, so separate tables would add joins for
nothing.
**Cost:** this ties the schema to PostgreSQL and makes searching inside samples awkward.

## 7. A malformed row rejects the whole file

Skipping bad rows would make counts and types quietly wrong. Instead, the upload fails and
reports up to 10 problems with line numbers. Blank lines are the one exception and are ignored.
**Cost:** one bad row blocks an otherwise good file until someone fixes it.

## 8. A column's type must fit every value

Types are found by elimination over all rows, not a sample, so a stated type is always true of
the data. Values that only look numeric stay text: ZIP code `02134` and phone `+15551234567`.
Slashed dates are read as US month/day/year.
**Cost:** a single typo turns a numeric column into text, and day-first dates are not recognized.
