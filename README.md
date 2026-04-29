# Payment System

A reference implementation of a horizontally-scalable payment system in **Java 21 + Spring Boot 3.4 + Groovy Gradle**, modelling the canonical pay-in / pay-out / ledger / wallet / PSP / reconciliation architecture with strong reliability guarantees.

It runs as a fleet of microservices behind an Nginx load balancer, communicates asynchronously over Kafka with retry / DLQ semantics, persists payment state in append-only logs, and is fully observable via Prometheus + Grafana. OAuth2 authentication is provided by Keycloak.

The architecture diagram (`docs/architecture.drawio`) is included; export to PNG with the [draw.io desktop app](https://github.com/jgraph/drawio-desktop) or `npx @drawio/desktop` if needed.

---

## Features

- **Pay-in & Pay-out flows** — payment events split into multiple orders, each executed independently
- **Append-only state log** — definitive payment-state history, enforced by DB triggers (no UPDATE/DELETE)
- **Transactional outbox** — guarantees at-least-once Kafka publish coupled with DB writes
- **Three-layer idempotency** — HTTP `Idempotency-Key` + Kafka `processed_messages` table + DB unique constraints → effectively-once
- **Retry queue + DLQ** — Spring Kafka `DefaultErrorHandler` with exponential backoff (1s/4s/16s) → `payment-orders-retry` → `payment-orders-dlq`
- **Resilience4j circuit breaker** around the PSP HTTP client (50% failure threshold, 30s open)
- **Double-entry ledger** — `journal_lines` debit/credit invariant enforced by deferred DB constraint trigger
- **Optimistic locking** in wallet (JPA `@Version`) + `(wallet_id, payment_id, type)` unique guard against double-credit
- **Reconciliation** — `@Scheduled` job with [ShedLock](https://github.com/lukas-krecan/ShedLock) (DB-backed leader election) to ensure only one replica runs per window
- **OAuth2 / JWT** — every customer-facing endpoint validates a Keycloak-issued JWT
- **HA** — 2 replicas of every app service behind Nginx
- **Observability** — Micrometer + Prometheus, auto-provisioned Grafana dashboard, Kafka consumer-group lag exporter
- **Java 21 virtual threads** in the load-test client for high-concurrency request generation

---

## Tech stack

| Layer | Choice |
|---|---|
| Language / runtime | Java 21 (Eclipse Temurin) |
| Framework | Spring Boot 3.4.1 |
| Build | Gradle 8.10 (Groovy DSL, multi-module) |
| Messaging | Apache Kafka 7.7 (Confluent image, KRaft mode) |
| Persistence | PostgreSQL 16 (one container per service) + Flyway migrations |
| HTTP LB | Nginx 1.27 (least_conn + passive health checks) |
| Auth | Keycloak 26 (OAuth2, JWT, embedded H2) |
| Resilience | Spring Kafka error handling + Resilience4j (circuit breaker) |
| Observability | Micrometer + Prometheus 3 + Grafana 11 + kafka-exporter |
| Locking | ShedLock 6 (jdbc-template) |
| Tests | JUnit 5, Mockito, AssertJ |

---

## Service map

| Service | Port | DB | Responsibility |
|---|---|---|---|
| `payment-service` | 8080 | postgres-payment | Ingest pay-in/out, state coordination, append-only state log, outbox |
| `payment-executor` | 8081 | postgres-executor | Execute orders via PSP, retry/DLQ, circuit-break |
| `ledger-service` | 8082 | postgres-ledger | Double-entry journal entries |
| `wallet-service` | 8083 | postgres-wallet | Merchant balances + per-user totals |
| `reconciliation-service` | 8084 | postgres-reconciliation | Periodic cross-system diff |
| `psp-mock` | 8085 | postgres-psp | Simulated external PSP (configurable success/timeout/latency) |
| `load-client` | 8086 | — | Java load generator (test profile only) |

Each app service runs as **2 replicas** (`*-1`, `*-2`) in docker-compose.

---

## Kafka topology

| Topic | Partitions | Key | Producer → Consumer |
|---|---|---|---|
| `payment-orders` | 12 | `orderId` | payment-service → payment-executor |
| `payment-orders-retry` | 6 | `orderId` | payment-executor → payment-executor (delayed) |
| `payment-orders-dlq` | 3 | `orderId` | payment-executor → ops |
| `payment-results` | 12 | `paymentId` | payment-executor → payment-service, ledger, wallet |
| `payment-state-log` | 6 | `paymentId` | payment-service → reconciliation |
| `ledger-entries`, `wallet-updates` | 6 | various | services → reconciliation |
| `reconciliation-reports` | 1 | `runId` | reconciliation → ops |

Topics are created by a one-shot `kafka-init` container.

---

## State machines

**Payment**: `INITIATED → PENDING → IN_PROGRESS → {COMPLETED | PARTIALLY_COMPLETED | FAILED}` with branches `→ REFUND_INITIATED → REFUNDED` and `→ CANCELED`.

**Order**: `CREATED → SUBMITTED → SUBMITTED_TO_PSP → {SUCCEEDED | FAILED | RETRYING}`; `RETRYING → SUBMITTED` (loop) or `→ DEAD_LETTERED` at max attempts; `SUCCEEDED → REFUNDED`.

Transitions are enforced by `EnumMap<S, Set<S>>` transition tables (`common/.../state/{PaymentState,OrderState}.java`). Every transition writes a row to `payment_state_log` in the same DB transaction as the state-column update + outbox insert.

---

## Quickstart

Prerequisites: Docker 24+, Docker Compose v2+, Java 21, ~6 GB RAM headroom for the full stack.

```bash
# 1. Build all jars (also creates local Docker image inputs)
./gradlew clean build -x test

# 2. Bring up the stack (24+ containers)
docker compose -f docker/docker-compose.yml up -d --build

# 3. Wait for everything to be healthy
docker compose -f docker/docker-compose.yml ps

# 4. Smoke test
./scripts/e2e-smoke.sh
```

If everything is wired up correctly you should see the payment progress through `INITIATED → PENDING → IN_PROGRESS → COMPLETED`, with corresponding ledger entries and a credited merchant wallet.

---

## Authentication

Obtain a JWT via the `payments-client` confidential client:

```bash
curl -sf -X POST http://localhost:8081/realms/payments/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=client_credentials&client_id=payments-client&client_secret=payments-secret" \
  | python3 -c 'import json,sys;print(json.loads(sys.stdin.read())["access_token"])'
```

Or with a user account (e.g., `alice` / `password`):

```bash
curl -sf -X POST http://localhost:8081/realms/payments/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=payments-client&client_secret=payments-secret&username=alice&password=password"
```

Pass the resulting access token in `Authorization: Bearer <jwt>`.

To run the system without auth for local debugging, set `SECURITY_ENABLED=false` on each Spring service.

---

## Run the load test

```bash
# Default: 100 RPS x 60s = ~6000 payments
docker compose -f docker/docker-compose.yml --profile test up load-client

# Custom
RPS=200 DURATION_SECONDS=120 CONCURRENCY=80 \
  docker compose -f docker/docker-compose.yml --profile test up load-client
```

| Env var | Default | Description |
|---|---|---|
| `TARGET_URL` | `http://nginx:80` | Where to send payments |
| `RPS` | 100 | Target requests per second |
| `DURATION_SECONDS` | 60 | Total run duration |
| `CONCURRENCY` | 50 | Simultaneous in-flight requests |
| `OAUTH_TOKEN_URL` | `http://keycloak:8080/realms/payments/protocol/openid-connect/token` | OAuth token endpoint |

The load-client emits its own Prometheus metrics (`loadclient_requests_total`, `loadclient_latency_seconds`) so you can compare client- and server-side numbers in the Grafana dashboard.

---

## Observability

| URL | Description |
|---|---|
| http://localhost:9090 | Prometheus (raw metrics, query) |
| http://localhost:3000 | Grafana — `admin` / `admin`, anonymous viewer enabled |
| http://localhost:9308/metrics | kafka-exporter (raw consumer-lag metrics) |

The Grafana dashboard `Payment System` shows: throughput, success rate, HTTP latency, PSP outcomes, Kafka consumer lag, outbox pending, ledger/wallet rates, reconciliation discrepancies, JVM heap, load-client p95.

---

## Project layout

```
payment-system/
├── settings.gradle, build.gradle, gradle.properties, gradlew*
├── common/                       # shared DTOs, topics, state enums, error markers
├── payment-service/              # ingest + state + outbox
├── payment-executor/             # PSP execution, retry/DLQ
├── ledger-service/               # double-entry ledger
├── wallet-service/               # merchant balances
├── psp-mock/                     # simulated external PSP
├── reconciliation-service/       # async cross-checks (ShedLock)
├── load-client/                  # Java load generator (virtual threads)
├── docker/
│   ├── docker-compose.yml
│   ├── nginx/nginx.conf
│   ├── prometheus/prometheus.yml
│   ├── grafana/{provisioning,dashboards}/
│   └── keycloak/realm-payments.json
├── docs/architecture.drawio
└── scripts/e2e-smoke.sh
```

---

## API reference (selected)

| Service | Endpoint | Auth | Description |
|---|---|---|---|
| payment-service | `POST /api/v1/payments` | JWT | Submit pay-in (requires `Idempotency-Key` header) |
| payment-service | `POST /api/v1/payouts` | JWT | Submit pay-out |
| payment-service | `GET /api/v1/payments/{id}` | JWT | Current state |
| payment-service | `GET /api/v1/payments/{id}/events` | JWT | Append-only state log |
| payment-service | `GET /api/v1/payments/{id}/orders` | JWT | Order breakdown |
| ledger-service | `GET /api/v1/ledger/entries?paymentId={id}` | JWT | Journal entries for a payment |
| ledger-service | `GET /api/v1/ledger/accounts/{id}/balance` | JWT | Account balance |
| wallet-service | `GET /api/v1/wallets/{merchantId}?currency=USD` | JWT | Merchant balance |
| wallet-service | `GET /api/v1/wallets/{merchantId}/users/{userId}?currency=USD` | JWT | User-paid totals |
| reconciliation | `POST /api/v1/reconciliation/run?windowMinutes=60` | JWT | Trigger ad-hoc reconciliation |
| reconciliation | `GET /api/v1/reconciliation/runs?limit=20` | JWT | Recent runs |
| psp-mock | `POST /psp/charge` | none (internal) | PSP charge (called by executor) |
| psp-mock | `GET /psp/admin/transactions?since=...` | none | Admin: list PSP transactions |

---

## Development

```bash
# Run unit tests
./gradlew test

# Run a single service locally (against a compose-managed Postgres + Kafka)
docker compose -f docker/docker-compose.yml up -d postgres-payment kafka kafka-init keycloak
SECURITY_ENABLED=false KAFKA_BOOTSTRAP=localhost:9094 \
  ./gradlew :payment-service:bootRun

# Generate a fresh Gradle wrapper
gradle wrapper --gradle-version 8.10.2
```

---

## Reliability story

1. **Client → payment-service** is idempotent (`Idempotency-Key` header → `idempotency_keys` table).
2. **payment-service** writes the `Payment`, `PaymentOrder` rows, the `payment_state_log` entry, and an `outbox` row in a **single JPA transaction**.
3. **OutboxPoller** (`@Scheduled` 200 ms) reads `outbox WHERE published_at IS NULL FOR UPDATE SKIP LOCKED LIMIT 100` and publishes to Kafka. Failure to publish leaves the row unpublished — it'll be retried.
4. **payment-executor** consumes `payment-orders`, dedups by `(topic, partition, offset)` in `processed_messages`, calls PSP through Resilience4j circuit breaker, publishes a `PaymentResult` to `payment-results`.
5. **Retryable failures** → Spring Kafka `DefaultErrorHandler` retries 3× in-process (1s, 4s, 16s); on exhaustion, `DeadLetterPublishingRecoverer` pushes to `payment-orders-retry`. After repeated retry-topic failures, lands in `payment-orders-dlq`.
6. **payment-results** is consumed by payment-service (state aggregation), ledger-service (double-entry book), wallet-service (balance update). Each maintains its own `processed_messages` for idempotency.
7. **Reconciliation** runs every 5 minutes (with ShedLock so only one replica runs), pulls PSP transactions and compares with internal state, recording any discrepancies and emitting Prometheus counters.

---

## Out of scope (acknowledged)

- Multi-currency FX conversion
- Real PSP adapters (only mock)
- Settlement batching / cut-off windows
- Fraud / risk scoring
- Frontend UI
- Production-grade Kafka (rf=3, SASL, TLS)
- Postgres replication / failover
- K8s manifests / Helm charts (only docker-compose)
- CI/CD pipelines
