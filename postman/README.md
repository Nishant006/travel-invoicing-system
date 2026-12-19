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

| Folder | Covers |
|---|---|
| 01 Walkthrough | Create each seed type, duplicate `external_id` → 409 with `existing_id`, get/list transactions, trip invoice (685.70 EUR, separate rollups), single-id invoice, get/list invoices, PATCH/DELETE of a billed transaction → 409, invoice PATCH (670.70) and DELETE, then cleanup |
| 02 Validation errors | Unknown type or fee kind, more than two decimals, missing ids, repeated invoice id, mixed-currency invoice → 409 that stores nothing |
| 03 Pagination | Default limit 50, maximum 100, out-of-range `limit`/`offset` → 400 |

Request bodies are the `fixtures/task-b/seed-payloads.json` seeds. Only
`external_id` (and `related_external_id`) get a per-run suffix, so reruns don't
collide, and each run deletes what it creates.

This collection exercises the public HTTP API only. Snapshot independence after a
direct database update, races between overlapping requests, and SQL shape are
proved by the Maven integration tests (`./mvnw verify`).
