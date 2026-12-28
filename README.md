# Data Classification Workbench

A simplified data catalog that ingests CSV files, discovers their schema, and recommends a
classification for each column, for a person to review and tag.

> In development. The backend can profile, classify and store CSV files; the web interface is next.

**Stack:** Java 21, Spring Boot, PostgreSQL, React, TypeScript, Docker

## Run the backend

Requires Java 21 and Docker.

```sh
docker compose up -d --wait db
cd backend
./mvnw spring-boot:run
```

Check it at <http://localhost:8080/actuator/health>.

Upload a sample file (all sample data is synthetic) and list what is stored:

```sh
curl -F file=@../samples/customers.csv localhost:8080/api/datasets
curl localhost:8080/api/datasets
```

`samples/malformed.csv` shows how a bad file is reported.

## Test

```sh
cd backend
./mvnw verify
```

Tests start their own PostgreSQL container, so Docker must be running.

See the [decision log](docs/decisions.md) for the reasoning behind the main choices.
