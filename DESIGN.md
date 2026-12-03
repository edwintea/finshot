# Design Decisions

## Q1. Tables, Indexes, and Constraints

The schema consists of four tables: `customers`, `transfers`, `idempotency_records`, and `callback_events`. `customers` enforces valid sender accounts via `PRIMARY KEY (customer_id)` and `FOREIGN KEY (customer_id)` on `transfers`, preventing orphan transfers. `transfers` uses `PRIMARY KEY (transfer_id)` and `UNIQUE (partner_ref)` so no two transfers share the same external partner reference. A composite index `idx_transfers_customer_created (customer_id, created_at)` speeds up daily limit lookups per customer. `idempotency_records` uses `PRIMARY KEY (idempotency_key)` to prevent duplicate create requests at the database level, while `callback_events` uses `PRIMARY KEY (event_id)` to guarantee each partner callback event is processed at most once.

## Q2. Idempotency Mechanism

Clients pass an `Idempotency-Key` header on `POST /api/transfers`. The service computes a canonical SHA-256 hash of the normalized request fields (`customerId`, `sendCurrency`, `sendAmount`, `receiveCurrency`, `recipientName`) and checks `idempotency_records`. Enforcement happens in both application logic and the database via `PRIMARY KEY (idempotency_key)`. If two identical requests arrive simultaneously, both pass the initial lookup, one inserts first, and the second catches `DataIntegrityViolationException`, re-reads the committed record, compares `request_hash`, and returns the original transfer (or `409 CONFLICT` if payloads differ).

## Q3. Money Representation, Storage, and Rounding

In Java, KRW amounts (`sendAmount`, `fee`, `totalDebit`) are represented as `long` whole integers, while intermediate calculations and `receiveAmount` use `java.math.BigDecimal` to avoid floating-point errors. In the database (`src/main/resources/schema.sql`), KRW fields are stored as `BIGINT` and `receive_amount` as `DECIMAL(18, 2)`. In the JSON API, all monetary fields are serialized as strings (`receiveAmount` formatted with `setScale(2).toPlainString()` so trailing zeros like `20600.00` are preserved). Rounding occurs inside `MoneyCalculator` immediately after multiplying by `0.01` (`setScale(0, RoundingMode.HALF_UP)`) and `0.0412` (`setScale(2, RoundingMode.HALF_UP)`), ensuring exact values are persisted and returned consistently.

## Q4. Concurrency Control for Daily Limit

Daily limit safety is enforced using a database pessimistic row lock (`SELECT ... FOR UPDATE` via `@Lock(LockModeType.PESSIMISTIC_WRITE)`) on the parent `customers` row (`customer_id`) inside the `@Transactional` create flow. Locking the customer row serializes concurrent transfer creations for the same customer so the daily sum query (`Asia/Seoul` date boundary, excluding `CANCELLED` and `FAILED`) and insert execute atomically. The trade-off is reduced write throughput for the same customer under heavy parallel bursts and potential lock wait contention, while different customers remain completely unblocked.

## Q5. Callback Arriving Before Partner Call Completes

In the current implementation, `PartnerClientService.submitWithRetry` runs synchronously inside the same `@Transactional` method that sets `status = SENDING` and `partner_ref`. Because the transaction has not committed yet when `PartnerClientService` is sleeping/retrying, an early callback arriving on another thread will query `findByPartnerRef`, fail to see the uncommitted row, and return `404 NOT_FOUND`. To fix this, I would split the workflow into two transactions: first commit `status = SENDING` and `partner_ref` to the database before invoking `PartnerClientService`, and handle partner retries asynchronously with optimistic locking (`@Version`) on `transfers`.