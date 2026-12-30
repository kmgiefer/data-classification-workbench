# Data Classification Workbench

[![CI](https://github.com/kmgiefer/data-classification-workbench/actions/workflows/ci.yml/badge.svg)](https://github.com/kmgiefer/data-classification-workbench/actions/workflows/ci.yml)

A small data catalog. Upload a CSV file, and it works out each column's type, recommends a
classification such as Personal or Financial, and explains why. A person then accepts, rejects or
changes each recommendation, and can tag the column.

<!-- Recording goes here: edit this file on GitHub and drag the video in. -->

![A dataset page listing columns with sample values, recommended classifications, reasons and review buttons](docs/images/dataset.png)

**Stack:** Java 21, Spring Boot 4, PostgreSQL 17, React 19, TypeScript, Docker Compose

## Run it

Requires only Docker (on Linux, Engine 28 or later):

```sh
docker compose up --build --wait
```

Open <http://localhost:3000>. The first build takes a few minutes.

`docker compose down` stops the app and keeps your data. Ports can be changed in `.env`; see
`.env.example`. There is no login, so the app accepts connections from this computer only.

## Try it

All sample files are synthetic.

1. **Upload `samples/transactions.csv`.** The column named `reference` is flagged as Financial, because
   its values are payment card numbers. The name alone gives no hint.
2. **Find the mistake.** `order_state` is recommended as Geographic, because its name contains
   "state". Rules get things wrong, so change it to General.
3. **Upload `samples/customers.csv`,** then search the catalog for `zip_code`. ZIP codes are kept as
   text, so a leading zero is never lost.
4. **Upload `samples/malformed.csv`.** It is refused, with the number of each bad line, and nothing is
   stored.

![The catalog, with a search box, classification and tag filters, and two datasets](docs/images/catalog.png)

## How it works

One Spring Boot application, one PostgreSQL database and one React app, with nginx in front.
[docs/architecture.md](docs/architecture.md) covers the structure, data model, API and limits.

The [decision log](docs/decisions.md) records what each choice costs as well as why it was made. A
good place to start:

- [The database enforces review state](docs/decisions.md#5-the-database-enforces-review-state), so a
  bug cannot store a contradictory decision.
- [A malformed row rejects the whole file](docs/decisions.md#7-a-malformed-row-rejects-the-whole-file),
  because skipping rows would make the catalog quietly wrong.
- [Classification uses fixed rules, not a model](docs/decisions.md#9-classification-uses-fixed-rules-not-a-model),
  so every recommendation can be explained.
- [Upload is synchronous](docs/decisions.md#12-upload-is-synchronous-and-parsing-stays-outside-the-transaction),
  and parsing never holds a database connection.
- [Raw data is kept off disk and out of logs](docs/decisions.md#13-raw-data-is-kept-off-disk-and-out-of-logs).

## Limits

This is a demonstration, not a product. It leaves out:

- **Login and permissions.** Do not put it on a public address. [SECURITY.md](SECURITY.md) explains
  what is protected.
- **Masking.** Up to 5 sample values per column are stored and shown as they are, so do not upload
  real personal data.
- **History.** A new review decision replaces the old one.
- **Large files.** The limit is 10 MB and 200 columns.
- **Other languages and regions.** The rules know English names and mostly US formats.

With more time, I would add login and an audit history first, since a real catalog needs to know who
decided what.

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
dataset in the catalog. A browser test follows the main workflow, and needs Chrome:

```sh
cd frontend
npm run test:browser
```

CI runs all of these on every pull request.

## How it was built

I built this with [Claude Code](https://claude.com/claude-code), working from a plan I approved
first. It was built in small steps, each with its own tests, and I reviewed each one before merging
it. The [commit history](https://github.com/kmgiefer/data-classification-workbench/commits/main)
shows those steps from the first scaffold on. The first twelve were pull requests in a private
repository, and later ones are
[in this one](https://github.com/kmgiefer/data-classification-workbench/pulls?q=is%3Apr+is%3Amerged).

[CLAUDE.md](CLAUDE.md) holds the project rules the assistant followed, and
[CONTRIBUTING.md](CONTRIBUTING.md) explains how to report a problem.

## License

[MIT](LICENSE)
