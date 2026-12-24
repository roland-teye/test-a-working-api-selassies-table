# Test Plan: Selassie's Table Reservation API (v2)

Version 1.0 · Last updated: 22 Dec 2026 · Owner: Roland Teye

## 1. Introduction

Selassie's Table takes bookings through a REST API used by its booking app. Version 2 of the API adds
retry-safe reservations, table-conflict detection, cancellation, history and an availability search.

The last untested change let two parties arrive for the same table. This plan describes the tests that
stop that happening again, and gives enough detail for another tester to run them.

- API source: https://github.com/roland-teye/selassies-table
- API contract: `http://localhost:8080/v3/api-docs` (or `/swagger-ui.html`) while the API is running

## 2. The two guarantees that matter most

| Guarantee | Proved by | Automated test |
| --- | --- | --- |
| A repeated create request never makes a second reservation | **TC-RETRY-01** | `RetrySafetyTest.repeatedCreateReturnsTheOriginalReservation` |
| A table already taken for a slot is refused | **TC-CONF-01** | `TableConflictTest.refusesATableAlreadyTakenForTheSlot` |

TC-RETRY-05 and TC-CONF-08 repeat these checks with requests sent at the same moment.

## 3. Scope and objectives

**In scope**

- All six v2 endpoints (section 5)
- v1 `PUT` and `DELETE` on `/api/reservations/{id}`, checked through v2. v2 has no `PUT` or `DELETE`,
  but both versions share one reservation book, so a v1 change must show correctly in v2.

**Out of scope**

- All other v1 endpoints, including `/api/tables`
- The booking app's screens
- Load, performance and security testing
- Expiry of idempotency keys after 24 hours: it cannot be observed over HTTP in a normal run

**Objectives:** prove the two guarantees, cover every in-scope endpoint with positive, negative
and, where a limit applies, edge cases, and check responses against the contract, not only their status codes.
 
## 4. Test approach
 
- **Black-box:** tests only use HTTP. The API's code is never imported or changed.
- **Three types of case:** positive (valid input, the happy path), negative (invalid input that must be
  refused) and edge (a value at a limit, or an unusual condition). The expected result shows whether
  an edge case must be accepted or refused.
- **Boundary values:** each limit is tested on both sides, such as a booking that starts at
  21:30 (accepted) and at 21:29 (refused) when the table is taken until 21:30.
- **Independent tests:** the API keeps its data while it runs, so each automated test books on its own
  future date, creates what it needs, and cancels it afterwards. Order never matters.
- **What is checked:** status code, relevant headers, and the body's fields, types and values.
- **What is not checked:** exact wording of general messages, and unknown extra fields. A new waitlist
  field must not fail an unrelated test.
 
## 5. Endpoints
 
| Method | Path | Success | Errors | Test cases |
| --- | --- | --- | --- | --- |
| POST | `/api/v2/reservations` | 201 | 400, 409, 422 | TC-CREATE, TC-INPUT, TC-RULE, TC-RETRY, TC-CONF |
| GET | `/api/v2/reservations` | 200 | 400 | TC-LIST |
| GET | `/api/v2/reservations/{id}` | 200 | 400, 404 | TC-GET |
| POST | `/api/v2/reservations/{id}/cancellation` | 200 | 404 | TC-CANCEL |
| GET | `/api/v2/reservations/{id}/history` | 200 | 404 | TC-HIST |
| GET | `/api/v2/availability` | 200 | 400, 422 | TC-AVAIL |
| PUT | `/api/reservations/{id}` (v1) | 200 | 400, 404 | TC-PUT |
| DELETE | `/api/reservations/{id}` (v1) | 204 | 404 | TC-DEL |
 
## 6. Test data
 
**Tables** the API starts with:
 
| Table id | Seats |
| --- | --- |
| 1 | 2 |
| 2 | 4 |
| 3 | 4 |
| 4 | 6 |
 
**Standard request.** Unless a case says otherwise, it sends `Content-Type: application/json`, a new
UUID in `Idempotency-Key`, and this body.
 
```json
{
  "tableId": 3,
  "date": "2030-12-24",
  "time": "19:30",
  "partySize": 3,
  "guestName": "Yaa Boateng",
  "phone": "0209988776"
}
```
 
**Dates.** The cases below use 2030-12-24. When running by hand, restart the API before each case so
that earlier bookings do not get in the way. The automated tests share one running API, so each test
uses its own future date in place of 2030-12-24. The expected results are otherwise the same.
 
