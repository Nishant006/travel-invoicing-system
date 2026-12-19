# Postman collection

`postman.json` (collection v2.1) and `env.json` (environment **Travel Invoicing
Local**, `baseUrl` `http://localhost:8081`) contain no credentials.

Start the API with `docker compose up --build -d --wait`, then run the whole
collection in order (one iteration), in the Postman Runner or with Newman:

```bash
docker run --rm --add-host host.docker.internal:host-gateway -v "$PWD/postman:/etc/newman:ro" \
  postman/newman:6.1.3-alpine run postman.json -e env.json \
  --env-var baseUrl=http://host.docker.internal:8081
```

| Folder | Requests | Covers |
|---|---|---|
| 00 Health | 1 | Health is UP; sets the per-run `runId` |
| 01 Transactions / Create | 5 | One create per seed type (flight, hotel, rail, trip fee, agent call fee) with metadata checks |
| 01 Transactions / Duplicate | 1 | Duplicate `external_id` → 409 with `existing_id` |
| 01 Transactions / Read | 2 | Get flight round-trip, list transactions |
| 02 Invoices / Create | 2 | Trip invoice (685.70 EUR, separate rollups), single-id invoice |
| 02 Invoices / Read | 2 | Get and list invoices |
| 03 Billed transaction rules (409s) | 3 | PATCH/DELETE of a billed transaction → 409, transaction unchanged |
| 04 Invoice update & delete | 8 | Delete single-id invoice, invoice PATCH (670.70), freed fee PATCH/DELETE, invoice DELETE keeps transactions |
| 05 Validation errors | 14 | Unknown type or fee kind, more than two decimals, missing ids, repeated invoice id, mixed-currency invoice → 409 that stores nothing (cleans up its own fees) |
| 06 Pagination | 7 | Default limit 50, maximum 100, out-of-range `limit`/`offset` → 400 |
| 99 Cleanup | 4 | Deletes the remaining seed transactions |

Folders depend on each other through collection variables (`flightId`,
`invoiceId`, …), so run them in order. A collection-level pre-request guard skips any
request whose `{{id}}` variables (or `runId`, for seed bodies) are unset and fails
with the request to run first, e.g. `flightId is not set: run 01 Transactions › Create › Create flight first`.
Ids are captured only on `201 Created`, so re-sending a create request (which returns
`409`) keeps the id captured earlier.

The six seeds of `fixtures/task-b/seed-payloads.json` are stored verbatim as
collection variables `seed_flight`, `seed_hotel`, `seed_rail`, `seed_trip_fee`,
`seed_agent_call_fee` and `seed_duplicate_flight`; the matching requests send
`{{seed_…}}` as their raw body. A pre-request script on **01 Transactions** appends
`-{{runId}}` to `external_id` and `related_external_id` before sending, so reruns
don't collide, and each run deletes what it creates. If the fixture changes,
update the variables to match it.

This collection exercises the public HTTP API only. Snapshot independence after a
direct database update, races between overlapping requests, and SQL shape are
proved by the Maven integration tests (`./mvnw verify`).
