# Loan Application Gateway Adapter

**As assessment-service, I need to query and update loan applications via the loan-application-service REST API so that the assessment workflow can check application status, verify ownership, and transition status upon completion.**

## Rules and Examples

### Rule: Must retrieve the application status and owner ID by calling GET /api/v1/loan-applications/{id}

The adapter serves both `getApplicationStatus` and `getApplicationOwnerId` from a single GET call. The `borrowerId` field on `LoanApplicationResponse` carries the Keycloak subject of the borrower who submitted the application.

- **Example:** The one where loan-application-service returns 200 — the adapter maps `status.value` to `LoanApplicationStatus` and returns `borrowerId` as the owner ID.
- **Counter-example:** The one where loan-application-service returns 404 — the adapter throws `ResourceNotFoundException`.

---

### Rule: Must map ApplicationStatus.value to LoanApplicationStatus

| API `status.value` | Domain enum        |
|--------------------|--------------------|
| SUBMITTED          | SUBMITTED          |
| ASSESSING          | ASSESSING          |
| PENDING_APPROVAL   | PENDING_APPROVAL   |
| INELIGIBLE         | INELIGIBLE         |
| APPROVED           | APPROVED           |
| DENIED             | DENIED             |

- **Counter-example:** The one where the API returns a value not in the domain enum (e.g. `CLOSED`) — the adapter throws `IllegalStateException`.

---

### Rule: Must transition the application status by calling PATCH /api/v1/loan-applications/{id}/status

- **Example:** The one where status is PENDING_APPROVAL — the adapter sends `{ "status": "PENDING_APPROVAL" }` with no reason field.
- **Example:** The one where status is INELIGIBLE with a reason — the adapter sends `{ "status": "INELIGIBLE", "reason": "Debt-to-income ratio exceeds 43% policy limit" }`, both fields required.
- **Counter-example:** The one where loan-application-service returns 422 (invalid transition) — the adapter throws `InvalidStateTransitionException`.

---

### Rule: Must propagate failures as RuntimeException when loan-application-service is unreachable or returns 5xx

- **Example:** The one where the connection times out — the adapter throws `RuntimeException` so the assessment workflow halts and leaves the application in ASSESSING status.

---

## Resolved decisions (for implementation)

- **Owner ID source:** `LoanApplicationResponse` gains a `borrowerId` field (the submitter's Keycloak subject ID). The adapter reads status and owner from the same GET call.
- **INELIGIBLE reason:** `LoanApplicationGatewayPort.transitionApplicationStatus()` gains a `@Nullable String reason` parameter. Callers pass the LLM-provided reason on INELIGIBLE transitions, `null` for all others.
- **Out of scope:** Retry logic on 5xx, circuit breaking, caching of application state between calls.
