# User Story: View Loan Application

**ID:** US-LOAN-002
**Epic:** Loan Application
**Priority:** High
**Status:** Approved
**Date:** 2026-12-21

---

## User Story

**As a** borrower,
**I want to** view the details of a loan application I have submitted,
**So that** I can track its progress and review the information I provided.

---

## Acceptance Criteria

### AC-1: Access loan application detail
- Given I am logged in as a borrower,
- When I request the details of one of my loan applications by application id,
- Then I should see the full details of that application.

### AC-2: Display all application fields
- Given I am viewing a loan application,
- When the detail page loads,
- Then the following fields should be displayed:
  - Application number
  - Full name
  - Email address
  - Phone number (if provided)
  - Date of birth
  - SSN (masked — last 4 digits only, e.g. `***-**-1234`)
  - Property ID and address
  - Loan amount
  - Loan purpose (if provided)
  - Application status (e.g. `SUBMITTED`, `ASSESSING`, `INELIGIBLE`, `PENDING_APPROVAL`, `APPROVED`, `DENIED`, `CLOSED`)
  - Submission date

### AC-3: Restrict view to own applications
- Given I am logged in as a borrower,
- When I attempt to view a loan application that belongs to another borrower,
- Then the system should return a 403 Forbidden response.

### AC-4: Return not found for non-existent application
- Given I attempt to view a loan application that does not exist,
- When the request is processed,
- Then the system should return a 404 Not Found response.

---

## Out of Scope

- Editing or withdrawing a submitted application
- Viewing applications submitted by other borrowers (even by lenders via this endpoint)
- Document attachments (pay stubs, tax returns, ID)
- Underwriting decision details or condition lists
- Co-borrower support

---

## Notes

- SSN must always be masked in the response — only the last 4 digits may be shown.
- The response should reflect the latest saved state of the application.
- Application id is the identifier used in the URL.

---

## Dependencies

- US-LOAN-001 (Submit Loan Application) must be implemented — an application must exist before it can be viewed.
- Borrower must have a registered and verified account.
