# Data Classification Workbench

A simplified data catalog: upload a CSV, infer its schema, recommend a classification per
column by rule, then review and tag columns. Modular monolith: Spring Boot, PostgreSQL, React.

## Commands

- Run everything in Docker: `docker compose up --build --wait` (port 3000), then check it with
  `scripts/smoke-test.sh`
- Browser test, with the Docker stack running: `cd frontend && npm run test:browser` (needs Chrome;
  `BASE_URL` changes the address)
- Start the database: `docker compose up -d --wait db` (host port 5433)
- Run the backend: `cd backend && ./mvnw spring-boot:run` (port 8080)
- Test the backend: `cd backend && ./mvnw verify` (needs Docker running)
- One test class: `./mvnw test -Dtest=ApplicationHealthTest`
- Run the frontend: `cd frontend && npm install && npm run dev` (port 5173, proxies `/api` to 8080)
- Check the frontend: `npm run lint`, `npm test`, `npm run build` (the build also checks types)

## Backend structure

Packages under `com.kmgiefer.workbench` are organized by feature:

- `ingestion`: CSV parsing, column profiling, type inference
- `classification`: the rule engine
- `dataset`: catalog, upload orchestration, column review
- `tag`: tag management
- `common`: error handling and shared API types

`ingestion` and `classification` are plain Java. They must not import Spring, JPA, web types,
or other feature packages. `dataset` may use `ingestion`, `classification` and `tag`; nothing
depends on `dataset`.

## Frontend structure

Under `frontend/src`:

- `app`: routes and page frame
- `api`: fetch client, typed endpoints, and types that mirror the backend DTOs
- `features`: one folder per screen or workflow (`catalog`, `upload`, `dataset-detail`,
  `tags`)
- `components`, `hooks`: shared pieces; they must not import from `features`

Load data with `useAsync` and save it with `useSave`. Show failures with `ErrorBanner`. Style with CSS Modules and the
custom properties in `styles/global.css`, which support light and dark. Never use color alone to
convey meaning. Every action must leave keyboard focus somewhere useful.

## Conventions

- Controllers only translate HTTP. Services hold logic and transactions. Never return an
  entity from a controller; use record DTOs.
- Errors are RFC 9457 Problem Details with a stable `code` property.
- Flyway owns the schema. Add a new migration; never edit one that is merged to `main`.
- Enforce invariants in the database as well as in Java.
- Use constructor injection. No Lombok.
- Never log or persist raw CSV rows. Up to 5 sample values per column are stored; do not log them.
- Sample data in the repo must be synthetic.
- There is no login: keep the app reachable from this computer only, and keep `LocalRequestFilter` in
  front of every endpoint.
- Pin GitHub Actions to a commit, with the version in a comment.

## Testing

- Write type inference and classification rules test-first, using parameterized tests.
- Test persistence and APIs against PostgreSQL through `TestcontainersConfiguration`, not H2.
- Find elements by role and label in `frontend/e2e`. Keep it to the main workflow; test details in
  component or API tests.
- Every behavior change ships with a test in the same branch.

## Workflow

- One milestone per branch and pull request; stop for review before starting the next.
- Small Conventional Commits. `main` stays green.
- Ask before adding a dependency or widening scope.
- Record significant decisions in `docs/decisions.md`.