**Rules behind the expected results:** a seating lasts 120 minutes. Bookings start between 12:00 and
23:30. Party size is 1 to 20, and no more than the table seats. A guest name is at most 100 characters.
 
**Error body.** Every documented error has `timestamp`, `status`, `error`, `message` and `fields`. Only a 409 also has
`details`. In the tables below, "names `x`" means that `fields` contains an entry for `x`.
 
## 7. Test cases
 
### Create a reservation: `POST /api/v2/reservations`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-CREATE-01 | Reserve a free table | Positive | Slot is free | Standard request | **201**; `Location` ends `/api/v2/reservations/{id}`; no `Idempotent-Replayed` header; body matches the request; `status` CONFIRMED; `endsAt` is 2030-12-24 21:30 |
| TC-CREATE-02 | Follow the `Location` header | Positive | TC-CREATE-01 steps done | GET the `Location` value | **200**; same reservation |
| TC-CREATE-03 | Party fills the table exactly | Edge | Slot is free | `partySize` 4 | **201** |
| TC-CREATE-04 | First seating time | Edge | Slot is free | `time` 12:00 | **201** |
| TC-CREATE-05 | Last seating time | Edge | Slot is free | `time` 23:30 | **201**; `endsAt` is 2030-12-25 01:30 |
| TC-CREATE-06 | Longest allowed name | Edge | Slot is free | `guestName` of 100 characters | **201** |
| TC-CREATE-07 | International phone format | Positive | Slot is free | `phone` +233209988776 | **201** |
 
### Invalid input: `POST /api/v2/reservations`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-INPUT-01 | Empty body object | Negative | None | `{}` | **400**; names all six fields |
| TC-INPUT-02 | Party size below the minimum | Edge | None | `partySize` 0 | **400**; names `partySize` |
| TC-INPUT-03 | Party size above the maximum | Edge | None | `partySize` 21 | **400**; names `partySize` |
| TC-INPUT-04 | Blank guest name | Negative | None | `guestName` of spaces | **400**; names `guestName` |
| TC-INPUT-05 | Name too long | Edge | None | `guestName` of 101 characters | **400**; names `guestName` |
| TC-INPUT-06 | Invalid phone | Negative | None | `phone` 12345 | **400**; names `phone` |
| TC-INPUT-07 | Malformed JSON | Negative | None | `{not json` | **400**; `fields` is empty |
| TC-INPUT-08 | Wrong date format | Negative | None | `date` 24-12-2030 | **400**; `fields` is empty |
| TC-INPUT-09 | No idempotency key | Negative | None | No `Idempotency-Key` header | **400**; names `Idempotency-Key` |
| TC-INPUT-10 | Key is not a UUID | Negative | None | `Idempotency-Key` abc | **400**; names `Idempotency-Key` |
 
### Booking rules: `POST /api/v2/reservations`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-RULE-01 | Unknown table | Negative | Table 9999 does not exist | `tableId` 9999 | **422**; names `tableId` |
| TC-RULE-02 | Party one larger than the table | Edge | Table 3 seats 4 | `partySize` 5 | **422**; names `partySize` |
| TC-RULE-03 | Valid party size, but no table fits | Edge | None | `partySize` 20 | **422**; names `partySize` |
| TC-RULE-04 | Date in the past | Negative | None | `date` 2020-01-01 | **422**; names `date` |
| TC-RULE-05 | One minute before first seating | Edge | None | `time` 11:59 | **422**; names `time` |
| TC-RULE-06 | One minute after last seating | Edge | None | `time` 23:31 | **422**; names `time` |
 
### Retry safety: `POST /api/v2/reservations`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| **TC-RETRY-01** | Same request sent twice | Positive | Slot is free | Same key and body, twice | Both **201** with the same `id`, `Location` and body; only the second has `Idempotent-Replayed: true`; the list for 2030-12-24 holds one reservation; its history holds one CREATED entry |
| TC-RETRY-02 | Key reused for a different booking | Negative | First request succeeded | Same key, `partySize` 2 | **422**; names `Idempotency-Key`; still one reservation |
| TC-RETRY-03 | Same key in upper case | Edge | First request succeeded with a lower-case key | Same body | **201** replay, same `id` |
| TC-RETRY-04 | Same booking written differently | Edge | First request succeeded | Same key, `time` 19:30:00, spaces around `guestName` | **201** replay, same `id` |
| TC-RETRY-05 | Retries at the same moment | Edge | Slot is free | Same key and body, 8 at once | All **201** with one `id`; exactly 7 are replays; one reservation |
| TC-RETRY-06 | Retry after the booking was cancelled | Edge | Created, then cancelled | Same key and body | **201** replay with the original CONFIRMED body; GET still shows CANCELLED |
| TC-RETRY-07 | A refused request does not use up its key | Edge | Slot taken by another diner; request got 409; the other booking is then cancelled | Same key and body again | **201**; no `Idempotent-Replayed` header |
 
