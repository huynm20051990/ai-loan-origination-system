# Approve Loan Application

**As a banker, I want to approve a loan application that is pending my review so that the borrower is formally notified of a successful underwriting decision and the application moves to an approved state.**

## Rules and Examples

### Rule: Must allow a banker to approve a PENDING_APPROVAL application

Shares the PENDING_APPROVAL → APPROVED transition from `update-loan-application-status`.

- **Example:** The one where a banker approves application #LN-20261224-0001 in PENDING_APPROVAL — status becomes APPROVED, response contains id, applicationNumber, status, reason (null), createdAt; borrowerProfile is null.
- **Counter-example:** The one where a banker tries to approve an application in ASSESSING — rejected with 422 (invalid transition).

---

### Rule: Must allow a banker to deny a PENDING_APPROVAL application with a required reason

Shares the PENDING_APPROVAL → DENIED transition and "reason required for DENIED" rule from `update-loan-application-status`.

- **Example:** The one where a banker denies with reason "Incomplete collateral documentation" — status becomes DENIED, reason persisted in response.
- **Counter-example:** The one where a banker denies without providing a reason — rejected with 422.

---

### Rule: Must silently discard the reason field when approving

Consistent with the "silently ignore reason" rule from `update-loan-application-status`.

- **Example:** The one where a banker approves with reason "Strong credit profile" — transition accepted, reason discarded and not stored.

---

### Rule: Must restrict approve and deny transitions to the BANKER role only

Refines the "reject borrowers" rule from `update-loan-application-status` to also exclude the assessment-service account from approve/deny.

- **Example:** The one where a user with BANKER role approves — accepted.
- **Counter-example:** The one where a borrower attempts to approve — 403 Forbidden.
- **Counter-example:** The one where the assessment-service account attempts to approve — 403 Forbidden.

---

### Rule: Must return 404 when the application does not exist

Same rule as `update-loan-application-status`.

- **Example:** The one where a banker tries to approve application id aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee which does not exist — 404 returned.

---

## Resolved decisions (for implementation)

- **Approve reason:** Silently discarded — not stored.
- **Role restriction:** BANKER only for approve/deny; assessment-service account is blocked.
- **Endpoint:** Reuse existing status update endpoint; role restriction enforced in the service layer.
- **Out of scope:** Notifications, audit log, partial/conditional approvals, CLOSED status, borrower withdrawal.
