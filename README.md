# Data Classification Workbench

A simplified data catalog that ingests CSV files, discovers their schema, and recommends a
classification for each column, for a person to review and tag.

> In development. All main features work. Accessibility checks and fuller documentation come next.

**Stack:** Java 21, Spring Boot, PostgreSQL, React, TypeScript, Docker

## Run it

Requires only Docker:

```sh
docker compose up --build --wait
```

Open <http://localhost:3000> and upload `samples/customers.csv`. The first build takes a few minutes.

All sample data is synthetic. `samples/malformed.csv` shows how a bad file is reported.

`docker compose down` stops the app and keeps your data. Ports can be changed in `.env`; see
`.env.example`. There is no login, so the app accepts connections from this computer only.

## Develop

Requires Java 21, Node 26 and Docker. Start the database and the backend:

```sh
docker compose up -d --wait db
cd backend
./mvnw spring-boot:run
```

In a second terminal, start the frontend, which reloads as you edit:

```sh
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>.

## Test

```sh
cd backend
./mvnw verify
```

Backend tests start their own PostgreSQL container, so Docker must be running.

```sh
cd frontend
npm run lint
npm test
npm run build
```

With the app running in Docker, `scripts/smoke-test.sh` checks it from the outside. It leaves one
dataset in the catalog.

See the [decision log](docs/decisions.md) for the reasoning behind the main choices.
