# User Story: Approve Loan Application

**ID:** US-LOAN-004
**Epic:** Loan Application
**Priority:** High
**Status:** Approved
**Date:** 2026-12-24

---

## User Story

**As a** banker,
**I want to** approve a loan application that is pending my review,
**So that** the borrower is formally notified of a successful underwriting decision and the application moves to an approved state.

---

## Acceptance Criteria

### AC-1: Banker approves a PENDING_APPROVAL application
- Given a loan application with status `PENDING_APPROVAL`,
- When a banker sends an approval request,
- Then the application status is updated to `APPROVED` and the response includes the updated application with no `borrowerProfile` data exposed.

### AC-2: Banker denies a PENDING_APPROVAL application with a reason
- Given a loan application with status `PENDING_APPROVAL`,
- When a banker sends a denial request with a reason,
- Then the application status is updated to `DENIED`, the reason is persisted, and the response includes the updated application with no `borrowerProfile` data exposed.

### AC-3: Reason is required when denying
- Given a loan application with status `PENDING_APPROVAL`,
- When a banker sends a denial request without a reason,
- Then the system returns a 422 Unprocessable Entity response.

### AC-4: Reject approval of an application not in PENDING_APPROVAL
- Given a loan application in any status other than `PENDING_APPROVAL` (e.g. `SUBMITTED`, `ASSESSING`, `APPROVED`, `DENIED`, `INELIGIBLE`),
- When a banker attempts to approve or deny it,
- Then the system returns a 422 Unprocessable Entity response with a descriptive error message.

### AC-5: Return not found for a non-existent application
- Given an approval request referencing an application ID that does not exist,
- When the request is processed,
- Then the system returns a 404 Not Found response.

### AC-6: Borrowers and assessment-service cannot approve applications
- Given I am logged in as a borrower or as the assessment-service,
- When I attempt to approve or deny any loan application,
- Then the system returns a 403 Forbidden response.

---

## Out of Scope

- Notifications to the borrower on approval or denial (separate story)
- Audit log of the decision and decision-maker
- Partial approvals or conditional approvals (e.g. reduced loan amount)
- `CLOSED` status (post-decision archiving — separate story)
- Borrower-initiated withdrawal

---

## Notes

- Only users with the `BANKER` role (provisioned in Keycloak) may approve or deny applications.
- The `reason` field is optional for `APPROVED` and required for `DENIED`.
- The SSN must remain masked (or absent) in all responses returned to the banker.
- Response envelope: `id`, `applicationNumber`, `status`, `reason` (nullable), `createdAt`, `borrowerProfile` (always `null` for banker-facing responses).

---

## Dependencies

- US-LOAN-001 (Submit Loan Application) — an application must exist before it can be approved.
- US-LOAN-003 (Update Loan Application Status) — the application must have reached `PENDING_APPROVAL` via the assessment workflow before a banker can act on it.
- `BANKER` role must be provisioned in Keycloak.
