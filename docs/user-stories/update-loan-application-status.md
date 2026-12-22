# User Story: Update Loan Application Status

**ID:** US-LOAN-003
**Epic:** Loan Application
**Priority:** High
**Status:** Approved
**Date:** 2026-12-22

---

## User Story

**As an** assessment-service or banker,
**I want to** update the status of a loan application,
**So that** the application moves through the underwriting workflow from submission to a final decision.

---

## Workflow Overview

```
Borrower submits application
        ↓ status = SUBMITTED
Borrower clicks "Start Assessment" on UI
        ↓ assessment-service called
assessment-service → PATCH status = ASSESSING
        ↓
assessment-service runs loan evaluation workflow
        ↓
assessment-service → PATCH status = PENDING_APPROVAL  (eligible)
                  → PATCH status = INELIGIBLE + reason (ineligible)
        ↓ (PENDING_APPROVAL only)
Banker clicks "Approve" or "Deny"
        ↓
Banker → PATCH status = APPROVED | DENIED
```

---

## Acceptance Criteria

### AC-1: assessment-service transitions SUBMITTED → ASSESSING and receives full borrower profile
- Given a loan application with status `SUBMITTED`,
- When the assessment-service sends a status update request to `ASSESSING`,
- Then the application status is updated to `ASSESSING` and the response includes a populated `borrowerProfile` object with the raw (unmasked) SSN, so assessment-service can use it to call third-party APIs during the loan evaluation workflow.

### AC-2: assessment-service transitions ASSESSING → PENDING_APPROVAL
- Given a loan application with status `ASSESSING`,
- When the assessment-service sends a status update request to `PENDING_APPROVAL`,
- Then the application status is updated to `PENDING_APPROVAL` and the response contains application-level fields with `borrowerProfile` as null.

### AC-3: assessment-service transitions ASSESSING → INELIGIBLE with reason
- Given a loan application with status `ASSESSING`,
- When the assessment-service sends a status update request to `INELIGIBLE` with a reason,
- Then the application status is updated to `INELIGIBLE`, the reason is persisted, and the response contains application-level fields with `borrowerProfile` as null.

### AC-4: Reason is required when transitioning to INELIGIBLE
- Given a loan application with status `ASSESSING`,
- When the assessment-service sends a status update request to `INELIGIBLE` without a reason,
- Then the system should return a 422 Unprocessable Entity response.

### AC-5: Banker transitions PENDING_APPROVAL → APPROVED
- Given a loan application with status `PENDING_APPROVAL`,
- When a banker sends a status update request to `APPROVED`,
- Then the application status is updated to `APPROVED` and the response contains application-level fields with `borrowerProfile` as null.

### AC-6: Banker transitions PENDING_APPROVAL → DENIED with reason
- Given a loan application with status `PENDING_APPROVAL`,
- When a banker sends a status update request to `DENIED` with a reason,
- Then the application status is updated to `DENIED`, the reason is persisted, and the response contains application-level fields with `borrowerProfile` as null.

### AC-6b: Reason is required when transitioning to DENIED
- Given a loan application with status `PENDING_APPROVAL`,
- When a banker sends a status update request to `DENIED` without a reason,
- Then the system should return a 422 Unprocessable Entity response.

### AC-7: Reject invalid status transitions
- Given a loan application in any status,
- When a caller attempts a transition not allowed by the workflow (e.g. `SUBMITTED` → `APPROVED`),
- Then the system should return a 422 Unprocessable Entity response with a descriptive error message.

### AC-8: Return not found for non-existent application
- Given a status update request for an application that does not exist,
- When the request is processed,
- Then the system should return a 404 Not Found response.

### AC-9: Borrowers cannot update application status
- Given I am logged in as a borrower,
- When I attempt to update the status of any loan application,
- Then the system should return a 403 Forbidden response.

---

## Out of Scope

- Borrower-initiated status changes (e.g. withdrawal)
- `CLOSED` status (post-decision archiving — separate story)
- Audit log of status history
- Notifications to the borrower on status change
- The assessment evaluation logic itself (owned by assessment-service)

---

## Notes

- Allowed status transitions:
  - `SUBMITTED` → `ASSESSING` — triggered by assessment-service
  - `ASSESSING` → `PENDING_APPROVAL` — triggered by assessment-service
  - `ASSESSING` → `INELIGIBLE` — triggered by assessment-service (reason required)
  - `PENDING_APPROVAL` → `APPROVED` — triggered by banker
  - `PENDING_APPROVAL` → `DENIED` — triggered by banker
- Any transition not listed above is invalid and must be rejected.
- Request body contains the target status and an optional `reason` field (required for `INELIGIBLE` and `DENIED`).
- Response body is a consistent envelope for all transitions:
  - `id`, `applicationNumber`, `status`, `reason` (nullable), `createdAt`
  - `borrowerProfile` — populated with raw (unmasked) SSN for `SUBMITTED → ASSESSING` only; `null` for all other transitions.
- Access control: assessment-service uses a service account role; bankers use the `BANKER` role. Both are provisioned in Keycloak.

---

## Dependencies

- US-LOAN-001 (Submit Loan Application) — an application must exist before its status can be updated.
- `assessment-service` service account role and `BANKER` role must be provisioned in Keycloak.
- `assessment-service` must be able to call this endpoint over the internal network via the API gateway.
