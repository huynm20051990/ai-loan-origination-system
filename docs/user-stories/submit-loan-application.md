# User Story: Submit Loan Application

**ID:** US-LOAN-001
**Epic:** Loan Application
**Priority:** High
**Status:** Approved
**Date:** 2026-12-21

---

## User Story

**As a** borrower,
**I want to** submit a loan application for a property,
**So that** I can formally request a mortgage and have it assessed by the lender.

---

## Acceptance Criteria

### AC-1: Provide application details
- Given I am logged in as a borrower,
- When I start a loan application,
- Then I should be able to enter:
  - Full name
  - Email address
  - Phone number (optional)
  - Date of birth
  - Social Security Number (SSN)
  - Property (selected by property ID)
  - Loan amount
  - Loan purpose (optional)

### AC-2: Validate required fields
- Given I submit the application,
- When any required field is missing or invalid,
- Then the system should display validation errors and prevent submission.

### AC-3: Submit application
- Given all required fields are filled,
- When I click "Submit",
- Then the application should be saved with status `SUBMITTED` and an auto-generated application number.

---

## Out of Scope

- Document uploads (pay stubs, tax returns, ID)
- Credit score checks and automated underwriting
- Co-borrower support
- Application editing after `SUBMITTED` status
- `PENDING_APPROVAL`, `CLOSED`, and post-approval workflows

---

## Notes

- Application number must be unique across the system.
- SSN must be treated as sensitive data — masked in all API responses after submission.
- Status transitions: `SUBMITTED` → `ASSESSING` → `PENDING_APPROVAL` or `INELIGIBLE` → `APPROVED` or `DENIED` → `CLOSED`
  - `INELIGIBLE`: failed evaluation criteria (no further banker action)
  - `DENIED`: banker rejects an eligible application at the `PENDING_APPROVAL` stage

---

## Dependencies

- Borrower must have a registered and verified account.
- The referenced property (`property_id`) must exist in the system.