### Table conflicts: `POST /api/v2/reservations`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| **TC-CONF-01** | Table already taken for the slot | Negative | Table 3 booked on 2030-12-24 at 19:30 | Standard request, new key | **409**; `details` holds the requested `tableId`, `date`, `time` and `partySize`; the list for 2030-12-24 still holds one reservation |
| TC-CONF-02 | Starts one minute before the other ends | Edge | As TC-CONF-01 | `time` 21:29 | **409** |
| TC-CONF-03 | Starts exactly when the other ends | Edge | As TC-CONF-01 | `time` 21:30 | **201** |
| TC-CONF-04 | Ends one minute after the other starts | Edge | As TC-CONF-01 | `time` 17:31 | **409** |
| TC-CONF-05 | Ends exactly when the other starts | Edge | As TC-CONF-01 | `time` 17:30 | **201** |
| TC-CONF-06 | Same time, different table | Positive | As TC-CONF-01 | `tableId` 2 | **201** |
| TC-CONF-07 | Overlap across midnight | Edge | Table 3 booked on 2030-12-24 at 23:00 | `time` 23:30 | **409** |
| TC-CONF-08 | Different diners at the same moment | Edge | Slot is free | 8 different keys at once | Exactly one **201** and seven **409**; one reservation |
 
### List reservations: `GET /api/v2/reservations`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-LIST-01 | Filter by date | Positive | Two bookings on 2030-12-24: 21:00 created first, then 19:00 on another table | `date` 2030-12-24 | **200**; both, 19:00 first |
| TC-LIST-02 | Filter by date and status | Positive | One confirmed and one cancelled booking on 2030-12-24 | `date` 2030-12-24, `status` CANCELLED | **200**; only the cancelled one |
| TC-LIST-03 | Date with no bookings | Edge | Nothing booked on 2030-12-24 | `date` 2030-12-24 | **200**; empty list |
| TC-LIST-04 | Wrong date format | Negative | None | `date` 24-12-2030 | **400**; names `date` |
| TC-LIST-05 | Unknown status | Negative | None | `status` SEATED | **400**; names `status` |
| TC-LIST-06 | No filters | Positive | One booking exists | None | **200**; list includes that booking |
 
### Get a reservation: `GET /api/v2/reservations/{id}`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-GET-01 | Existing reservation | Positive | Booking exists | Its id | **200**; every field matches the create response |
| TC-GET-02 | Cancelled reservation is kept | Positive | Booking was cancelled | Its id | **200**; `status` CANCELLED |
| TC-GET-03 | Unknown id | Negative | None | 999999999 | **404**; `fields` is empty |
| TC-GET-04 | Id is not a number | Negative | None | abc | **400**; names `id` (see finding F-02) |
 
### Cancel a reservation: `POST /api/v2/reservations/{id}/cancellation`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-CANCEL-01 | Cancel a booking | Positive | Confirmed booking | Its id | **200**; `status` CANCELLED; other fields unchanged |
| TC-CANCEL-02 | Cancel twice | Edge | Already cancelled | Its id | **200**; same body; history holds one CANCELLED entry |
| TC-CANCEL-03 | Cancelling frees the table | Positive | Booking was cancelled | Standard request, new key | **201**; new `id` |
| TC-CANCEL-04 | Unknown id | Negative | None | 999999999 | **404** |
 
### Reservation history: `GET /api/v2/reservations/{id}/history`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-HIST-01 | New booking | Positive | Booking exists | Its id | **200**; one entry: CREATED, channel API_V2, with the key that was sent |
| TC-HIST-02 | Order of entries | Positive | Created, then cancelled | Its id | **200**; CREATED, then CANCELLED |
| TC-HIST-03 | Unknown id | Negative | None | 999999999 | **404** |
 
