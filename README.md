# Selassie's Table: Reservation API Tests
![API tests](https://github.com/roland-teye/test-a-working-api-selassies-table/actions/workflows/api-tests.yml/badge.svg)

Automated tests for the Selassie's Table reservation API, written with REST Assured and JUnit.

The suite checks that the API keeps the promises the restaurant relies on, above all:

- a repeated booking request never creates a duplicate reservation
- a table that is already taken for a slot is refused

The tests call the API over HTTP, the same way the booking app does.

## Endpoints in scope

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/v2/reservations` | Reserve a table |
| GET | `/api/v2/reservations` | List reservations |
| GET | `/api/v2/reservations/{id}` | Get one reservation |
| POST | `/api/v2/reservations/{id}/cancellation` | Cancel a reservation |
| GET | `/api/v2/reservations/{id}/history` | See every change to a reservation |
| GET | `/api/v2/availability` | Find free tables |
| PUT | `/api/reservations/{id}` (v1) | Change a reservation, checked through v2 |
| DELETE | `/api/reservations/{id}` (v1) | Delete a reservation, checked through v2 |

v2 has no PUT or DELETE. Both versions share one reservation book, so these tests check that a v1
change shows correctly in v2.

## Documents

- [Test plan](docs/TEST-PLAN.md): every test case and its expected result
- [Test note and rationale](docs/TEST-NOTE.md): what is and is not covered, and why
- [Sample Allure report](docs/sample-allure-report.html): download it and open it in a browser

## Requirements

- JDK 21
- Maven 3.9 or later
- The reservation API running on `http://localhost:8080`

## Running the tests

1. Start the API from its own repository:

   ```bash
   mvn spring-boot:run
   ```

2. In a second terminal, run the tests from this repository:

   ```bash
   mvn clean test
   ```

The build fails if any test fails.

To test an API at another address, set `API_BASE_URL`:

```bash
API_BASE_URL=http://host:port mvn clean test
```

## Running the Postman collection

With the API running and Node.js installed:

```bash
npx newman@6.2.3 run postman/selassies-table.postman_collection.json
```

To test another address, add `--env-var "baseUrl=http://host:port"`.

## Viewing the report

With Node.js 22.18 or later installed, run this after the tests, even if some failed:

```bash
npx allure@3.34.1 generate target/allure-results
```

Then open `target/allure-report/index.html`.

## Running everything in Docker

With only Docker installed, this builds the API from its repository, starts it and runs the tests:

```bash
docker compose -f docker/docker-compose.yml up --build --exit-code-from tests
```

To test another branch, tag or commit of the API, put `API_REF=branch-name` in front.

## When the suite runs

- On every push to this repository
- On every push to the [API's repository](https://github.com/roland-teye/selassies-table), against that exact commit
- Once a day, against the API's `main` branch
- By hand, from the Actions tab, against any branch, tag or commit of the API

Each run publishes `allure-report.html` under **Artifacts**.

## Tools

| Tool | Used for |
| --- | --- |
| REST Assured | Sending requests and checking responses |
| JUnit | Finding and running the tests |
| Maven | Managing dependencies and running the build |
| Postman and Newman | Exploring the API and quick checks from the command line |
| Allure | Readable test report |
| Docker | Running the API and the tests together on any machine |
| GitHub Actions | Running the suite on every push and publishing the report |

Package versions are pinned in `pom.xml`.
