# Update Loan Application Status

**As an assessment-service or banker, I want to update the status of a loan application so that the application moves through the underwriting workflow from submission to a final decision.**

## Rules and Examples

### Rule: Must only allow transitions defined in the workflow state machine

| Current Status | Target Status | Reason | Outcome |
|---|---|---|---|
| `SUBMITTED` | `ASSESSING` | — | accepted |
| `ASSESSING` | `PENDING_APPROVAL` | — | accepted |
| `ASSESSING` | `INELIGIBLE` | "DTI exceeds 50%" | accepted — reason stored |
| `PENDING_APPROVAL` | `APPROVED` | — | accepted |
| `PENDING_APPROVAL` | `DENIED` | "Incomplete collateral" | accepted — reason stored |
| `SUBMITTED` | `APPROVED` | — | rejected — invalid transition (422) |
| `APPROVED` | `ASSESSING` | — | rejected — invalid transition (422) |
| `INELIGIBLE` | `PENDING_APPROVAL` | — | rejected — terminal status (422) |

---

### Rule: Must require a reason when transitioning to INELIGIBLE

- **Example:** The one where assessment-service transitions from `ASSESSING` to `INELIGIBLE` with reason "Debt-to-income ratio exceeds 50%" — status updated and reason persisted.
- **Counter-example:** The one where assessment-service transitions to `INELIGIBLE` with no reason — rejected with 422.

---

### Rule: Must require a reason when transitioning to DENIED

- **Example:** The one where a banker transitions from `PENDING_APPROVAL` to `DENIED` with reason "Incomplete collateral documentation" — status updated and reason persisted.
- **Counter-example:** The one where a banker transitions to `DENIED` with no reason — rejected with 422.

---

### Rule: Must silently ignore the reason field for transitions that do not require it

- **Example:** The one where a request to transition from `SUBMITTED` to `ASSESSING` includes reason "Starting review" — transition is accepted, reason is discarded and not stored.

---

### Rule: Must return 404 when the application does not exist

- **Example:** The one where a status update is requested for id `aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee` which does not exist — 404 Not Found returned.

---

### Rule: Must reject status updates from borrowers

- **Example:** The one where a borrower (role `BORROWER`) attempts to update an application status to `ASSESSING` — 403 Forbidden returned.

---

### Rule: Must return a consistent response envelope with borrowerProfile populated only for SUBMITTED → ASSESSING

All transitions return the same response shape: `id`, `applicationNumber`, `status`, `reason` (nullable), `createdAt`, and `borrowerProfile` (nullable). This supersedes the "SSN always masked" rule from `submit-loan-application` and `view-loan-application` for this specific transition — `borrowerProfile` includes the raw SSN so assessment-service can pass it to third-party APIs.

- **Example:** The one where assessment-service transitions a `SUBMITTED` application to `ASSESSING` — response includes `borrowerProfile` with fullName, email, phone, dateOfBirth, raw SSN (`123-45-6789`), propertyId, loanAmount, loanPurpose.
- **Counter-example:** The one where any other transition is made (e.g. `ASSESSING → INELIGIBLE`) — `borrowerProfile` is null in the response.

---

## Resolved decisions (for implementation)

- **DENIED requires reason:** Yes — same pattern as INELIGIBLE.
- **Extra reason on other transitions:** Silently ignored and not stored.
- **Response shape:** Consistent envelope across all transitions; `borrowerProfile` populated with raw SSN for `SUBMITTED → ASSESSING` only, null otherwise.
- **Out of scope:** Borrower-initiated changes (withdrawal), `CLOSED` status, audit log, notifications, assessment evaluation logic.
