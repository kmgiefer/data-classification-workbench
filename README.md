# Data Classification Workbench

A simplified data catalog that ingests CSV files, discovers their schema, and recommends a
classification for each column, for a person to review and tag.

> In development. The backend foundation is in place; features arrive milestone by milestone.

**Stack:** Java 21, Spring Boot, PostgreSQL, React, TypeScript, Docker

## Run the backend

Requires Java 21 and Docker.

```sh
docker compose up -d --wait db
cd backend
./mvnw spring-boot:run
```

Check it at <http://localhost:8080/actuator/health>.

## Test

```sh
cd backend
./mvnw verify
```

Tests start their own PostgreSQL container, so Docker must be running.

See the [decision log](docs/decisions.md) for the reasoning behind the main choices.
