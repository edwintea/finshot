# Execution Results

Run on a freshly started application (`./mvnw spring-boot:run`).

## Part 1 Scenarios (S1 - S6)

### S1

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s1-001

{
  "customerId": "C001",
  "sendCurrency": "KRW",
  "sendAmount": "500000",
  "receiveCurrency": "PHP",
  "recipientName": "Juan Dela Cruz"
}
```

Status: `201` Response:

```json
{
  "transferId": "<paste_transferId_s1>",
  "status": "REQUESTED",
  "sendAmount": "500000",
  "fee": "5000",
  "totalDebit": "505000",
  "receiveAmount": "20600.00",
  "partnerRef": null,
  "failureReason": null,
  "createdAt": "<paste_createdAt_s1>"
}
```

---

### S2

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s1-001

{
  "customerId": "C001",
  "sendCurrency": "KRW",
  "sendAmount": "500000",
  "receiveCurrency": "PHP",
  "recipientName": "Juan Dela Cruz"
}
```

Status: `201` Response:

```json
{
  "transferId": "<paste_same_transferId_s1>",
  "status": "REQUESTED",
  "sendAmount": "500000",
  "fee": "5000",
  "totalDebit": "505000",
  "receiveAmount": "20600.00",
  "partnerRef": null,
  "failureReason": null,
  "createdAt": "<paste_same_createdAt_s1>"
}
```

---

### S3

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s1-001

{
  "customerId": "C001",
  "sendCurrency": "KRW",
  "sendAmount": "600000",
  "receiveCurrency": "PHP",
  "recipientName": "Juan Dela Cruz"
}
```

Status: `409` Response:

```json
{
  "error": "CONFLICT",
  "message": "Idempotency-Key reused with different request payload"
}
```

---

### S4

Create Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s4-001

{
  "customerId": "C001",
  "sendCurrency": "KRW",
  "sendAmount": "100000",
  "receiveCurrency": "PHP",
  "recipientName": "Maria Santos"
}
```

Create Status: `201` Create Response:

```json
{
  "transferId": "<paste_transferId_s4>",
  "status": "REQUESTED",
  "sendAmount": "100000",
  "fee": "3000",
  "totalDebit": "103000",
  "receiveAmount": "4120.00",
  "partnerRef": null,
  "failureReason": null,
  "createdAt": "<paste_createdAt_s4>"
}
```

Cancel Request:

```text
POST /api/transfers/<paste_transferId_s4>/cancel
```

Cancel Status: `200` Cancel Response:

```json
{
  "transferId": "<paste_transferId_s4>",
  "status": "CANCELLED",
  "sendAmount": "100000",
  "fee": "3000",
  "totalDebit": "103000",
  "receiveAmount": "4120.00",
  "partnerRef": null,
  "failureReason": null,
  "createdAt": "<paste_createdAt_s4>"
}
```

---

### S5

Request:

```text
POST /api/transfers/<paste_transferId_s4>/cancel
```

Status: `409` Response:

```json
{
  "error": "CONFLICT",
  "message": "Only REQUESTED transfers can be cancelled"
}
```

---

### S6

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s6-001

{
  "customerId": "C001",
  "sendCurrency": "KRW",
  "sendAmount": "5000",
  "receiveCurrency": "PHP",
  "recipientName": "Juan Dela Cruz"
}
```

Status: `400` Response:

```json
{
  "error": "VALIDATION_ERROR",
  "message": "sendAmount must be at least 10000"
}
```

---

## Part 2 Scenarios (S7 - S9, Optional)

### S7

#### Transfer 1 (1,500,000 KRW)

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s7-001
X-Dispatch-Partner: true
X-Partner-Ref: PR-S7-005

{
  "customerId": "C002",
  "sendCurrency": "KRW",
  "sendAmount": "1500000",
  "receiveCurrency": "PHP",
  "recipientName": "Pedro Reyes"
}
```

Status: `201` Response:

```json
<paste_response_s7_1>
```

#### Transfer 2 (Last Success - 1,500,000 KRW, Cumulative: 3,000,000 KRW)

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s7-002
X-Dispatch-Partner: true
X-Partner-Ref: PR-S7-006

{
  "customerId": "C002",
  "sendCurrency": "KRW",
  "sendAmount": "1500000",
  "receiveCurrency": "PHP",
  "recipientName": "Pedro Reyes"
}
```

Status: `201` Response:

```json
<paste_response_s7_2>
```

#### Transfer 3 (Rejection - Exceeds 3,000,000 KRW Daily Limit)

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s7-003
X-Dispatch-Partner: true

{
  "customerId": "C002",
  "sendCurrency": "KRW",
  "sendAmount": "100000",
  "receiveCurrency": "PHP",
  "recipientName": "Pedro Reyes"
}
```

Status: `422` Response:

```json
{
  "error": "LIMIT_EXCEEDED",
  "message": "Daily limit of 3000000 KRW exceeded"
}
```

---

### S8

#### First Callback Delivery

Request:

```text
POST /api/callbacks/partner
Content-Type: application/json

{
  "partnerRef": "PR-S7-005",
  "eventId": "evt_0001",
  "status": "COMPLETED"
}
```

Status: `200` Response:

```json
<paste_response_s8_1>
```

#### Duplicate Callback Delivery (Same eventId)

Request:

```text
POST /api/callbacks/partner
Content-Type: application/json

{
  "partnerRef": "PR-S7-005",
  "eventId": "evt_0001",
  "status": "COMPLETED"
}
```

Status: `200` Response:

```json
<paste_response_s8_2>
```

#### Final Transfer State Verification

Request:

```text
GET /api/transfers/<paste_transferId_s7_1>
```

Status: `200` Response:

```json
<paste_get_response_s8>
```

---

### S9

Request:

```text
POST /api/transfers
Content-Type: application/json
Idempotency-Key: key-s9-001
X-Dispatch-Partner: true
X-Partner-Ref: PR-FAIL-001

{
  "customerId": "C003",
  "sendCurrency": "KRW",
  "sendAmount": "200000",
  "receiveCurrency": "PHP",
  "recipientName": "Ana Cruz"
}
```

Status: `201` Response:

```json
<paste_response_s9>
```

Retry Attempt Logs:

```text
<paste_console_logs_showing_3_attempts_for_PR-FAIL-001>
```