### Find free tables: `GET /api/v2/availability`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-AVAIL-01 | Tables that fit, smallest first | Positive | Nothing booked on 2030-12-24 | 2030-12-24, 19:30, party 3 | **200**; tables 2, 3, 4 in that order; `seatingEndsAt` is 2030-12-24 21:30 |
| TC-AVAIL-02 | Only one table is big enough | Edge | Nothing booked on 2030-12-24 | 2030-12-24, 19:30, party 6 | **200**; table 4 only |
| TC-AVAIL-03 | No table is big enough | Edge | None | 2030-12-24, 19:30, party 7 | **200**; empty list |
| TC-AVAIL-04 | Booked table is left out | Positive | Table 3 booked on 2030-12-24 at 19:30 | 2030-12-24, 20:00, party 3 | **200**; tables 2 and 4 |
| TC-AVAIL-05 | Cancelled table comes back | Positive | That booking was cancelled | 2030-12-24, 20:00, party 3 | **200**; tables 2, 3 and 4 |
| TC-AVAIL-06 | Missing parameters | Negative | None | None | **400**; names `date`, `time` and `partySize` |
| TC-AVAIL-07 | Wrong time format | Negative | None | `time` 7pm | **400**; names `time` |
| TC-AVAIL-08 | Party size outside 1 to 20 | Edge | None | `partySize` 0, then 21 | **400** each; names `partySize` |
| TC-AVAIL-09 | Date in the past | Negative | None | `date` 2020-01-01 | **422**; names `date` |
| TC-AVAIL-10 | Outside seating hours | Edge | None | `time` 11:59 | **422**; names `time` |
 
### Change a reservation: v1 `PUT /api/reservations/{id}`
 
The v1 body has the same six fields and needs no key.
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-PUT-01 | Move a booking; v2 shows it | Positive | v2 booking on 2030-12-24 at 19:30 | `time` 14:00 | **200**; v2 GET shows 14:00 and `endsAt` 16:00; v2 history ends with UPDATED, channel API_V1 |
| TC-PUT-02 | The slot moves too | Positive | TC-PUT-01 steps done | v2 create at 14:00, then at 19:30 | **409**, then **201** |
| TC-PUT-03 | Invalid party size | Edge | Booking exists | `partySize` 0 | **400**; names `partySize`; v2 GET is unchanged |
| TC-PUT-04 | Unknown id | Negative | None | 999999999 | **404** |
| TC-PUT-05 | Cancelled booking | Negative | Booking was cancelled | Standard body | **404** |
| TC-PUT-06 | v2 does not support PUT | Negative | v2 booking exists | PUT to `/api/v2/reservations/{id}` | **405**; v2 GET is unchanged |
 
### Delete a reservation: v1 `DELETE /api/reservations/{id}`
 
| ID | Scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- |
| TC-DEL-01 | Delete is kept as a cancellation | Positive | v2 booking exists | Its id | **204**, no body; v2 GET shows CANCELLED; v2 history ends with CANCELLED, channel API_V1 |
| TC-DEL-02 | Delete twice | Edge | Already deleted | Its id | **404** |
| TC-DEL-03 | Unknown id | Negative | None | 999999999 | **404** |
| TC-DEL-04 | v2 does not support DELETE | Negative | v2 booking exists | DELETE to `/api/v2/reservations/{id}` | **405**; v2 GET still shows CONFIRMED |
 
If a case is run by hand, record the actual result and pass or fail next to it. For automated runs, the
Allure report holds both.
 
## 8. Environment and tools
 
| Item | Choice |
| --- | --- |
| API under test | Runs on `http://localhost:8080`, JDK 21, data held in memory |
| Exploring and quick checks | Postman; Newman runs the collection from the command line |
| Automated suite | REST Assured, JUnit, Maven |
| Reporting | Allure |
| Repeatable runs | Docker |
| Pipeline | GitHub Actions, on every push |
 
To run by hand: start the API with `mvn spring-boot:run` in its own repository, then send the requests
in section 7. To run the suite: `mvn clean test` in this repository.
 
Restarting the API clears all its data.
 
## 9. When testing starts and ends
 
- **Start:** the API is running and `GET /api/v2/reservations` returns 200.
- **Pass:** every case in section 7 passes.
- **Fail:** any failed case fails the build, and the change must not be released.
 
A test is never changed just to make it pass. If the API breaks its contract, the failure is logged as a
defect.

## 10. Findings
| ID | Details | Solution |
| --- | --- | --- |
| F-01 | v1 `POST` and `PUT` do not check for table conflicts, so v1 can still double-book a table. The API's own documentation lists this as a known limitation. | The conflict guarantee covers v2 bookings only. The risk stays until the booking app stops using v1. |
| F-02 | A non-numeric id returns 400, but the OpenAPI contract lists only 200 and 404 for `GET /api/v2/reservations/{id}` | The contract is incomplete. The test checks the actual 400. |
 
## 11. Deliverables
 
- This plan
- Postman collection
- REST Assured suite
- Dockerfile and GitHub Actions workflow
- Allure report
- Test note and rationale
 