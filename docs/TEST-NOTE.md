# Test Note and Rationale

Last updated: 24 Dec 2026 · Author: Roland Teye

## In short

The suite automates all 75 cases in the [test plan](TEST-PLAN.md). It proves the two promises the
restaurant depends on, for bookings made through v2:

- A repeated create request never makes a second reservation (`TC-RETRY-01`).
- A table already taken for a slot is refused (`TC-CONF-01`).

**One risk remains.** Version 1 of the API does not check for table conflicts, so a booking made or
moved through v1 can still double-book a table. The API's documentation lists this as a known
limitation. The risk ends when nothing uses v1 to book or move reservations.

## What is covered

| Area | What is checked |
| --- | --- |
| Creating | Valid bookings, every input limit, the `Location` header |
| Retry safety | Repeats, eight at the same moment, a key reused by mistake, a retry after cancelling |
| Table conflicts | Overlaps to the minute, back-to-back bookings, midnight, eight diners at once |
| Reading | Get, list with filters, history |
| Cancelling | The booking is kept, the table is freed, cancelling twice is safe |
| Availability | Seats, order, booked and cancelled tables, invalid searches |
| v1 `PUT` and `DELETE` | The change shows correctly in v2 |
| Errors | Status, shape and named field for 400, 404, 409 and 422 |

## What is not covered

| Not covered | Why |
| --- | --- |
| v1 double-booking | A test expecting a refusal would always fail, and one expecting success would approve the problem. It is recorded as finding F-01. |
| Keys expiring after 24 hours | This cannot be seen over HTTP in a normal run |
| Several copies of the API running at once | The API keeps its data and its lock in one process, so its guarantees hold for one copy only |
| Load, performance and security | Outside the brief |
| The other v1 endpoints, including tables | The new v2 feature is the scope |
| The booking app itself | Only the API is tested |


The availability tests expect the four tables the API starts with. They would need updating if that
starting data changed.

## Why these scenarios

I started from what costs the restaurant most, and worked down:

1. **Two parties at one table.** This has already happened, so conflicts are tested on both sides of
   every limit. A booking at 21:29 is refused and one at 21:30 is accepted.
2. **One diner booked twice.** A phone that loses signal sends its request again, so retries are tested
   one after another and at the same moment.
3. **Good bookings refused.** An API that refused everything would pass every conflict test. Back-to-back
   bookings and other tables must still be accepted.
4. **Unclear errors.** The booking app needs to know which field was wrong, so tests check the named
   field and not only the status.

## Why these assertions

- **Status codes alone are not enough.** An API could return 409 and still save the booking. The key
  tests also read the stored list.
- **Values and shape are checked separately.** Assertions check that values are right. JSON schemas check
  that every promised field is present and has the right type.
- **The schemas are saved in this repository.** The live OpenAPI document is generated from the API's
  code, so a deleted field would disappear from both and go unnoticed.
- **Message wording is not checked.** Better wording should not break the build.

## Why this design

- **Every test uses its own date.** The API keeps its data while it runs, so sharing a date would make
  tests fail because of each other.
- **Tests only use HTTP.** They see what the booking app sees, and would still work if the API were
  rewritten.
- **REST Assured runs in the pipeline, and Postman is for exploring.** Code is easier for a team to
  review, reuse and maintain than an exported collection.

## How the waitlist fits in

| Change | What happens to the suite |
| --- | --- |
| A new field in a response | Nothing fails. The schemas allow extra fields. |
| A new waitlist endpoint | Add its path, a schema and a test class. Existing tests stay as they are. |
| A new status or history type | Tests that receive it fail until it is added to the schema. This is deliberate: a new state affects the booking app, so someone should decide on it. |

Dates, idempotency keys, cleanup, error checks and reporting are shared, so waitlist tests can use them
from the start. The API's `API_REF` setting also lets the suite run against the waitlist branch before it
is merged.

## The improvement beyond the brief

**Every push to the API's own repository now runs this suite against that exact commit.**

The suite lives in a separate repository, so on its own it would only notice a change to the API at the
next daily run. That delay is how an untested change could still reach the booking app.

- **For the business:** a double-booking bug shows up before release, not at the door.
- **For the team:** nobody has to remember to run anything, and there is one suite to maintain.
- **The cost:** a broken test on this repository's `main` would also turn the API's build red, so `main`
  must be kept working.

It added one small workflow file to the API's repository. None of its source code changed. A failed run
is a warning until the check is made required in that repository's settings.
