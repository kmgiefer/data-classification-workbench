# Architecture

A modular monolith: one Spring Boot application, one PostgreSQL database and one React app. The
[decision log](decisions.md) explains the choices behind it.

## Overview

```mermaid
flowchart TD
    browser[Browser] --> nginx[nginx: serves the React app]
    nginx -->|/api| dataset

    subgraph backend[Spring Boot]
        dataset[dataset: catalog, upload, review]
        tag[tag: tag management]
        ingestion[ingestion: CSV parsing, type inference]
        classification[classification: rule engine]
        dataset --> ingestion
        dataset --> classification
        dataset --> tag
    end

    nginx -->|/api| tag
    dataset --> db[(PostgreSQL)]
    tag --> db
```

| Module | Does | May use |
|---|---|---|
| `ingestion` | Parses CSV files, profiles columns, infers types | Commons CSV only |
| `classification` | Recommends a classification from a column's name and values | Plain Java only |
| `tag` | Creates, renames and deletes tags | `common` |
| `dataset` | Catalog, upload, review and tag assignment | All of the above |
| `common` | Error responses and shared API types | No other module |

`ingestion` and `classification` do not use Spring or the database, so their many edge cases are
tested quickly without either. `ArchitectureTest` fails the build if a module imports something it
should not.

## What happens on upload

```mermaid
sequenceDiagram
    participant B as Browser
    participant U as DatasetUploadService
    participant C as CsvProfiler
    participant E as ClassificationEngine
    participant D as PostgreSQL
    B->>U: POST /api/datasets
    U->>C: Parse every row
    alt Any row is malformed
        C-->>B: 422 with line numbers
    else File is valid
        C-->>U: Types, counts, samples
        U->>E: Name and up to 1,000 values per column
        E-->>U: Classification, score, reasons
        U->>D: Save in one transaction
        U-->>B: 201 with the full dataset
    end
```

The file stays in memory and is discarded afterwards. Only the last step uses a database
transaction, so slow parsing does not hold a connection and a failed upload stores nothing.

## How a classification is chosen

1. **Name rules** split a column name into words and look for known phrases. The longest phrase wins,
   so `company_name` is not mistaken for a person's name.
2. **Value rules** recognize formats such as email addresses, phone numbers and card numbers. At
   least 80% of the checked values must match.
3. **The two are combined** as `1 − (1 − name)(1 − value)`, so agreeing evidence raises the score.
4. **The highest score wins.** Below 0.50, the answer is General.

| Column | Evidence | Result |
|---|---|---|
| `email` | Name (0.90) and values (0.90) | Contact, 0.99 |
| `reference` | Values look like card numbers (0.90) | Financial, 0.90 |
| `order_state` | Name contains "state" (0.60) | Geographic, 0.60, which is wrong |
| `email_verified` | Contains only yes and no | General |

The score measures the strength of a rule. It is not a probability, so the interface shows "Strong",
"Likely" or "Weak match" with the reasons.

## Data model

```mermaid
erDiagram
    dataset ||--|{ dataset_column : has
    dataset_column ||--o{ column_tag : has
    tag ||--o{ column_tag : "used in"
    dataset {
        bigint id PK
        varchar name
        varchar original_filename
        integer row_count
    }
    dataset_column {
        bigint id PK
        bigint dataset_id FK
        varchar name
        varchar inferred_type
        text[] sample_values
        varchar recommended_classification
        varchar review_status
        varchar final_classification
    }
    column_tag {
        bigint column_id PK,FK
        bigint tag_id PK,FK
    }
    tag {
        bigint id PK
        varchar name
        varchar color
    }
```

This shows the main fields. The
[migration](../backend/src/main/resources/db/migration) has the full schema.

The recommendation and the decision are stored side by side, so a changed classification never hides
what was recommended. A CHECK constraint keeps them consistent:

| Review status | Final classification | Treated as |
|---|---|---|
| `PENDING` | None | The recommendation |
| `ACCEPTED` | Same as the recommendation | The recommendation |
| `MODIFIED` | Different from the recommendation | The final classification |
| `REJECTED` | None | Unclassified |

## API

| Request | Purpose |
|---|---|
| `POST /api/datasets` | Upload a CSV file |
| `GET /api/datasets?q=&classification=&tagId=&page=&size=` | Search the catalog |
| `GET /api/datasets/{id}` | Show a dataset with its columns |
| `PATCH /api/datasets/{id}` | Change the name or description |
| `DELETE /api/datasets/{id}` | Delete a dataset |
| `PUT /api/columns/{id}/review` | Accept, reject or change a recommendation |
| `PUT /api/columns/{id}/tags` | Replace a column's tags |
| `GET`, `POST /api/tags` | List or create tags |
| `PUT`, `DELETE /api/tags/{id}` | Change or delete a tag |

Errors use the standard Problem Details format (RFC 9457) with a stable `code`, which programs can
rely on, and a `detail` message, which people can read.

## Frontend

- `api` holds the only code that calls the backend. It turns every failure into one `ApiError`.
- `features` has one folder per screen or workflow. `components` and `hooks` hold what they share.
- Filters and page numbers live in the address, so a view can be refreshed or shared.
- After every action, keyboard focus stays somewhere useful.

## Tests

| Level | Covers |
|---|---|
| Unit | Type inference, CSV edge cases, every kind of rule, ties and thresholds |
| Integration | The API and database constraints, on a real PostgreSQL |
| Component | Upload, review, tagging, search, focus and error handling in the React app |
| Smoke | The packaged app, through nginx |
| Browser | The main workflow in Chrome, from upload to delete |

There is only one browser test, because these are the slowest to run and the hardest to keep
reliable. Details are covered at the other levels.

## If it had to grow

| Need | Change |
|---|---|
| Several users | Login first, then an audit table of decisions |
| Larger files | Store uploads and process them in background jobs |
| Many more datasets | PostgreSQL trigram indexes for search |
| Rules that users can edit | Move the rules from code into the database |
