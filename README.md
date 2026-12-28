# Data Classification Workbench

A simplified data catalog that ingests CSV files, discovers their schema, and recommends a
classification for each column, for a person to review and tag.

> In development. You can upload CSV files, review the classification recommended for each column, and tag columns. Search and filters come next.

**Stack:** Java 21, Spring Boot, PostgreSQL, React, TypeScript, Docker

## Run it

Requires Java 21, Node 26 and Docker. Start the database and the backend:

```sh
docker compose up -d --wait db
cd backend
./mvnw spring-boot:run
```

In a second terminal, start the frontend:

```sh
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173> and upload `samples/customers.csv`.

All sample data is synthetic. `samples/malformed.csv` shows how a bad file is reported.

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

See the [decision log](docs/decisions.md) for the reasoning behind the main choices.
