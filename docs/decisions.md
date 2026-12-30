# Decision log

Each entry records what was chosen, why, and what it costs.

## 1. Modular monolith, packaged by feature

One deployable application, with packages named after features and layers kept inside them.
A change to one feature stays in one place, and there is no network between modules.
**Cost:** the compiler does not enforce the boundaries, so a test has to (see 26).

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

## 9. Classification uses fixed rules, not a model

Each rule looks at a column's name or the format of its values. The same input always gives the
same answer, and every recommendation lists its reasons, so a person can judge it.
**Cost:** it only knows the phrases and formats we list, which are English and mostly US-based.
A name can also mislead: `email_sent_at` is recommended as contact information.

## 10. Agreeing evidence raises the score

The strongest name rule *n* and value rule *v* combine as `1 − (1 − n)(1 − v)`, so two signals
beat either one alone. Below 0.50 the answer is General. When scores tie, the more sensitive
classification wins.
**Cost:** the score measures rule strength and is not a probability. Rule strengths (0.60, 0.75,
0.90) are judgments, not measurements.

## 11. The engine does not depend on CSV ingestion

It takes a name, a yes/no flag and some values, and does not know about files or inferred types.
It can be tested without either, and could classify columns from another source later.
**Cost:** the dataset module has to translate between the two.

## 12. Upload is synchronous, and parsing stays outside the transaction

A 10 MB file is profiled in under two seconds, so the response can simply carry the result. A
job queue would add states and polling for no benefit. Only the final save is a transaction, so
parsing does not hold a database connection and a failed upload stores nothing.
**Cost:** much larger files would need a different design.

## 13. Raw data is kept off disk and out of logs

Uploads stay in memory and are discarded after profiling. PostgreSQL error details are turned
off in both the application and the Compose database, because they quote the rejected row, sample
values included.
**Cost:** each upload uses up to 10 MB of memory, and constraint failures are harder to debug.

## 14. No data-fetching or state library in the frontend

There are three screens, and they share almost no server data. One `useAsync` hook covers loading,
errors, retries and out-of-date responses, and it is short enough to read in full.
**Cost:** nothing is cached, so returning to a page loads it again. With more screens, a library
such as TanStack Query would be worth adding.

## 15. Classification strength is shown in words

The interface shows "Strong", "Likely" or "Weak match" with the reasons, not the number. A figure
such as 0.90 looks like a probability, and it is not one.
**Cost:** the cut-offs must stay in step with the rule strengths in the backend.

## 16. Reviewing is one repeatable action

Accept, reject and change all go through `PUT /api/columns/{id}/review`. Sending the same decision
twice leaves the column in the same state, and a new decision replaces the old one, so a mistake
takes one click to fix. Rejecting leaves a column unclassified, which is different from calling it
General. Choosing the recommended classification counts as accepting it.
**Cost:** there is no history of earlier decisions, and when two people review the same column,
the last one wins.

## 17. The page waits for the server before showing a decision

The table changes only after the save succeeds, so it never shows a decision that was not stored.
**Cost:** a slow connection shows "Saving…" for longer than an optimistic update would.

## 18. Saving tags replaces the whole set

`PUT /api/columns/{id}/tags` takes the complete list of tags a column should have. One request
covers adding, removing and clearing, and repeating it changes nothing, so there is no need for
separate add and remove endpoints.
**Cost:** two people editing the same column's tags at once can overwrite each other.

## 19. The database decides whether a tag name is taken

The service saves the tag and turns a unique-index violation into a 409 response. Checking first
would still let two simultaneous requests both succeed. Names are unique ignoring case, so "GDPR"
and "gdpr" cannot both exist.
**Cost:** the service has to know the name of the index.

## 20. Catalog filters live in the address

Search text, filters and the page number are kept in the URL, so a view survives a refresh, the
Back button works, and a filtered catalog can be shared as a link.
**Cost:** the search box needs extra care to stay in step with the address while someone types.

## 21. Search uses plain pattern matching

Search is a case-insensitive "contains" match on dataset names, descriptions and column names.
Classification and tag filters may match different columns of the same dataset.
**Cost:** a "contains" match cannot use an ordinary index, so it reads every row. That is fine for
thousands of datasets; beyond that, PostgreSQL trigram indexes would be the next step.

## 22. nginx serves the app and forwards API requests

The browser sees one address: nginx serves the React build and passes `/api` to the backend. That
avoids cross-origin (CORS) setup, and the backend and its health endpoint are not published.
**Cost:** the upload limit now exists in two places. nginx allows slightly more than the backend, so
the backend normally explains the problem, and a smoke test covers both.

## 23. Image builds skip the tests

CI runs the tests in their own job, where they can start a PostgreSQL container. A Docker build
cannot easily do that. A separate CI job builds the images, starts the whole stack and tests it
through nginx.
**Cost:** building an image locally does not prove that the tests pass.

## 24. Buttons are never natively disabled

A native `disabled` button loses keyboard focus, which sent keyboard and screen-reader users back to
the top of the page after most saves. Buttons use `aria-disabled` and ignore clicks instead.
**Cost:** this works only through the shared `Button` component, so plain buttons need care.

## 25. Outages are reported within five seconds

The default timeouts are 30 seconds for a database connection and 60 for nginx reaching the backend.
Both are now 5, because an error that can be retried is better than a page that seems frozen.
**Cost:** a short but severe overload could produce errors that a longer wait would have avoided.

## 26. A small test guards the module boundaries

`ArchitectureTest` reads the import lines and fails if, for example, the rule engine starts using
Spring. A library such as ArchUnit does this more thoroughly, but the rules here fit in one file.
**Cost:** it sees imports only, not a class written out by its full name.

## 27. The app refuses requests from other websites

There is no login, so being able to reach the app is enough to use it. It listens on this computer
only, but a website open in the same browser could still send it an upload, or read its data by
pointing a domain name at it (DNS rebinding). One filter in the backend refuses unknown host names,
and changes that the browser marks as coming from another site.
**Cost:** running it under another name means changing `workbench.allowed-hosts`. This protects a
local demo. It does not replace a login.

## 28. One browser test covers the main workflow

Component and API tests each check one side, so neither would notice if the two stopped fitting
together. One Playwright test follows a person's path in Chrome: upload, correct a recommendation,
tag, reload, search and delete. It finds everything by visible label or role.
**Cost:** it needs the whole app running, and a reworded button breaks it.
